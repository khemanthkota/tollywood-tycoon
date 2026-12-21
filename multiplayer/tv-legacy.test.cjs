const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { test } = require('node:test');

const asset = name => readFileSync(require.resolve('../app/src/main/assets/' + name), 'utf8');
const tv = asset('tv.html');
const inline = [...tv.matchAll(/<script(?: id="[^"]+")?>([\s\S]*?)<\/script>/g)].map(match => match[1]);
const sources = { 'cinema-feedback.js': asset('scripts/cinema-feedback.js'), 'cine-credits.js': asset('scripts/cine-credits.js') };
inline.forEach((source, index) => { sources['tv.html script ' + index] = source; });

// One unsupported token stops the whole script on a TV browser that never updates.
const tooNew = {
  'optional chaining': /\?\.(?!\d)/,
  'nullish operator': /\?\?/,
  'logical assignment': /(\|\||&&)=/,
  'catch without a binding': /catch\s*\{/,
  'async function': /\basync\b/,
  'exponent operator': /\w\s*\*\*\s*\w/,
  'object or array spread': /[[{(,]\s*\.\.\.\w/,
  'Object.hasOwn': /Object\.hasOwn\(/
};

test('TV display scripts stay readable by 2018 television browsers', () => {
  assert.equal(inline.length, 3);
  for (const [name, source] of Object.entries(sources)) {
    for (const [feature, pattern] of Object.entries(tooNew)) {
      assert.doesNotMatch(source, pattern, `${name} uses ${feature}`);
    }
  }
});

test('compatibility helpers load before every other script and stay ES5', () => {
  assert.ok(tv.indexOf('<script id="tv-compat">') < tv.indexOf('<script src='));
  assert.doesNotMatch(inline[0], /=>|\b(let|const|class)\b|`/);
  for (const method of ['append', 'replaceChildren', 'toggleAttribute']) {
    assert.ok(inline[0].includes('if(!proto.' + method + ')'), method);
  }
});
