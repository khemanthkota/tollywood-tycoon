import assert from 'node:assert/strict';
import test from 'node:test';
import { readFileSync, readdirSync } from 'node:fs';
import { Game, stories, index, random } from './stories.mjs';
import { play } from './simulate.mjs';
const { villains, living, player } = Game.inside, NAMES = 'Anu Ravi Meena Kiran Sita Arjun Leela Hari Nina Dev Tara Mohan Zoya Omar Priya Sam Lila Raj Uma Vik'.split(' ');
class Table {
  constructor(count = 6, settings = {}, seed = 3) { this.now = 1e6; this.ctx = { stories, random: random(seed) }; this.s = Game.create({ mode: 'quick', difficulty: 'medium', talk: 60, ...settings }); NAMES.slice(0, count).forEach((n, i) => Game.seat(this.s, 'p' + i, n)); this.host('start'); }
  host(name, more) { Game.command(this.s, this.ctx, { do: name, ...more }, this.now); }
  act(id, m) { Game.act(this.s, this.ctx, id, { step: this.s.step, ...m }, this.now += 10); }
  refused(id, m, why) { assert.throws(() => this.act(id, m), e => e instanceof Game.MysteryError && why.test(e.message), why.source); }
  me(id) { return Game.personalView(this.s, this.ctx, id, this.now); }
  tv() { return Game.publicView(this.s, this.ctx, this.now); }
  bad() { return villains(this.s).map(p => p.id); }
  good() { return living(this.s).filter(p => p.role !== 'villain').map(p => p.id); }
  ready() { for (const p of [...living(this.s)]) this.act(p.id, { do: 'ready' }); }
  night(victim, rooms = {}) { const v = victim ?? this.good().find(id => player(this.s, id).role === 'guest'); for (const p of [...living(this.s)]) this.act(p.id, { do: 'night', room: this.s.rooms[(rooms[p.id] ?? 0) % this.s.rooms.length].id, person: p.role === 'villain' ? v : living(this.s).find(x => x !== p).id }); return v; }
  toTalk() { if (this.s.phase === 'morning') this.host('next'); this.host('next'); assert.equal(this.s.phase, 'discussion'); }
  vote(choose) { for (const p of [...living(this.s)]) this.act(p.id, { do: 'vote', person: choose(p.id) }); }
}
test('every listed story is complete: ten different scenarios and more than fifty clues', () => {
  const folder = new URL('../app/src/main/assets/data/mystery/stories/', import.meta.url);
  for (const row of index) {
    const story = stories[row.id]; assert.equal(story.scenarios.length, 10); assert.deepEqual(readdirSync(new URL(row.id + '/scenarios/', folder)).sort(), row.scenarios.map(x => x + '.json').sort());
    if (story.kind) { for (const key of ['title', 'opening', 'ending']) assert.equal(new Set(story.scenarios.map(x => x[key])).size, 10, row.id + ' scenarios share a ' + key); assert.equal(story.how.length, 3); assert.equal(story.min, row.min); assert.equal(story.max, row.max); continue; }
    for (const key of ['sign', 'title', 'opening', 'ending']) assert.equal(new Set(story.scenarios.map(x => x[key])).size, 10, 'scenarios share a ' + key);
    const clues = Object.entries(story.clues).filter(([k]) => k !== 'forged').flatMap(([, v]) => v); assert.ok(clues.length >= 50); assert.equal(new Set(clues).size, clues.length);
    for (const s of story.scenarios) { assert.equal(new Set(s.rooms.map(r => r.id)).size, 6); assert.ok(s.taken.length >= 3 && s.taken.every(t => t.includes('{name}'))); }
    for (const [kind, texts] of Object.entries(story.clues)) if (kind.endsWith('Hard')) for (const t of texts) assert.ok(!t.includes('{names}'), 'Hard clues give no names');
    assert.equal(story.min, row.min); assert.equal(story.max, row.max);
  }
  assert.ok(readdirSync(folder).filter(x => !x.endsWith('.json')).every(x => index.some(r => r.id === x)), 'an unfinished story is not listed');
});
test('the number of villains follows the number of players, and 5 to 20 can play', () => {
  for (const [n, v] of [[5, 1], [7, 1], [8, 2], [11, 2], [12, 3], [15, 3], [16, 4], [20, 4]]) { const t = new Table(n); assert.equal(t.bad().length, v); assert.equal(t.s.players.filter(p => p.role === 'investigator').length, 1); assert.equal(new Set(t.s.players.map(p => p.badge.symbol)).size, n); }
  assert.throws(() => new Table(4), /at least 5/);
});
test('hundreds of random mysteries end, and no clue ever contradicts the truth', () => {
  for (let seed = 0; seed < 480; seed++) play({ seed, count: 5 + seed % 16, mode: seed % 2 ? 'classic' : 'quick', difficulty: ['easy', 'medium', 'hard'][seed % 3], scenario: stories['silent-mirror'].scenarios[seed % 10].id, idle: seed % 5 ? 0 : 40 });
});
test('nobody receives a secret: not on the TV, and not on another phone', () => {
  for (const difficulty of ['easy', 'medium', 'hard']) for (const count of [6, 14]) {
    const t = new Table(count, { difficulty, mode: 'classic' }, count); let guard = 0;
    while (t.s.phase !== 'reveal' && guard++ < 60) {
      const tv = JSON.stringify(t.tv()); assert.ok(!/"role"|"notes"|forged|"act"|"hinted"|"team"/.test(tv), t.s.phase);
      for (const p of t.s.players) {
        const mine = JSON.stringify(t.me(p.id));
        for (const other of t.s.players) if (other !== p) for (const n of other.notes) if (!n.shared) { assert.ok(!tv.includes(n.id + '"')); if (!p.notes.some(x => x.text === n.text)) assert.ok(!mine.includes(n.text), 'a private clue leaked'); }
        if (p.role !== 'villain') assert.ok(!mine.includes('"team"') && !mine.includes('"villain"')); else assert.deepEqual(t.me(p.id).team?.map(x => x.id) ?? [], p.alive ? t.bad().filter(x => x !== p.id) : []);
      }
      for (const p of [...living(t.s)]) { const v = t.me(p.id); if (t.s.phase === 'night') t.act(p.id, { do: 'night', room: t.s.rooms[0].id, person: v.choices[0] }); else if (t.s.phase === 'vote' || t.s.phase === 'runoff') { t.act(p.id, { do: 'vote', person: v.choices[0] }); assert.ok(!/"votes"|"tally"/.test(JSON.stringify(t.tv())) || t.s.phase === 'verdict' || t.s.phase === 'reveal', 'votes stay secret'); } else break; if (!['night', 'vote', 'runoff'].includes(t.s.phase)) break; }
      if (t.s.phase !== 'reveal') t.host('next');
    }
    const end = t.tv(); assert.equal(end.phase, 'reveal'); assert.equal(end.result.roles.length, count); assert.ok(end.result.why.length > 0); assert.ok(!/"by"|"voter"/.test(JSON.stringify(end)), 'even at the end, only totals');
  }
});
test('quick: one night, one vote. The right answer wins, a wrong one loses', () => {
  for (const right of [true, false]) { const t = new Table(); t.ready(); t.night(); t.toTalk(); t.ready(); const spirit = t.bad()[0], wrong = t.good()[0]; t.vote(id => right ? id === spirit ? wrong : spirit : id === wrong ? spirit : wrong); assert.equal(t.s.phase, 'verdict'); t.host('next'); assert.equal(t.s.result.winner, right ? 'guests' : 'villains'); assert.equal(t.s.night, 1); }
});
test('a tie brings one second vote between the tied players; a second tie removes nobody', () => {
  const t = new Table(6, { mode: 'classic' }); t.ready(); t.night(); t.toTalk(); t.ready(); const [a, b, c, d, e] = living(t.s).map(p => p.id), split = { [a]: b, [b]: a, [c]: a, [d]: b, [e]: null };
  t.vote(id => split[id]); assert.equal(t.s.phase, 'runoff'); assert.deepEqual([...t.tv().runoff].sort(), [a, b].sort()); t.refused(c, { do: 'vote', person: d }, /another player/); assert.deepEqual(t.me(a).choices, [b]);
  t.vote(id => split[id]); assert.equal(t.s.phase, 'verdict'); assert.equal(t.s.verdict.id, null); assert.equal(living(t.s).length, 5); t.host('next'); assert.equal(t.s.phase, 'night');
});
test('classic: a wrong vote costs a guest, and the game ends as soon as one side has won', () => {
  const t = new Table(7, { mode: 'classic' }); t.ready(); t.night(); t.toTalk(); t.ready(); const wrong = t.good()[0]; t.vote(id => id === wrong ? t.good()[1] : wrong); assert.equal(player(t.s, wrong).alive, false); assert.equal(t.s.verdict.villain, false); t.host('next'); assert.equal(t.s.phase, 'night');
  t.night(); t.toTalk(); t.ready(); const next = t.good()[0]; t.vote(id => id === next ? t.good()[1] : next); t.host('next'); assert.equal(t.s.phase, 'night'); assert.equal(living(t.s).length, 3);
  t.night(); assert.equal(t.s.phase, 'morning'); t.host('next'); assert.equal(t.s.phase, 'reveal'); assert.equal(t.s.result.winner, 'villains');
});
test('several villains take one guest together, and cannot choose each other', () => {
  const t = new Table(9, { mode: 'classic' }); t.ready(); const [x, y] = t.bad(); t.refused(x, { do: 'night', room: t.s.rooms[0].id, person: y }, /own team/); assert.ok(!t.me(x).choices.includes(y)); t.night(); assert.equal(living(t.s).length, 8);
});
test('double taps, late taps and wrong moments change nothing', () => {
  const t = new Table(), id = t.good()[0]; t.act(id, { do: 'ready' }); t.refused(id, { do: 'ready' }, /already/); t.refused(id, { do: 'vote', person: t.good()[1] }, /already|not possible/); t.host('next'); const step = t.s.step;
  t.refused(id, { do: 'night', room: 'nowhere', person: t.good()[1] }, /room/); t.refused(id, { do: 'night', room: t.s.rooms[0].id, person: id }, /another/); t.refused('stranger', { do: 'ready' }, /next mystery/); t.refused(id, { do: 'share', note: 'n1' }, /during the discussion/); t.night();
  assert.throws(() => Game.act(t.s, t.ctx, id, { step, do: 'night', room: t.s.rooms[0].id, person: t.good()[1] }, t.now), /passed/);
  for (const odd of [{}, { do: null }, { do: 'compare', people: 'x' }, { do: 'constructor' }, { do: 'hint', hint: '__proto__' }]) assert.throws(() => t.act(id, odd), Game.MysteryError);
});
test('a ghost sends one true hint, never votes, and cannot name the culprit', () => {
  for (let seed = 1; seed < 40; seed++) { const t = new Table(5 + seed % 12, { mode: 'classic' }, seed); t.ready(); const ghost = t.night(); t.toTalk(); const hints = t.me(ghost).hints; assert.ok(hints.length >= 2);
    for (const p of living(t.s).filter(p => p.role === 'villain')) for (const h of hints) assert.ok(!(h.text.includes(p.name) && !/one of these three/.test(h.text)), h.text);
    t.act(ghost, { do: 'hint', hint: hints[0].id }); t.refused(ghost, { do: 'hint', hint: hints[1].id }, /already sent/); t.refused(ghost, { do: 'ready' }, /Ghosts/); t.host('next'); t.refused(ghost, { do: 'vote', person: t.good()[0] }, /Ghosts/); }
});
test('the investigator reads the watched mirror, gets a second chance in the wrong room, and the glass is passed on', () => {
  const t = new Table(6, { difficulty: 'medium' }), seer = t.s.players.find(p => p.role === 'investigator').id, spirit = t.bad()[0]; t.ready(); t.night(undefined, { [spirit]: 1 }); t.host('next'); assert.match(t.me(seer).notes.map(n => n.text).join(), /Your mirror in/); assert.equal(t.s.second, true); const two = [spirit, t.good().find(x => x !== seer)]; t.act(seer, { do: 'compare', people: two }); t.host('next'); assert.match(t.me(seer).notes.at(-1).text, /hand mirror.*one reflection/);
  const u = new Table(6, {}, 9), first = u.s.players.find(p => p.role === 'investigator').id; u.ready(); u.night(first); const heir = living(u.s).find(p => p.role === 'investigator'); assert.ok(heir && heir.id !== first); u.host('next'); assert.match(u.me(heir.id).notes.map(n => n.text).join(), /magnifying glass.*Your mirror in/s); assert.equal(u.s.players.find(p => p.id === heir.id).first, 'guest');
});
test('on Hard a fake card looks real on the TV, and one seal check exposes it', () => {
  const t = new Table(6, { difficulty: 'hard' }); t.ready(); t.night(); t.toTalk(); const spirit = t.bad()[0], fake = t.me(spirit).notes.find(n => n.forged); assert.ok(fake); t.act(spirit, { do: 'share', note: fake.id }); assert.ok(!/forged|fake/i.test(JSON.stringify(t.tv()))); const card = t.tv().board.at(-1), id = t.good()[0]; t.act(id, { do: 'check', card: card.id }); assert.match(t.me(id).notes.at(-1).text, /FALSE/); t.refused(id, { do: 'check', card: card.id }, /already used/);
  const easy = new Table(6, { difficulty: 'easy' }); easy.ready(); easy.night(); assert.ok(easy.s.players.every(p => !p.notes.some(n => n.forged)));
});
test('two shared clues a day, and sharing never shows a role', () => {
  const t = new Table(); t.ready(); t.night(); t.toTalk(); const id = t.good()[0], notes = t.me(id).notes; t.act(id, { do: 'share', note: notes[0].id }); t.refused(id, { do: 'share', note: notes[0].id }, /already sees this clue/); t.act(id, { do: 'share', note: notes[1].id }); if (notes[2]) t.refused(id, { do: 'share', note: notes[2].id }, /two clues/); assert.ok(!/nvestigator|Spirit|"role"/.test(JSON.stringify(t.tv().board)));
});
test('the clock: time-outs move on, pause holds, one more minute, and a host who was away', () => {
  const t = new Table(); while (t.s.phase !== 'discussion') { t.now = t.s.until; assert.ok(Game.tick(t.s, t.ctx, t.now)); } assert.equal(living(t.s).length, 5, 'the spirit acted although nobody tapped');
  const left = t.tv().left; t.host('extend'); assert.equal(t.tv().left, left + 60000); t.host('pause'); t.now += 1e6; assert.equal(Game.tick(t.s, t.ctx, t.now), false); t.refused(t.good()[0], { do: 'ready' }, /paused/); t.host('resume'); assert.equal(t.tv().left, left + 60000);
  const saved = JSON.parse(JSON.stringify(t.s)), at = t.now; Game.restore(saved, at, at + 600000); assert.equal(saved.until - (at + 600000), left + 60000);
  assert.throws(() => t.host('start'), /already started/); assert.throws(() => t.host('set', { mode: 'classic' }), /between/); t.host('stop'); assert.equal(t.s.phase, 'lobby'); assert.equal(t.s.players.length, 0);
});
test('someone who comes late watches, and plays the next mystery', () => {
  const t = new Table(); Game.seat(t.s, 'late', 'Late'); assert.equal(t.me('late').watching, true); t.refused('late', { do: 'ready' }, /next mystery/); t.host('stop'); t.host('start'); assert.ok(player(t.s, 'late'));
});
test('ten mysteries in a row use ten different scenarios', () => {
  const t = new Table(), seen = new Set([t.s.scenario]); for (let i = 0; i < 9; i++) { t.host('stop'); t.host('start'); seen.add(t.s.scenario); } assert.equal(seen.size, 10);
});
test('clues are whole sentences: no small letter after a full stop, no empty place', () => {
  for (let seed = 0; seed < 60; seed++) { const t = new Table(5 + seed % 16, { mode: 'classic', difficulty: ['easy', 'medium', 'hard'][seed % 3] }, seed); t.ready(); t.night(undefined, Object.fromEntries(t.s.players.map((p, i) => [p.id, i]))); t.host('next'); for (const f of [...t.s.facts.filter(f => f.text), ...t.s.players.flatMap(p => p.notes)]) assert.doesNotMatch(f.text, /[.!?] +[a-z]|^[a-z]|\{|undefined|  /, f.text); }
});
test('the big words, the vote count and the prizes are complete, and no prize tells how somebody voted', () => {
  for (const { id } of index) for (const kind of ['caught', 'innocent', 'tie', 'won']) { const list = stories[id].lines[kind]; assert.ok(list.length >= 2); for (const l of list) assert.ok(l.say && l.means); }
  for (const right of [true, false]) {
    const t = new Table(); t.ready(); t.night(); t.toTalk(); t.ready(); const spirit = t.bad()[0], wrong = t.good()[0], aim = right ? spirit : wrong, voters = living(t.s).length; t.vote(id => id === aim ? t.good().find(x => x !== id) : aim);
    const v = t.tv().verdict; assert.equal(v.id, aim); assert.deepEqual(v.tally.map(x => x.n).sort(), [1, voters - 1]); assert.ok(stories['silent-mirror'].lines[right ? 'caught' : 'innocent'].some(l => l.say === v.line.say)); assert.equal(t.tv().total, 20000);
    t.host('next'); const r = t.tv().result; assert.ok(r.line.say); assert.ok(r.awards.length >= 2 && r.awards.length <= 4); assert.equal(new Set(r.awards.map(a => a.id)).size, r.awards.length); assert.equal(r.awards[0].id, spirit); assert.equal(r.awards[0].title, 'Best Liar'); if (!right) assert.equal(r.awards[1].id, wrong);
    assert.doesNotMatch(JSON.stringify(r.awards), /voted (for|wrong|right)/);
  }
});
