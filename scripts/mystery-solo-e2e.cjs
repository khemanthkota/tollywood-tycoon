/* Plays all ten single-player mysteries in a phone-sized browser, without a server or a party.
   Usage: node scripts/mystery-solo-e2e.cjs [picture folder]   STORY=id plays one, GAMES=n plays each n times. */
const http = require('node:http'), fs = require('node:fs'), path = require('node:path'), assert = require('node:assert/strict'), puppeteer = require('puppeteer-core');
const ROOT = path.join(__dirname, '../app/src/main/assets'), SHOTS = process.argv[2] || '', GAMES = Number(process.env.GAMES || 1), TYPES = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.webp': 'image/webp' };
const json = p => JSON.parse(fs.readFileSync(path.join(ROOT, 'data/mystery/stories', p), 'utf8')), index = json('index.json').stories;
const bundle = JSON.stringify({ stories: index.map(row => ({ story: json(row.id + '/story.json'), roles: json(row.id + '/roles.json'), clues: json(row.id + '/clues.json'), scenarios: row.scenarios.map(id => json(row.id + '/scenarios/' + id + '.json')) })) });
(async () => {
  const outside = [], server = http.createServer((q, r) => { const f = path.join(ROOT, decodeURIComponent(new URL(q.url, 'http://x').pathname)); fs.readFile(f, (e, d) => { if (e) { if (!/favicon/.test(q.url)) outside.push(q.url); r.statusCode = 404; r.end(); } else { r.setHeader('content-type', TYPES[path.extname(f)] || 'application/octet-stream'); r.end(d); } }); }).listen(0, '127.0.0.1');
  await new Promise(ok => server.once('listening', ok)); const at = 'http://127.0.0.1:' + server.address().port + '/mystery.html?solo=1', browser = await puppeteer.launch({ executablePath: process.env.CHROME_PATH || '/usr/bin/google-chrome', args: ['--no-sandbox'] }), errors = [];
  for (const story of index.map(x => x.id).filter(id => !process.env.STORY || id === process.env.STORY)) for (let game = 0; game < GAMES; game++) {
    const page = await browser.newPage(), small = index.findIndex(x => x.id === story) % 2; await page.setViewport({ width: small ? 320 : 360, height: small ? 520 : 640 }); page.on('pageerror', e => errors.push(story + ': ' + e.message)); page.on('console', m => { if (m.type() === 'error' && !/favicon|404/.test(m.text())) errors.push(story + ': ' + m.text()); });
    await page.evaluateOnNewDocument((data, id, n) => { window.CinemaMysteryStories = { load: () => data }; const real = window.setTimeout; window.setTimeout = (f, ms, ...a) => real(f, Math.min(ms || 0, 9000) / 25, ...a); const wall = Date.now, from = wall(); Date.now = () => from + (wall() - from) * 25; localStorage.setItem('cinema-mystery-solo', JSON.stringify({ story: id, mode: n % 2 ? 'classic' : 'quick', difficulty: ['easy', 'medium', 'hard'][n % 3], bots: 4 + n * 2 % 6, name: 'Hema' })); }, bundle, story, game + index.findIndex(x => x.id === story));
    await page.goto(at); await page.waitForSelector('#start');
    // The Android app puts its color theme on the page after loading. The picture of the story must stay.
    const theme = ['CINEMATIC', 'MIDNIGHT', 'GOLDEN'][index.findIndex(x => x.id === story) % 3], picture = () => page.evaluate(() => getComputedStyle(document.body).backgroundImage), wear = () => page.evaluate(t => document.documentElement.setAttribute('data-cinema-theme', t), theme); await wear(); await page.evaluate(() => localStorage.removeItem('cinema-mystery-solo-game'));
    const seen = new Set(), wide = async name => { const bad = await page.evaluate(() => { const w = innerWidth, out = [...document.querySelectorAll('#mystery *')].filter(e => { const b = e.getBoundingClientRect(); return b.width && !e.closest('[hidden]') && b.right > w + 1; }).length, tv = /on (the|your) TV\b|The TV (asks|shows)/.exec(document.getElementById('scene').innerText + document.getElementById('sheet').innerText); return out ? 'too wide' : tv ? 'talks about a TV' : ''; }); if (bad) errors.push(story + ' ' + name + ': ' + bad); if (SHOTS && !seen.has(name)) await page.screenshot({ path: path.join(SHOTS, `solo-${story}-${name}.png`) }); seen.add(name); };
    await wide('start'); await page.click('#start'); let resumed = false, accused = 0, helped = 0;
    for (let i = 0; ; i++) {
      if (i > 900) throw Error(story + ' never ended: ' + await page.evaluate(() => document.getElementById('scene').innerText)); await new Promise(ok => setTimeout(ok, 40));
      const phase = await page.evaluate(() => document.body.dataset.phase + (document.querySelector('.cover') ? '-closed' : '')); if (phase === 'reveal') break;
      if (phase === 'discussion' && await page.$('#talk') && !(await page.$('.typing'))) await wide('talk'); else await wide(phase);
      if (!(await picture()).includes('/images/mystery/' + story + '/')) errors.push(story + ' ' + phase + ': the picture is hidden by ' + theme);
      // Close the game in the middle once: the story must go on.
      if (!resumed && phase === 'discussion') { resumed = true; await page.reload(); await page.waitForSelector('#resume'); await wear(); await page.click('#resume'); continue; }
      const did = await page.evaluate((phase, accused) => {
        const one = q => document.querySelector(q), tap = b => { b.click(); return b.id || b.textContent; }, big = [...document.querySelectorAll('#scene .big')].filter(b => !b.disabled)[0];
        if (!one('#sheet').hidden) { const p = one('#sheet .person') || one('#sheet .big'); return tap(p); }
        if (one('.cover')) return tap(one('.cover')); if (one('.hint')) return tap(one('.hint'));
        if (phase === 'discussion' && one('.typing')) return ''; if (phase === 'discussion' && accused < 1 && one('#suspect')) return tap(one('#suspect'));
        if (phase === 'night' && one('.room')) return tap(one('.room')); if (phase === 'night' && one('.person')) return tap(one('.person'));
        if (big && phase !== 'vote') return tap(big); if (one('#help') && !one('.person.on')) return tap(one('#help')); if (big) return tap(big);
        const free = [...document.querySelectorAll('#scene .person:not(.on),#scene .room:not(.on)')]; if (free.length) return tap(free[Math.floor(Math.random() * free.length)]); const skip = [...document.querySelectorAll('.quiet')].find(b => /Skip/.test(b.textContent)); return skip ? tap(skip) : '';
      }, phase, accused); if (did === 'suspect') { accused++; await wide('suspect'); } if (did === 'help') helped++;
      if (did === 'help' && await page.evaluate(() => { const s = document.getElementById('status'), top = () => document.getElementById('scene').getBoundingClientRect().top, was = s.hidden; s.hidden = false; const a = top(); s.hidden = true; const b = top(); s.hidden = was; return a !== b; })) errors.push(story + ': a message moves the buttons');
    }
    await wide('reveal'); const end = await page.evaluate(() => ({ text: document.querySelector('#scene h1').innerText, saved: localStorage.getItem('cinema-mystery-solo-game') })); assert.equal(end.saved, null); assert.ok(resumed, story + ': no discussion seen');
    await page.click('#other'); await page.waitForSelector('#start'); await page.click('#stories'); await wide('choose'); assert.equal((await page.$$('.story')).length, 10);
    console.log(story.padEnd(20), end.text, '·', [...seen].join(' '), helped ? '· help used' : ''); await page.close();
  }
  await browser.close(); server.close(); assert.deepEqual(outside, []); assert.deepEqual([...new Set(errors)], []); console.log('Single player: all stories passed.');
})().catch(e => { console.error(e); process.exit(1); });
