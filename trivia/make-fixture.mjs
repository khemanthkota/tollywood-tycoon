// Records expected rounds from the JavaScript selector. The Kotlin test must reproduce them exactly.
import {writeFileSync} from 'node:fs';
import {loadBank, selector} from './bank.mjs';
const bank = loadBank(), cases = [];
for (const [industry, difficulty, seed] of [['all', 'balanced', 1], ['tollywood', 'balanced', 20261223], ['sandalwood', 'hard', -77], ['hollywood', 'easy', 2147483647], ['mollywood', 'expert', 0], ['kollywood', 'medium', 555], ['bollywood', 'balanced', -2147483648]]) {
  let history = {seen: [], recent: []}; const rounds = [];
  for (let r = 0; r < 25; r++) { const s = selector.selectRound(bank, {industry, difficulty, seed: (seed + r) | 0, history}); history = s.history; rounds.push(s.questions.map(q => q.id + ':' + q.options.map(o => bank.byId[q.id].options.indexOf(o)).join('') + ':' + q.correct)); }
  cases.push({industry, difficulty, seed, rounds});
}
writeFileSync(new URL('../engines/trivia/src/test/resources/selection-fixture.json', import.meta.url), JSON.stringify(cases) + '\n');
