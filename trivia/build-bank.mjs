#!/usr/bin/env node
// Builds the ten playable category files from reviewed source tables. Deterministic: same inputs, same bytes.
// Automated screening here is NOT factual verification; see `verification` on every question.
import {readFileSync, writeFileSync, mkdirSync} from 'node:fs';
import {createRequire} from 'node:module';
const require = createRequire(import.meta.url);
const {normalize, answerInPrompt} = require('../app/src/main/assets/scripts/cinema-rules.js');
const here = new URL('.', import.meta.url);
const read = p => readFileSync(new URL(p, here), 'utf8');
const lines = p => read(p).split('\n').filter(l => l.trim() && !l.startsWith('#'));
const OUT = new URL('../app/src/main/assets/trivia/', here);

export const CATEGORIES = [
  ['music', 'Songs, singers and lyrics'], ['characters', 'Characters and roles'],
  ['cast', 'Actors and actresses'], ['biography', 'Biography and career'],
  ['directors_producers', 'Directors and producers'], ['chronology', 'Release dates'],
  ['stories_scenes', 'Stories and scenes'], ['dialogues', 'Dialogues and iconic moments'],
  ['awards_boxoffice', 'Awards and box office'], ['filmmaking', 'Behind the scenes'],
];
// Also catches an answer hidden inside a longer word: Murugan in Pulimurugan.
export const hiddenInPrompt = (prompt, answer) => normalize(answer).length >= 4 && normalize(prompt).includes(normalize(answer));
const ALIAS = {stories: 'stories_scenes', awards: 'awards_boxoffice'};
const IND = {t: 'tollywood', b: 'bollywood', h: 'hollywood', k: 'kollywood', m: 'mollywood', s: 'sandalwood'};
const LANG = {tollywood: 'te', bollywood: 'hi', hollywood: 'en', kollywood: 'ta', mollywood: 'ml', sandalwood: 'kn'};
export const TODAY = '2026-12-23';

const hash = s => { let h = 0x811c9dc5; for (const c of Buffer.from(s)) { h ^= c; h = Math.imul(h, 0x01000193) >>> 0; } return h >>> 0; };
const order = (list, salt, key = x => x) => [...list].sort((a, b) => hash(salt + '|' + key(a)) - hash(salt + '|' + key(b)) || (key(a) < key(b) ? -1 : 1));
const uniq = a => [...new Set(a)];

// ---------- facts ----------
const films = lines('source/films.txt').map(l => {
  const [i, title, year, director, composer, cast, fame] = l.split('|');
  return {ind: IND[i], title, year: +year, director, composer, fame: +fame, cast: cast.split(';').filter(Boolean).map(c => {
    const female = c.startsWith('*'); const [actor, character] = c.replace(/^\*/, '').replace(/~$/, '').split('=');
    return {actor, character, female};
  })};
});
const byInd = ind => films.filter(f => f.ind === ind);
const label = f => `${f.title} (${f.year})`;

// Independent second source: the archived Wikidata-derived import. A title only corroborates when its director agrees,
// which stops remakes that share a title from being used as evidence.
const wd = {'appeared in': {}, directed: {}, wrote: {}, produced: {}};
const bulk = JSON.parse(read('archive/bulk-drafts-18000.json'));
for (const q of bulk) {
  let m = q.prompt.match(/^According to the imported credits, who (.+?) the film "(.*)"\?$/), role, film, person;
  if (m) [role, film, person] = [m[1], m[2], q.answer];
  else { m = q.prompt.match(/that (.*) (appeared in|directed|wrote|produced)\?$/); [person, role, film] = [m[1], m[2], q.answer]; }
  (wd[role][normalize(film)] ??= new Set()).add(person);
}
const PERSON = {'n t rama rao jr': 'jr ntr', 'm m keeravani': 'm m keeravaani', 'n t r jr': 'jr ntr', 'sandeep vanga': 'sandeep reddy vanga', 'gowtham tinnanuri': 'gowtam tinnanuri', 'kasinathuni viswanath': 'k viswanath',
  'kadiri venkata reddy': 'k v reddy', 'nikhil advani': 'nikkhil advani', 'sudha kongara prasad': 'sudha kongara', 's shankar': 'shankar', 'pawan wadeyar': 'pavan wadeyar', 'simple suni': 'suni', 'c m vijay': 'vijay'};
