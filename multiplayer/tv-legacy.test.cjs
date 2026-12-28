const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { test } = require('node:test');

const asset = name => readFileSync(require.resolve('../app/src/main/assets/' + name), 'utf8');
const tv = asset('tv.html');
const modules = ["scripts/tv/compat.js", "scripts/tv/display.js", "scripts/tv/theme.js"];
const inline = modules.map(asset);
const mysteryScene = asset('scripts/mystery/tv/scene.js');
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
  for (const module of modules) assert.ok(tv.includes('src="'+module+'"'));
  for (const [name, source] of Object.entries(sources)) {
    for (const [feature, pattern] of Object.entries(tooNew)) {
      assert.doesNotMatch(source, pattern, `${name} uses ${feature}`);
    }
  }
});

test('compatibility helpers load before every other script and stay ES5', () => {
  assert.ok(tv.indexOf('<script id="tv-compat" src="scripts/tv/compat.js">') >= 0);
  assert.equal([...tv.matchAll(/<script[^>]*src="([^"]+)"/g)][0][1], modules[0]);
  assert.doesNotMatch(inline[0], /=>|\b(let|const|class)\b|`/);
  for (const method of ['append', 'replaceChildren', 'toggleAttribute']) {
    assert.ok(inline[0].includes('if(!proto.' + method + ')'), method);
  }
});

test('the Cinema Mystery scene is plain ES5 and uses no layout that old televisions lack', () => {
  assert.ok(tv.indexOf('scripts/mystery/tv/scene.js') > 0 && tv.indexOf('scripts/mystery/tv/scene.js') < tv.indexOf('scripts/tv/display.js'));
  assert.doesNotMatch(mysteryScene.replace(/\/\*[\s\S]*?\*\//g, ''), /=>|\b(let|const|class)\b|`|\.\.\.|\?\.|\.(includes|find|padStart|replaceChildren|append)\(/);
  const css = asset('styles/mystery/tv.css').replace(/\/\*[\s\S]*?\*\//g, '');
  assert.doesNotMatch(css, /display:\s*grid|[{;]gap:|clip-path|inset:|dvh|:has\(|min\(|clamp\(/);
  for (const rule of css.split('}')) { const selector = rule.split('{')[0].trim(); if (selector && !selector.startsWith('@') && !/^(from|to)$/.test(selector)) assert.match(selector, /my-|mysteryClock|tv-mystery/, 'not scoped: ' + selector); }
});

test('the host menu and the side code on the TV are plain ES5 with old layout rules', () => {
  const code = asset('scripts/tv/remote.js').replace(/\/\*[\s\S]*?\*\//g, ''), css = asset('styles/tv/remote.css').replace(/\/\*[\s\S]*?\*\//g, '');
  assert.doesNotMatch(code, /=>|\b(let|const|class)\b|`|\.\.\.|\?\.|\.(includes|find|padStart|replaceChildren|append|closest)\(/);
  assert.doesNotMatch(css, /display:\s*grid|[{;]gap:|clip-path|inset:|dvh|:has\(|min\(|clamp\(/);
  assert.ok(tv.indexOf('scripts/tv/remote.js') < tv.indexOf('scripts/tv/display.js'));
});
