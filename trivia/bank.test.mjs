import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync, existsSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
import {createRequire} from 'node:module';
import {readBundle, loadBank, selector} from './bank.mjs';
const {normalize, answerInPrompt} = createRequire(import.meta.url)('../app/src/main/assets/scripts/cinema-rules.js');
const bundle = readBundle(), all = Object.values(bundle.categories).flat(), bank = loadBank();
const INDUSTRIES = {tollywood: 'te', bollywood: 'hi', hollywood: 'en', kollywood: 'ta', mollywood: 'ml', sandalwood: 'kn'};

test('manifest lists ten categories with true counts and every question has the required fields', () => {
  assert.equal(bundle.manifest.categories.length, 10);
  for (const c of bundle.manifest.categories) assert.equal(bundle.categories[c.id].length, c.count, c.id);
  const ids = new Set();
  for (const q of all) {
    assert.ok(q.id && !ids.has(q.id), 'duplicate id ' + q.id); ids.add(q.id);
    assert.equal(q.language, INDUSTRIES[q.industry], q.id);
    assert.ok(['easy', 'medium', 'hard'].includes(q.difficulty), q.id);
    assert.ok(['verified', 'corroborated', 'source-linked', 'imported', 'unverified'].includes(q.verification), q.id);
    assert.ok(q.topics.length || !q.movie, q.id);
    if (['verified', 'corroborated', 'source-linked', 'imported'].includes(q.verification)) assert.ok(q.sources.length, q.id + ' needs a source');
    if (q.verification === 'verified') assert.match(q.verifiedOn, /^\d{4}-\d\d-\d\d$/);
    assert.ok(selector.playable(q), q.id + ' ' + q.question);
  }
});
test('no question reveals its answer, repeats another, or uses retired import wording', () => {
  const seen = new Set();
  for (const q of all) {
    assert.ok(!answerInPrompt(q.question, q.answer), q.question);
    assert.ok(normalize(q.answer).length < 4 || !normalize(q.question).includes(normalize(q.answer)), 'the question gives the answer away: ' + q.question);
    assert.doesNotMatch(q.question, /imported (credits|records)|who or what/i);
    assert.ok(!q.options.some(o => /^Q\d+$|all of the above|none of/i.test(o)), q.question);
    const key = normalize(q.question) + '|' + normalize(q.answer);
    assert.ok(!seen.has(key), 'repeated: ' + q.question); seen.add(key);
  }
});
test('correct answers are not given away by length', () => {
  const longest = all.filter(q => q.options.every(o => o === q.answer || o.length < q.answer.length)).length / all.length;
  assert.ok(longest > 0.12 && longest < 0.3, 'share of uniquely longest correct answers: ' + longest);
});
test('actor options match the gender asked for and exclude people who appear in the film', () => {
  const female = new Set(), male = new Set(), films = {};
  for (const line of readFileSync(new URL('source/films.txt', import.meta.url), 'utf8').split('\n')) {
    if (!line || line[0] === '#') continue; const p = line.split('|');
    for (const c of p[5].split(';').filter(Boolean)) { const n = c.replace(/^\*/, '').split(/[=~]/)[0]; (c[0] === '*' ? female : male).add(n); (films[p[1]] ??= new Set()).add(n); }
  }
  for (const line of readFileSync(new URL('source/extra-credits.txt', import.meta.url), 'utf8').split('\n')) {
    const f = Object.keys(films).filter(t => line.startsWith(t + ': ')).sort((a, b) => b.length - a.length)[0];
    if (f) line.slice(f.length + 2).split(', ').forEach(n => films[f].add(n));
  }
  for (const q of bundle.categories.cast.filter(q => q.template === 'character-actor')) {
    const group = female.has(q.answer) ? female : male;
    for (const o of q.options) { assert.ok(group.has(o), q.question + ' ' + o); if (o !== q.answer) assert.ok(!films[q.movie].has(o), q.question + ' also has ' + o); }
  }
  for (const q of bundle.categories.cast.filter(q => q.template === 'linking-performer')) {
    const pair = q.question.match(/in both (.*)\?$/)[1];
    const [a, b] = Object.keys(films).flatMap(x => Object.keys(films).filter(y => x + ' and ' + y === pair).map(y => [x, y]))[0];
    for (const o of q.options) if (o !== q.answer) assert.ok(!(films[a].has(o) && films[b].has(o)), q.question + ' ' + o);
  }
});
test('chronology comparisons have one right answer and close dates', () => {
  for (const q of bundle.categories.chronology.filter(q => q.template !== 'film-year')) {
    const years = q.explanation.split(' · ').map(s => [s.replace(/ \(\d{4}\)$/, ''), +s.match(/\((\d{4})\)$/)[1]]);
    const values = years.map(y => y[1]);
    assert.equal(new Set(values).size, 4, q.id); assert.ok(Math.max(...values) - Math.min(...values) <= 6, q.id);
    const want = q.template === 'earliest' ? Math.min(...values) : Math.max(...values);
    assert.equal(years.find(y => y[1] === want)[0], q.answer, q.id);
  }
});
test('the reported Geetha Govindam question uses comparable characters', () => {
  const q = all.find(q => q.category === 'characters' && q.movie === 'Geetha Govindam' && q.question.includes('Rashmika'));
  assert.equal(q.answer, 'Geetha'); assert.deepEqual([...q.options].sort(), ['Aaradhya', 'Geetha', 'Lilly', 'Srivalli']);
});
test('every industry has questions in every category', () => {
  for (const i of Object.keys(INDUSTRIES)) for (const c of bundle.manifest.categories) assert.ok(bundle.categories[c.id].filter(q => q.industry === i).length >= 9, i + ' ' + c.id);
});
test('category files are generated from source tables without manual edits', () => {
  const before = bundle.manifest.categories.map(c => readFileSync(new URL('../app/src/main/assets/trivia/' + c.file, import.meta.url), 'utf8'));
  execFileSync('node', [new URL('build-bank.mjs', import.meta.url).pathname], {stdio: 'ignore'});
  assert.deepEqual(bundle.manifest.categories.map(c => readFileSync(new URL('../app/src/main/assets/trivia/' + c.file, import.meta.url), 'utf8')), before);
});
test('retired banks are archived in full and are not packaged', () => {
  assert.equal(JSON.parse(readFileSync(new URL('archive/bulk-drafts-18000.json', import.meta.url))).length, 18000);
  assert.equal(JSON.parse(readFileSync(new URL('archive/lan-bank-846.json', import.meta.url))).length, 846);
  for (const f of ['data/trivia-beta-18000.json', 'data/trivia-lan-bank.json', 'scripts/trivia/facts.js']) assert.ok(!existsSync(new URL('../app/src/main/assets/' + f, import.meta.url)), f);
});
test('a category update needs no engine change', () => {
  const extra = structuredClone(bundle); extra.categories.music = [{...extra.categories.music[0], id: 'mus-new'}];
  const round = selector.selectRound(selector.createBank(extra), {industry: 'all', difficulty: 'balanced', seed: 3});
  assert.ok(round.ok && round.questions.some(q => q.id === 'mus-new'));
});
test('an empty category is reported and never replaced', () => {
  const cut = structuredClone(bundle); cut.categories.dialogues = cut.categories.dialogues.filter(q => q.industry !== 'mollywood');
  const round = selector.selectRound(selector.createBank(cut), {industry: 'mollywood', difficulty: 'balanced', seed: 3});
  assert.deepEqual([round.ok, round.missing, round.questions], [false, ['Dialogues and iconic moments'], []]);
});
test('a full category cycle is played before any question repeats, including after a restart', () => {
  const pool = bank.pools.dialogues.filter(q => q.industry === 'mollywood').length; let history; const played = [];
  for (let r = 0; r < pool; r++) {
    const s = selector.selectRound(bank, {industry: 'mollywood', difficulty: 'balanced', seed: r, history});
    played.push(s.questions.find(q => q.category === 'dialogues').id); history = JSON.parse(JSON.stringify(s.history));
  }
  assert.ok(new Set(played).size >= pool - 1, `${new Set(played).size} of ${pool}`);
});
test('no question returns within the next three rounds, even as small pools restart', () => {
  let history; const last = {};
  for (let r = 0; r < 300; r++) {
    const s = selector.selectRound(bank, {industry: 'sandalwood', difficulty: 'balanced', seed: r * 31, history}); history = s.history;
    for (const q of s.questions) { assert.ok(last[q.id] === undefined || r - last[q.id] > 3, `${q.question} after ${r - last[q.id]} rounds`); last[q.id] = r; }
  }
});
