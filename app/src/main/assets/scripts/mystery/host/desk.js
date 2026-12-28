/*
 * The host's controls. They show only public information, so the host can play too.
 * In a Wi-Fi party the game itself also runs here, because the phone's server only passes messages on. In an online party
 * the server runs it, and this page just sends commands.
 */
window.CinemaMysteryDesk = (() => {
  'use strict';
  const KEY = 'cinema-mystery-settings';
  let kit, view = null, relay = null, ending = false, choosing = false;
  const saved = () => { try { return JSON.parse(localStorage.getItem(KEY) || 'null') || {}; } catch (e) { return {}; } };
  const load = src => new Promise((ok, no) => { const s = document.createElement('script'); s.src = src; s.onload = ok; s.onerror = () => no(Error('The game did not load. Try again.')); document.body.appendChild(s); });

  // ---------------------------------------------------------------- Wi-Fi: this page is the referee
  const random = bound => { const limit = Math.floor(4294967296 / bound) * bound, box = new Uint32Array(1); do crypto.getRandomValues(box); while (box[0] >= limit); return box[0] % bound; };
  function createRelay(message) {
    const Game = window.CinemaMysteryGame, bundle = JSON.parse(window.CinemaMysteryStories.load()), stories = {};
    bundle.stories.forEach(files => { stories[files.story.id] = Game.assemble(files); });
    const ctx = { stories, random }, sent = {}, now = () => Date.now();
    const state = message.record ? Game.restore(message.record.state, message.record.at, now()) : Game.create(saved());
    message.seats.forEach(p => Game.seat(state, p.id, p.name));
    function publish() {
      const open = Game.publicView(state, ctx, now()), views = {};
      state.roster.forEach(p => { const mine = Game.personalView(state, ctx, p.id, now()), text = JSON.stringify(mine); if (sent[p.id] !== text) { sent[p.id] = text; views[p.id] = mine; } });
      kit.send({ type: 'mystery_push', public: open, views, record: { state, at: now() } });
      kit.receive(open, {});
    }
    return {
      publish,
      from(id, action) {
        try { Game.act(state, ctx, id, action || {}, now()); } catch (error) { if (!(error instanceof Game.MysteryError)) console.error(error); kit.send({ type: 'mystery_refuse', id, message: error instanceof Game.MysteryError ? error.message : 'Try again.' }); return; }
        publish();
      },
      seat(id, name) { Game.seat(state, id, name); publish(); },
      command(m) { try { Game.command(state, ctx, m, now()); } catch (error) { kit.notice(error.message); return; } publish(); },
      tick() { if (Game.tick(state, ctx, now())) publish(); }
    };
  }
  setInterval(() => { if (relay) relay.tick(); }, 250);

  function command(m) {
    if (m.do === 'set') { try { localStorage.setItem(KEY, JSON.stringify(Object.assign(saved(), m, { do: undefined }))); } catch (e) { /* only a convenience */ } }
    if (relay) relay.command(m); else kit.send(Object.assign({ type: 'mystery_host' }, m));
  }
  function message(m) {
    if (m.type === 'mystery_created') { relay = m.relay ? createRelay(m) : null; if (relay) relay.publish(); return true; }
    if (m.type === 'mystery_from') { if (relay) relay.from(m.id, m.action); return true; }
    if (m.type === 'mystery_seat') { if (relay) relay.seat(m.id, m.name); return true; }
    return false;
  }

  // ---------------------------------------------------------------- Screen
  const MODES = [['quick', '⚡ Quick', 'One night, one vote'], ['classic', '🏰 Classic', 'Play until one side wins']], LEVELS = [['easy', 'Easy'], ['medium', 'Medium'], ['hard', 'Hard']], TALK = [[60, '1 min'], [120, '2 min'], [180, '3 min'], [240, '4 min'], [300, '5 min']];
  const LEVEL_TEXT = { easy: 'Clues name people. The investigator always gets a second look.', medium: 'Clues name people. Fewer extra clues.', hard: 'Clues only give numbers, and the spirit can show a fake card. Everybody can check one seal.' };
  const SHORT = [['quick', '⚡ Quick', 'Fewer rounds'], ['classic', '🏰 Classic', 'More rounds']], OWN_TEXT = { easy: 'More clues, and clear ones.', medium: 'Fewer clear clues.', hard: 'Few clues, and tricky ones.' };
  const own = () => view.settings.story !== 'silent-mirror';
  function choice(options, value, key) {
    return kit.el('div.choice', options.map(([id, name, note]) => { const b = kit.el('button' + (String(id) === String(value) ? '.on' : ''), [kit.el('b', name), note && kit.el('small', note)], { onclick: () => command({ do: 'set', [key]: id }) }); b.setAttribute('aria-pressed', String(String(id) === String(value))); return b; }));
  }
  const enough = () => !!view.story && view.players.length >= view.story.min && view.players.length <= view.story.max;
  function render(next) {
    view = next; const { el, root } = kit, s = view.settings, top = root.scrollTop, step = root.dataset.step; let parts;
    if (view.phase === 'lobby') {
      const n = view.players.length;
      const list = () => el('div.stories', view.stories.map(x => { const fits = n >= x.min && n <= x.max, b = el('button.story' + (x.id === s.story ? '.on' : '') + (fits ? '' : '.off'), [el('span', x.icon), el('div', [el('b', x.title), el('small', x.type), el('small', x.min + ' to ' + x.max + ' players' + (n >= 5 && !fits ? ' · not for ' + n : ''))])], { onclick: () => { choosing = false; command({ do: 'set', story: x.id }); render(view); } }); b.setAttribute('aria-pressed', String(x.id === s.story)); return b; }));
      parts = choosing ? [el('div.title', [el('h1', '📖 Choose a story')]), list(), el('button.quiet', '← Back', { onclick: () => { choosing = false; render(view); } })] : [el('div.title', [el('h1', view.words.icon + ' ' + view.story.title), el('p', view.story.type), el('p', view.story.tagline + ' For ' + view.story.min + ' to ' + view.story.max + ' players.')]),
        el('button.quiet', '📖 Choose another story (' + view.stories.length + ')', { id: 'stories', onclick: () => { choosing = true; render(view); root.scrollTop = 0; } }), choice((own() ? SHORT : MODES).map(([id, name, note], i) => [id, name, view.story.length ? view.story.length[i] : note]), s.mode, 'mode'), choice(LEVELS, s.difficulty, 'difficulty'), el('p.hint-text', (own() ? OWN_TEXT : LEVEL_TEXT)[s.difficulty]), el('h2', 'Time to talk'), choice(TALK, s.talk, 'talk'),
        el('button.big', '🌙 Start the mystery', { id: 'start', disabled: !enough(), onclick: () => command({ do: 'start' }) }),
        el('p.center', n + (n === 1 ? ' player is here.' : ' players are here.') + (n < view.story.min ? ' You need ' + (view.story.min - n) + ' more.' : n > view.story.max ? ' This story is for up to ' + view.story.max + '. Choose another one.' : ''))];
    } else if (view.phase === 'reveal') {
      parts = [el('div.title', [el('h1', view.result.title), el('p', view.result.ending)]), el('button.big', '🔁 New mystery', { onclick: () => command({ do: 'again' }) }), el('p.center', 'You can choose another story there.'), el('p.center', 'Or tap 🎮 Games to play something else. Everybody stays in the party.')];
    } else {
      const button = (name, m, more) => el('button', name, Object.assign({ onclick: () => command(m) }, more)), gone = view.players.filter(p => !p.alive).length;
      parts = [el('div.title', [el('h1', view.scene.title), el('p', (view.phase === 'news' || view.phase === 'morning' || view.phase === 'verdict' ? 'Everybody is reading' : view.done + ' of ' + view.of + ' ready') + (gone ? ' · ' + gone + (gone === 1 ? ' ghost' : ' ghosts') : ''))]),
        el('div.controls', [view.paused ? button('▶️ Continue', { do: 'resume' }) : button('⏸️ Pause', { do: 'pause' }), button('➕ 1 more minute', { do: 'extend' }, { disabled: view.phase !== 'discussion' }), button('⏭️ Go on now', { do: 'next' }),
          el('button.end', ending ? 'Tap again to stop this mystery' : '⏹️ Stop this mystery', { onclick: () => { if (ending) { ending = false; command({ do: 'stop' }); } else { ending = true; render(view); setTimeout(() => { if (ending) { ending = false; if (view.phase !== 'lobby') render(view); } }, 4000); } } })]),
        el('p.center', 'You see no secrets here. Tap Play for your own role.')];
    }
    root.replaceChildren(...parts); root.scrollTop = step === String(view.step) ? top : 0; root.dataset.step = view.step;
    share();
  }
  /** The one button the host needs next. The party page also shows it on the Play view. */
  function share() {
    const next = view.paused ? ['resume', '▶️ Continue'] : view.phase === 'lobby' ? (enough() ? ['start', '🌙 Start the mystery'] : ['', '']) : view.phase === 'reveal' ? ['again', '🔁 New mystery'] : view.phase === 'discussion' ? ['next', view.stage ? '⏭️ Go on now' : '🗳️ Vote now'] : ['', ''];
    const running = view.phase !== 'lobby' && view.phase !== 'reveal', actions = running
      ? [view.paused ? ['resume', '▶️ Continue'] : ['pause', '⏸️ Pause'], ['next', view.phase === 'discussion' && !view.stage ? '🗳️ Vote now' : '⏭️ Go on now'], view.phase === 'discussion' && ['extend', '➕ 1 more minute'], ['stop', '⏹️ Stop this mystery', 'Stop this mystery? Nobody wins.']].filter(Boolean)
      : next[0] ? [next] : [];
    const row = (id, label, options) => ({ id, label, value: view.settings[id], options: options.map(o => [o[0], o[1]]) });
    kit.post({ type: 'cinema_host_action', id: next[0], label: next[1], actions: actions.map(([id, label, ask]) => ({ id, label, ask: ask || '' })), settings: (view.stories ? [row('story', 'Story', view.stories.map(x => [x.id, x.icon + ' ' + x.title]))] : []).concat([row('mode', 'Game', MODES), row('difficulty', 'Difficulty', LEVELS), row('talk', 'Time to talk', TALK)]) });
  }
  return {
    saved, message, render, press: id => { if (['resume', 'start', 'again', 'next', 'pause', 'extend', 'stop'].indexOf(id) >= 0) command({ do: id }); },
    choose: (id, value) => { if (['story', 'mode', 'difficulty', 'talk'].indexOf(id) >= 0) command({ do: 'set', [id]: value }); },
    async open(tools) {
      kit = tools;
      if (kit.party.socketUrl) return;
      if (!window.CinemaMysteryStories) throw Error('Host this game from the Android app.');
      await load('scripts/mystery/engine/clues.js'); await load('scripts/mystery/engine/cases.js'); await load('scripts/mystery/engine/game.js');
    }
  };
})();
