/* Plays many complete mysteries with simple computer players and checks every rule after every step: node mystery/simulate.mjs 5000 */
import assert from 'node:assert/strict';
import { Game, stories, random } from './stories.mjs';
const { pool, holds, villains, living, player } = Game.inside, NAMES = ['Anu', 'Ravi', 'Meena', 'Kiran', 'Sita', 'Arjun', 'Leela', 'Hari', 'Nina', 'Dev', 'Tara', 'Mohan', 'Zoya', 'Omar', 'Priya', 'Sam', 'Lila', 'Raj', 'Uma', 'Vik'];
export function play({ seed, count, mode, difficulty, scenario = '', idle = 0, smart = true, knows = 'all', stories: all = stories, story = 'silent-mirror' }) {
  const r = random(seed), ctx = { stories: all, random: r }, s = Game.create({ story, scenario, mode, difficulty, talk: 60 }); let now = 1e6; const log = { ties: 0, phases: 0, shared: 0, hints: 0, checks: 0, truth: [] };
  NAMES.slice(0, count).forEach((n, i) => Game.seat(s, 'p' + i, n)); Game.command(s, ctx, { do: 'start' }, now);
  const bad = () => new Set(villains(s).map(p => p.id)), act = (p, m) => Game.act(s, ctx, p.id, { step: s.step, ...m }, now += 5);
  assert.equal(villains(s).length, Game.villainCount(count)); assert.equal(s.players.filter(p => p.role === 'investigator').length, 1);
  for (let guard = 0; s.phase !== 'reveal'; guard++) {
    assert.ok(guard < 400, 'the game never ended'); log.phases++;
    const step = s.step, before = living(s).length;
    // Truth: no clue ever contradicts what happened, and the culprits always remain possible.
    for (const f of s.facts) assert.ok(holds(f, bad()), 'a clue is false: ' + f.text);
    const left = pool(s); for (const p of villains(s)) if (p.alive) assert.ok(left.has(p.id), 'a culprit was cleared');
    const reads = knows === 'all' ? left : pool({ ...s, facts: s.facts.filter(f => f.shown) });
    for (const p of [...s.players]) {
      if (s.step !== step) break;
      if (r(100) < idle) continue;
      const others = living(s).filter(x => x !== p), one = list => list[r(list.length)].id;
      if (!p.alive) { const v = Game.personalView(s, ctx, p.id, now); if (v.hints?.length) { act(p, { do: 'hint', hint: v.hints[r(v.hints.length)].id }); log.hints++; } continue; }
      if (s.phase === 'roles') act(p, { do: 'ready' });
      else if (s.phase === 'night') act(p, { do: 'night', room: s.rooms[r(s.rooms.length)].id, person: one(others.filter(x => p.role !== 'villain' || x.role !== 'villain')) });
      else if (s.phase === 'investigate') { const a = one(others), b = one(others.filter(x => x.id !== a)); act(p, { do: 'compare', people: [a, b] }); }
      else if (s.phase === 'discussion') { const v = Game.personalView(s, ctx, p.id, now), n = v.notes.filter(x => !x.shared); if (n.length && r(2)) { act(p, { do: 'share', note: n[r(n.length)].id }); log.shared++; }
        const cards = s.tv.filter(t => t.kind === 'shared' && t.from !== p.id); if (difficulty === 'hard' && cards.length && !p.checked && r(3) === 0) { const c = cards[r(cards.length)]; act(p, { do: 'check', card: c.id }); assert.equal(/^The seal is FALSE/.test(p.notes.at(-1).text), c.forged); log.checks++; }
        act(p, { do: 'ready' }); }
      else if (s.phase === 'vote' || s.phase === 'runoff') {
        const choices = Game.personalView(s, ctx, p.id, now).choices; if (!choices.length) { act(p, { do: 'vote' }); continue; }
        // Honest players mostly vote for someone the shared clues still allow. Villains vote for an innocent.
        const sure = choices.filter(id => p.role === 'villain' ? !bad().has(id) : reads.has(id)); act(p, { do: 'vote', person: smart && sure.length && r(10) < 8 ? sure[r(sure.length)] : choices[r(choices.length)] });
      }
    }
    if (s.step === step) { now = Math.max(now, s.until); assert.ok(Game.tick(s, ctx, now), s.phase + ' did not move on'); }
    if (s.phase === 'runoff') log.ties++;
    if (step !== s.step && s.phase === 'morning') { assert.equal(living(s).length, before - 1); log.truth.push(pool(s).size - living(s).filter(p => p.role === 'villain').length); }
    const copy = JSON.parse(JSON.stringify(s)); Object.keys(s).forEach(k => delete s[k]); Object.assign(s, copy);
  }
  if (mode === 'classic') { const b = living(s).filter(p => p.role === 'villain').length; assert.equal(s.result.winner, b ? 'villains' : 'guests'); if (b) assert.ok(b >= living(s).length - b); }
  else assert.equal(s.night, s.night && 1);
  return { s, log };
}
if (process.argv[1]?.endsWith('simulate.mjs')) {
  const games = Number(process.argv[2] ?? 2000), rows = {}, scenes = {}, ids = stories['silent-mirror'].scenarios.map(x => x.id), signs = {}; let ties = 0, hints = 0, checks = 0;
  for (let i = 0; i < games; i++) for (const mode of ['quick', 'classic']) for (const difficulty of ['easy', 'medium', 'hard']) {
    const count = 5 + i % 16, { s, log } = play({ seed: i * 7919 + 13, count, mode, difficulty, scenario: ids[i % 10], idle: i % 3 ? 0 : 15 }), tv = play({ seed: i * 7919 + 13, count, mode, difficulty, scenario: ids[i % 10], knows: 'tv' });
    const size = count < 8 ? '5-7' : count < 12 ? '8-11' : count < 16 ? '12-15' : '16-20', row = rows[`${mode} ${difficulty} ${size}`] ??= [0, 0, 0, 0, 0]; row[0]++; row[4] += tv.s.result.winner === 'guests'; row[1] += s.result.winner === 'guests'; row[2] += s.night; row[3] += log.truth[0];
    ties += log.ties; hints += log.hints; checks += log.checks; scenes[s.scenario] = (scenes[s.scenario] ?? 0) + 1; s.tv.filter(t => t.kind === 'clue').forEach(t => signs[t.sign] = (signs[t.sign] ?? 0) + 1);
  }
  for (const [k, [n, w, nights, extra, tv]] of Object.entries(rows).sort()) console.log(k.padEnd(24), 'games', String(n).padStart(5), ' guests win', String(Math.round(w / n * 100)).padStart(3) + '% sharing everything,', String(Math.round(tv / n * 100)).padStart(3) + '% with TV clues only', ' nights', (nights / n).toFixed(1), ' innocent suspects left after night 1', (extra / n).toFixed(1));
  console.log('runoffs', ties, 'ghost hints', hints, 'seal checks', checks); console.log(JSON.stringify(scenes)); console.log(JSON.stringify(signs));
}
