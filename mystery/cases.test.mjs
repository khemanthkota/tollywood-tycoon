import assert from 'node:assert/strict';
import test from 'node:test';
import { Game, stories, random } from './stories.mjs';
import { playCase } from './simulate-cases.mjs';
const { villains, player } = Game.inside, own = Object.keys(stories).filter(id => stories[id].kind), LEVELS = ['easy', 'medium', 'hard'];
const NAMES = 'Anu Ravi Meena Kiran Sita Arjun Leela Hari Nina Dev Tara Mohan Zoya Omar Priya Sam Lila Raj Uma Vik'.split(' ');
function table(story, count, settings = {}, seed = 1) {
  const t = { now: 1e6, ctx: { stories, random: random(seed) } }; t.s = Game.create({ story, mode: 'quick', difficulty: 'medium', talk: 60, ...settings }); NAMES.slice(0, count).forEach((n, i) => Game.seat(t.s, 'p' + i, n));
  t.host = name => Game.command(t.s, t.ctx, { do: name }, t.now); t.act = (id, m) => Game.act(t.s, t.ctx, id, { step: t.s.step, ...m }, t.now += 5); t.me = id => Game.personalView(t.s, t.ctx, id, t.now); t.tv = () => Game.publicView(t.s, t.ctx, t.now); t.bad = () => villains(t.s).map(p => p.id); t.host('start'); return t;
}
/** Everybody answers with choose(id, part, form), or takes the first options. */
const answer = (t, choose) => { const step = t.s.step; for (const p of [...t.s.players]) { if (t.s.step !== step) return; const form = t.me(p.id).form; if (form) t.act(p.id, { do: 'task', answer: Object.fromEntries(form.parts.map(x => [x.id, (choose && choose(p.id, x, form)) || x.options.slice(0, x.count).map(o => o.id)])) }); } };
const vote = (t, choose) => { for (const p of [...t.s.players]) if (t.s.phase === 'vote' || t.s.phase === 'runoff') t.act(p.id, { do: 'vote', person: choose(p.id) }); };

