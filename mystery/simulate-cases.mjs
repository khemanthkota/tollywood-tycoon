/* Plays the nine stories that have their own rules with computer players: node mystery/simulate-cases.mjs 300 */
import assert from 'node:assert/strict';
import { Game, stories, random } from './stories.mjs';
const { villains, living } = Game.inside, NAMES = 'Anu Ravi Meena Kiran Sita Arjun Leela Hari Nina Dev Tara Mohan Zoya Omar Priya Sam Lila Raj Uma Vik'.split(' ');
/** sense: 0 = everybody taps at random, 1 = honest players use what the group could know together. */
export function playCase({ story, seed, count, mode = 'quick', difficulty = 'medium', scenario = '', idle = 0, sense = 1, seen, onStep }) {
  const r = random(seed), ctx = { stories, random: r }, s = Game.create({ story, scenario, mode, difficulty, talk: 60 }); let now = 1e6; const kind = stories[story].kind, pickOne = list => list[r(list.length)];
  NAMES.slice(0, count).forEach((n, i) => Game.seat(s, 'p' + i, n)); Game.command(s, ctx, { do: 'start' }, now);
  const act = (p, m) => Game.act(s, ctx, p.id, { step: s.step, ...m }, now += 5), secret = p => p.role === 'villain';
  const collect = () => { if (!seen) return; for (const t of s.tv) seen.add(t.text); for (const p of s.players) for (const n of p.notes) seen.add(n.text); };
  for (let guard = 0; s.phase !== 'reveal'; guard++) {
    assert.ok(guard < 200, story + ': the game never ended'); const step = s.step; collect(); if (onStep) onStep(s, ctx, now);
    // Secrets: the TV never shows roles, and a phone shows only its own form and notes.
    const tv = JSON.stringify(Game.publicView(s, ctx, now)); assert.ok(!/"role"|"notes"|forged|"act"|"hinted"|"team"|"form"/.test(tv), story + ' ' + s.phase);
    for (const p of s.players) { const me = Game.personalView(s, ctx, p.id, now); if (!secret(p) || kind === 'forgotten') assert.ok(!me.team && me.role !== 'villain', 'a secret role leaked'); if (kind === 'forgotten') assert.ok(!me.notes.some(n => n.text.includes(p.name + ' ') || n.text.includes(p.name + ',') || n.text.endsWith('was ' + p.name + '.')), 'somebody remembers themselves'); }
    for (const p of [...living(s)]) {
      if (s.step !== step) break; if (p.done || r(100) < idle) continue;
      const me = Game.personalView(s, ctx, p.id, now), smart = sense && !secret(p) && r(10) < 8;
      if (s.phase === 'roles' || s.phase === 'discussion') { if (s.phase === 'discussion' && me.canShare && r(3) === 0) { const n = me.notes.filter(x => !x.shared && !x.proof); if (n.length) act(p, { do: 'share', note: pickOne(n).id }); } act(p, { do: 'ready' }); }
      else if (s.phase === 'task') {
        const answer = {}; for (const part of me.form.parts) { const ids = part.options.map(o => o.id), any = []; while (any.length < part.count) { const x = pickOne(ids); if (!any.includes(x)) any.push(x); } answer[part.id] = any; }
        const k = s.k; if (smart && kind === 'shrine') answer.order = k.order.map(String).map((x, i, all) => r(10) < 9 ? x : all[(i + 1) % all.length]).filter((x, i, a) => a.indexOf(x) === i).concat(k.order.map(String)).filter((x, i, a) => a.indexOf(x) === i);
        if (smart && kind === 'broadcast') { const [a, b] = k.plan[k.round - 1]; if (r(10) < 7) { answer.place = [String(k.pm[a])]; answer.event = [String(k.em[b])]; } }
        if (secret(p) && kind === 'studio' && answer.take) answer.take = [r(10) < 7 ? 'ruin' : 'good'];
        if (smart && kind === 'studio' && answer.crew) { const dirty = new Set(k.takes.filter(t => t.n).flatMap(t => t.crew)), order = s.players.map(x => x.id).sort((x, y) => dirty.has(x) - dirty.has(y) || (x === p.id ? -1 : y === p.id ? 1 : 0)); answer.crew = order.slice(0, answer.crew.length); }
        if (smart && kind === 'oath' && k.target) { const watched = s.players.filter(x => !secret(x)).some(x => x.notes.some(n => n.night === s.night && /IS coming/.test(n.text))); if (watched && r(10) < 6 || r(10) < 2) answer.who = [k.target]; }
        act(p, { do: 'task', answer });
      } else if (s.phase === 'vote' || s.phase === 'runoff') { const bad = me.choices.filter(id => villains(s).some(v => v.id === id)); act(p, { do: 'vote', person: smart && bad.length && r(10) < 6 ? pickOne(bad) : pickOne(me.choices) }); }
    }
    if (s.step === step) { now = Math.max(now, s.until); assert.ok(Game.tick(s, ctx, now), s.phase + ' did not move on'); }
  }
  collect(); if (onStep) onStep(s, ctx, now); const result = Game.publicView(s, ctx, now).result; assert.ok(result.why.length > 0 && result.villains.length > 0 && result.awards.length > 0, story); assert.equal(result.roles.length, count);
  return { winner: result.winner, s };
}
if (process.argv[1] && process.argv[1].endsWith('simulate-cases.mjs')) {
  const games = Number(process.argv[2]) || 300;
  for (const story of Object.keys(stories).filter(id => stories[id].kind)) for (const sense of [0, 1]) { const line = [], x = stories[story];
    for (const count of [x.min, 8, x.max]) for (const mode of ['quick', 'classic']) { let won = 0; for (let seed = 0; seed < games; seed++) won += playCase({ story, seed: seed * 7 + count, count, mode, difficulty: ['easy', 'medium', 'hard'][seed % 3], sense, idle: seed % 9 ? 0 : 30 }).winner === 'guests'; line.push(count + mode[0] + ' ' + Math.round(won / games * 100) + '%'); }
    console.log(story.padEnd(20), sense ? 'careful' : 'random ', line.join('  ')); }
  for (const story of Object.keys(stories).filter(id => stories[id].kind)) { const seen = new Set(); let least = 1e9; for (const sc of stories[story].scenarios) { const own = new Set(); for (let i = 0; i < 12; i++) playCase({ story, seed: i, count: stories[story].min + i % 4, scenario: sc.id, mode: i % 2 ? 'quick' : 'classic', seen: own }); least = Math.min(least, own.size); own.forEach(t => { let u = t; NAMES.forEach(n => { u = u.split(n).join('*'); }); seen.add(u); }); } console.log(story.padEnd(20), 'different clue texts seen:', seen.size, '· least in one scenario:', least); }
}
