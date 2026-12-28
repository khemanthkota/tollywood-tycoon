/* Cinema Mystery on a phone: one clear action at a time. This page only shows what the host sent to this player. */
(() => {
  'use strict';
  const $ = id => document.getElementById(id), root = $('scene');
  /** el('button.big', 'Start', {onclick}) */
  function el(spec, content, more) {
    const [tag, ...names] = spec.split('.'), node = document.createElement(tag);
    if (names.length) node.className = names.join(' ');
    (Array.isArray(content) ? content : content === undefined ? [] : [content]).forEach(part => { if (part) node.append(part); });
    if (more) for (const key of Object.keys(more)) { if (key === 'data') Object.assign(node.dataset, more[key]); else node[key] = more[key]; }
    if (tag === 'button') node.type = 'button';
    return node;
  }
  const badge = p => el('span.badge', p.badge ? p.badge.symbol : String(p.name || '?').charAt(0).toUpperCase(), { data: { shape: p.badge ? p.badge.shape : 'round', color: p.badge ? p.badge.color : 0 } });
  const status = text => { $('status').textContent = text; $('status').hidden = !text; };
  let talkLines = 0, party = null, ws = null, retry = 0, view = null, me = {}, myId = '', draft = {}, step = -1, deadline = 0, left = null, sheet = '', roleOpen = false, noticeTimer = 0, solo = null;
  const live = () => !!ws && ws.readyState === 1;
  const post = message => parent.postMessage(Object.assign({ round: party.round, attempt: party.attempt }, message), location.protocol === 'file:' ? '*' : location.origin);
  function send(message) { if (live()) ws.send(JSON.stringify(message)); else notice('Reconnecting…'); }
  function act(action) { if (solo) { solo.act(Object.assign({ step: view.step }, action)); return; } send({ type: 'mystery_act', action: Object.assign({ step: view.step }, action) }); }
  function notice(text) { status(text); clearTimeout(noticeTimer); noticeTimer = setTimeout(() => status(''), 3500); }
  const who = id => view.players.filter(p => p.id === id)[0] || { name: '' };
  const room = id => (view.rooms || []).filter(r => r.id === id)[0] || { name: '', icon: '' };

  function connect() {
    const current = party.socketUrl ? CinemaPartySocket.open(party.socketUrl) : new WebSocket('ws://' + (party.host ? '127.0.0.1' : party.address || location.hostname) + ':3000/ws');
    ws = current;
    current.onopen = () => {
      if (ws !== current) return;
      if (party.host) send({ type: 'mystery_create', partyToken: party.token, partyRound: party.round, settings: window.CinemaMysteryDesk.saved() });
      else send({ type: 'mystery_join', code: party.code, partyRound: party.round, partyMemberToken: party.token });
    };
    current.onmessage = event => {
      if (ws !== current) return;
      let m; try { m = JSON.parse(event.data); } catch (e) { return; }
      if (m.type === 'mystery_joined') { retry = 0; myId = m.id; status(''); return; }
      if (m.type === 'mystery_state') { receive(m.public, m.me || {}); return; }
      if (m.type === 'room_ended') { ws = null; current.close(); return; }
      if (party.host && window.CinemaMysteryDesk.message(m)) { retry = 0; return; }
      if (m.type === 'error') { if (view || party.host) notice(m.message); else { ws = null; current.close(); post({ type: 'cinema_party_failed', message: m.message }); } }
    };
    current.onclose = () => {
      if (ws !== current) return;
      if (retry >= 6) { ws = null; post({ type: 'cinema_party_failed', message: 'Game connection lost. Retry without leaving the party.' }); return; }
      status('Reconnecting…'); setTimeout(() => { if (ws === current) connect(); }, Math.min(5000, 500 * Math.pow(2, retry++)));
    };
  }
  function receive(next, mine) {
    if (!next) return;
    const before = view; view = next; me = mine;
    if (view.step !== step) { if (!party.host && ['roles', 'morning', 'vote', 'runoff'].indexOf(view.phase) >= 0) buzz(view.phase === 'morning' ? [200, 100, 200] : 60); step = view.step; draft = {}; if (sheet !== 'notes') closeSheet(); roleOpen = false; }
    left = view.left; deadline = view.left === null || view.paused ? 0 : performance.now() + view.left;
    if ($('status').textContent === 'Reconnecting…' || !before) status('');
    render();
    if (before && before.phase !== view.phase && window.CinemaFeedback) {
      if (view.phase === 'reveal') window.CinemaFeedback.show(root, 'victory'); else if (view.phase === 'morning' || view.phase === 'verdict') window.CinemaFeedback.show(root, 'reveal');
    }
  }
  /** A short buzz for the big moments, so the phone in the hand joins in. */
  function buzz(pattern) { try { const saved = JSON.parse(localStorage.getItem('cinema-game-feedback-v1') || 'null'); if (navigator.vibrate && !document.hidden && (!saved || saved.haptics !== false)) navigator.vibrate(pattern); } catch (e) {} }
  /** The phone waits for the drum roll, so it never spoils the TV. */
  const truthIsOut = () => !view.total || view.left === null || view.total - (view.paused ? left : Math.max(0, deadline - performance.now())) >= 9000 || (!view.verdict.id && !(view.verdict.tally || []).length);
  let truth = false;
  function clock() {
    if (view && view.phase === 'verdict' && truthIsOut() !== truth) { truth = !truth; render(); if (truth && !party.host) buzz(view.verdict.villain ? [80, 60, 80, 60, 300] : [400]); }
    const millis = !view || view.left === null ? null : view.paused ? left : Math.max(0, deadline - performance.now());
    const text = millis === null || solo ? '' : view.paused ? '⏸️' : Math.floor(Math.ceil(millis / 1000) / 60) + ':' + String(Math.ceil(millis / 1000) % 60).padStart(2, '0');
    if ($('clock').textContent !== text) $('clock').textContent = text;
    $('clock').classList.toggle('soon', millis !== null && !view.paused && millis < 10000);
  }
  setInterval(clock, 250);

  // ---------------------------------------------------------------- Pieces
  const title = (big, small) => el('div.title', [el('h1', big), small && el('p', small)]);
  function people(ids, chosen, tap) {
    return el('div.people', ids.map(id => { const p = who(id), on = chosen.indexOf(id) >= 0;
      const b = el('button.person' + (on ? '.on' : ''), [badge(p), el('b', p.name)], { onclick: () => tap(id) }); b.setAttribute('aria-pressed', String(on)); return b; }), { data: { size: ids.length > 9 ? 'many' : ids.length > 6 ? 'some' : 'few' } });
  }
  function clueCard(c) {
    const from = c.from && who(c.from);
    return el('div.card.' + c.kind, [el('small', c.kind === 'ghost' ? '🌫️ ' + from.name + '’s ghost' : c.kind === 'shared' ? '📌 ' + from.name + ' shares' : '✨ ' + view.words.card), el('p', c.text), c.people.length && el('div.faces', c.people.map(id => el('span', [badge(who(id)), who(id).name])))]);
  }
  const speech = line => line && el('div.speech', [el('p', '“' + line.say + '”'), el('small', line.means)]);
  const head = () => title(view.stage.head ? view.stage.head.title : view.words.ask, view.stage.head ? view.stage.head.sub : '');
  /** The newest clues of this player, from this round if the story has rounds. */
  const own = n => me.notes.filter(x => !view.night || x.night === view.night).slice(-n);
  /** The same tiles, table and score as on the TV, for a party without a TV. */
  function boardOf(v) {
    if (!v || !v.slots && !v.table && !v.meter) return null; const m = v.meter, t = v.table;
    return el('div.board', [m && el('p.meter', [m.goodText && el('span.good', m.goodText + ' ' + m.good + ' / ' + m.need), m.badText && el('span.bad', m.badText + ' ' + m.bad + ' / ' + m.need)]),
      v.slots && el('div.slots', v.slots.map(x => el('span' + (x.on ? '.on' : ''), [el('i', x.icon), x.text]))),
      t && el('table', [el('tr', [el('th'), ...t.head.map(h => el('th', h))]), ...t.rows.map(r => el('tr', [el('td', r.id ? who(r.id).name : r.label), ...r.cells.map(c => el('td', c))]))]), t && t.key && el('p.key', t.key.join('  '))]);
  }
  const SHOW = () => solo ? '📓 My clues · show one to everybody' : '📓 All my clues · put a clue on the TV';
  const waiting = (icon, text) => el('div.waiting', [el('div.icon', icon), el('p', text), el('small', view.done + ' of ' + view.of + ' ready')]);
  const names = { task: '✏️ Your turn', news: '📺 News', roles: '🎭 Secret roles', night: '🌙 Night', morning: '🌅 Morning', investigate: '🔍 Look for proof', discussion: '💬 Talk', vote: '🗳️ Secret vote', runoff: '🗳️ Vote again', verdict: '⚖️ The result', reveal: '✨ The truth' };

  // ---------------------------------------------------------------- One screen for each moment
  const screens = {
    lobby() {
      return [title(view.words.icon + ' ' + (view.story ? view.story.title : 'Cinema Mystery'), view.story ? view.story.tagline : ''),
        el('ol.how', ((view.story && view.story.how) || []).map(x => el('li', x))),
        el('p.center', view.players.length + (view.players.length === 1 ? ' guest is here. ' : ' guests are here. ') + 'The host starts the story.')];
    },
    roles() {
      if (me.done) return [waiting('🤫', 'Keep your role secret.')];
      if (!roleOpen) return [title('Your secret role', 'Hold your phone so nobody else can see it.'), el('button.cover', [el('span', '🎭'), 'Tap to look'], { onclick: () => { roleOpen = true; render(); } })];
      return [roleCard(), el('button.big', '🙈 Hide my role. I am ready.', { onclick: () => act({ do: 'ready' }) })];
    },
    task() {
      const form = me.form; if (!form) return [me.done && view.of ? waiting('✅', 'Done. Wait for the others.') : waiting('⏳', view.stage.head.title), view.stage.head.sub && el('p.center', view.stage.head.sub), boardOf(view.stage)];
      const got = draft.answers = draft.answers || {}, full = () => form.parts.every(p => (got[p.id] || []).length === p.count);
      const parts = form.parts.map(part => {
        if (!got[part.id] && part.options.length === part.count && !part.order) got[part.id] = part.options.map(o => o.id);
        const chosen = got[part.id] || [], tap = id => { got[part.id] = chosen.indexOf(id) >= 0 ? chosen.filter(x => x !== id) : part.count === 1 ? [id] : chosen.length < part.count ? chosen.concat(id) : part.order ? chosen : chosen.slice(1).concat(id); render(); };
        const words = part.options.some(o => o.text.length > 16) || part.options.every(o => !o.icon);
        return el('div', [part.label && el('h2', part.label), part.people ? people(part.options.map(o => o.id), chosen, tap)
          : el(words ? 'div.lines' : part.options.length === 4 ? 'div.rooms.four' : 'div.rooms', part.options.map(o => { const at = chosen.indexOf(o.id), b = el('button.room' + (at >= 0 ? '.on' : ''), [o.icon && el('span', o.icon), el('b', o.text), part.order && at >= 0 && el('em', String(at + 1))], { onclick: () => tap(o.id) }); b.setAttribute('aria-pressed', String(at >= 0)); return b; }))]);
      });
      return [title(form.title, form.text), ...(view.night || me.notes.length < 4 ? own(3).map(noteCard) : []), ...parts, el('button.big', form.button || 'Done', { disabled: !full(), onclick: () => act({ do: 'task', answer: got }) }), (view.stage.table || {}).key && boardOf(view.stage)];
    },
    news() { return [head(), ...own(4).filter(n => n.proof).map(noteCard), ...view.board.slice(-2).reverse().map(clueCard), boardOf(view.stage)]; },
    night() {
      if (me.done) return [waiting('😴', 'You have chosen. Wait for the morning.')];
      if (!draft.room) return [title('Where do you go tonight?', me.ask), el('div.rooms', view.rooms.map(r => el('button.room', [el('span', r.icon), el('b', r.name.replace(/^the /, ''))], { onclick: () => { draft.room = r.id; render(); } })))];
      return [title('Now choose a person', me.role === 'villain' ? 'The guest you will take.' : 'You will see where this person goes.'), me.team && me.team.length && el('p.team', view.words.crew + ': ' + me.team.map(t => t.name + (t.picked ? ' → ' + who(t.picked).name : '')).join(', ')),
        people(me.choices, [], id => act({ do: 'night', room: draft.room, person: id })), el('button.quiet', '← ' + room(draft.room).icon + ' Other room', { onclick: () => { draft.room = ''; render(); } })];
    },
    morning() {
      const gone = who(view.morning.victim);
      return [el('div.gone', [badge(gone), el('p', view.morning.line)]), ...view.board.filter(c => c.night === view.night && c.kind === 'clue').map(clueCard)];
    },
    investigate() {
      if (me.done) return [waiting('🔍', 'Good. Your clue comes in a moment.')];
      const two = draft.people || [];
      const proof = me.notes.filter(n => n.proof && n.night === view.night);
      return [title('Choose two people', me.ask), ...proof.map(noteCard), people(me.choices, two, id => { draft.people = two.indexOf(id) >= 0 ? two.filter(x => x !== id) : two.concat(id).slice(-2); render(); }),
        el('button.big', 'Compare', { disabled: two.length !== 2, onclick: () => act({ do: 'compare', people: two }) })];
    },
    discussion() {
      const fresh = me.notes.filter(n => n.night === view.night).slice(-3);
      if (view.stage) return [head(), ...own(6).map(noteCard), el('button.quiet', SHOW(), { onclick: () => openSheet('notes') }),
        me.done ? el('p.center', '✓ You are ready. ' + view.done + ' of ' + view.of + ' ready.') : el('button.big', '✓ I am ready', { onclick: () => act({ do: 'ready' }) }), boardOf(view.stage)];
      return [title(view.words.ask, solo ? 'Read what everybody says. Somebody lies.' : 'Talk out loud. Ask where everybody was.'), ...fresh.map(noteCard), el('button.quiet', SHOW(), { onclick: () => openSheet('notes') }),
        me.done ? el('p.center', '✓ Ready to vote. ' + view.done + ' of ' + view.of + ' ready.') : el('button.big', '🗳️ I am ready to vote', { onclick: () => act({ do: 'ready' }) })];
    },
    vote() {
      if (me.done) return [waiting('🗳️', 'Your vote is secret and safe.')];
      if (!me.choices.length) return [title('You cannot vote for yourself.'), el('button.big', 'Skip my vote', { onclick: () => act({ do: 'vote' }) })];
      const id = draft.person;
      return [title(view.phase === 'runoff' ? 'It is a tie. Vote again.' : view.words.ask, 'Nobody will see your vote.'), people(me.choices, id ? [id] : [], x => { draft.person = x; render(); }),
        el('button.big', id ? 'Vote for ' + who(id).name : 'Choose a person', { disabled: !id, onclick: () => act({ do: 'vote', person: id }) }), el('button.quiet', 'I am not sure. Skip.', { onclick: () => act({ do: 'vote' }) })];
    },
    verdict() {
      const v = view.verdict, p = v.id && who(v.id);
      if (!truth) return [el('div.waiting', [el('div.icon', '🥁'), el('p', 'The votes are being counted…'), !solo && el('small', 'Look at the TV')])];
      return p ? [el('div.gone', [badge(p), el('h1', p.name), el('p', v.villain ? view.words.was : view.words.innocent)]), speech(v.line)] : [title('Nobody leaves', v.tie ? 'The vote was a tie again.' : 'Nobody was chosen.'), speech(v.line)];
    },
    reveal() {
      const r = view.result, spirit = r.villains.map(who);
      return [title((r.winner === 'guests' ? '🎉 ' : view.words.face + ' ') + r.title), el('div.faces.large', spirit.map(p => el('span', [badge(p), p.name]))), speech(r.line), el('button.big', '📸 Our movie poster', { onclick: () => openSheet('poster') }), el('p.center', r.ending),
        (r.awards || []).length && el('h2', '🏆 Tonight’s awards'), ...(r.awards || []).map(a => el('div.card.award', [el('span', a.icon), el('p', [el('b', who(a.id).name + ' · ' + a.title), el('small', a.text)])])),
        el('h2', 'How the clues fit'), ...r.why.map(w => el('div.card', [el('p', w.text), el('small', '→ ' + w.means)])),
        el('h2', 'Everybody'), el('div.roles', r.roles.map(x => el('span', [badge(who(x.id)), el('b', who(x.id).name), view.words[x.role]]))),
        ...r.votes.map(v => el('p.votes', (v.runoff ? 'Second vote' : 'Vote ' + v.night) + ': ' + (v.totals.map(t => who(t.id).name + ' ' + t.votes).join(' · ') || 'no votes')))];
    }
  };
  screens.runoff = screens.vote;
  function ghost() {
    const out = [title('🌫️ You are a ghost', me.goal)];
    if (me.hints) out.push(el('p.center', 'Choose one hint for the living. All three are true.'), ...me.hints.map(h => el('button.hint', h.text, { onclick: () => act({ do: 'hint', hint: h.id }) })));
    else if (me.role !== 'villain') out.push(el('p.center', me.hinted ? (solo ? 'Everybody sees your hint. Watch and enjoy!' : 'Your hint is on the TV. Watch and enjoy!') : 'You can send a hint when the morning is over.'));
    return out.concat(view.board.slice(-3).map(clueCard));
  }
  function roleCard() {
    return el('div.role.' + me.role, [el('div.icon', me.icon), el('h1', me.title), el('p', me.goal), me.team && me.team.length && el('p.team', view.words.crew + ': ' + me.team.map(t => t.name).join(', '))]);
  }
  function noteCard(n) { return el('div.card.note' + (n.proof ? '.proof' : ''), [el('p', n.icon + ' ' + n.text)]); }

  // ---------------------------------------------------------------- Role and notebook, on top of the game
  function openSheet(kind) { sheet = kind; roleOpen = false; renderSheet(); }
  function closeSheet() { sheet = ''; $('sheet').hidden = true; $('sheet').replaceChildren(); }
  function renderSheet() {
    const box = $('sheet'); box.hidden = !sheet; if (!sheet) return;
    const close = el('button.big', sheet === 'role' ? '🙈 Hide' : 'Close', { onclick: closeSheet });
    if (sheet === 'poster') { if (!box.querySelector('.poster')) { const picture = window.CinemaMysteryPoster.draw(view); box.replaceChildren(el('div', [el('img.poster', undefined, { src: picture, alt: 'Movie poster of this mystery' }), el('button.big', '📤 Share it', { onclick: () => window.CinemaMysteryPoster.share(picture, view.scene.title).then(ok => { if (!ok) notice('Press and hold the poster to save it.'); }) }), el('p.center', 'Or press and hold the poster to save it.'), el('button.quiet', 'Close', { onclick: closeSheet })])); } return; }
    if (sheet === 'role') { box.replaceChildren(el('div', [roleCard(), close])); return; }
    const special = solo && solo.sheet(sheet, close); if (special) { box.replaceChildren(special); return; }
    const canShare = me.alive && me.canShare && view.phase === 'discussion' && !(view.stage && !me.alive), cards = view.board.slice().reverse();
    box.replaceChildren(el('div', [close, el('h2', '📓 Only you see these'), !me.notes.length && el('p', 'Your clues come soon.'),
      ...me.notes.slice().reverse().map(n => el('div.card.note' + (n.proof ? '.proof' : '') + (n.forged ? '.forged' : ''), [el('small', (view.stage ? '' : 'Night ' + n.night) + (n.forged ? (view.stage ? '' : ' · ') + 'a FAKE card for you to show' : '')), el('p', n.icon + ' ' + n.text), n.shared ? el('small', solo ? '📌 Everybody sees it' : '📺 On the TV') : canShare && el('button.quiet', solo ? '📌 Show it to everybody' : '📺 Put it on the TV', { onclick: () => act({ do: 'share', note: n.id }) })])),
      el('h2', (solo ? '📌' : '📺') + ' Everybody sees these'), !cards.length && el('p', 'Nothing yet.'),
      ...cards.map(c => { const card = clueCard(c); if (me.alive && me.canCheck && c.kind === 'shared' && c.from !== myId) card.append(el('button.quiet', '🔏 Is it real? (once)', { onclick: () => act({ do: 'check', card: c.id }) })); return card; })]));
  }
  $('roleButton').onclick = () => openSheet('role');
  $('notesButton').onclick = () => openSheet('notes');

  function render() {
    document.body.dataset.phase = view.phase; const own_ = view.story && view.story.id !== 'silent-mirror' ? 'url("images/mystery/' + view.story.id + '/scene.webp")' : ''; if (document.body.dataset.scene !== own_) { document.body.dataset.scene = own_; if (own_) document.body.style.setProperty('background-image', own_, 'important'); else document.body.style.removeProperty('background-image'); }
    if (party.host) { $('bar').hidden = view.phase === 'lobby'; $('moment').textContent = names[view.phase] || ''; clock(); window.CinemaMysteryDesk.render(view); return; }
    const playing = view.phase !== 'lobby' && !me.watching, over = view.phase === 'reveal';
    $('bar').hidden = view.phase === 'lobby'; $('moment').textContent = (names[view.phase] || '') + (view.night && !over && !view.stage ? ' ' + Math.max(1, view.night + (view.phase === 'night' ? 1 : 0)) : ''); clock();
    $('tools').hidden = !playing || over || view.phase === 'roles';
    const parts = me.watching && !over ? [title('The story has started', 'You are watching. You play in the next one.'), ...view.board.slice(-4).map(clueCard)]
      : playing && !me.alive && !over && view.phase !== 'morning' && view.phase !== 'verdict' ? ghost() : screens[view.phase]();
    if (solo) solo.dress(view, me, parts);
    if (view.paused) parts.unshift(el('p.paused', '⏸️ The host paused the game'));
    const top = root.scrollTop; root.replaceChildren(...parts.filter(Boolean)); root.scrollTop = root.dataset.step === String(view.step) ? top : 0; root.dataset.step = view.step;
    const lines = solo && $('talk') ? $('talk').childElementCount : 0; if (lines > talkLines && talkLines) $('talk').lastElementChild.scrollIntoView({ block: 'center' }); talkLines = lines;
    if (sheet) renderSheet();
  }

  // One person against computer players: this page is the whole game.
  if (new URLSearchParams(location.search).get('solo') === '1') {
    party = { solo: true };
    const script = document.createElement('script'); script.src = 'scripts/mystery/solo/solo.js'; script.onerror = () => status('The game did not load. Go back and open it again.');
    script.onload = () => { const page = window.CinemaMysterySolo; $('leave').hidden = false; $('leave').onclick = () => page.stop();
      page.open({ el, badge, root, receive, notice, render, people, who, openSheet, closeSheet, draft: () => draft, truth: () => truth,
        idle() { view = null; step = -1; closeSheet(); $('bar').hidden = $('tools').hidden = true; status(''); document.body.dataset.phase = 'lobby'; document.body.dataset.scene = ''; document.body.style.removeProperty('background-image'); }
      }).then(() => { solo = page; }, error => status(error.message)); };
    document.body.appendChild(script); return;
  }
  if (new URLSearchParams(location.search).get('party') !== '1' || parent === window) { status('Open Cinema Mystery from a party: choose it in the game menu.'); return; }
  const search = new URLSearchParams(location.search), round = Number(search.get('round')), attempt = Number(search.get('attempt'));
  window.addEventListener('message', event => {
    if (event.source !== parent || !event.data || event.data.round !== round || event.data.attempt !== attempt || (location.protocol !== 'file:' && event.origin !== location.origin)) return;
    if (event.data.type === 'cinema_host_do' && party && party.host) { window.CinemaMysteryDesk.press(event.data.id); return; }
    if (event.data.type === 'cinema_host_set' && party && party.host) { window.CinemaMysteryDesk.choose(event.data.id, event.data.value); return; }
    if (event.data.type !== 'cinema_party_init' || party) return;
    party = event.data;
    if (!party.host) { connect(); return; }
    // Only the host's page needs the controls.
    const script = document.createElement('script'); script.src = 'scripts/mystery/host/desk.js';
    script.onload = () => window.CinemaMysteryDesk.open({ el, badge, root, send, post, party, receive, notice }).then(connect, error => { status(error.message); post({ type: 'cinema_party_failed', message: error.message }); });
    script.onerror = () => post({ type: 'cinema_party_failed', message: 'The host controls did not load. Try again.' });
    document.body.appendChild(script);
  });
  parent.postMessage({ type: 'cinema_party_ready', round, attempt }, location.protocol === 'file:' ? '*' : location.origin);
})();