const pkey = p => PERSON[normalize(p)] || normalize(p);
const imported = (role, film, person) => [...(wd[role][normalize(film)] || [])].some(p => pkey(p) === pkey(person));
const sameFilm = f => imported('directed', f.title, f.director);
const WD_NOTE = 'archive/bulk-drafts-18000.json (Wikidata credit import)';

const verified = JSON.parse(read('source/verified-claims.json'));
const legacyUrl = {}; // unreviewed citations carried by the retired solo bank
const g = new Function(read('archive/solo-dialogues.js') + read('archive/solo-facts.js') + ';return {DIALOGUES,HARD_FACTS,FACTS,SONGS,MULTICLUE_QUESTIONS}')();
for (const f of g.FACTS) (legacyUrl[normalize(f.f) + '|' + f.t] ??= f.url);
const over = JSON.parse(read('source/legacy-overrides.json'));

// A question is `verified` only when every fact it depends on appears on a page listed in verified-claims.json.
const matchedClaims = new Set();
function proofFor(q) {
  const dir = verified.directors.find(d => d.films[q.movie] !== undefined);
  if (/^(film-director|director-film)$/.test(q.template) && dir) return dir;
  if (q.template === 'film-year' && dir && String(dir.films[q.movie]) === q.answer) return dir;
  if (q.template === 'film-year' && dir) throw Error(`Year for ${q.movie} disagrees with ${dir.source}`);
  if (q.template === 'film-composer') { const c = verified.composers.find(c => c.films.includes(q.movie)); if (c && c.person !== q.answer) throw Error('Composer conflict: ' + q.movie); return c; }
  if (q.template === 'character-actor' || q.template === 'actor-character') return verified.cast.find(c => c.film === q.movie && Object.entries(c.roles).some(([a, r]) => (a === q.answer && q.question.includes(r)) || (r === q.answer && q.question.includes(a))));
  const hit = verified.questions.find(v => v.answer === q.answer && q.question.includes(v.contains)); if (hit) matchedClaims.add(hit); return hit;
}
// ---------- question assembly ----------
const questions = [], rejected = [], usedIds = new Map(), usedAnswers = new Set();
const ledger = {retained: 0, corrected: 0, removed: 0, superseded: 0, duplicate: 0, details: []};
function add(q) {
  const options = uniq([q.answer, ...q.distractors]).slice(0, 4);
  const keys = options.map(normalize);
  const why = options.length !== 4 || new Set(keys).size !== 4 || keys.some(k => !k) ? 'needs four distinct options'
    : answerInPrompt(q.question, q.answer) || hiddenInPrompt(q.question, q.answer) ? 'prompt reveals the answer'
    : keys.some((k, i) => i && keys[0].length > 3 && (k.includes(keys[0]) && k.split(' ').length - keys[0].split(' ').length < 2 && /\d/.test(k) === false)) ? 'option overlaps the answer' : '';
  if (why) { rejected.push({category: q.category, question: q.question, answer: q.answer, reason: why}); return null; }
  const id = q.category.slice(0, 3) + '-' + hash(q.category + '|' + normalize(q.question) + '|' + keys[0] + (q.salt || '')).toString(16).padStart(8, '0');
  if (usedIds.has(id)) { rejected.push({category: q.category, question: q.question, answer: q.answer, reason: 'duplicate'}); return null; }
  const semantic = q.template + '|' + (q.topics || []).map(normalize).sort().join('+') + '|' + keys[0];
  if (q.template !== 'editorial' && usedAnswers.has(semantic)) { rejected.push({category: q.category, question: q.question, answer: q.answer, reason: 'semantic duplicate'}); return null; }
  usedAnswers.add(semantic);
  const claim = proofFor(q);
  const row = {id, category: q.category, industry: q.industry, language: LANG[q.industry], difficulty: q.difficulty,
    ...(q.movie ? {movie: q.movie} : {}), question: q.question, options: order(options, id), answer: q.answer,
    explanation: q.explanation || `Correct answer: ${q.answer}.`,
    sources: claim ? [claim.source] : (q.sources || []), verification: claim ? 'verified' : (q.verification || 'unverified'),
    ...(claim ? {verifiedOn: claim.date} : {}),
    topics: uniq([...(q.movie ? [q.movie] : []), ...(q.topics || [])].map(normalize).filter(Boolean)), template: q.template};
  usedIds.set(id, row); questions.push(row); return row;
}
const near = (f, list, n) => order(list, f.title).sort((a, b) => Math.abs(a.year - f.year) - Math.abs(b.year - f.year)).slice(0, n);
const level = (fame, shift = 0) => ['easy', 'medium', 'hard'][Math.max(0, Math.min(2, fame - 1 + shift))];
const evidence = (ok, url) => ok ? {verification: 'corroborated', sources: uniq([url, WD_NOTE].filter(Boolean))} : url ? {verification: 'source-linked', sources: [url]} : {verification: 'unverified'};

