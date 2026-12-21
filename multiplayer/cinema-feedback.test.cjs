const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { test } = require('node:test');
const vm = require('node:vm');

const script = readFileSync(require.resolve('../app/src/main/assets/scripts/cinema-feedback.js'), 'utf8');

test('saved and OS motion controls gate effects while keeping static feedback', () => {
  let reducedAttribute;
  let onMotionChange;
  const media = { matches: false, addEventListener: (_, fn) => { onMotionChange = fn; } };
  const document = {
    hidden: false,
    querySelector: () => null,
    documentElement: { toggleAttribute: (_, enabled) => { reducedAttribute = enabled; } }
  };
  const window = { matchMedia: () => media };
  const ctx = { window, document, localStorage: { getItem: () => '{"motion":false}' }, clearTimeout() {},
    setTimeout() { return 1; } };
  vm.runInNewContext(script, ctx);
  assert.equal(reducedAttribute, true);
  const target = { dataset: {}, classList: { toggle: (_, state) => { assert.equal(state, false); } } };
  window.CinemaFeedback.show(target, 'bid');
  assert.equal(target.dataset.cinemaFeedback, 'bid');

  ctx.localStorage.getItem = () => '{"motion":true}';
  vm.runInNewContext(script, ctx);
  assert.equal(reducedAttribute, false);
  media.matches = true;
  onMotionChange();
  assert.equal(window.CinemaFeedback.reducedMotion(), true);
  assert.equal(reducedAttribute, true);
});
