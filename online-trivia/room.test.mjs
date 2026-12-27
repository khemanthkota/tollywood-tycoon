import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import selector from './.generated/scripts/trivia/selector.js';
import { HOST_GRACE_MS, newRoom, update } from './room.mjs';

const bank = selector.createBank(JSON.parse(await readFile(new URL('.generated/bank.json', import.meta.url), 'utf8')));
function fixture() {
  const room = newRoom('ABCDEF12', 0, 'host');
  let clock = 0;
  let count = 0;
  const dependencies = {
    token: () => 'guest-' + (++count),
    select: (options, history) => selector.selectRound(bank, { ...options, seed: 123, history })
  };
  const send = (action, token, data = {}) => update(room, action, token, data, clock, dependencies);
  const join = name => send('join', '', { name }).token;
  return { room, send, join, wait: ms => { clock += ms; } };
}

test('20 players complete all 10 categories with server scoring and no early answers', () => {
  const { room, send, join } = fixture();
  const players = Array.from({ length: 20 }, (_, i) => join('Player ' + (i + 1)));
  assert.throws(() => join('Player 21'), /Room full/);
  assert.throws(() => send('start', 'host'), /ready/);
  for (const player of players) send('ready', player, { ready: true });
  for (const action of ['start', 'reveal', 'advance', 'end']) {
    assert.throws(() => send(action, players[0]), /Only the host/);
  }
  let state = send('start', 'host').state;
  assert.equal(state.total, 10);
  assert.equal(new Set(room.deck.map(q => q.category)).size, 10);
  for (let index = 0; index < 10; index++) {
    const secret = room.deck[index];
    assert.equal(state.question.correct, null);
    assert.deepEqual(Object.keys(state.question).sort(), ['category', 'correct', 'options', 'prompt']);
    assert.equal(JSON.stringify(state).includes('guest-'), false);
    for (const player of players) send('answer', player, { index, answer: secret.correct });
    assert.throws(() => send('answer', players[0], { index, answer: secret.correct }), /Answer unavailable/);
    state = send('reveal', 'host', { index }).state;
    assert.equal(state.question.correct, secret.correct);
    assert.ok(state.players.every(p => p.score === (index + 1) * 100));
    state = send('advance', 'host', { index }).state;
  }
  assert.equal(state.phase, 'finished');
  assert.equal(send('join', players[0]).state.players[0].score, 1000);
  const previous = new Set(room.deck.map(q => q.id));
  send('start', 'host');
  assert.ok(room.deck.every(q => !previous.has(q.id)));
  assert.equal(send('end', 'host').state.phase, 'ended');
  assert.equal(send('state', players[0]).state.phase, 'ended');
});

test('late and stale answers fail, host absence pauses, and the same seats resume', () => {
  const { room, send, join, wait } = fixture();
  const guest = join('Guest');
  assert.throws(() => join('guest'), /Name already/);
  send('ready', guest, { ready: true });
  send('start', 'host', { seconds: 15 });
  wait(10_000);
  send('state', 'host');
  wait(5_000);
  assert.throws(() => send('answer', guest, { index: 0, answer: 0 }), /Answer unavailable/);
  assert.equal(send('state', guest).state.phase, 'revealed');
  wait(8_000);
  assert.equal(send('state', guest).state.phase, 'revealed');
  assert.equal(send('state', guest).state.paused, true);
  assert.equal(send('state', guest).state.hostOnline, false);
  assert.equal(send('state', 'host').state.paused, false);
  send('advance', 'host', { index: 0 });
  assert.throws(() => send('answer', guest, { index: 0, answer: 0 }), /Answer unavailable/);
  send('answer', guest, { index: 1, answer: room.deck[1].correct });
  assert.equal(send('join', guest).state.me.answered, true);
  wait(HOST_GRACE_MS + 50_000);
  assert.equal(send('state', guest).state.paused, true);
  assert.throws(() => send('answer', guest, { index: 1, answer: 0 }), /Answer unavailable/);
  assert.equal(send('state', 'host').state.remainingMs, 15_000);
  assert.equal(send('reveal', 'host', { index: 1 }).state.players[0].score, 100);
});
