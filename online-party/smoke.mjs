/* Quick check of a running server: node smoke.mjs https://name.workers.dev   (creates one small party and ends it) */
const origin = (process.argv[2] ?? 'http://127.0.0.1:8795').replace(/\/+$/, ''), socket = origin.replace(/^http/, 'ws') + '/ws?';
const problems = [], check = (ok, what) => { console.log((ok ? '  OK    ' : '  FAILED ') + what); if (!ok) problems.push(what); };
function open(query) {
  const line = { last: {}, ws: new WebSocket(socket + query) };
  line.ws.onmessage = e => { if (e.data !== 'pong') { const m = JSON.parse(e.data); line.last[m.type] = m; } else line.pong = true; };
  line.send = m => line.ws.send(typeof m === 'string' ? m : JSON.stringify(m));
  line.until = async check => { for (let i = 0; i < 150; i++) { try { const v = check(line.last, line); if (v) return v; } catch { /* not yet */ } await new Promise(r => setTimeout(r, 100)); } throw Error('No answer. ' + (line.last.error?.message ?? '')); };
  return new Promise((ok, no) => { line.ws.onopen = () => ok(line); line.ws.onerror = () => no(Error('Could not connect to ' + origin)); });
}
try {
  const page = await fetch(origin + '/party-modes.html'); check(page.ok, 'the join page opens');
  check((await fetch(origin + '/bank.json')).status === 404, 'questions and answers are not public');
  const host = await open('create=1'); host.send({ type: 'party_create', hostName: 'Test host' }); const { code, token } = await host.until(l => l.party_created); check(true, 'a party opens');
  const invite = await fetch(origin + '/' + code, { redirect: 'manual' }); check((invite.headers.get('location') ?? '').endsWith('?code=' + code), 'the invite link works');
  const guest = await open('code=' + code); guest.send({ type: 'party_join', code, name: 'Test guest' }); const seat = await guest.until(l => l.party_joined); check(true, 'a guest joins');
  host.send({ type: 'party_switch', game: 'trivia', token }); const partyRound = (await host.until(l => l.party_state.game === 'trivia' && l.party_state)).round;
  const desk = await open('code=' + code), play = await open('code=' + code); desk.send({ type: 'trivia_create', partyToken: token, partyRound }); await desk.until(l => l.trivia_state);
  play.send({ type: 'trivia_join', code, partyRound, partyMemberToken: seat.token }); await play.until(l => l.trivia_state); desk.send({ type: 'trivia_next' });
  const q = await play.until(l => l.trivia_state.index === 0 && l.trivia_state); check(q.options.length === 4 && q.correct === null, 'a question arrives without its answer');
  play.send({ type: 'trivia_answer', index: 0, answer: 0 }); await desk.until(l => l.trivia_state.players[0].answered); desk.send({ type: 'trivia_reveal' }); await play.until(l => l.trivia_state.correct !== null); check(true, 'answers and scores are shown together');
  host.send('ping'); await host.until((l, x) => x.pong); check(true, 'idle connections stay open');
  host.send({ type: 'party_end', token }); await guest.until(l => l.room_ended); check(true, 'the party ends for everyone');
} catch (error) { check(false, error.message); }
console.log(problems.length ? '\nSomething is not right yet.' : '\nThe online party server works: ' + origin); process.exit(problems.length ? 1 : 0);
