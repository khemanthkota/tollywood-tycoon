#!/usr/bin/env node
// Plays shipped rounds and measures them. Usage: node trivia/simulate.mjs [rounds]
import {writeFileSync} from 'node:fs';
import {loadBank, selector} from './bank.mjs';
const total = +(process.argv[2] || 14000), bank = loadBank(), filters = ['all', 'tollywood', 'bollywood', 'hollywood', 'kollywood', 'mollywood', 'sandalwood'];
const per = Math.ceil(total / filters.length), out = {rounds: 0, questions: 0, violations: {size: 0, category: 0, industry: 0, movieOrPerson: 0, similarPairs: 0, options: 0}, relaxedRounds: 0,
  exactDifficultyMix: 0, withinOneSwap: 0, positions: [0, 0, 0, 0], categoryFirst: {}, filters: {}};
const times = [];
for (const industry of filters) {
  let history = {seen: [], recent: []}; const last = {}, gaps = [], plays = {}; let exact = 0, within = 0; const repeatFrom = {};
  for (let r = 0; r < per; r++) {
    const t = performance.now(), s = selector.selectRound(bank, {industry, difficulty: 'balanced', seed: (r * 2654435761 + industry.length * 97) | 0, history}); times.push(performance.now() - t);
    history = JSON.parse(JSON.stringify(s.history)); // same round trip as an app restart
    out.rounds++; out.questions += s.questions.length;
    if (s.questions.length !== 10) out.violations.size++;
    if (new Set(s.questions.map(q => q.category)).size !== 10) out.violations.category++;
    if (industry !== 'all' && s.questions.some(q => q.industry !== industry)) out.violations.industry++;
    const topics = s.questions.flatMap(q => [...new Set(q.topics)]); if (new Set(topics).size !== topics.length) out.violations.movieOrPerson++;
    for (let i = 0; i < 10; i++) for (let j = 0; j < i; j++) if (selector.conflicts(s.questions[i], s.questions[j])) out.violations.similarPairs++;
    for (const q of s.questions) { if (q.options.length !== 4 || q.options[q.correct] !== q.answer || q.answer !== bank.byId[q.id].answer) out.violations.options++; out.positions[q.correct]++; }
    const mix = ['easy', 'medium', 'hard'].map(d => s.questions.filter(q => q.difficulty === d).length).join('/'); const n = mix.split('/').map(Number); if (Math.abs(n[0] - 3) + Math.abs(n[1] - 4) + Math.abs(n[2] - 3) <= 2) out.withinOneSwap++; if (mix === '3/4/3') { exact++; out.exactDifficultyMix++; }
    out.categoryFirst[s.questions[0].category] = (out.categoryFirst[s.questions[0].category] || 0) + 1;
    if (s.relaxed) out.relaxedRounds++;
    for (const q of s.questions) { if (last[q.id] !== undefined) { gaps.push(r - last[q.id]); repeatFrom[q.category] ??= r + 1; } last[q.id] = r; plays[q.id] = (plays[q.id] || 0) + 1; }
  }
  gaps.sort((a, b) => a - b);
  out.filters[industry] = {rounds: per, exactMixPct: +(100 * exact / per).toFixed(1), distinctQuestionsUsed: Object.keys(plays).length, poolSize: Object.values(bank.pools).flat().filter(q => industry === 'all' || q.industry === industry).length,
    firstRepeatRound: Math.min(...Object.values(repeatFrom)), firstRepeatByCategory: repeatFrom, shortestGapRounds: gaps[0], medianGapRounds: gaps[gaps.length >> 1]};
}
times.sort((a, b) => a - b); out.selectionMs = {median: +times[times.length >> 1].toFixed(2), p99: +times[Math.floor(times.length * .99)].toFixed(2)};
writeFileSync(new URL('reports/simulation.json', import.meta.url), JSON.stringify(out, null, 1) + '\n');
console.log(JSON.stringify(out, null, 1));
if (Object.values(out.violations).some(Boolean) || Object.values(out.filters).some(f => f.shortestGapRounds < 4)) { console.error('Round rules violated'); process.exit(1); }