const people = {}; // actor -> {ind counts, gender}
for (const f of films) for (const c of f.cast) { const p = people[c.actor] ??= {female: c.female, films: []}; p.films.push(f); }
const extra = Object.fromEntries(lines('source/extra-credits.txt').map(l => { const f = films.filter(x => l.startsWith(x.title + ': ')).sort((a, b) => b.title.length - a.title.length)[0];
  if (!f) throw Error('Unknown film in extra-credits: ' + l); return [f.title, l.slice(f.title.length + 2).split(', ')]; }));
const appears = (actor, f) => f.cast.some(c => c.actor === actor) || (extra[f.title] || []).includes(actor) || imported('appeared in', f.title, actor);

for (const f of films) {
  const peers = byInd(f.ind).filter(x => x !== f), linked = t => legacyUrl[normalize(f.title) + '|' + t];
  // directors
  const dirs = uniq(near(f, peers, 24).map(x => x.director)).filter(d => d !== f.director && !f.director.includes(d) && !d.includes(f.director));
  if (f.ind !== 'hollywood' || !/ and /.test(f.director))
    add({category: 'directors_producers', template: 'film-director', industry: f.ind, movie: f.title, difficulty: level(f.fame, hash(f.title) % 3 === 0 ? 1 : 0),
      question: `Who directed ${label(f)}?`, answer: f.director, distractors: dirs.slice(0, 3), topics: [f.title],
      explanation: `${f.director} directed ${f.title}.`, ...evidence(sameFilm(f), linked('director'))});
  const others = near(f, peers.filter(x => x.director !== f.director && !imported('directed', x.title, f.director) && !f.title.includes(x.title) && !x.title.includes(f.title)), 9);
  add({category: 'directors_producers', template: 'director-film', industry: f.ind, movie: f.title, difficulty: level(f.fame, hash('d' + f.title) % 2),
    question: `Which of these films was directed by ${f.director}?`, answer: f.title, salt: f.title, distractors: order(others, f.title, x => x.title).slice(0, 3).map(x => x.title),
    topics: [f.title], explanation: `${f.director} directed ${f.title} (${f.year}).`, ...evidence(sameFilm(f), linked('director'))});
  // producers: imported credit, used only when the director confirms it is the same film
  const prod = sameFilm(f) ? [...(wd.produced[normalize(f.title)] || [])].filter(p => !/^Q\d+$/.test(p) && p.split(' ').length > 1 && !/movies|films|pictures|studio|entertain|production|creation|media|company|international|bros/i.test(p) && pkey(p) !== pkey(f.director)) : [];
  if (prod.length === 1) {
    const pool = uniq(peers.filter(sameFilm).flatMap(x => [...(wd.produced[normalize(x.title)] || [])])).filter(p => p.split(' ').length > 1 && !/movies|films|pictures|studio|entertain|production|creation|media|company|international|bros/i.test(p) && !prod.includes(p) && pkey(p) !== pkey(f.director));
    add({category: 'directors_producers', template: 'film-producer', industry: f.ind, movie: f.title, difficulty: 'hard', question: `Who is credited as a producer of ${label(f)}?`,
      answer: prod[0], distractors: order(pool, f.title).slice(0, 3), topics: [f.title], explanation: `${prod[0]} is credited as a producer of ${f.title}.`, verification: 'imported', sources: [WD_NOTE]});
  }
  // composers
  if (f.composer && f.composer !== f.director) {
    const comps = uniq(near(f, peers.filter(x => x.composer), 24).map(x => x.composer)).filter(c => c !== f.composer && !c.includes(f.composer) && !f.composer.includes(c));
    add({category: 'music', template: 'film-composer', industry: f.ind, movie: f.title, difficulty: level(f.fame, 1), question: `Who composed the music for ${label(f)}?`,
      answer: f.composer, distractors: comps.slice(0, 3), topics: [f.title], explanation: `${f.composer} composed the music for ${f.title}.`});
  }
  // cast and characters
  for (const c of f.cast.filter(c => c.character)) {
    const {actor, character, female} = c, role = linked('role');
    const proof = evidence(false, role && g.FACTS.some(x => x.t === 'role' && x.f === f.title && x.p === actor) ? role : '');
    const mates = Object.entries(people).filter(([n, p]) => n !== actor && p.female === female && p.films.some(x => x.ind === f.ind) && !appears(n, f))
      .sort((a, b) => Math.min(...a[1].films.map(x => Math.abs(x.year - f.year))) - Math.min(...b[1].films.map(x => Math.abs(x.year - f.year))) || b[1].films.length - a[1].films.length).slice(0, 8).map(x => x[0]);
    add({category: 'cast', template: 'character-actor', industry: f.ind, movie: f.title, difficulty: level(f.fame, people[actor].films.length > 1 ? 0 : 1),
      question: `Who played ${character} in ${label(f)}?`, answer: actor, distractors: order(mates, f.title + character).slice(0, 3), topics: [f.title], explanation: `${actor} played ${character} in ${f.title}.`, ...proof});
    // Prefer other roles by the same performer, then same-gender roles from the same industry and era.
    const own = uniq(films.filter(x => x !== f).flatMap(x => x.cast.filter(y => y.actor === actor && y.character).map(y => y.character)));
    const alike = uniq(near(f, peers, 20).flatMap(x => x.cast.filter(y => y.female === female && y.character && y.actor !== actor).map(y => y.character)));
    const clash = x => normalize(x) === normalize(character) || normalize(x).includes(normalize(character)) || normalize(character).includes(normalize(x)) || answerInPrompt(f.title, x);
    const picks = [...order(own.filter(x => !clash(x)), f.title).slice(0, 3), ...order(alike.filter(x => !clash(x)), f.title + actor)];
    add({category: 'characters', template: 'actor-character', industry: f.ind, movie: f.title, difficulty: level(f.fame, own.length >= 3 ? 1 : hash(character + f.title) % 2),
      question: `Which character did ${actor} play in ${label(f)}?`, answer: character, distractors: picks, topics: [f.title], explanation: `${actor} played ${character} in ${f.title}.`, ...proof});
  }
  if (f.cast.length >= 2) {
    const [a, b] = f.cast; const away = near(f, peers.filter(x => !appears(a.actor, x) && !appears(b.actor, x)), 9);
    const also = films.filter(x => appears(a.actor, x) && appears(b.actor, x));
    if (also.length === 1) add({category: 'cast', template: 'pair-film', industry: f.ind, movie: f.title, difficulty: level(f.fame), question: `Which film features both ${a.actor} and ${b.actor}?`,
      answer: f.title, distractors: order(away, f.title, x => x.title).slice(0, 3).map(x => x.title), topics: [f.title], explanation: `${a.actor} and ${b.actor} both appear in ${f.title} (${f.year}).`,
      ...evidence(imported('appeared in', f.title, a.actor) && imported('appeared in', f.title, b.actor) && sameFilm(f))});
  }
}
// one hard cast question per performer: the link between two films
for (const [actor, p] of Object.entries(people)) {
  const ind = Object.entries(p.films.reduce((o, f) => (o[f.ind] = (o[f.ind] || 0) + 1, o), {})).sort((a, b) => b[1] - a[1])[0];
  if (ind[1] < 2) continue;
  const [x, y] = order(p.films.filter(f => f.ind === ind[0]), actor, f => f.title);
  const rivals = Object.entries(people).filter(([n, o]) => n !== actor && o.female === p.female && o.films.length >= 2 && o.films.some(f => f.ind === ind[0]) && !(appears(n, x) && appears(n, y)));
  const pick = order(rivals.map(r => r[0]), actor).sort((m, n) => Number(appears(n, x) || appears(n, y)) - Number(appears(m, x) || appears(m, y))).slice(0, 3);
  add({category: 'cast', template: 'linking-performer', industry: ind[0], movie: x.title, difficulty: 'hard', question: `Which ${p.female ? 'actress' : 'actor'} appears in both ${x.title} and ${y.title}?`,
    answer: actor, distractors: pick, topics: [x.title, y.title], explanation: `${actor} appears in ${x.title} (${x.year}) and ${y.title} (${y.year}).`});
}
// ---------- songs carried over from the previous bank, checked and corrected ----------
const RENAME = {'Ram-Leela': 'Goliyon Ki Raasleela Ram-Leela', "'96": '96', 'Khamoshi': 'Khamoshi: The Musical'};
const songs = [];
for (const s of g.SONGS) {
  const o = over.songs[s.s];
  if (o?.drop) { ledger.removed++; ledger.details.push({bank: 'solo songs', item: s.s, action: 'removed', reason: o.reason}); continue; }
  if (o?.film) { ledger.corrected++; ledger.details.push({bank: 'solo songs', item: s.s, action: 'corrected', reason: o.reason}); }
  else ledger.retained++;
  songs.push({ind: IND[s.i[0]], film: RENAME[o?.film || s.f] || o?.film || s.f, song: s.s});
}
for (const s of songs) {
  const peers = songs.filter(x => x.ind === s.ind && x.film !== s.film), f = films.find(x => x.title === s.film && x.ind === s.ind);
  const dual = songs.some(x => x !== s && normalize(x.song) === normalize(s.song));
  if (dual) { rejected.push({category: 'music', question: s.song, answer: s.film, reason: 'song title belongs to more than one film'}); continue; }
  const filmPool = uniq([...(f ? near(f, byInd(s.ind).filter(x => x !== f), 8).map(x => x.title) : []), ...peers.map(x => x.film)]).filter(t => !normalize(t).includes(normalize(s.film)) && !normalize(s.film).includes(normalize(t)));
  const nth = songs.filter(x => x.film === s.film).indexOf(s);
  if (nth % 2 === 0) add({category: 'music', template: 'song-film', industry: s.ind, movie: s.film, difficulty: nth === 0 ? 'easy' : 'medium', question: `Which movie features the song “${s.song}”?`,
    answer: s.film, distractors: order(filmPool.slice(0, 8), s.song).slice(0, 3), topics: [s.film], explanation: `“${s.song}” is from ${s.film}.`});
  else add({category: 'music', template: 'film-song', industry: s.ind, movie: s.film, difficulty: nth === 1 ? 'medium' : 'hard', question: `Which of these songs is from ${s.film}?`,
    answer: s.song, salt: s.song, distractors: order(uniq(peers.map(x => x.song)), s.song).slice(0, 3), topics: [s.film], explanation: `“${s.song}” is from ${s.film}.`});
}
// ---------- chronology ----------
const NO_DATE = new Set(['Thithi', 'Visaranai', 'Queen', 'Memento', 'Following', 'Ee.Ma.Yau.', '2018', 'Vanaprastham', 'Sankarabharanam', 'Kalki 2898 AD', 'Simple Agi Ondh Love Story']);
for (const f of films.filter(f => !NO_DATE.has(f.title))) {
  const url = legacyUrl[normalize(f.title) + '|year'], h = hash('y' + f.title), proof = evidence(false, url);
  const low = -(h % 4), years = [0, 1, 2, 3].map(k => f.year + low + k), last = +TODAY.slice(0, 4);
  while (years.at(-1) > last) years.unshift(years.shift(), 0), years.splice(0, years.length, ...years.filter(Boolean).map(y => y - 1).slice(0, 4));
  if (years.includes(f.year)) add({category: 'chronology', template: 'film-year', industry: f.ind, movie: f.title, difficulty: level(f.fame, h % 5 === 0 ? 1 : f.year < 1995 ? 1 : 0), question: `In which year was ${f.title} released?`,
    answer: String(f.year), distractors: years.filter(y => y !== f.year).map(String), topics: [f.title], explanation: `${f.title} was released in ${f.year}.`, ...proof});
  // Four films, all different years, inside a six-year window. The subject is alternately the earliest and the latest.
  const first = h % 2 === 0, window = order(byInd(f.ind).filter(x => x !== f && !NO_DATE.has(x.title) && (first ? x.year - f.year >= 1 && x.year - f.year <= 6 : f.year - x.year >= 1 && f.year - x.year <= 6)), f.title, x => x.title);
  const chosen = []; for (const x of window) if (!chosen.some(c => c.year === x.year)) chosen.push(x);
  if (chosen.length >= 3) { const set = chosen.slice(0, 3), gap = Math.min(...set.map(x => Math.abs(x.year - f.year)));
    add({category: 'chronology', template: first ? 'earliest' : 'latest', industry: f.ind, movie: f.title, difficulty: gap >= 3 ? 'easy' : gap === 2 || (f.fame === 1 && f.year > 2005) ? 'medium' : 'hard', salt: f.title,
      question: first ? 'Which of these films was released first?' : 'Which of these films was released most recently?', answer: f.title, distractors: set.map(x => x.title), topics: [f.title],
      explanation: [f, ...set].sort((a, b) => a.year - b.year).map(x => `${x.title} (${x.year})`).join(' · '), ...proof}); }
}
// Who a biography question is about: names in the prompt, plus the answer when the answer is itself a person.
const NOT_PEOPLE = /National Film Award|Miss World|United States|Star Wars|Bigg Boss|Hindi|Telugu|^(Which|What|Who|In|For|On)$/;
function subjects(question, answer) {
  const named = question.replace(/^(Which|What|Who|In|For|On)\b/, '').replace(/['’]s\b/g, '').match(/[A-Z][\w.]*(?:[ -][A-Z][\w.]*)*/g) || [];
  const asksForPerson = /^(Which (actor|actress|director)|Who )/.test(question);
  return uniq([...named.filter(n => !NOT_PEOPLE.test(n)), ...(asksForPerson ? [answer] : [])]);
}
// ---------- hand-written questions ----------
for (const l of lines('source/curated.txt')) {
  const [cat, i, difficulty, movie, question, answer, ...distractors] = l.split('|'), category = ALIAS[cat] || cat;
  add({category, template: 'editorial', industry: IND[i], movie, difficulty, question, answer, distractors, topics: category === 'biography' ? subjects(question, answer) : []});
}
// ---------- editorial rows carried over from the LAN bank ----------
const covered = new Set(questions.map(q => normalize(q.answer) + '|' + q.category));
const has = (cat, answer, movie) => questions.some(q => q.category === cat && normalize(q.answer) === normalize(answer) && (!movie || q.question.includes(movie)));
for (const r of JSON.parse(read('archive/lan-bank-846.json'))) {
  const text = r.question, answer = r.options[r.correct];
  if (!r.source || r.source === 'derived-from-existing-bank') { if (r.type !== 'scene' || !r.source) { ledger.superseded++; continue; } }
  const o = over.lan[text];
  if (o?.drop) { ledger.removed++; ledger.details.push({bank: 'LAN', item: text, action: 'removed', reason: o.reason}); continue; }
  const cat = r.type === 'scene' ? 'stories_scenes' : r.type === 'awards' || /Academy Award|National Film Award/.test(text) ? 'awards_boxoffice'
    : r.type === 'family' || r.type === 'birthplace' ? 'biography' : /compos|music/.test(text) ? 'music' : /cinematographer|edited|designer|novel/.test(text) ? 'filmmaking' : 'directors_producers';
  const quoted = text.replace(/^(Who directed|Who composed the (?:music|score|background score) for|Which director made)( the)?( \w+)?( film)? /, '').replace(/ ?\(?\d{4}\)?\??$|\?$/g, '');
  let q = (o?.question || text).replace('who or what won', 'who won').replace(/ \((\d{4})\)\?/, ' ($1)?');
  if (questions.some(x => normalize(x.answer) === normalize(answer) && x.category === cat && (normalize(x.question).includes(normalize(quoted)) || (x.movie && normalize(text).includes(normalize(x.movie)) && cat !== 'awards_boxoffice'))) ||
      (cat === 'stories_scenes' && has(cat, answer))) { ledger.duplicate++; continue; }
  const who = text.match(/(?:actor|actress|director|of) ([A-Z][\w.]*(?: [A-Z][\w.]*)+)/)?.[1];
  const row = add({category: cat, template: 'editorial', industry: r.industry, difficulty: r.difficulty === 'expert' ? 'hard' : r.type === 'family' ? 'medium' : r.difficulty,
    movie: cat === 'biography' || r.type === 'awards' && !/film won/.test(text) ? '' : films.find(f => f.title === answer || text.includes(f.title))?.title || (/^(Which|A |An |Red|Three)/.test(text) && !/^Which (director|cinem|actor|actress|Kannada|Telugu|film(maker|'s))/.test(text) ? answer : ''),
    question: q, answer, distractors: r.options.filter(x => x !== answer), topics: cat === 'biography' ? subjects(q, answer) : [who || ''], ...evidence(false, /^https/.test(r.source) ? r.source : '')});
  if (!row) { ledger.duplicate++; continue; }
  if (o || q !== text) { ledger.corrected++; ledger.details.push({bank: 'LAN', item: text, action: 'corrected', reason: o?.reason || "Replaced 'who or what' wording."}); } else ledger.retained++;
}
for (const h of g.HARD_FACTS) {
  if (over.hard[h.q]?.drop) { ledger.removed++; ledger.details.push({bank: 'solo hard facts', item: h.q, action: 'removed', reason: over.hard[h.q].reason}); continue; }
  const cat = h.category === 'award' ? 'awards_boxoffice' : h.category === 'director' ? 'directors_producers' : 'biography';
  if (cat === 'directors_producers' || cat === 'awards_boxoffice' && has(cat, h.correct)) { ledger.duplicate++; continue; }
  const who = h.q.match(/(?:actor |was )(?:actor )?([A-Z].*?) (?:married|born)/)?.[1] || '';
  const ok = add({category: cat, template: h.category === 'award' ? 'editorial' : h.category, industry: IND[h.i[0]], difficulty: h.category === 'spouse' ? 'medium' : 'hard', question: (over.hard[h.q]?.question || h.q).replace('Who is actor', 'Who is').replace('was actor ', 'was '), answer: h.correct,
    distractors: h.options.filter(x => x !== h.correct), topics: [who]});
  if (ok && over.hard[h.q]) { ledger.corrected++; ledger.details.push({bank: 'solo hard facts', item: h.q, action: 'corrected', reason: over.hard[h.q].reason}); } else ok ? ledger.retained++ : ledger.duplicate++;
}
ledger.superseded += g.FACTS.length + g.MULTICLUE_QUESTIONS.length + JSON.parse(read('archive/solo-timeline.json')).length + g.DIALOGUES.length;

for (const v of verified.questions) if (!matchedClaims.has(v)) console.warn('Verified claim matches no question:', v.contains, '=', v.answer);
// ---------- output ----------
mkdirSync(new URL('categories/', OUT), {recursive: true});
const manifest = {schema: 1, bankVersion: TODAY, roundSize: 10, difficultyTarget: {easy: 3, medium: 4, hard: 3}, categories: []};
const tally = (list, key) => list.reduce((o, q) => (o[q[key]] = (o[q[key]] || 0) + 1, o), {});
const report = {generated: TODAY, before: {bulkDrafts: bulk.length, bulkDraftsPlayable: 0, lanRows: 846, soloStoredRows: g.FACTS.length + g.SONGS.length + g.HARD_FACTS.length + g.MULTICLUE_QUESTIONS.length + g.DIALOGUES.length + 600},
  after: questions.length, perCategory: {}, verification: tally(questions, 'verification'), ledger, quarantinedBulkDrafts: bulk.length, rejectedDuringBuild: rejected.length, target: 1800};
for (const [id, name] of CATEGORIES) {
  const rows = questions.filter(q => q.category === id).sort((a, b) => a.id < b.id ? -1 : 1);
  writeFileSync(new URL(`categories/${id}.json`, OUT), '[\n' + rows.map(r => JSON.stringify(r)).join(',\n') + '\n]\n');
  manifest.categories.push({id, name, file: `categories/${id}.json`, count: rows.length});
  report.perCategory[id] = {count: rows.length, shortfall: Math.max(0, 1800 - rows.length), difficulty: tally(rows, 'difficulty'), industry: tally(rows, 'industry'), verification: tally(rows, 'verification')};
}
writeFileSync(new URL('manifest.json', OUT), JSON.stringify(manifest, null, 1) + '\n');
mkdirSync(new URL('reports/', here), {recursive: true});
writeFileSync(new URL('reports/bank-report.json', here), JSON.stringify(report, null, 1) + '\n');
writeFileSync(new URL('reports/rejected.json', here), JSON.stringify(rejected, null, 1) + '\n');
console.log(questions.length, JSON.stringify(report.verification), JSON.stringify(Object.fromEntries(Object.entries(report.perCategory).map(([k, v]) => [k, [v.count, v.difficulty, v.industry]])), null, 0), ledger.retained, ledger.corrected, ledger.removed, ledger.duplicate, ledger.superseded, 'rejected', JSON.stringify(tally(rejected, 'reason')));
