import assert from 'node:assert/strict';
import test from 'node:test';
import {createRequire} from 'node:module';

const require = createRequire(import.meta.url);
const {codewordOutcome, playableQuestion} = require('../app/src/main/assets/scripts/cinema-rules.js');

test('uncovering the opponent’s final card wins immediately for the opponent', () => {
  const cards = [{color: 'blue', open: true}, {color: 'red', open: false}, {color: 'blue', open: false}];
  assert.deepEqual(codewordOutcome(cards, cards[2], 'red'), {winner: 'blue', turn: 'red', kind: 'victory'});
});

test('ordinary cards continue or pass the turn and the black card ends the game', () => {
  const cards = ['red','red','blue','blue','neutral','assassin'].map(color => ({color, open: false}));
  assert.deepEqual(codewordOutcome(cards, cards[0], 'red'), {winner: null, turn: 'red', kind: 'correct'});
  for (const index of [2,4]) {
    assert.deepEqual(codewordOutcome(cards, cards[index], 'red'), {winner: null, turn: 'blue', kind: 'incorrect'});
  }
  assert.deepEqual(codewordOutcome(cards, cards[5], 'red'), {winner: 'blue', turn: 'red', kind: 'incorrect'});
});

test('scored questions require distinct options and cannot reveal an answer in the prompt', () => {
  const question = {prompt: 'Who directed RRR?', correct: 'S. S. Rajamouli', opts: ['S. S. Rajamouli', 'Sukumar']};
  assert.ok(playableQuestion(question));
  assert.ok(!playableQuestion({...question, opts: ['S. S. Rajamouli', 's s rajamouli']}));
  assert.ok(!playableQuestion({...question, opts: ['Sukumar', 'Trivikram']}));
  assert.ok(!playableQuestion({...question, prompt: 'Which film did S. S. Rajamouli direct?'}));
  assert.ok(!playableQuestion({prompt: 'Which movie features காந்தாரா?', correct: 'காந்தாரா', opts: ['காந்தாரா', 'Lucia']}));
});
