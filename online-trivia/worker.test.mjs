// Run against local Wrangler only. The URL is opt-in and cannot point to production.
import assert from 'node:assert/strict';
import test from 'node:test';

const base = new URL(process.env.ONLINE_TRIVIA_LOCAL_URL ?? 'http://127.0.0.1:8795');
assert.equal(base.hostname, '127.0.0.1');
const send = async (code, token, fields) => {
  const headers = { 'Content-Type': 'application/json' };
  if (token) headers.Authorization = 'Bearer ' + token;
  const response = await fetch(new URL('/api/rooms' + (code ? '/' + code : ''), base), {
    method: 'POST', headers, body: JSON.stringify(fields)
  });
  return { status: response.status, ...await response.json() };
};

test('local Worker serves guest assets and enforces room authorization and concurrency', async () => {
  const page = await fetch(base);
  assert.equal(page.status, 200);
  assert.match(await page.text(), /<h1>Online Trivia/);
  assert.equal((await fetch(new URL('/bank.json', base))).status, 404);
  assert.equal((await send('FFFFFFFF', '', { action: 'join', name: 'Missing room' })).status, 404);
  const host = await send(null, '', {});
  assert.equal(host.status, 201);
  const { code, token } = host;
  const joined = await Promise.all(Array.from({ length: 21 }, (_, index) =>
    send(code, '', { action: 'join', name: 'Guest ' + index })));
  const players = joined.filter(player => player.status === 200);
  assert.equal(players.length, 20);
  assert.equal(joined.filter(player => player.status === 409).length, 1);
  assert.equal(new Set(players.map(player => player.token)).size, 20);
  assert.ok(!JSON.stringify(players).includes(token));
  assert.equal((await send(code, players[0].token, { action: 'start' })).status, 403);
  await Promise.all(players.map(player => send(code, player.token, { action: 'ready', ready: true })));
  let state = (await send(code, token, { action: 'start' })).state;
  const categories = new Set();
  for (let index = 0; index < 10; index++) {
    assert.equal(state.index, index);
    assert.equal(state.question.correct, null);
    categories.add(state.question.category);
    const guest = players[0].token;
    const answers = await Promise.all(Array.from({ length: 2 }, () => send(code, guest, { action: 'answer', index, answer: 0 })));
    assert.deepEqual(answers.map(answer => answer.status).sort(), [200, 409]);
    assert.equal((await send(code, guest, { action: 'state' })).state.me.answered, true);
    const revealed = await send(code, token, { action: 'reveal', index });
    assert.equal(revealed.status, 200);
    assert.ok(Number.isInteger(revealed.state.question.correct));
    state = (await send(code, token, { action: 'advance', index })).state;
  }
  assert.equal(categories.size, 10);
  assert.equal(state.phase, 'finished');
  const restored = await send(code, players[0].token, { action: 'join' });
  assert.equal(restored.state.phase, 'finished');
  assert.deepEqual(restored.state.players, state.players);
  assert.equal((await send(code, token, { action: 'end' })).state.phase, 'ended');
});
