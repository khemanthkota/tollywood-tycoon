/* Single player: a person who plays like a computer player, or taps at random, among fair computer players: node mystery/simulate-solo.mjs 200 */
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import { Game, stories, random } from './stories.mjs';
export const Bots = createRequire(import.meta.url)('../app/src/main/assets/scripts/mystery/engine/bots.js')(Game);
const NAMES = 'Hema Anu Ravi Meena Kiran Sita Arjun Leela Hari Nina Dev Tara Mohan Zoya Omar Priya Sam Lila Raj Uma'.split(' '), { player } = Game.inside;
export function playSolo({ story, seed, count, mode = 'quick', difficulty = 'easy', human = 'smart' }) {
  const r = random(seed), ctx = { stories, random: r }, s = Game.create({ story, mode, difficulty, talk: 60 }), m = Bots.memory(); let now = 1; NAMES.slice(0, count).forEach((n, i) => Game.seat(s, 'p' + i, n)); Game.command(s, ctx, { do: 'start' }, now); const first = player(s, 'p0').role, bots = NAMES.slice(1, count).map((_, i) => 'p' + (i + 1));
  const act = (id, a) => Game.act(s, ctx, id, { step: s.step, ...a }, now); let lines = 0;
  for (let guard = 0; s.phase !== 'reveal'; guard++) {
    assert.ok(guard < 300, story + ' never ended at ' + s.phase); if (s.phase !== 'verdict') s.until = 0; Bots.learn(s, ctx, m);
    if (['news', 'morning', 'verdict'].includes(s.phase)) { Game.command(s, ctx, { do: 'next' }, now); continue; }
    const step = s.step;
    if (s.phase === 'discussion') { const talk = Bots.talk(s, ctx, bots, m); for (const l of talk) { lines++; assert.ok(l.note || l.text && !/undefined|NaN/.test(l.text), JSON.stringify(l)); if (l.note) act(l.from, { do: 'share', note: l.note }); } }
    for (const id of ['p0', ...bots]) { if (s.step !== step) break; const p = player(s, id); let a = s.phase === 'discussion' ? (p.alive && !p.done ? { do: 'ready' } : Bots.decide(s, ctx, id, m)) : Bots.decide(s, ctx, id, m); if (!a) continue;
      if (id === 'p0' && human === 'random') { const v = Game.personalView(s, ctx, id, now); if (a.do === 'vote') a.person = v.choices[r(v.choices.length)]; if (a.do === 'task') a.answer = Object.fromEntries(v.form.parts.map(x => [x.id, x.options.map(o => o.id).sort(() => r(3) - 1).slice(0, x.count)])); }
      act(id, a); }
    if (s.step === step) Game.command(s, ctx, { do: 'next' }, now);
  }
  return { winner: s.result.winner, first, lines };
}
if (process.argv[1]?.endsWith('simulate-solo.mjs')) { const n = Number(process.argv[2]) || 200; for (const story of Object.keys(stories)) { const row = []; for (const difficulty of ['easy', 'medium', 'hard']) for (const count of [Math.max(5, stories[story].min), Math.min(10, stories[story].max)]) { let won = 0; for (let i = 0; i < n; i++) won += playSolo({ story, seed: i * 13 + count, count, difficulty, mode: i % 2 ? 'quick' : 'classic' }).winner === 'guests'; row.push(difficulty[0] + count + ' ' + Math.round(won / n * 100) + '%'); } console.log(story.padEnd(20), row.join('  ')); } }
