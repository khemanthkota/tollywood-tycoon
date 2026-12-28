/* Draws every Cinema Mystery scene for 6, 12 and 20 players on TV sizes and small phones, without a party server.
   Fails when something leaves the TV picture or a phone needs sideways scrolling. Usage: node scripts/mystery-layout.cjs [picture folder] */
const http = require('node:http'), fs = require('node:fs'), path = require('node:path'), assert = require('node:assert/strict'), puppeteer = require('puppeteer-core');
const ROOT = path.join(__dirname, '../app/src/main/assets'), SHOTS = process.argv[2] || '', NAMES = 'Anu Ravichandran Meena Kiran Sita Arjun Lakshmi Hari Nina Dev Tara Mohan Zoya Omar Priya Samuel Lila Raj Uma Venkatesh'.split(' ');
const TYPES = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.webp': 'image/webp', '.json': 'application/json' };
(async () => {
  const { Game, stories, random } = await import('../mystery/stories.mjs'), { living } = Game.inside;
  const server = http.createServer((q, r) => { const f = path.join(ROOT, decodeURIComponent(new URL(q.url, 'http://x').pathname)); if (q.url === '/frame') { r.setHeader('content-type', 'text/html'); r.end('<!doctype html><style>body{margin:0}iframe{display:block;border:0;width:100vw;height:100vh}</style>'); return; } if (!f.startsWith(ROOT) || !fs.existsSync(f)) { r.statusCode = 404; r.end(); return; } r.setHeader('content-type', TYPES[path.extname(f)] || 'application/octet-stream'); r.end(fs.readFileSync(f)); }).listen(0, '127.0.0.1');
  await new Promise(ok => server.once('listening', ok)); const at = 'http://127.0.0.1:' + server.address().port;
  /** One whole Classic mystery on Hard, with the most crowded moment of every scene kept. */
  function scenes(count) {
    const ctx = { stories, random: random(count) }, s = Game.create({ mode: 'classic', difficulty: 'hard', talk: 60 }), out = []; let now = 1e6;
    NAMES.slice(0, count).forEach((n, i) => Game.seat(s, 'p' + i, n));
    const act = (id, m) => { try { Game.act(s, ctx, id, { step: s.step, ...m }, now += 5); } catch (e) { if (!(e instanceof Game.MysteryError)) throw e; } };
    const keep = name => out.push({ name, tv: Game.publicView(s, ctx, now), me: Object.fromEntries(['villain', 'investigator', 'guest', 'ghost'].map(r => [r, s.players.find(p => r === 'ghost' ? !p.alive : p.alive && p.role === r)]).filter(x => x[1]).map(([r, p]) => [r, Game.personalView(s, ctx, p.id, now)])) });
    keep('lobby'); Game.command(s, ctx, { do: 'start' }, now); keep('roles');
    for (let i = 0; s.phase !== 'reveal' && i < 60; i++) {
      if (s.phase === 'night') { keep('night'); const guest = living(s).find(p => p.role === 'guest') || living(s).find(p => p.role !== 'villain'); [...living(s)].forEach((p, k) => act(p.id, { do: 'night', room: s.rooms[k % s.rooms.length].id, person: p.role === 'villain' ? guest.id : living(s).find(x => x !== p).id })); continue; }
      if (s.phase === 'discussion') for (const p of [...living(s)].slice(0, 3)) { const n = p.notes.find(n => !n.shared); if (n) act(p.id, { do: 'share', note: n.id }); }
      if (s.phase === 'vote' || s.phase === 'runoff') { keep(s.phase); const l = [...living(s)], good = l.filter(p => p.role !== 'villain'); if (s.phase === 'vote') l.forEach((p, k) => act(p.id, { do: 'vote', person: good[k % 2 === 0 ? 0 : 1].id === p.id ? good[k % 2 === 0 ? 1 : 0].id : good[k % 2].id })); else l.forEach(p => act(p.id, { do: 'vote', person: s.runoff.find(x => x !== p.id) })); if (['vote', 'runoff'].includes(s.phase) && l.length === living(s).length) Game.command(s, ctx, { do: 'next' }, now); continue; }
      keep(s.phase); Game.command(s, ctx, { do: 'next' }, now);
    }
    keep('reveal'); return out;
  }
  const { playCase } = await import('../mystery/simulate-cases.mjs');
  /** The first and the last moment of every phase of a story with its own rules. */
  function caseScenes(story, count) {
    const first = {}, last = {}; let step = -1;
    playCase({ story, seed: count + 3, count, mode: 'classic', difficulty: 'hard', onStep: (s, ctx, now) => { if (s.step === step) return; step = s.step; const scene = { name: s.phase, tv: Game.publicView(s, ctx, now), me: Object.fromEntries(['villain', 'guest'].map(x => [x, s.players.find(p => p.role === x)]).filter(x => x[1]).map(([x, p]) => [x, Game.personalView(s, ctx, p.id, now)])) }; if (!first[s.phase]) first[s.phase] = scene; else last[s.phase] = { ...scene, name: scene.name + '-late' }; } });
    const s = Game.create({ story }), ctx = { stories, random: random(1) }; NAMES.slice(0, count).forEach((n, i) => Game.seat(s, 'p' + i, n)); return [{ name: 'lobby', tv: Game.publicView(s, ctx, 1e6), me: { guest: { watching: false } } }, ...Object.values(first), ...Object.values(last)];
  }
  /** The pictures that change with time: film titles, the vote count, the truth. */
  const moments = s => s.name === 'roles' ? [100, 4000, 8000, 20000].map(t => ({ name: s.name, t })) : s.name.startsWith('verdict') ? [100, 5900, 7000, 12000].map(t => ({ name: s.name, t })) : s.name === 'reveal' ? [0, 1, 2].map(page => ({ name: s.name, page })) : [{ name: s.name }];
  const browser = await puppeteer.launch({executablePath:process.env.CHROME_PATH||'/usr/bin/google-chrome',args:['--no-sandbox','--allow-file-access-from-files']}), errors = [], notes = []; let checked = 0;
  const games = [['silent-mirror', 6], ['silent-mirror', 12], ['silent-mirror', 20]]; for (const id of Object.keys(stories).filter(id => stories[id].kind)) for (const n of new Set([stories[id].min, 10, stories[id].max])) games.push([id, n]);
  for (const [story, count] of games.filter(([id]) => !process.env.STORY || id === process.env.STORY)) {
    const mirror = story === 'silent-mirror', list = mirror ? scenes(count) : caseScenes(story, count), pre = mirror ? '' : story + '-';
    for (const [w, h] of [[1920, 1080], [1280, 720], [960, 540], [640, 360]]) for (const [wide, side] of mirror ? [[false, true], [true, true], [true, false]] : [[false, true], [true, true]]) { // televisions use different fonts; the join code is beside the story
      const page = await browser.newPage(); await page.setViewport({ width: w, height: h }); page.on('pageerror', e => errors.push(e.message)); await page.goto(at + '/tv.html');
      await page.evaluate((wide, side) => { document.getElementById('setup').classList.add('hidden'); document.getElementById('display').classList.remove('hidden'); document.body.classList.add('tv-mystery'); document.body.classList.toggle('tv-side', side); document.getElementById('tvSide').classList.toggle('hidden', !side); const s = document.createElement('style'); s.textContent = '*{animation:none!important;transition:none!important}' + (wide ? '.my-tv,.my-tv *{font-family:"DejaVu Sans",Verdana,sans-serif!important}' : ''); document.head.appendChild(s); }, wide, side);
      for (const [i, base] of list.entries()) for (const moment of moments(base)) {
        const scene = { name: base.name + (moment.t !== undefined ? '-' + moment.t : '') + (moment.page !== undefined ? '-' + moment.page : ''), tv: moment.t !== undefined ? { ...base.tv, left: base.tv.total - moment.t } : base.tv, page: moment.page };
        const bad = await page.evaluate((tv, page) => { if (tv.phase === 'lobby') tv.join = { code: '123456', qr: 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" width="90" height="90"/>' }; window.CinemaMysteryTv.render(tv); if (page !== undefined) window.CinemaMysteryTv.page(page); const head = document.querySelector('#display>.header').getBoundingClientRect().bottom, out = []; document.querySelectorAll('.my-stage *').forEach(e => { const r = e.getBoundingClientRect(); if (r.width && (r.bottom > innerHeight + 1 || r.right > document.getElementById('mysteryView').getBoundingClientRect().right + 1 || r.left < -1 || r.top < head - 1)) out.push(e.className + ' "' + e.textContent.slice(0, 30) + '" ' + Math.round(r.top) + '-' + Math.round(r.bottom)); }); const c = document.getElementById('mysteryClock').getBoundingClientRect(); document.querySelectorAll('.my-stage h1,.my-stage p,.my-stage b').forEach(e => { const g = document.createRange(); g.selectNodeContents(e); for (const r of g.getClientRects()) if (c.width && r.width && r.right > c.left && r.left < c.right && r.top < c.bottom && r.bottom > c.top) out.push('under the clock: ' + e.textContent.slice(0, 30)); }); return out; }, scene.tv, scene.page);
        checked++; if (bad.length) errors.push(`TV ${pre}${w}x${h}${wide ? ' wide font' : ''} ${count}p ${scene.name}: ${bad.length} · ${bad[0]}`);
        if (SHOTS && !wide && w === 1280 && list.findIndex(x => x.name === base.name) === i) await page.screenshot({ path: path.join(SHOTS, `tv-${pre}${count}-${scene.name}.png`) });
      }
      await page.close();
    }
    for (const [w, h] of [[360, 560], [320, 480]]) for (const role of ['villain', 'investigator', 'guest', 'ghost']) {
      const page = await browser.newPage(); await page.setViewport({ width: w, height: h, deviceScaleFactor: 1 }); page.on('pageerror', e => errors.push(e.message));
      await page.evaluateOnNewDocument(() => { window.WebSocket = class { constructor() { window.__socket = this; this.readyState = 1; setTimeout(() => this.onopen && this.onopen({}), 0); } send() {} close() {} addEventListener() {} }; });
      await page.goto(at + '/frame'); await page.evaluate(() => new Promise(ok => { addEventListener('message', e => { if (e.data.type === 'cinema_party_ready') { document.querySelector('iframe').contentWindow.postMessage({ type: 'cinema_party_init', round: 1, attempt: 1, code: '123456', memberToken: 't', host: false, id: 'x' }, location.origin); setTimeout(ok, 200); } }); const f = document.createElement('iframe'); f.src = '/mystery.html?party=1&round=1&attempt=1'; document.body.appendChild(f); }));
      const frame = page.frames()[1];
      for (const [i, scene] of list.entries()) {
        const me = scene.me[role]; if (!me) continue;
        const r = await frame.evaluate(m => { window.__socket.onmessage({ data: JSON.stringify(m) }); const s = document.getElementById('scene'), over = [...document.querySelectorAll('#mystery *')].filter(e => { const b = e.getBoundingClientRect(); return b.width && !e.closest('[hidden]') && (b.right > innerWidth + 1 || b.left < -1); }); const small = [...document.querySelectorAll('#mystery button')].filter(b => b.offsetParent && b.getBoundingClientRect().height < 40).length; return { text: s.innerText.length, over: over.length ? over[0].className + ' ' + over[0].textContent.slice(0, 30) : '', small, screens: s.scrollHeight / s.clientHeight }; }, { type: 'mystery_state', public: scene.tv, me });
        checked++; if (['roles', 'verdict'].includes(scene.name) && scene.tv.total) scene.tv = { ...scene.tv, left: scene.tv.total - 12000 }; const label = `phone ${pre}${w}x${h} ${count}p ${role} ${scene.name}`; if (!r.text) errors.push(label + ': empty'); if (r.over) errors.push(label + ': too wide · ' + r.over); if (r.small) errors.push(label + ': a button is too small to tap'); if (r.screens > 1.6 && scene.name !== 'reveal') notes.push(`${label}: ${r.screens.toFixed(1)} screens`);
        if (SHOTS && w === 360 && list.findIndex(x => x.name === scene.name) === i) await page.screenshot({ path: path.join(SHOTS, `phone-${pre}${count}-${role}-${scene.name}.png`) });
      }
      await page.close();
    }
  }
  await browser.close(); server.close(); console.log(checked + ' screens checked'); if (notes.length) console.log('Longer than one and a half phone screens:\n' + notes.join('\n')); assert.deepEqual(errors, []); console.log('PASS');
})().catch(e => { console.error(e.stack || e); process.exit(1); });
