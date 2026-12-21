/* Rules shared by the bundled games and their CPU-only regressions. */
(function (global) {
  'use strict';

  const normalize = text => String(text || '').normalize('NFKC').toLowerCase()
    .replace(/[^\p{L}\p{N}]+/gu, ' ').trim();

  function answerInPrompt(prompt, answer) {
    const answerKey = normalize(answer);
    return answerKey.length >= 4 && (' ' + normalize(prompt) + ' ').includes(' ' + answerKey + ' ');
  }

  function playableQuestion({prompt, correct, opts}) {
    const keys = opts.map(normalize);
    return Boolean(normalize(prompt) && keys.length >= 2 && keys.length <= 4 &&
      keys.every(Boolean) && new Set(keys).size === keys.length && opts.includes(correct) &&
      !answerInPrompt(prompt, correct));
  }

  function codewordOutcome(cards, card, turn) {
    const otherTeam = turn === 'red' ? 'blue' : 'red';
    if (card.color === 'assassin') return {winner: otherTeam, turn, kind: 'incorrect'};
    if ((card.color === 'red' || card.color === 'blue') &&
      !cards.some(other => other !== card && other.color === card.color && !other.open)) {
      return {winner: card.color, turn, kind: 'victory'};
    }
    if (card.color === turn) return {winner: null, turn, kind: 'correct'};
    return {winner: null, turn: otherTeam, kind: 'incorrect'};
  }

  const rules = Object.freeze({normalize, answerInPrompt, playableQuestion, codewordOutcome});
  if (typeof module !== 'undefined' && module.exports) module.exports = rules;
  else global.CinemaRules = rules;
})(globalThis);
