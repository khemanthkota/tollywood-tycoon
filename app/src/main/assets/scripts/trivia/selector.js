/*
 * Trivia round selection. Mirrors engines/trivia TriviaSelector.kt step for step: the same bank, history and seed
 * must produce the same round on both. engines/trivia/src/test/resources/selection-fixture.json checks this.
 */
(function (global) {
  'use strict';
  var rules = typeof require === 'function' && typeof module !== 'undefined' ? require('../cinema-rules.js') : global.CinemaRules;
  var normalize = rules.normalize, answerInPrompt = rules.answerInPrompt;
  var LEVELS = ['easy', 'medium', 'hard'];
  var MIXES = {balanced: [3, 4, 3], easy: [6, 3, 1], medium: [2, 6, 2], hard: [1, 3, 6], expert: [0, 3, 7]};
  var ATTEMPTS = 40, RECENT = 50; // five rounds
  var STOP = {the: 1, a: 1, an: 1, of: 1, 'in': 1, which: 1, who: 1, what: 1, was: 1, is: 1, these: 1, film: 1, films: 1, movie: 1, did: 1, by: 1, 'for': 1, and: 1, both: 1, to: 1, this: 1};

  function Rng(seed) { this.state = seed | 0; }
  Rng.prototype.next = function (bound) {
    this.state = (this.state + 0x6D2B79F5) | 0;
    var t = this.state;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) % bound;
  };
  Rng.prototype.shuffle = function (list) {
    var a = list.slice();
    for (var i = a.length - 1; i > 0; i--) { var j = this.next(i + 1), x = a[i]; a[i] = a[j]; a[j] = x; }
    return a;
  };

  function playable(q) {
    var keys = q.options.map(normalize);
    return LEVELS.indexOf(q.difficulty) >= 0 && normalize(q.question) !== '' && keys.length === 4 &&
      keys.every(Boolean) && new Set(keys).size === 4 && q.options.indexOf(q.answer) >= 0 && !answerInPrompt(q.question, q.answer);
  }
  // Comparison keys are cached because a round compares thousands of candidates.
  function keys(q) {
    if (!q._keys) {
      var prompt = normalize(q.question), answer = normalize(q.answer);
      Object.defineProperty(q, '_keys', {value: {prompt: ' ' + prompt + ' ', answer: answer,
        words: new Set((prompt + ' ' + answer).split(' ').filter(function (w) { return w && !STOP[w]; }))}});
    }
    return q._keys;
  }
  function reveals(x, y) { return y.answer.length >= 4 && x.prompt.indexOf(' ' + y.answer + ' ') >= 0; }
  function conflicts(a, b) {
    if (a.topics.some(function (t) { return b.topics.indexOf(t) >= 0; })) return true;
    var x = keys(a), y = keys(b), shared = 0;
    if (x.answer === y.answer || reveals(x, y) || reveals(y, x)) return true;
    x.words.forEach(function (w) { if (y.words.has(w)) shared++; });
    return shared * 5 >= (x.words.size + y.words.size - shared) * 3; // Jaccard similarity of at least 0.6
  }

  /** Accepts the bundle from the app bridge: {manifest, categories: {id: [questions]}}. */
  function createBank(bundle) {
    var categories = bundle.manifest.categories.map(function (c) { return {id: c.id, name: c.name}; }), pools = {}, byId = {};
    categories.forEach(function (c) {
      pools[c.id] = (bundle.categories[c.id] || []).filter(function (q) { return q.category === c.id && playable(q); });
      pools[c.id].forEach(function (q) { byId[q.id] = q; });
    });
    return {categories: categories, pools: pools, byId: byId};
  }

  function assignLevels(rng, order, target, stock) {
    var slots = [], owner = [], result = {};
    LEVELS.forEach(function (level, i) { for (var n = 0; n < target[i]; n++) slots.push(i); });
    slots = rng.shuffle(slots);
    slots.forEach(function () { owner.push(-1); });
    function place(i, visited) {
      for (var s = 0; s < slots.length; s++) {
        if (visited[s] || !stock[order[i]][slots[s]]) continue;
        visited[s] = true;
        if (owner[s] < 0 || place(owner[s], visited)) { owner[s] = i; return true; }
      }
      return false;
    }
    order.forEach(function (_, i) { place(i, {}); });
    var spare = [];
    owner.forEach(function (i, s) { if (i >= 0) result[order[i]] = slots[s]; else spare.push(slots[s]); });
    order.forEach(function (c) { if (result[c] === undefined) result[c] = spare.shift(); });
    return result;
  }

  /**
   * One question from every category. Returns {ok:false, missing:[category names]} when a category has nothing for the
   * filter: a category is never replaced by a second question from another one.
   */
  function selectRound(bank, options) {
    var rng = new Rng(options.seed), industry = options.industry || 'all', language = options.language || '';
    var target = MIXES[options.difficulty] || MIXES.balanced;
    var seen = new Set((options.history && options.history.seen || []).filter(function (id) { return bank.byId[id]; }));
    var recent = (options.history && options.history.recent || []).filter(function (id) { return bank.byId[id]; });
    var recentIds = new Set(recent), recentTopics = new Set();
    recent.forEach(function (id) { bank.byId[id].topics.forEach(function (t) { recentTopics.add(t); }); });
    var ids = bank.categories.map(function (c) { return c.id; }), pools = {}, fresh = {}, quiet = {}, rested = {}, stock = {}, exhausted = [];
    ids.forEach(function (c) {
      pools[c] = bank.pools[c].filter(function (q) { return (industry === 'all' || q.industry === industry) && (!language || q.language === language); });
    });
    var missing = bank.categories.filter(function (c) { return !pools[c.id].length; });
    if (missing.length) return {ok: false, missing: missing.map(function (c) { return c.name; }), questions: [], history: {seen: Array.from(seen), recent: recent}};
    ids.forEach(function (c) {
      var unseen = pools[c].filter(function (q) { return !seen.has(q.id); });
      if (!unseen.length) { // the whole eligible pool has been played: start a new cycle for it
        exhausted.push(c);
        // Questions from the last few rounds sit out until the following cycle, unless nothing else is left.
        unseen = pools[c].filter(function (q) { return !recentIds.has(q.id); });
        if (!unseen.length) unseen = pools[c];
        unseen.forEach(function (q) { seen.delete(q.id); });
      }
      fresh[c] = unseen;
      rested[c] = pools[c].filter(function (q) { return !recentIds.has(q.id); }); // fallback that still avoids the last few rounds
      quiet[c] = unseen.filter(function (q) { return !q.topics.some(function (t) { return recentTopics.has(t); }); });
      stock[c] = LEVELS.map(function (level) { return unseen.some(function (q) { return q.difficulty === level; }); });
    });

    function attempt(relaxed) {
      var order = rng.shuffle(ids), level = assignLevels(rng, order, target, stock), chosen = [], cost = 0;
      for (var n = 0; n < order.length; n++) {
        var c = order[n], want = level[c], best = null, bestCost = Infinity;
        var tiers = [[quiet[c], 0], [fresh[c], 1], [rested[c], 100], [pools[c], 500]];
        for (var t = 0; t < tiers.length && bestCost > tiers[t][1]; t++) {
          var list = rng.shuffle(tiers[t][0]);
          for (var k = 0; k < list.length; k++) {
            var q = list[k], price = tiers[t][1] + 10 * Math.abs(LEVELS.indexOf(q.difficulty) - want);
            if (price >= bestCost) continue;
            var clash = chosen.some(function (other) { return conflicts(q, other); });
            if (clash && !relaxed) continue;
            if (clash) price += 10000;
            if (price < bestCost) { best = q; bestCost = price; }
            if (bestCost === tiers[t][1]) break;
          }
        }
        if (!best) return null;
        chosen.push(best); cost += bestCost;
      }
      return {chosen: chosen, cost: cost, relaxed: relaxed};
    }
    var round = null;
    for (var pass = 0; pass < 2 && !round; pass++) {
      for (var a = 0; a < ATTEMPTS; a++) {
        var next = attempt(pass === 1);
        if (next && (!round || next.cost < round.cost)) round = next;
        if (round && round.cost === 0) break;
      }
    }
    var places = [0, 1, 2, 3, 0, 1, 2, 3];
    while (places.length < round.chosen.length) places.push(rng.next(4));
    places = rng.shuffle(places);
    var questions = round.chosen.map(function (q, i) {
      var opts = rng.shuffle(q.options.filter(function (o) { return o !== q.answer; }));
      opts.splice(places[i], 0, q.answer);
      return {id: q.id, category: q.category, industry: q.industry, difficulty: q.difficulty, question: q.question, options: opts,
        answer: q.answer, correct: places[i], explanation: q.explanation, sources: q.sources, verification: q.verification, topics: q.topics, movie: q.movie || ''};
    });
    questions.forEach(function (q) { seen.add(q.id); });
    return {ok: true, missing: [], questions: questions, relaxed: round.relaxed, exhausted: exhausted,
      history: {seen: Array.from(seen), recent: recent.concat(questions.map(function (q) { return q.id; })).slice(-RECENT)}};
  }

  var api = Object.freeze({createBank: createBank, selectRound: selectRound, conflicts: conflicts, playable: playable, MIXES: MIXES});
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else global.CinemaTriviaSelector = api;
})(typeof globalThis !== 'undefined' ? globalThis : this);
