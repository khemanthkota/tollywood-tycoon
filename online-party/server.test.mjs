/*
 * Complete parties on a real local Worker (Wrangler, no Cloudflare account): 2, 5, 10 and 20 players at once in separate rooms,
 * with slow connections, dropped phones, a host who comes back, and a server restart.
 */
import assert from 'node:assert/strict';
import test, { after, before } from 'node:test';
import { spawn, execFileSync } from 'node:child_process';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const here = import.meta.dirname, PORT = 8796, HTTP = 'http://127.0.0.1:' + PORT, WS = 'ws://127.0.0.1:' + PORT + '/ws?';
const sleep = ms => new Promise(done => setTimeout(done, ms));
let server, store, answers, visitors = 0;
async function start() {
  server = spawn(process.execPath, ['node_modules/wrangler/bin/wrangler.js', 'dev', '--local', '--ip', '127.0.0.1', '--port', String(PORT), '--persist-to', store, '--show-interactive-dev-session=false'],
    { cwd: here, env: { ...process.env, WRANGLER_SEND_METRICS: 'false', CI: '1' }, stdio: ['ignore', 'pipe', 'pipe'], detached: true });
  let log = ''; server.stdout.on('data', d => log += d); server.stderr.on('data', d => log += d); server.log = () => log;
  for (let i = 0; i < 240; i++) { try { if ((await fetch(HTTP + '/party-modes.html')).ok) return; } catch { /* starting */ } await sleep(250); }
  throw Error('The local server did not start:\n' + log);
}
const stop = async () => { const p = server; const gone = new Promise(done => p.once('exit', done)); try { process.kill(-p.pid, 'SIGTERM'); } catch { return; } await gone; await sleep(500); };
before(async () => {
  execFileSync(process.execPath, ['prepare.mjs'], { cwd: here }); store = await mkdtemp(join(tmpdir(), 'party-'));
  const { categories } = JSON.parse(await readFile(join(here, '.generated/bank.json'), 'utf8'));
  answers = new Map(Object.values(categories).flat().map(q => [q.question + '|' + [...q.options].sort().join('|'), q.answer]));
  await start();
});
after(async () => { await stop(); await rm(store, { recursive: true, force: true }); });

