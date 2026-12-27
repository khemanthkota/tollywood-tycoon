/*
 * Plays the same random parties on the real Android party server and on the online one, and compares what every
 * screen receives after every step. Needs the Android server on this computer (PartyServerForBrowserTest).
 *   PARITY=1 node --test parity.test.mjs
 */
import assert from 'node:assert/strict';
import test from 'node:test';
import { createRequire } from 'node:module';
import { Party } from './party.mjs';
import { GameError } from './rules.mjs';

const require = createRequire(import.meta.url);
const GAMES = Number(process.env.PARITY_GAMES ?? 12), LAN = 'ws://127.0.0.1:3000/ws';
const sleep = ms => new Promise(done => setTimeout(done, ms));
let seed = Number(process.env.PARITY_SEED ?? 1);
const pick = n => { seed = (Math.imul(seed, 1103515245) + 12345) >>> 0; return (seed >>> 8) % n; };
const oneOf = list => list[pick(list.length)];

class Phone {
  static async open() { const p = new Phone(); p.ws = new WebSocket(LAN); p.last = {}; p.count = 0;
    p.ws.onmessage = e => { p.count++; const m = JSON.parse(e.data); p.last[m.type] = m; };
    await new Promise((ok, no) => { p.ws.onopen = ok; p.ws.onerror = no; }); return p; }
}
class Pair {
  constructor() { this.phones = {}; this.online = {}; this.names = [new Map(), new Map()]; this.now = 1e12; this.n = 0; }
  async connect(name) { this.phones[name] = await Phone.open(); this.online[name] = { last: {} }; }
  io() { return { uuid: () => 'uuid-' + ++this.n, random: () => 0, close() {},
    selectTrivia: () => Array.from({ length: 10 }, (_, i) => ({ id: 'q' + i, category: '', question: '', options: ['a', 'b', 'c', 'd'], correct: 0 })),
    send: (id, m) => { if (this.online[id]) this.online[id].last[m.type] = JSON.parse(JSON.stringify(m)); } }; }
  async send(name, lan, web = lan) {
    for (const side of [this.phones[name], this.online[name]]) delete side.last.error;
    const start = Object.values(this.phones).reduce((sum, p) => sum + p.count, 0);
    this.phones[name].ws.send(JSON.stringify(lan)); this.now += 40;
    try {
      if (web.type === 'party_create') this.party = Party.create('000000', web, name, this.now, this.io());
      else this.party.handle(name, web, this.now);
    } catch (e) { if (!(e instanceof GameError)) throw e; this.online[name].last.error = { type: 'error', message: e.message }; }
    // A real room is stored and read back between messages.
    this.party.s = JSON.parse(JSON.stringify(this.party.s));
    const total = () => Object.values(this.phones).reduce((sum, p) => sum + p.count, 0), deadline = performance.now() + (lan.type === 'close' ? 200 : 4000);
    while (total() === start && performance.now() < deadline) await sleep(4);
    if (total() === start && process.env.PARITY_DEBUG) console.log('no answer to', name, JSON.stringify(lan).slice(0, 160));
    for (let quiet = 0, before = total(); quiet < 2;) { await sleep(6); const after = total(); quiet = after === before ? quiet + 1 : 0; before = after; }
  }
  learn(side, id, name) { this.names[side].set(id, name); }
  clean(side, value, key = '') {
    if (['token', 'deadline', 'remaining', 'remainingMillis', 'remainingMs', 'call', 'locked', 'revision'].includes(key)) return undefined;
    if (key === 'code') return 'CODE';
    if (typeof value === 'string') return this.names[side].get(value) ?? value;
    if (Array.isArray(value)) return value.map(v => this.clean(side, v));
    if (value && typeof value === 'object') {
      const copy = {};
      for (const k of Object.keys(value).sort()) { const v = k === 'id' && 'kind' in value ? 'LOT' : this.clean(side, value[k], k); if (v !== undefined) copy[k] = v; }
      return copy;
    }
    return value;
  }
  /** Messages from the Android server take a moment. A difference counts only if it stays. */
  async compare(step) {
    for (let tries = 0; ; tries++) { try { return this.compareNow(step); } catch (error) { if (tries === 40) throw error; await sleep(25); } }
  }
  compareNow(step) {
    for (const [name, phone] of Object.entries(this.phones)) {
      const types = new Set([...Object.keys(phone.last), ...Object.keys(this.online[name].last)]);
      types.delete('party_played'); types.delete('room_ended');
      for (const type of types) {
        const lan = this.clean(0, phone.last[type]), web = this.clean(1, this.online[name].last[type]);
        if (type === 'party_state' && name !== 'tv') delete lan?.display, delete web?.display;
        assert.deepEqual(web, lan, `${step}: ${name} received a different ${type}`);
      }
    }
  }
}

