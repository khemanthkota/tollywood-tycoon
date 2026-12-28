/* Rules that only an internet room needs: clocks while asleep, lost phones, expiry, abuse, and secrets. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { Party, MAX_PLAYERS, MAX_TVS, EMPTY_MS, IDLE_MS, MAX_AGE_MS } from './party.mjs';
import { GameError } from './rules.mjs';
import { Game as Mystery, stories, random } from '../mystery/stories.mjs';

const T0 = 1_800_000_000_000;
const deck = Array.from({ length: 10 }, (_, i) => ({ id: 'q' + i, category: 'c' + i, question: 'Question ' + i, options: ['A' + i, 'B' + i, 'C' + i, 'D' + i], correct: i % 4 }));
class Room {
  constructor(message = { type: 'party_create', hostName: 'Hemanth' }) {
    this.now = T0; this.n = 0; this.inbox = {}; this.closed = [];
    this.party = Party.create('123456', message, 'host', this.now, this.io());
    this.token = this.last('host', 'party_created').token; this.me = this.last('host', 'party_created').hostPlayer;
    this.tokens = this.me ? { Hemanth: this.me.token } : {};
  }
  io() { return { uuid: () => 'id-' + ++this.n, random: () => 0, close: id => this.closed.push(id), selectTrivia: () => structuredClone(deck), mystery: { Game: Mystery, stories },
    send: (id, m) => (this.inbox[id] ??= []).push(JSON.parse(JSON.stringify(m))) }; }
  last(id, type) { return (this.inbox[id] ?? []).filter(m => m.type === type).at(-1); }
  send(id, m, after = 10) {
    this.now += after; this.party.handle(id, m, this.now);
    this.party = Object.assign(new Party(JSON.parse(JSON.stringify(this.party.s)), this.party.io), { ended: this.party.ended });
  }
  refused(id, m, why) { assert.throws(() => this.send(id, m), e => e instanceof GameError && why.test(e.message)); }
  join(name) { this.send(name, { type: 'party_join', code: '123456', name }); this.tokens[name] = this.last(name, 'party_joined').token; }
  host(m) { this.send('host', { ...m, token: this.token }); }
  open(game, extra = {}) {
    this.host({ type: 'party_switch', game }); const partyRound = this.party.s.round, of = { bid: '', codewords: 'code_', trivia: 'trivia_', mystery: 'mystery_' }[game];
    this.send('desk', { type: of + 'create', partyToken: this.token, partyRound, ...extra });
    for (const [name, partyMemberToken] of Object.entries(this.tokens)) this.send(name + '-game', { type: of + 'join', code: '123456', partyRound, partyMemberToken });
  }
  tickTo(ms) { this.now = ms; return this.party.tick(ms); }
}
const room = (...names) => { const r = new Room(); names.forEach(n => r.join(n)); return r; };

test('a room holds 20 players and 5 TVs, and refuses more', () => {
  const r = new Room();
  for (let i = 2; i <= MAX_PLAYERS; i++) r.join('P' + i);
  r.refused('late', { type: 'party_join', code: '123456', name: 'P21' }, /Room full/);
  for (let i = 0; i < MAX_TVS; i++) r.send('tv' + i, { type: 'party_watch', code: '123456' });
  r.refused('tv9', { type: 'party_watch', code: '123456' }, /Too many TV/);
});
test('only the host controls the party', () => {
  const r = room('Ravi');
  for (const type of ['party_switch', 'party_end', 'party_lock', 'party_remove', 'party_resume'])
    for (const token of [undefined, '', 'guess', r.tokens.Ravi]) r.refused('Ravi', { type, token, game: 'trivia', id: 'x' }, /organizer/);
  r.open('trivia');
  for (const type of ['trivia_next', 'trivia_reveal']) r.refused('Ravi-game', { type }, /Host only/);
  r.open('bid');
  for (const type of ['start', 'lot', 'close', 'movies', 'results', 'mode']) r.refused('Ravi-game', { type }, /Host only/);
  r.open('codewords', { names: Array.from({ length: 25 }, (_, i) => 'W' + i) });
  r.refused('Ravi-game', { type: 'code_assign', id: 'x', role: 'red' }, /organizer/);
  r.refused('stranger', { type: 'bid', amount: 1 }, /Create or join/);
});
test('Trivia never sends the answer early, and one answer counts once', () => {
  const r = room('Ravi'); r.send('tv', { type: 'party_watch', code: '123456' }); r.open('trivia');
  for (let i = 0; i < 10; i++) {
    r.send('desk', { type: 'trivia_next' });
    r.send('Ravi-game', { type: 'trivia_answer', index: i, answer: i % 4 });
    r.refused('Ravi-game', { type: 'trivia_answer', index: i, answer: 0 }, /unavailable/);
    r.refused('Hemanth-game', { type: 'trivia_answer', index: i - 1, answer: 0 }, /changed/);
    for (const [who, box] of Object.entries(r.inbox)) for (const m of box) {
      const s = m.type === 'trivia_state' ? m : m.display?.type === 'trivia_state' ? m.display : null;
      if (s && !s.revealed) assert.equal(s.correct, null, who);
      assert.ok(!/"deck"|"id":"q\d/.test(JSON.stringify(m)), 'question ids stay on the server until the round ends');
    }
    r.send('desk', { type: 'trivia_reveal' });
    assert.equal(r.last('Hemanth-game', 'trivia_state').correct, i % 4);
  }
  r.send('desk', { type: 'trivia_next' });
  assert.deepEqual(r.last('tv', 'party_state').display.players.map(p => [p.name, p.score]), [['Ravi', 1000], ['Hemanth', 0]]);
  assert.equal(r.last('host', 'party_played').ids.length, 10);
});
test('the server closes questions and moves on by itself, also after a long sleep', () => {
  const r = room('Ravi'); r.open('trivia', { seconds: 15 }); r.send('desk', { type: 'trivia_next' });
  const { deadline } = r.party.s.trivia;
  assert.equal(r.party.nextWake(), Math.min(deadline, r.party.s.sweepAt));
  r.now = deadline; r.refused('Ravi-game', { type: 'trivia_answer', index: 0, answer: 0 }, /unavailable/);
  assert.ok(r.tickTo(deadline)); assert.equal(r.party.s.trivia.revealed, true);
  assert.equal(r.tickTo(deadline + 7999), false);
  assert.ok(r.tickTo(deadline + 8000)); assert.equal(r.party.s.trivia.index, 1);
});
const star = name => ({ type: 'lot', kind: 'actor', name, rating: 80 });
test('bids at the same moment: the first wins the price, the other is told to look again', () => {
  const r = room('Ravi'); r.open('bid', { mode: 'calls', seconds: 10 }); r.send('desk', { type: 'start' }); r.send('desk', star('Prabhas'));
  const lotId = r.party.s.bid.lots.lot.id;
  r.send('Ravi-game', { type: 'bid', lotId, amount: 5 }, 0);
  r.refused('Hemanth-game', { type: 'bid', lotId, amount: 5 }, /price changed/);
  r.refused('Ravi-game', { type: 'bid', lotId, amount: 6 }, /already lead/);
  r.refused('Hemanth-game', { type: 'bid', lotId, amount: 101 }, /Insufficient/);
  r.refused('desk', { type: 'close', pass: true }, /bid just came in/);
  r.send('Hemanth-game', { type: 'bid', lotId, amount: 6 });
  const end = r.party.s.bid.lots.deadline; assert.equal(end - r.now <= 30_000 && end - r.now > 29_900, true);
  r.now = end; r.refused('Ravi-game', { type: 'bid', lotId, amount: 7 }, /closed|Bidding/);
  const sale = r.party.s.bid.lots.history.at(-1); assert.deepEqual([sale.winner, sale.price], [r.me.id, 6]);
  assert.equal(r.party.s.bid.players.reduce((sum, p) => sum + p.budget, 0), 194);
});
test('the bid clock waits for a host who lost the connection', () => {
  const r = room('Ravi'); r.open('bid', { mode: 'calls', seconds: 10 }); r.send('desk', { type: 'start' }); r.send('desk', star('Prabhas'));
  const left = r.party.s.bid.lots.deadline - r.now;
  r.party.disconnect(['host', 'desk'], r.now);
  assert.equal(r.tickTo(r.now + 120_000), false);
  r.refused('Ravi-game', { type: 'bid', amount: 1 }, /unavailable/);
  r.send('host2', { type: 'party_resume', token: r.token }, 0);
  r.send('desk2', { type: 'create', partyToken: r.token, partyRound: r.party.s.round }, 0);
  assert.equal(r.party.s.bid.lots.deadline - r.now, left);
  assert.equal(r.last('desk2', 'state').state.lot.name, 'Prabhas');
});
test('ratings and box office rules stay on the server', () => {
  const r = room('Ravi'); r.send('tv', { type: 'party_watch', code: '123456' }); r.open('bid'); r.send('desk', { type: 'start' });
  r.send('desk', { ...star('Prabhas'), rating: 93, traits: 'mass action' });
  r.send('Ravi-game', { type: 'bid', amount: 5 }); r.send('desk', { type: 'close' });
  assert.ok(!/"rating"|"traits"/.test(JSON.stringify(r.inbox)));
});
test('only Codewords captains receive the colors', () => {
  const r = room('Ravi', 'Sita', 'Anu'); r.send('tv', { type: 'party_watch', code: '123456' }); r.open('codewords', { names: Array.from({ length: 25 }, (_, i) => 'W' + i) });
  const secret = who => r.last(who, 'code_state').cards.some(c => c.color), roles = Object.fromEntries(r.party.s.codewords.members.map(m => [m.name, m.role]));
  for (const [name, role] of Object.entries(roles)) assert.equal(secret(name + '-game'), role.endsWith('Captain'), role);
  assert.equal(secret('desk'), false); assert.ok(r.last('tv', 'party_state').display.cards.every(c => c.color === null));
});
test('a player who comes back keeps the seat, score and money', () => {
  const r = room('Ravi'); r.open('bid'); r.send('desk', { type: 'start' }); r.send('desk', star('Nani')); r.send('Ravi-game', { type: 'bid', amount: 7 }); r.send('desk', { type: 'close' });
  r.party.disconnect(['Ravi', 'Ravi-game'], r.now);
  assert.equal(r.party.presence(r.party.s.members[1].id), 'offline');
  r.send('new', { type: 'party_join', code: '123456', name: 'Ravi', token: r.tokens.Ravi });
  r.send('new-game', { type: 'join', code: '123456', partyRound: r.party.s.round, partyMemberToken: r.tokens.Ravi });
  assert.equal(r.party.s.members.length, 2); assert.equal(r.last('new-game', 'state').state.players[1].budget, 93);
});
test('a locked party refuses strangers and lets friends back in', () => {
  const r = room('Ravi'); r.host({ type: 'party_lock', locked: true });
  r.refused('x', { type: 'party_join', code: '123456', name: 'Stranger' }, /locked/);
  r.party.disconnect(['Ravi'], r.now); r.refused('x', { type: 'party_join', code: '123456', name: 'Ravi' }, /locked/);
  r.send('back', { type: 'party_join', code: '123456', name: 'Ravi', token: r.tokens.Ravi });
  assert.equal(r.party.s.members.length, 2);
  r.host({ type: 'party_lock', locked: false }); r.join('Sita');
});
test('a removed player is told, disconnected, and cannot come back', () => {
  const r = room('Ravi', 'Sita'); r.open('trivia'); const id = r.party.s.members[1].id;
  r.host({ type: 'party_remove', id });
  assert.match(r.last('Ravi', 'room_ended').message, /removed you/); assert.deepEqual(r.closed.sort(), ['Ravi', 'Ravi-game']);
  r.refused('a', { type: 'party_join', code: '123456', name: 'Ravi', token: r.tokens.Ravi }, /Invalid/);
  r.refused('a', { type: 'party_join', code: '123456', name: 'Ravi' }, /locked|in use/);
  r.refused('a', { type: 'trivia_join', code: '123456', partyRound: r.party.s.round, partyMemberToken: r.tokens.Ravi }, /Invalid/);
  r.refused('host', { type: 'party_remove', id: r.me.id, token: r.token }, /not found/);
  r.host({ type: 'party_switch', game: 'lobby' }); assert.deepEqual(r.party.s.members.map(m => m.name), ['Hemanth', 'Sita']);
});
test('rooms expire when empty, when idle and when old', () => {
  const r = room('Ravi'), active = r.now;
  assert.equal(r.party.expiry(), active + IDLE_MS);
  r.party.disconnect(['host', 'Ravi'], r.now + 5000);
  assert.equal(r.party.expiry(), active + 5000 + EMPTY_MS); assert.equal(r.party.nextWake(), r.party.expiry());
  r.party.s.active = T0 + MAX_AGE_MS; r.party.s.emptySince = 0; r.party.s.hubs = ['host'];
  assert.equal(r.party.expiry(), T0 + MAX_AGE_MS);
});
test('switching games keeps everyone and records the result', () => {
  const r = room('Ravi'); r.open('trivia'); for (let i = 0; i < 10; i++) { r.send('desk', { type: 'trivia_next' }); r.send('desk', { type: 'trivia_reveal' }); } r.send('desk', { type: 'trivia_next' });
  const seats = r.party.s.members.map(m => m.id);
  r.open('bid'); r.open('codewords', { names: Array.from({ length: 25 }, (_, i) => 'W' + i) });
  assert.deepEqual(r.party.s.members.map(m => m.id), seats); assert.equal(r.last('Ravi', 'party_state').results[0].game, 'trivia');
  r.refused('late', { type: 'trivia_join', code: '123456', partyRound: 1, partyMemberToken: r.tokens.Ravi }, /changed/);
});
test('odd messages never break a room', () => {
  const r = room('Ravi'); r.open('bid'); r.send('desk', { type: 'start' }); r.send('desk', star('Nani'));
  const odd = [null, -1, 1e99, 'x', '', {}, [], true, '9'.repeat(400)];
  for (const type of ['bid', 'submit', 'join', 'party_join', 'party_watch', 'party_presence', 'party_leave', 'trivia_answer', 'code_guess', 'code_clue', 'nonsense', 'constructor', 'party_', ''])
    for (const v of odd) for (const who of ['Ravi-game', 'odd']) {
      try { r.send(who, { type, amount: v, ids: v, production: v, title: v, name: v, code: v, token: v, answer: v, index: v, lotId: v, clue: v, count: v, id: v }); }
      catch (e) { assert.ok(e instanceof GameError, type + ' ' + JSON.stringify(v).slice(0, 40) + ': ' + e.stack); }
    }
  assert.ok(r.party.s.bid.players.every(p => p.budget >= 0 && p.budget <= 100)); assert.equal(r.party.s.members[0].name, 'Hemanth');
});
test('a friend whose page opens late still plays the auction, and someone new can join it until the movies', () => {
  const r = room('Ravi', 'Sita', 'Anu'); r.host({ type: 'party_switch', game: 'bid' }); const partyRound = r.party.s.round;
  const join = name => r.send(name + '-game', { type: 'join', code: '123456', partyRound, partyMemberToken: r.tokens[name] });
  r.send('desk', { type: 'create', partyToken: r.token, partyRound }); join('Hemanth'); join('Ravi');
  r.party.disconnect(['Anu', 'Ravi-game'], r.now);                        // Anu is gone; Ravi's page is reconnecting; Sita's has not opened yet
  r.send('desk', { type: 'start' }); assert.deepEqual(r.party.s.bid.players.map(p => p.name), ['Hemanth', 'Ravi', 'Sita']);
  r.send('desk', star('Prabhas')); join('Sita'); r.send('Sita-game', { type: 'bid', amount: 4 }); join('Ravi');
  assert.equal(r.party.s.bid.lots.highAmount, 4); assert.equal(r.last('Ravi-game', 'state').state.players.length, 3);
  r.send('Dev', { type: 'party_join', code: '123456', name: 'Dev' }); const dev = r.last('Dev', 'party_joined').token, enter = (conn, token) => ({ type: 'join', code: '123456', partyRound, partyMemberToken: token });
  r.send('Dev-game', enter('Dev', dev)); const seat = r.last('Dev-game', 'state').state.players.at(-1); assert.equal(seat.name, 'Dev'); assert.equal(seat.budget, r.party.s.bid.players[0].budget, 'the same money as everyone at the start');
  r.send('Dev-game', { type: 'bid', amount: 9 }); assert.equal(r.party.s.bid.lots.highAmount, 9); r.send('desk', { type: 'close' }); r.send('desk', { type: 'movies' });
  r.refused('Anu-game', enter('Anu', r.tokens.Anu), /next game/);
});
test('opening the party in a second tab moves the player or host there', () => {
  const r = room('Ravi'); r.open('trivia');
  r.send('tab2', { type: 'party_join', code: '123456', name: 'Ravi', token: r.tokens.Ravi });
  assert.equal(r.last('Ravi', 'room_ended').moved, true); assert.ok(r.closed.includes('Ravi')); assert.equal(r.party.s.members.length, 2); assert.equal(r.party.presence(r.party.s.members[1].id), 'here');
  r.send('host2', { type: 'party_resume', token: r.token }); assert.equal(r.last('host', 'room_ended').moved, true);
  r.send('host2', { type: 'party_switch', game: 'lobby', token: r.token }); assert.equal(r.last('tab2', 'party_state').game, 'lobby');
});
test('Cinema Mystery: 20 players, two rounds of play, and every secret reaches only its owner', () => {
  const r = room(...Array.from({ length: 19 }, (_, i) => 'P' + (i + 2))); const dice = random(5); r.party.io.random = dice; r.send('tv', { type: 'party_watch', code: '123456' }); r.open('mystery', { settings: { mode: 'classic', difficulty: 'hard', talk: 60 } });
  r.refused('P2-game', { type: 'mystery_host', do: 'start' }, /Host only/); r.refused('stranger', { type: 'mystery_act', action: {} }, /Join as a player/); r.send('desk', { type: 'mystery_host', do: 'start' });
  const seats = Object.fromEntries(Object.keys(r.tokens).map(n => [n, r.party.s.members.find(m => m.name === n).id])), me = n => r.last(n + '-game', 'mystery_state'), all = Object.keys(seats), alive = () => all.filter(n => r.party.s.mystery.game.players.find(p => p.id === seats[n]).alive);
  const step = () => r.party.s.mystery.game.step, act = (n, action) => r.send(n + '-game', { type: 'mystery_act', id: 'someone else', action: { step: step(), ...action } });
  assert.equal(all.filter(n => me(n).me.role === 'villain').length, 4); for (const n of all) act(n, { do: 'ready' });
  assert.equal(r.last('tv', 'party_state').display.phase, 'night'); r.refused(all[0] + '-game', { type: 'mystery_act', action: { step: step() - 1, do: 'ready' } }, /passed/);
  for (const n of all) act(n, { do: 'night', room: me(n).public.rooms[dice(6)].id, person: me(n).me.choices[0] });
  assert.equal(alive().length, 19); r.party.disconnect(['desk', 'P3-game', 'P3'], r.now); // the host page and a player lose the connection
  for (let i = 0; i < 3; i++) assert.ok(r.tickTo(r.party.s.mystery.game.until)); assert.equal(r.party.s.mystery.game.phase, 'vote', 'the clock runs without the host page');
  r.send('P3b', { type: 'party_join', code: '123456', name: 'P3', token: r.tokens.P3 }); r.send('P3-game', { type: 'mystery_join', code: '123456', partyRound: r.party.s.round, partyMemberToken: r.tokens.P3 }); assert.equal(me('P3').me.role, r.party.s.mystery.game.players.find(p => p.id === seats.P3).role);
  for (const n of alive()) act(n, { do: 'vote', person: me(n).me.choices[0] }); r.refused(alive()[0] + '-game', { type: 'mystery_act', action: { step: step(), do: 'vote', person: me(alive()[0]).public.players.at(-1).id } }, /already|not possible/);
  for (const [who, box] of Object.entries(r.inbox)) for (const m of box) { const open = JSON.stringify(m.type === 'mystery_state' ? m.public : m); assert.ok(!/"role"|"notes"|"forged"|"act"/.test(open), who); if (m.me && !who.endsWith('-game')) assert.fail(who + ' received a private view'); if (JSON.stringify(m).includes('"team"')) assert.ok(me(who.replace('-game', '')).me.role === 'villain'); }
  r.send('desk2', { type: 'mystery_create', partyToken: r.token, partyRound: r.party.s.round }); r.send('desk2', { type: 'mystery_host', do: 'stop' }); assert.ok(r.party.nextWake() <= r.party.s.sweepAt);
  r.host({ type: 'party_switch', game: 'trivia' }); assert.equal(r.party.s.mystery, null); assert.equal(r.party.s.members.length, 20);
});
const KEY = 'tv-key-0123456789abcdef';
test('a TV gets host controls only after the host allows its number', () => {
  const r = room('Ravi'); r.send('tv', { type: 'party_watch', code: '123456', key: KEY }); r.send('tv2', { type: 'party_watch', code: '123456', key: KEY + '2' }); const last = (who, type) => r.last(who, type);
  r.refused('tv', { type: 'party_remote', action: { do: 'switch', game: 'trivia' } }, /allow this TV/); r.refused('Ravi', { type: 'party_tv_ask' }, /Open the TV page/); r.refused('Ravi', { type: 'party_remote', action: { do: 'x' } }, /allow this TV/);
  r.send('tv', { type: 'party_tv_ask' }); r.send('tv2', { type: 'party_tv_ask' }); const number = last('tv', 'party_tv_number').number, other = last('tv2', 'party_tv_number').number; assert.notEqual(number, other); assert.ok(number >= 10 && number <= 99); assert.equal(last('host', 'party_tv_request').number, other);
  assert.ok(!r.inbox.Ravi.some(m => m.type === 'party_tv_request'), 'players are not asked'); r.refused('Ravi', { type: 'party_tv_allow', number, allow: true }, /organizer/); r.refused('tv', { type: 'party_tv_allow', number, allow: true }, /organizer/);
  r.host({ type: 'party_panel', panel: { game: 'lobby', secret: 1 } }); assert.ok(!r.inbox.tv.some(m => m.type === 'party_panel'));
  r.host({ type: 'party_tv_allow', number, allow: true }); r.host({ type: 'party_tv_allow', number: other, allow: false }); assert.equal(last('tv', 'party_tv_control').on, true); assert.equal(last('tv', 'party_tv_control').panel.game, 'lobby'); assert.equal(last('tv2', 'party_tv_control').denied, true); assert.equal(last('host', 'party_state').tvControl, true);
  r.send('tv', { type: 'party_remote', action: { do: 'switch', game: 'trivia' } }); assert.deepEqual(last('host', 'party_remote').action, { do: 'switch', game: 'trivia' }); r.refused('tv2', { type: 'party_remote', action: { do: 'x' } }, /allow this TV/);
  r.refused('tv', { type: 'party_remote', action: { do: 'x'.repeat(500) } }, /Invalid/); r.refused('tv', { type: 'party_remote', action: 'end' }, /Invalid/);
  r.host({ type: 'party_panel', panel: { game: 'trivia' } }); assert.equal(last('tv', 'party_panel').panel.game, 'trivia'); assert.ok(!r.inbox.tv2.some(m => m.type === 'party_panel'));
  r.party.disconnect(['tv'], r.now); r.send('tv3', { type: 'party_watch', code: '123456', key: KEY }); assert.equal(last('tv3', 'party_tv_control').on, true, 'a reloaded TV keeps its controls');
  r.party.disconnect(['host'], r.now); r.refused('tv3', { type: 'party_remote', action: { do: 'x' } }, /host phone is not connected/); r.send('host', { type: 'party_resume', token: r.token });
  r.host({ type: 'party_tv_allow', allow: false }); assert.equal(last('tv3', 'party_tv_control').on, false); r.refused('tv3', { type: 'party_remote', action: { do: 'x' } }, /allow this TV/); assert.equal(last('host', 'party_state').tvControl, false);
});
test('when the host is gone, a player takes over in the middle of a game, and the old host returns as a player', () => {
  const r = room('Ravi', 'Sita'); r.open('trivia'); r.send('desk', { type: 'trivia_next' }); r.refused('Ravi', { type: 'party_take_host' }, /still here/);
  r.party.disconnect(['host', 'desk'], r.now); assert.equal(r.last('Ravi', 'party_state').hostConnected, false); r.refused('Ravi', { type: 'party_take_host' }, /still here/); r.now += 16000; r.refused('nobody', { type: 'party_take_host' }, /Join the party/);
  r.send('Ravi', { type: 'party_take_host' }); const made = r.last('Ravi', 'party_created'), partyRound = r.party.s.round; assert.equal(made.hostPlayer.name, 'Ravi'); assert.notEqual(made.token, r.token); assert.equal(r.last('Sita', 'party_state').hostConnected, true); r.refused('Sita', { type: 'party_take_host' }, /still here/);
  r.refused('desk', { type: 'trivia_create', partyToken: r.token, partyRound }, /Invalid organizer/); r.send('desk2', { type: 'trivia_create', partyToken: made.token, partyRound }); assert.equal(r.party.s.trivia.index, 0, 'the same question goes on'); r.send('desk2', { type: 'trivia_reveal' });
  r.send('back', { type: 'party_resume', token: r.token }); const seat = r.last('back', 'party_joined'); assert.equal(seat.name, 'Hemanth'); assert.equal(seat.hostNow, 'Ravi'); assert.equal(r.party.s.members.length, 3); r.refused('back', { type: 'party_switch', game: 'lobby', token: r.token }, /organizer/);
  r.send('back-game', { type: 'trivia_join', code: '123456', partyRound, partyMemberToken: seat.token }); r.send('Ravi', { type: 'party_switch', game: 'bid', token: made.token }); assert.equal(r.last('back', 'party_state').game, 'bid');
});