const stats = { sent: 0, received: 0, connections: 0 };
class Line {
  /** lag: slow internet. Every message waits, in both directions, but keeps its order. */
  static async open(query, { lag = 0, visitor = '10.0.0.' + (++visitors % 250), headers = {} } = {}) {
    const line = new Line(); Object.assign(line, { all: [], last: {}, lag });
    line.ws = new WebSocket(WS + query, { headers: { 'CF-Connecting-IP': visitor, ...headers } }); stats.connections++;
    let due = 0; const waiting = [];
    line.ws.onmessage = e => { stats.received++; const got = () => { if (e.data === 'pong') return line.pong = true; const m = JSON.parse(e.data); line.all.push(m); line.last[m.type] = m; }; if (lag) waiting.push(got), setTimeout(() => waiting.shift()(), (due = Math.max(due, performance.now() + Math.random() * lag)) - performance.now()); else got(); };
    line.closed = new Promise(done => line.ws.onclose = done);
    await new Promise((ok, no) => { line.ws.onopen = ok; line.ws.onerror = () => no(Error('refused')); });
    return line;
  }
  send(m) { stats.sent++; const go = () => this.ws.readyState === 1 && this.ws.send(typeof m === 'string' ? m : JSON.stringify(m)); this.lag ? setTimeout(go, this.lag / 2) : go(); return this; }
  async until(check, what) {
    for (const end = Date.now() + 25_000; Date.now() < end; await sleep(5)) { let v; try { v = check(this.last, this); } catch { /* not yet */ } if (v) return v; }
    throw Error('Timed out: ' + what + ' ' + JSON.stringify(this.last.error ?? {}));
  }
  close() { this.ws.close(); return this.closed; }
}
class Host {
  static async create(names, options = {}) {
    const h = new Host(); h.options = options; h.hub = await Line.open('create=1', options); h.hub.send({ type: 'party_create', hostName: names[0] });
    const made = await h.hub.until(l => l.party_created, 'party'); Object.assign(h, { code: made.code, token: made.token, seats: { [names[0]]: made.hostPlayer.token }, hubs: {}, games: {} });
    await Promise.all(names.slice(1).map(n => h.join(n))); return h;
  }
  async join(name) {
    const line = this.hubs[name] = await Line.open('code=' + this.code, this.options); line.send({ type: 'party_join', code: this.code, name, token: this.seats[name] ?? '' });
    this.seats[name] = (await line.until(l => l.party_joined, name + ' joins')).token; return line;
  }
  async watch() { this.tv = await Line.open('code=' + this.code, this.options); this.tv.send({ type: 'party_watch', code: this.code }); }
  async game(game, extra = {}) {
    this.of = { bid: '', codewords: 'code_', trivia: 'trivia_' }[game]; this.extra = extra;
    const next = (this.hub.last.party_state?.round ?? 0) + 1;
    for (const old of [this.desk, ...Object.values(this.games)]) old?.close();   // the game page of the last round is gone
    this.hub.send({ type: 'party_switch', game, token: this.token }); await this.hub.until(l => l.party_state.game === game && l.party_state.round === next, 'switch to ' + game); this.round = next;
    await this.openDesk(); await Promise.all(Object.keys(this.seats).map(n => this.play(n)));
  }
  async openDesk() { this.desk = await Line.open('code=' + this.code, this.options); this.desk.send({ type: this.of + 'create', partyToken: this.token, partyRound: this.round, ...this.extra }); await this.desk.until(l => l.state || l.code_state || l.trivia_state, 'host screen'); }
  async play(name) {
    const line = this.games[name] = await Line.open('code=' + this.code, this.options); line.send({ type: this.of + 'join', code: this.code, partyRound: this.round, partyMemberToken: this.seats[name] });
    await line.until(l => l.state || l.code_state || l.trivia_state, name + ' plays'); return line;
  }
  async drop(name) { await Promise.all([this.hubs[name]?.close(), this.games[name].close()]); if (this.hubs[name]) await this.join(name); return this.play(name); }
  lines() { return [this.hub, this.desk, this.tv, ...Object.values(this.hubs), ...Object.values(this.games)].filter(Boolean); }
}
const rightAnswer = s => s.options.indexOf(answers.get(s.question + '|' + [...s.options].sort().join('|')));

