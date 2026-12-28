import assert from 'node:assert/strict';
import test from 'node:test';
import { Game, stories, random } from './stories.mjs';
import { Bots, playSolo } from './simulate-solo.mjs';
const LEVELS = ['easy', 'medium', 'hard'];

test('single player: every story ends with 4 to 9 computer players, whether the person plays well or taps at random', () => {
  for (const story of Object.keys(stories)) { const { min, max } = stories[story], won = { smart: 0, random: 0 }, wins = new Set();
    for (const human of ['smart', 'random']) for (let i = 0; i < 90; i++) { const count = Math.min(max, Math.max(min, 5 + i % 6)), r = playSolo({ story, seed: i * 31 + 7, count, human, mode: i % 2 ? 'classic' : 'quick', difficulty: LEVELS[i % 3] }); won[human] += r.winner === 'guests'; wins.add(r.winner); assert.ok(r.lines >= 1); }
    assert.equal(wins.size, 2, story + ' always ends the same way'); assert.ok(won.smart > 20, story + ': honest players win only ' + won.smart + ' of 90'); }
});
test('single player: an honest computer player does not know hidden roles or the private clues of others', () => {
  let looked = 0;
  for (const story of Object.keys(stories)) for (let seed = 1; seed < 25; seed++) {
    const ctx = { stories, random: random(seed) }, s = Game.create({ story, mode: 'classic', difficulty: LEVELS[seed % 3], talk: 60 }), m = Bots.memory(), ids = Array.from({ length: Math.min(8, stories[story].max) }, (_, i) => 'p' + i); ids.forEach((id, i) => Game.seat(s, id, 'N' + i)); Game.command(s, ctx, { do: 'start' }, 1);
    for (let guard = 0; s.phase !== 'reveal' && guard < 60; guard++) {
      s.until = 0; Bots.learn(s, ctx, m); const step = s.step;
      if (s.phase === 'discussion') Bots.talk(s, ctx, ids, m).forEach(l => { if (l.note) Game.act(s, ctx, l.from, { step, do: 'share', note: l.note }, 1); });
      for (const p of s.players.filter(p => p.alive && p.role !== 'villain')) {
        // The same moment, with other hidden roles and other secrets: the honest player must do exactly the same.
        const open = new Set(s.tv.filter(t => t.kind === 'shared').map(t => t.note)), other = structuredClone(s), others = other.players.filter(q => q.id !== p.id), hidden = others.filter(q => q.alive), roles = hidden.map(q => q.role); hidden.forEach((q, i) => { q.role = roles[(i + 1) % roles.length]; }); others.forEach(q => { q.notes = q.notes.filter(n => open.has(n.id)); });
        const pickWith = state => JSON.stringify(Bots.decide(state, { stories, random: random(seed * 97) }, p.id, structuredClone(m))); assert.equal(pickWith(other), pickWith(s), story + ' ' + s.phase); looked++;
      }
      for (const p of [...s.players]) { if (s.step !== step) break; const a = Bots.decide(s, ctx, p.id, m); if (a) Game.act(s, ctx, p.id, { step, ...a }, 1); } if (s.step === step) Game.command(s, ctx, { do: 'next' }, 1);
    }
  }
  assert.ok(looked > 2000);
});
test('single player: an accusation gets two answers and moves votes', () => {
  let moved = 0;
  for (let seed = 1; seed < 80; seed++) {
    const ctx = { stories, random: random(seed) }, s = Game.create({ story: 'last-witness', mode: 'quick', difficulty: 'hard', talk: 60 }), ids = ['me', 'a', 'b', 'c', 'd', 'e']; ids.forEach(id => Game.seat(s, id, id)); Game.command(s, ctx, { do: 'start' }, 1);
    const votes = say => { const m = Bots.memory(), c = { stories, random: random(seed) }; if (say) assert.equal(Bots.answer(s, c, ids.slice(1), m, 'me', 'c').length, 2); const t = structuredClone(s); t.phase = 'vote'; t.players.forEach(p => { p.done = false; }); return ['a', 'b', 'd', 'e'].filter(id => (Bots.decide(t, { stories, random: random(seed) }, id, m) || {}).person === 'c').length; };
    moved += votes(true) - votes(false);
  }
  assert.ok(moved > 0, 'nobody listens: ' + moved);
});