test('nine stories with nine different rules, ten scenarios each, and at least 50 clues in every story', () => {
  assert.equal(own.length, 9); assert.equal(new Set(own.map(id => stories[id].kind)).size, 9);
  for (const id of own) { const seen = new Set(); for (const sc of stories[id].scenarios) for (let i = 0; i < 4; i++) playCase({ story: id, seed: i, count: stories[id].min + i, scenario: sc.id, mode: i % 2 ? 'quick' : 'classic', seen }); assert.ok(seen.size >= 50, id + ' ' + seen.size); }
});
test('hundreds of games of every story end, keep every secret, and survive players who do nothing', () => {
  for (const story of own) { const { min, max } = stories[story], won = { guests: 0, villains: 0 }; for (let seed = 0; seed < 150; seed++) won[playCase({ story, seed, count: min + seed % (max - min + 1), mode: seed % 2 ? 'classic' : 'quick', difficulty: LEVELS[seed % 3], idle: seed % 7 ? 0 : 60, sense: seed % 2 }).winner]++; assert.ok(won.guests > 0 && won.villains > 0, story + ': both sides can win'); }
});
test('The Missing Hour: the alibi of the culprit never fits, and honest people cannot lie', () => {
  for (let seed = 1; seed < 60; seed++) {
    const t = table('missing-hour', 5 + seed % 8, { difficulty: LEVELS[seed % 3], mode: seed % 2 ? 'classic' : 'quick' }, seed), k = t.s.k, bad = new Set(t.bad()); t.host('next');
    while (t.s.phase === 'task') { answer(t, (id, part) => { if (!bad.has(id)) assert.equal(part.options.length, 1); return [part.options[seed % part.options.length].id]; }); t.host('next'); }
    // Everybody compares who was with them: only the culprits claim a place where nobody met them.
    const said = k.claims[k.H]; for (const p of t.s.players) { const met = t.s.players.filter(q => !bad.has(q.id) && q !== p && k.where[k.H][q.id] === said[p.id]); assert.equal(met.length > 0 && !met.some(q => k.where[k.H][p.id] === k.where[k.H][q.id]), bad.has(p.id), 'the crime hour gives the culprit away'); }
    assert.equal(t.s.phase, 'discussion'); t.host('next'); vote(t, id => bad.has(id) ? t.s.players.find(p => !bad.has(p.id)).id : t.bad()[0]); assert.equal(t.s.verdict.villain, true);
  }
});
test('Three Faces: the mask moves, old wearers play for the guests again, and only the last one counts', () => {
  let moved = 0; for (let seed = 1; seed < 60; seed++) {
    const t = table('three-faces', 6 + seed % 10, { difficulty: LEVELS[seed % 3] }, seed), first = t.bad(); t.host('next'); while (t.s.phase === 'task') { const before = t.bad(); answer(t, () => ['0']); const after = t.bad(); assert.equal(after.length, before.length); assert.ok(after.every(id => !before.includes(id)), 'all in one place: the mask always moves'); for (const id of after) assert.match(t.me(id).notes.at(-1).text, /mask is on YOUR face/); for (const id of before) assert.match(t.me(id).notes.map(n => n.text).join(), /mask left your face/); moved++; t.host('next'); }
    t.host('next'); const now = t.bad()[0]; assert.ok(first.every(id => t.me(id).role === (t.bad().includes(id) ? 'villain' : 'guest'))); vote(t, id => id === now ? t.s.players.find(p => p.id !== now).id : now); assert.equal(t.s.verdict.villain, true); t.host('next'); assert.equal(t.tv().result.roles.filter(r => r.role === 'villain').length, t.bad().length);
  } assert.ok(moved > 100);
});
test('The Last Witness: false witnesses lie at least twice, honest ones at most once and by mistake', () => {
  for (let seed = 1; seed < 80; seed++) { const t = table('last-witness', 5 + seed % 8, { difficulty: LEVELS[seed % 3], mode: seed % 2 ? 'classic' : 'quick' }, seed), k = t.s.k, bad = t.bad(); t.host('next'); while (t.s.phase === 'task') { answer(t, (id, part) => bad.includes(id) ? [part.options.find(o => o.id === String(k.truth[k.said.length]))?.id ?? part.options[0].id] : [part.options[0].id]); t.host('next'); }
    for (const p of t.s.players) { const wrong = k.said.filter((x, i) => x[p.id] !== 'x' && Number(x[p.id]) !== k.truth[i]).length; if (bad.includes(p.id)) assert.ok(wrong >= 2, 'must lie twice'); else assert.ok(wrong <= 1, 'one honest mistake at most'); } }
});
test('The Sealed Shrine: the true pieces allow exactly one order, and thieves have one false piece', () => {
  for (let seed = 1; seed < 80; seed++) { const t = table('sealed-shrine', 5 + seed % 11, { difficulty: LEVELS[seed % 3], mode: seed % 2 ? 'classic' : 'quick' }, seed), k = t.s.k; for (const id of t.bad()) assert.equal(t.me(id).notes.filter(n => n.forged).length, 1); assert.ok(t.s.players.every(p => p.notes.length > 0));
    t.host('next'); t.host('next'); const wrong = k.order.slice().reverse().map(String); if (seed % 2) { answer(t, () => wrong); assert.equal(k.tries.length, 1); t.host('next'); t.host('next'); } answer(t, () => k.order.map(String)); assert.equal(k.tries.at(-1).right, k.order.length); t.host('next'); assert.equal(t.s.result.winner, 'guests'); }
  // The pieces, read as rules, leave one order.
  const rules = require_rules(); for (let seed = 1; seed < 40; seed++) { const t = table('sealed-shrine', 6, { mode: seed % 2 ? 'classic' : 'quick', difficulty: LEVELS[seed % 3] }, seed), good = new Set(t.s.players.filter(p => p.role !== 'villain').flatMap(p => p.notes.map(n => n.text))), all = rules.rules(t.s.k.order.length), icons = t.s.k.stones.map(x => x.icon + ' ' + x.name); let left = rules.orders(t.s.k.order.length); for (const text of good) { const same = all.filter(c => rules.texts(c, icons).includes(text)); assert.ok(same.length >= 1, text); left = left.filter(o => same.some(c => rules.fits(c, o))); } assert.deepEqual(left, [t.s.k.order]); }
});
function require_rules() {
  const orders = n => { const out = [], go = (rest, done) => { if (!rest.length) out.push(done); rest.forEach(x => go(rest.filter(y => y !== x), done.concat(x))); }; go(Array.from({ length: n }, (_, i) => i), []); return out; }, words = ['first', 'second', 'third', 'fourth', 'fifth'];
  return { orders, rules: n => { const out = []; for (let a = 0; a < n; a++) { for (let i = 0; i < n; i++) out.push({ kind: 'notAt', a, i, n }, { kind: 'at', a, i, n }); for (let b = 0; b < n; b++) if (a !== b) for (const kind of ['before', 'next', 'apart', 'after1']) out.push({ kind, a, b, n }); } return out; },
    fits: (c, o) => { const a = o.indexOf(c.a), b = o.indexOf(c.b); return { at: a === c.i, notAt: a !== c.i, before: a < b, next: Math.abs(a - b) === 1, apart: Math.abs(a - b) > 1, after1: b === a + 1 }[c.kind]; },
    texts: (c, icons) => stories['sealed-shrine'].clues[c.kind].map(x => { const y = x.replaceAll('{a}', icons[c.a]).replaceAll('{b}', icons[c.b]).replaceAll('{place}', c.i === c.n - 1 ? 'last' : words[c.i]); return y.replace(/(^|[.!?] +)([a-z])/g, (_, p, l) => p + l.toUpperCase()); }) };
}
test('The Seventh Case: the linked files fit the shadow and nobody else', () => {
  for (let seed = 1; seed < 80; seed++) { const t = table('seventh-case', 6 + seed % 15, { difficulty: LEVELS[seed % 3], mode: seed % 2 ? 'classic' : 'quick' }, seed), k = t.s.k, linked = k.files.filter(f => f.linked); assert.equal(new Set(linked.map(f => f.trait)).size, 4); const fits = t.s.players.filter(p => linked.every(f => k.profile[p.id][f.trait] === f.value)).map(p => p.id); assert.deepEqual(fits.sort(), t.bad().sort());
    t.host('next'); while (t.s.phase === 'task') { answer(t); t.host('next'); t.host('next'); } const honest = t.s.players.filter(p => p.role !== 'villain').flatMap(p => p.notes.map(n => n.text)).join('\n'); k.files.forEach((f, i) => { assert.ok(honest.includes('File ' + (i + 1) + ', '), 'every file is with an honest player'); if (f.linked) assert.ok(honest.includes(k.traits[f.trait].values[f.value].clue)); }); }
});
test('The Palace Oath: right lamps save people, wrong lamps break seals, and nobody leaves', () => {
  for (const right of [true, false]) for (let seed = 1; seed < 40; seed++) { const t = table('palace-oath', 6 + seed % 15, { difficulty: LEVELS[seed % 3], mode: seed % 2 ? 'classic' : 'quick' }, seed); t.host('next'); for (let i = 0; t.s.phase === 'task' && i < 9; i++) { answer(t); const target = t.s.k.target; assert.ok(target && !t.bad().includes(target)); assert.ok(t.tv().board.at(-1).people.includes(target), 'the omen is true'); assert.ok(!JSON.stringify(t.tv().stage).includes(target + '"')); t.host('next'); const others = t.s.players.filter(p => p.id !== target).map(p => p.id); answer(t, () => [right ? target : others[0]]); assert.equal(t.s.players.filter(p => p.alive).length, t.s.players.length); t.host('next'); } if (right) assert.equal(t.s.result.winner, 'guests'); }
});
test('Tomorrow’s Broadcast: the true cards never contradict the code, and two right answers win', () => {
  for (let seed = 1; seed < 80; seed++) { const t = table('tomorrows-broadcast', 5 + seed % 8, { difficulty: LEVELS[seed % 3] }, seed), k = t.s.k; t.host('next'); for (let i = 0; i < 2; i++) { t.host('next'); const [a, b] = k.plan[k.round - 1]; answer(t, (id, part) => [String(part.id === 'place' ? k.pm[a] : k.em[b])]); assert.equal(k.last.hit, true); t.host('next'); } assert.equal(t.s.result.winner, 'guests');
    const names = [...k.ps.map((x, i) => [x, k.places, k.pm[i]]), ...k.es.map((x, i) => [x, k.events, k.em[i]])]; for (const p of t.s.players) for (const n of p.notes) if (!n.forged && !n.proof) { const [sign, things, real] = names.find(([x]) => n.text.includes(x.name)) ?? []; if (sign) assert.equal(/\bnot\b|nothing/.test(n.text), !n.text.includes(things[real].name), n.text); } }
});
test('The Forgotten Night: only one person has all three proofs, nobody is told about themselves, and confessing works', () => {
  for (let seed = 1; seed < 80; seed++) { const t = table('forgotten-night', 5 + seed % 11, { difficulty: LEVELS[seed % 3], mode: seed % 2 ? 'classic' : 'quick' }, seed), k = t.s.k; assert.deepEqual(t.s.players.filter(p => k.facts[p.id].every((x, j) => x === k.key[j])).map(p => p.id), [k.culprit]); assert.equal(t.me(k.culprit).role, 'guest'); assert.equal(t.me(k.culprit).title, t.me(t.s.players.find(p => p.id !== k.culprit).id).title);
    t.host('next'); while (t.s.phase !== 'vote') { if (t.s.phase === 'task') answer(t); else t.host('next'); } const others = t.s.players.filter(p => p.id !== k.culprit).flatMap(p => p.notes.map(n => n.text)).filter(x => x.includes(player(t.s, k.culprit).name)); for (let j = 0; j < 3; j++) assert.ok(others.some(x => x.includes(k.slots[j].options[k.key[j]])), 'somebody remembers every proof'); assert.ok(t.me(k.culprit).choices.includes(k.culprit)); vote(t, () => k.culprit); assert.equal(t.s.verdict.villain, true); }
});
test('The Empty Studio: only the director chooses, only the crew films, and the TV shows a number, not a name', () => {
  for (let seed = 1; seed < 40; seed++) { const t = table('empty-studio', 6 + seed % 15, { mode: 'classic' }, seed), k = t.s.k; t.host('next'); const director = k.order[0]; for (const p of t.s.players) assert.equal(!!t.me(p.id).form, p.id === director); assert.throws(() => t.act(t.s.players.find(p => p.id !== director).id, { do: 'task', answer: {} }), Game.MysteryError);
    const bad = t.bad()[0], size = t.me(director).form.parts[0].count, crew = [bad, ...t.s.players.filter(p => p.role !== 'villain').map(p => p.id)].slice(0, size); answer(t, () => crew); assert.deepEqual(t.s.players.filter(p => t.me(p.id).form).map(p => p.id).sort(), crew.slice().sort()); for (const id of crew) assert.equal(t.me(id).form.parts[0].options.length, id === bad ? 2 : 1); answer(t, id => [id === bad ? 'ruin' : 'good']); assert.equal(k.takes[0].n, 1); assert.match(t.tv().stage.head.sub, /One person/); }
});
test('wrong, late and double answers are refused in every story', () => {
  for (const story of own) { const t = table(story, 8); t.host('next'); if (t.s.phase === 'discussion') t.host('next'); const id = t.s.players.find(p => t.me(p.id).form).id, form = t.me(id).form; for (const bad of [undefined, null, {}, 'x', { [form.parts[0].id]: ['nothing'] }, { [form.parts[0].id]: Array(form.parts[0].count).fill(form.parts[0].options[0].id).concat('x') }]) assert.throws(() => t.act(id, { do: 'task', answer: bad }), Game.MysteryError); const good = Object.fromEntries(form.parts.map(x => [x.id, x.options.slice(0, x.count).map(o => o.id)])), step = t.s.step; t.act(id, { do: 'task', answer: good }); if (t.s.step === step) assert.throws(() => t.act(id, { do: 'task', answer: good }), /already/); }
});
test('a saved game of 20 players stays small enough for the phone server and the online room', () => {
  for (const story of Object.keys(stories)) { let most = 0; playCaseOrSkip(story, s => { most = Math.max(most, JSON.stringify(s).length); }); assert.ok(most < 120000, story + ' ' + most); }
});
function playCaseOrSkip(story, onStep) { if (stories[story].kind) playCase({ story, seed: 5, count: stories[story].max, mode: 'classic', difficulty: 'hard', onStep }); }