async function wholeParty(count, options) {
  const names = Array.from({ length: count }, (_, i) => `P${String(i + 1).padStart(2, '0')}-${count}`), h = await Host.create(names, options), all = () => names.map(n => h.games[n]);
  await h.watch(); await h.hub.until(l => l.party_state.members.length === count && l.party_state.tvConnected, 'everyone is in');
  // Trivia: player i answers question q correctly when q % (i + 1) === 0.
  await h.game('trivia'); const score = names.map(() => 0), asked = new Set();
  for (let q = 0; q < 10; q++) {
    h.desk.send({ type: 'trivia_next' });
    if (q === 4) await h.drop(names.at(-1));                                // a player loses the connection
    if (q === 6) { await Promise.all([h.hub.close(), h.desk.close()]);      // the host loses the connection
      h.hub = await Line.open('code=' + h.code, options); h.hub.send({ type: 'party_resume', code: h.code, token: h.token }); await h.hub.until(l => l.party_created, 'host returns'); await h.openDesk(); }
    await Promise.all(all().map(async (line, i) => {
      const s = await line.until(l => l.trivia_state.index === q && !l.trivia_state.revealed && l.trivia_state, 'question ' + q), right = rightAnswer(s);
      assert.ok(right >= 0); assert.equal(s.correct, null); asked.add(s.question);
      const good = q % (i + 1) === 0; if (good) score[i] += 100;
      line.send({ type: 'trivia_answer', index: q, answer: good ? right : (right + 1) % 4 }); line.send({ type: 'trivia_answer', index: q, answer: right });   // a double tap
    }));
    await h.desk.until(l => l.trivia_state.index === q && l.trivia_state.players.every(p => p.answered), 'all answered ' + q); h.desk.send({ type: 'trivia_reveal' });
    await Promise.all([...all(), h.tv].map(line => line.until(l => { const s = l.trivia_state ?? l.party_state.display; return s.index === q && s.correct !== null; }, 'answer shown')));
  }
  h.desk.send({ type: 'trivia_next' }); const end = await h.tv.until(l => l.party_state.display.finished && l.party_state.display, 'final scores');
  assert.equal(asked.size, 10); assert.deepEqual(Object.fromEntries(end.players.map(p => [p.name, p.score])), Object.fromEntries(names.map((n, i) => [n, score[i]])));
  // Auction: everyone bids the same price at the same moment, for as many stars as it takes.
  await h.game('bid', { mode: 'manual' }); h.desk.send({ type: 'start', industry: 'tollywood' }); await h.desk.until(l => l.state.state.phase === 'auction', 'auction starts');
  const stars = [['director', 'D1'], ['actor', 'A1'], ['actress', 'F1'], ['actor', 'A2'], ['actress', 'F2']];
  for (const [i, [kind, name]] of stars.entries()) {
    h.desk.send({ type: 'lot', kind, name, rating: 85 });
    const ids = await Promise.all(all().map(line => line.until(l => l.state.state.lot?.name === name && l.state.state.lot.id, 'star ' + name))); assert.equal(new Set(ids).size, 1);
    const before = all().map(line => line.all.filter(m => m.type === 'error').length), first = i < 3 ? [h.games[names[0]]] : all();
    for (const line of first) line.send({ type: 'bid', lotId: ids[0], amount: 3 });
    const high = await h.desk.until(l => l.state.state.high, 'a bid');
    if (first.length > 1) await Promise.all(all().map((line, p) => names[p] === high.name ? 0 : line.until((l, x) => x.all.filter(m => m.type === 'error').length > before[p], 'refused bid')));
    h.desk.send({ type: 'close' }); const sale = await h.tv.until(l => l.party_state.display.state.history.length === i + 1 && l.party_state.display.state.history[i], 'sold'); assert.deepEqual([sale.price, sale.winner], [3, high.id]);
  }
  assert.equal(h.tv.last.party_state.display.state.players.reduce((sum, p) => sum + 100 - p.budget, 0), 15, 'every star is paid for once');
  h.desk.send({ type: 'movies' }); await h.games[names[0]].until(l => l.state.state.phase === 'movies', 'movies'); h.games[names[0]].send({ type: 'submit', ids: [0, 1, 2], production: 20, title: 'Film' });
  await h.desk.until(l => l.state.state.players.some(p => p.movie), 'movie sent'); h.desk.send({ type: 'results', final: true }); assert.equal((await h.tv.until(l => l.party_state.display.state.results, 'results'))[0].name, names[0]);
  // Codewords
  await h.game('codewords', { names: Array.from({ length: 25 }, (_, i) => 'Film ' + i) });
  const board = await h.desk.until(l => l.code_state.members.length === count && l.code_state, 'teams');
  for (const m of board.members) await h.games[m.name].until(l => l.code_state.cards.some(c => c.color) === m.role.endsWith('Captain'), 'only captains see colors: ' + m.role);
  const captain = h.games[board.members.find(m => m.role === 'redCaptain').name]; captain.send({ type: 'code_clue', clue: 'Epic', count: 2 }); await h.tv.until(l => l.party_state.display.clue === 'Epic', 'clue on TV');
  const reds = captain.last.code_state.cards.flatMap((c, i) => c.color === 'red' ? [i] : []);
  for (const [i, index] of reds.entries()) { h.desk.send({ type: 'code_guess', index, turn: 'red' }); await h.desk.until(l => l.code_state.revealSeq === i + 1, 'card'); }
  await Promise.all(all().map(line => line.until(l => l.code_state.winner === 'red', 'red wins')));
  // Nobody ever received another room's state, and nobody had to join again.
  for (const line of h.lines()) for (const m of line.all) { if (m.code) assert.equal(m.code, h.code); for (const p of m.members ?? m.players ?? []) assert.ok(names.includes(p.name)); }
  h.hub.send({ type: 'party_switch', game: 'lobby', token: h.token }); const lobby = await h.hub.until(l => l.party_state.game === 'lobby' && l.party_state, 'lobby'); assert.equal(lobby.members.length, count); assert.deepEqual(lobby.results.map(r => r.game), ['trivia', 'bid', 'codewords']);
  h.hub.send({ type: 'party_end', token: h.token }); await h.tv.until(l => l.room_ended, 'ended'); await h.tv.closed;
  const gone = await Line.open('code=' + h.code); assert.match((await gone.until(l => l.error, 'room is gone')).message, /not found/i);
  return h.code;
}
test('2, 5, 10 and 20 players finish all three games in separate rooms at the same time', async () => {
  const codes = await Promise.all([2, 5, 10, 20].map(n => wholeParty(n))); assert.equal(new Set(codes).size, 4); console.log('messages', JSON.stringify(stats));
});
test('10 players on slow internet finish all three games', () => wholeParty(10, { lag: 700 }));
test('a server restart keeps the room, and phones return to their seats', async () => {
  const h = await Host.create(['Hemanth', 'Ravi', 'Sita']); await h.game('trivia', { seconds: 60 }); h.desk.send({ type: 'trivia_next' });
  const s = await h.games.Ravi.until(l => l.trivia_state.index === 0 && l.trivia_state, 'question'); h.games.Ravi.send({ type: 'trivia_answer', index: 0, answer: rightAnswer(s) }); await h.desk.until(l => l.trivia_state.players.some(p => p.answered), 'answer saved');
  await stop(); await start();
  h.hub = await Line.open('code=' + h.code); h.hub.send({ type: 'party_resume', code: h.code, token: h.token }); await h.hub.until(l => l.party_state.members.length === 3, 'members kept');
  await h.openDesk(); for (const n of ['Ravi', 'Sita']) await h.join(n); for (const n of Object.keys(h.seats)) await h.play(n);
  h.desk.send({ type: 'trivia_reveal' }); const shown = await h.games.Ravi.until(l => l.trivia_state.revealed && l.trivia_state, 'reveal'); assert.equal(shown.players[0].name, 'Ravi'); assert.equal(shown.players[0].score, 100); assert.equal(shown.question, s.question);
});
test('strangers, other websites, floods and huge messages are refused', async () => {
  const none = await Line.open('code=999999'); assert.match((await none.until(l => l.error, 'refused')).message, /not found/i); await none.closed;
  await assert.rejects(Line.open('create=1', { headers: { Origin: 'https://evil.example' } }));
  for (const Origin of ['null', 'file://', HTTP]) { const ok = await Line.open('create=1', { headers: { Origin } }); await ok.close(); }
  const h = await Host.create(['Hemanth']), big = await Line.open('code=' + h.code); big.send('x'.repeat(9000)); assert.match((await big.until(l => l.error, 'too large')).message, /too large/);
  for (let i = 0; i < 80; i++) big.send({ type: 'party_presence' }); assert.equal((await big.closed).code, 4008); assert.equal(h.hub.ws.readyState, 1);
  h.hub.send('ping'); await h.hub.until((l, x) => x.pong, 'pong');
  let refused = 0; for (let i = 0; i < 14; i++) { const line = await Line.open('create=1', { visitor: '10.9.9.9' }); line.send({ type: 'party_create' }); await line.until(l => l.party_created || l.error, 'answer'); refused += /Too many/.test(line.last.error?.message) ? 1 : 0; }
  assert.equal(refused, 4);
});
test('links, QR codes and pages', async () => {
  const at = async path => { const r = await fetch(HTTP + path, { redirect: 'manual' }); return [r.status, r.headers.get('location') ?? '']; };
  assert.deepEqual(await at('/123456'), [302, HTTP + '/party-modes.html?code=123456']); assert.deepEqual(await at('/'), [302, HTTP + '/party-modes.html']); assert.deepEqual(await at('/tv'), [302, HTTP + '/tv.html?mode=party']);
  assert.match(await (await fetch(HTTP + '/party-join-qr.svg?code=123456')).text(), /^<svg/); assert.equal((await fetch(HTTP + '/party-join-qr.svg?code=1')).status, 404);
  for (const secret of ['/bank.json', '/assets/bank.json', '/worker.mjs', '/party.mjs', '/rules.mjs', '/trivia/manifest.json', '/scripts/trivia/selector.js', '/wrangler.toml']) assert.equal((await fetch(HTTP + secret)).status, 404, secret);
  const page = await fetch(HTTP + '/party-modes.html'); assert.match(page.headers.get('content-security-policy') ?? '', /default-src 'self'/);
});