const skip = !process.env.PARITY && 'set PARITY=1 with the Android party server running';
test('random parties are identical on Wi-Fi and online', { skip, timeout: 900_000 }, async () => {
  const bankData = require('./.generated/bank.json'), questions = Object.values(bankData.categories).flat();
  let steps = 0, errors = 0;
  for (let game = 0; game < GAMES; game++) {
    const pair = new Pair(), people = ['Maya', 'Ravi', 'Sita', 'Anu', 'Dev'].slice(0, 2 + pick(4)), tokens = {};
    const step = async (label, ...args) => { await pair.send(...args); steps++; if (pair.online[args[0]].last.error) errors++; await pair.compare(`game ${game}, ${label}`); };
    await pair.connect('hub'); await pair.connect('tv');
    await pair.send('hub', { type: 'party_create', hostName: 'Hemanth' });
    const created = [pair.phones.hub.last.party_created, pair.online.hub.last.party_created], code = created.map(c => c.code), organizer = created.map(c => c.token);
    created.forEach((c, side) => pair.learn(side, c.hostPlayer.id, 'Hemanth')); tokens.Hemanth = created.map(c => c.hostPlayer.token);
    for (const name of people) {
      await pair.connect(name);
      await pair.send(name, { type: 'party_join', code: code[0], name }, { type: 'party_join', code: code[1], name });
      const joined = [pair.phones[name].last.party_joined, pair.online[name].last.party_joined];
      joined.forEach((j, side) => pair.learn(side, j.id, name)); tokens[name] = joined.map(j => j.token);
    }
    await step('tv', 'tv', { type: 'party_watch', code: code[0] }, { type: 'party_watch', code: code[1] });
    const everyone = ['Hemanth', ...people]; let round = 0;
    for (const kind of [oneOf(['bid', 'codewords', 'trivia']), 'bid', 'codewords', 'trivia'].slice(pick(2))) {
      // Both sides make the same random choices.
      const both = (name, build, label) => { const from = seed, lan = build(0); seed = from; return step(label, name, lan, build(1)); };
      await both('hub', side => ({ type: 'party_switch', game: kind, token: organizer[side], restart: true }), 'switch to ' + kind); round++;
      const desk = `desk${round}`, seat = name => `${name}${round}`;
      await pair.connect(desk);
      const extra = { bid: { type: 'create', mode: oneOf(['calls', 'manual', 'auto']), seconds: 30 }, trivia: { type: 'trivia_create', seconds: 60 },
        codewords: { type: 'code_create', autoAssign: pick(3) > 0, names: Array.from({ length: 25 }, (_, i) => 'Word' + i) } }[kind];
      const join = { bid: 'join', trivia: 'trivia_join', codewords: 'code_join' }[kind];
      await both(desk, side => ({ ...extra, partyToken: organizer[side], partyRound: round }), 'create ' + kind);
      for (const name of everyone) {
        await pair.connect(seat(name));
        await pair.send(seat(name), ...[0, 1].map(side => ({ type: join, code: code[side], name, partyRound: round, partyMemberToken: tokens[name][side] })));
        assert.ok(!pair.online[seat(name)].last.error, name + ' could not join ' + kind + ' in round ' + round + ': ' + pair.online[seat(name)].last.error?.message + ' / ' + pair.phones[seat(name)].last.error?.message);
        if (kind !== 'codewords') await pair.compare(`game ${game}, ${name} joins ${kind}`);
      }
      if (kind === 'codewords') {
        // A captain's view of the Android board is copied, so both servers play the same cards.
        const captain = everyone.find(n => pair.phones[seat(n)].last.code_joined.role.endsWith('Captain')) ?? 'Hemanth';
        const id = [0, 1].map(side => [...pair.names[side]].find(([, n]) => n === captain)[0]);
        await pair.send(desk, ...id.map(id => ({ type: 'code_assign', id, role: 'redCaptain' })));
        pair.party.s.codewords.cards = pair.phones[seat(captain)].last.code_state.cards.map(({ name, color, open }) => ({ name, color, open }));
        pair.party.codeBroadcast(); await pair.compare(`game ${game}, board`);
      }
      const any = () => seat(oneOf(everyone)), anyone = () => pick(5) ? any() : desk;
      if (kind === 'bid') {
        await both(any(), () => ({ type: 'start' }), 'guest cannot start');
        await both(desk, () => ({ type: 'start', industry: oneOf(['tollywood', 'mix', 'nowhere']), poolTotal: 27 }), 'start');
        const stars = [];
        for (let i = 0; i < 14; i++) {
          const star = { kind: ['director', 'actor', 'actress'][i % 3], name: 'Star ' + (i % 11), rating: oneOf([60, 75, 82, 91, 97, 0, 'x']), traits: oneOf(['action mass', 'family', 'mass family drama', '']), films: 'One · Two', wiki: 'W' };
          stars.push(star);
          await both(desk, () => ({ type: 'lot', ...star }), 'lot');
          for (let b = pick(5); b > 0; b--) {
            const high = pair.online[desk].last.state.state.high?.amount ?? 0, who = any(), amount = oneOf([high + 1, high + 2, high + 5, high, 0, 500, undefined]), stale = !pick(6);
            await both(who, side => ({ type: 'bid', ...(stale ? { lotId: 'old' } : { lotId: [pair.phones, pair.online][side][desk].last.state.state.lot?.id }), ...(amount === undefined ? {} : { amount }) }), 'bid');
          }
          if (!pick(4)) { await both(anyone(), () => ({ type: 'pause', paused: true }), 'pause'); await both(any(), () => ({ type: 'bid' }), 'bid while paused'); await both(desk, () => ({ type: 'pause', paused: false }), 'resume'); }
          await both(pick(6) ? desk : any(), () => ({ type: 'close', pass: !pick(3) }), 'close');
          await both(desk, () => ({ type: 'close' }), 'close again');
        }
        await both(desk, () => ({ type: 'movies' }), 'movies');
        for (const name of everyone) {
          const mine = pair.online[desk].last.state.state.players.find(p => p.name === name), of = role => mine.contracts.map((c, i) => c.kind === role ? i : -1).filter(i => i >= 0);
          const ids = pick(5) ? [...of('director').slice(0, 1), ...of('actor'), ...of('actress')] : [0, 0, 9];
          await both(seat(name), () => ({ type: 'submit', ids, production: oneOf([mine.budget, Math.min(20, mine.budget), 1, 500]), ...(pick(3) ? { title: ' My film ' } : {}) }), 'submit');
        }
        await both(desk, () => ({ type: 'results' }), 'results'); await both(desk, () => ({ type: 'results', final: true }), 'final results');
      } else if (kind === 'codewords') {
        for (let i = 0; i < 24; i++) {
          const turn = pair.online[desk].last.code_state.turn, revealSeq = pair.online[desk].last.code_state.revealSeq, who = anyone();
          const m = oneOf([{ type: 'code_guess', index: pick(26), turn, revealSeq }, { type: 'code_guess', index: pick(25) }, { type: 'code_guess', index: pick(25), turn: 'blue' }, { type: 'code_guess', index: 3, revealSeq: revealSeq - 1 },
            { type: 'code_clue', clue: oneOf(['Hero', 'two words', '']), count: oneOf([2, 0, 12]) }, { type: 'code_end', turn, revealSeq }, { type: 'code_assignment_mode', autoAssign: !!pick(2) }]);
          await both(who, () => m, m.type);
          const target = oneOf(everyone);
          if (!pick(4)) { const role = oneOf(['player', 'red', 'blue', 'redCaptain', 'blueCaptain', 'king']); await both(anyone(), side => ({ type: 'code_assign', id: [...pair.names[side]].find(([, n]) => n === target)[0], role }), 'assign'); }
        }
      } else {
        await both(any(), () => ({ type: 'trivia_next' }), 'guest cannot start');
        for (let i = 0; i < 11; i++) {
          // The Android server picks the questions. The online one is given the same ones.
          await pair.send(desk, { type: 'trivia_next' });
          const q = pair.phones[desk].last.trivia_state, t = pair.party.s.trivia;
          if (!t.finished && t.index >= 0) { t.deck[t.index] = { id: 'q' + i, category: q.category, question: q.question, options: q.options, correct: q.options.indexOf(questions.find(x => x.question === q.question && [...x.options].sort().join() === [...q.options].sort().join())?.answer) }; pair.party.triviaBroadcast(); }
          await pair.compare(`game ${game}, question ${i}`);
          for (const name of everyone) if (pick(5)) await both(seat(name), () => ({ type: 'trivia_answer', answer: pick(5), ...(pick(5) ? { index: i } : { index: i - 1 }) }), 'answer');
          await both(any(), () => ({ type: 'trivia_answer', answer: 1, index: i }), 'second answer');
          await both(pick(6) ? desk : any(), () => ({ type: 'trivia_reveal' }), 'reveal');
          await both(desk, () => ({ type: 'trivia_reveal' }), 'reveal again');
        }
      }
    }
    await step('away', people[0], { type: 'party_presence', away: true });
    await step('back', people[0], { type: 'party_presence', away: false });
    await step('leave', people[1], { type: 'party_leave' });
    await step('lobby', 'hub', { type: 'party_switch', game: 'lobby', token: organizer[0] }, { type: 'party_switch', game: 'lobby', token: organizer[1] });
    pair.phones.hub.ws.send(JSON.stringify({ type: 'party_end', token: organizer[0] })); await sleep(80);
    for (const p of Object.values(pair.phones)) p.ws.close();
    await sleep(60);
  }
  console.log(`${GAMES} parties, ${steps} steps, ${errors} of them refused by both servers in the same words`);
});
