/*
 * Cinema Mystery for one person: the whole game runs inside this page, and computer players take the other places.
 * It needs no party, no TV and no internet. There is no clock: the story goes on when the person is ready.
 */
window.CinemaMysterySolo = (() => {
  'use strict';
  const KEY = 'cinema-mystery-solo', SAVE = 'cinema-mystery-solo-game', ME = 'me';
  const NAMES = ['Anu', 'Ravi', 'Meena', 'Kiran', 'Sita', 'Arjun', 'Leela', 'Hari', 'Nina', 'Dev', 'Tara', 'Mohan', 'Priya', 'Raj', 'Uma', 'Sam'];
  const LEVELS = [['easy', 'Easy', 'Best to learn'], ['medium', 'Medium', 'Fewer clues'], ['hard', 'Hard', 'No help']], LENGTH = [['quick', '⚡ Short'], ['classic', '🏰 Long']];
  const random = bound => { const limit = Math.floor(4294967296 / bound) * bound, box = new Uint32Array(1); do crypto.getRandomValues(box); while (box[0] >= limit); return box[0] % bound; };
  const load = src => new Promise((ok, no) => { const s = document.createElement('script'); s.src = src; s.onload = ok; s.onerror = () => no(Error('The game did not load. Try again.')); document.body.appendChild(s); });
  const read = key => { try { return JSON.parse(localStorage.getItem(key) || 'null'); } catch (e) { return null; } };
  const write = (key, value) => { try { if (value) localStorage.setItem(key, JSON.stringify(value)); else localStorage.removeItem(key); } catch (e) { /* only a convenience */ } };
  let kit, Game, Bots, stories = {}, ctx, options, state = null, memory = null, chat = [], queue = [], talked = -1, step = -1, timer = 0, choosing = false, hurry = false, stopping = false;
  const now = () => Date.now(), bots = () => state.players.filter(p => p.id !== ME).map(p => p.id), mine = () => state.players.filter(p => p.id === ME)[0];
  const icon = story => story.words ? story.words.icon : '🪞';
  const fits = (story, n) => n >= story.min && n <= story.max;

  // ---------------------------------------------------------------- The game goes on
  function publish() {
    if (state.phase !== 'verdict') state.until = 0;
    if (state.step !== step) { step = state.step; clearTimeout(timer); timer = 0; Bots.learn(state, ctx, memory); if (state.phase === 'discussion') { if (talked !== step) { talked = step; hurry = false; chat = []; queue = Bots.talk(state, ctx, bots(), memory); } } else queue = []; plan(700); }
    write(SAVE, state.phase === 'reveal' ? null : { state, memory, chat, queue, talked, at: now() });
    kit.receive(Game.publicView(state, ctx, now()), Game.personalView(state, ctx, ME, now()));
  }
  function plan(wait) { clearTimeout(timer); timer = setTimeout(beat, wait); }
  const tryAct = (id, action) => { try { Game.act(state, ctx, id, Object.assign({ step: state.step }, action), now()); return true; } catch (error) { if (!(error instanceof Game.MysteryError)) console.error(error); return false; } };
  function next() { Game.command(state, ctx, { do: 'next' }, now()); publish(); }
  /** One small move of the computer players, then the next one. */
  function beat() {
    timer = 0; if (!state || state.phase === 'reveal') return;
    if (state.phase === 'verdict') { if (state.until && state.length - (state.until - now()) >= 9000) { state.until = 0; publish(); } else if (state.until) plan(400); return; }
    if (state.phase === 'news' || state.phase === 'morning') return;
    if (state.phase === 'discussion') {
      if (queue.length) { line(queue.shift()); while (hurry && queue.length) line(queue.shift()); if (state.phase === 'discussion') { publish(); plan(hurry ? 200 : 1300); } return; }
      if (!hurry) return; const at = state.step; bots().forEach(id => { const p = Game.inside.player(state, id); if (state.step === at && p.alive && !p.done) tryAct(id, { do: 'ready' }); else if (state.step === at && !p.alive) { const a = Bots.decide(state, ctx, id, memory); if (a) tryAct(id, a); } });
      if (state.step === at) next(); else publish(); return;
    }
    const at = state.step;
    for (const id of bots()) { const action = Bots.decide(state, ctx, id, memory); if (action && tryAct(id, action)) { publish(); if (state.step === at) plan(220); return; } }
    // Only the person can still do something. If not, the story goes on alone.
    const me = mine(), view = Game.personalView(state, ctx, ME, now()), waiting = me.alive && !me.done && (state.phase !== 'task' || view.form);
    if (!waiting && state.step === at) next();
  }
  /** A clue says “You saw…”. The person who shows it says “I saw…”. */
  const iSay = text => /^When /.test(text) ? text : text.replace(/\bYou were\b/g, 'I was').replace(/\byou were\b/g, 'I was').replace(/\bYou are\b/g, 'I am').replace(/\b(with|beside|near|to|for|saw|behind) you\b/g, '$1 me').replace(/\b[Yy]ou\b/g, 'I').replace(/\bYour\b/g, 'My').replace(/\byour\b/g, 'my');
  /** Somebody says a line, or puts a clue in front of everybody. */
  function line(x) {
    if (!x.note) { chat.push({ from: x.from, text: x.text }); return; }
    const p = Game.inside.player(state, x.from), n = p.notes.filter(y => y.id === x.note)[0]; if (n && tryAct(x.from, { do: 'share', note: x.note })) chat.push({ from: x.from, clue: true, text: n.icon + ' ' + iSay(n.text) });
  }
  function act(action) {
    const was = state.step;
    try { Game.act(state, ctx, ME, action, now()); } catch (error) { if (!(error instanceof Game.MysteryError)) console.error(error); kit.notice(error instanceof Game.MysteryError ? error.message : 'Try again.'); return; }
    if (action.do === 'share') { const n = mine().notes.filter(x => x.id === action.note)[0]; chat.push({ from: ME, clue: true, text: n.icon + ' ' + iSay(n.text) }); }
    if (action.do === 'ready' && state.phase === 'discussion') { hurry = true; }
    publish(); if (state.step === was) plan(250);
  }
  /** The person says who looks guilty. The computer players listen, and answer. */
  function accuse(id) {
    const p = Game.inside.player(state, id), out = Bots.answer(state, ctx, bots(), memory, ME, id);
    chat.push({ from: ME, text: 'I think it is ' + p.name + '.' }); queue = out.concat(queue); kit.closeSheet(); publish(); plan(700);
  }
  function help() {
    const a = Bots.decide(state, ctx, ME, memory), draft = kit.draft(), name = id => Game.inside.player(state, id).name; if (!a) { kit.notice('Follow your own feeling here.'); return; }
    if (a.do === 'task') { draft.answers = a.answer; kit.notice('💡 This is a good choice. You can change it.'); }
    else if (a.do === 'vote') { if (!a.person) { kit.notice('No clue is strong enough yet.'); return; } draft.person = a.person; kit.notice('💡 The clues point most to ' + name(a.person) + '.'); }
    else if (a.do === 'compare') { draft.people = a.people; kit.notice('💡 Compare ' + a.people.map(name).join(' and ') + '.'); }
    else if (a.do === 'night') { draft.room = a.room; kit.notice('💡 Try ' + name(a.person) + '.'); }
    kit.render();
  }

  // ---------------------------------------------------------------- What this mode adds to the phone screens
  function talk() {
    const { el, badge, who } = kit;
    return el('div.talk', chat.map(x => el('div.say' + (x.from === ME ? '.mine' : '') + (x.clue ? '.clue' : ''), [badge(who(x.from)), el('p', [el('b', (x.from === ME ? 'You' : who(x.from).name) + (x.clue ? ' shows a clue' : '')), x.text])])).concat(queue.length ? [el('p.typing', '…')] : []), { id: 'talk' });
  }
  const go = (label, onclick) => kit.el('button.big', label, { id: 'go', onclick });
  function dress(view, me, parts) {
    const { el } = kit, playing = me.alive && !me.done, easy = state.settings.difficulty !== 'hard';
    if (view.phase === 'discussion') {
      const at = parts.findIndex(x => x && x.tagName === 'BUTTON'), extra = [el('h2', '💬 What they say'), talk()];
      if (me.alive) extra.push(el('button.quiet', '👉 Say who you suspect', { id: 'suspect', onclick: () => kit.openSheet('suspect') }));
      if (at < 0) parts.push(...extra); else parts.splice(at, 0, ...extra);
      if (!me.alive) parts.push(go(hurry ? 'One moment…' : 'Continue ▶', () => { hurry = true; plan(50); }));
    } else if (view.phase === 'news' || view.phase === 'morning' || view.phase === 'verdict' && kit.truth()) parts.push(go('Continue ▶', next));
    else if (view.phase === 'reveal') parts.splice(3, 0, el('p.center.mineend', (mine().role === 'villain') === (view.result.winner !== 'guests') ? '🏆 You win!' : '😅 You lost this time. Try again!'), go('🔁 Play this story again', () => start()), el('button.quiet', '📖 Choose another story', { id: 'other', onclick: home }));
    else if (playing && easy && (view.phase === 'task' && me.form || ['vote', 'runoff', 'investigate', 'night'].indexOf(view.phase) >= 0)) {
      parts.push(el('button.quiet', '💡 Help me choose', { id: 'help', onclick: help })); if (view.phase !== 'night' && chat.length) parts.push(el('button.quiet', '💬 What did they say?', { id: 'heard', onclick: () => kit.openSheet('talk') }));
    }
    return parts;
  }
  function sheet(kind, close) {
    const { el } = kit;
    if (kind === 'talk') return el('div', [close, el('h2', '💬 What they said'), talk()]);
    if (kind === 'suspect') return el('div', [el('h2', '👉 Who do you suspect?'), el('p', 'Everybody hears it. Some people may change their vote.'), kit.people(state.players.filter(p => p.alive && p.id !== ME).map(p => p.id), [], accuse), close]);
    return null;
  }

  // ---------------------------------------------------------------- The start screen
  function choice(list, key) { const { el } = kit; return el('div.choice', list.map(([id, name, note]) => { const on = String(options[key]) === String(id), b = el('button' + (on ? '.on' : ''), [el('b', name), note && el('small', note)], { onclick: () => { options[key] = id; write(KEY, options); home(); } }); b.setAttribute('aria-pressed', String(on)); return b; })); }
  function home() {
    clearTimeout(timer); state = null; step = -1; stopping = false; kit.idle(); const { el, root } = kit, story = stories[options.story], saved = read(SAVE), top = root.dataset.step === 'home' ? root.scrollTop : 0;
    const counts = [4, 5, 6, 7, 8, 9].filter(n => fits(story, n + 1)); if (counts.indexOf(options.bots) < 0) options.bots = counts.reduce((a, b) => Math.abs(b - options.bots) < Math.abs(a - options.bots) ? b : a);
    const rows = Object.keys(stories).map(id => { const x = stories[id], b = el('button.story' + (id === options.story ? '.on' : ''), [el('span', icon(x)), el('div', [el('b', x.title), el('small', x.type)])], { onclick: () => { options.story = id; write(KEY, options); choosing = false; home(); } }); b.setAttribute('aria-pressed', String(id === options.story)); return b; });
    const name = el('input', undefined, { id: 'name', value: options.name, maxLength: 14, placeholder: 'Your name', autocomplete: 'off', oninput: () => { options.name = name.value; write(KEY, options); } }); name.setAttribute('aria-label', 'Your name');
    root.replaceChildren(...(choosing ? [el('div.title', [el('h1', '📖 Choose a story')]), el('div.stories', rows), el('button.quiet', '← Back', { onclick: () => { choosing = false; home(); } })] : [
      el('div.title', [el('h1', icon(story) + ' ' + story.title), el('p', story.type), el('p', story.tagline)]),
      saved && saved.state && stories[saved.state.settings.story] && el('button.big.green', '▶️ Continue: ' + stories[saved.state.settings.story].title, { id: 'resume', onclick: () => resume(saved) }),
      el('button.quiet', '📖 Choose another story (' + rows.length + ')', { id: 'stories', onclick: () => { choosing = true; home(); root.scrollTop = 0; } }),
      el('ol.how', (story.how || []).map(x => el('li', plain(x)))),
      el('button.big', '🌙 Start the mystery', { id: 'start', onclick: start }),
      el('h2', 'Computer players'), choice(counts.map(n => [n, String(n)]), 'bots'), choice(LEVELS, 'difficulty'), choice(LENGTH.map(([id, name], i) => [id, name, story.length[i]]), 'mode'), el('h2', 'Your name'), name,
      el('p.center', 'No party and no internet needed. Take all the time you want.')]).filter(Boolean));
    root.scrollTop = top; root.dataset.step = 'home';
  }
  const plain = text => text.replace(/\bon the TV\b/g, 'on the screen').replace(/\bThe TV (asks|shows)/g, 'The screen $1').replace(/\bthe TV\b/g, 'the screen');
  function start() {
    write(KEY, options); chat = []; queue = []; talked = -1; step = -1; memory = Bots.memory(); choosing = false;
    state = Game.create({ story: options.story, mode: options.mode, difficulty: options.difficulty, talk: 60 });
    const typed = options.name.trim(), own = !typed || /^you$/i.test(typed) ? 'Hero' : typed, names = NAMES.filter(n => n.toLowerCase() !== own.toLowerCase()); for (let i = names.length - 1; i > 0; i--) { const j = random(i + 1); [names[i], names[j]] = [names[j], names[i]]; }
    Game.seat(state, ME, own); for (let i = 0; i < options.bots; i++) Game.seat(state, 'c' + i, names[i]);
    Game.command(state, ctx, { do: 'start' }, now()); publish();
  }
  function resume(saved) { state = Game.restore(saved.state, saved.at, now()); memory = saved.memory; chat = saved.chat || []; queue = saved.queue || []; talked = saved.talked; hurry = false; step = -1; publish(); }
  function stop() { if (!stopping) { stopping = true; kit.notice('Tap ✕ again to leave this story. You can continue it later.'); setTimeout(() => { stopping = false; }, 3500); return; } kit.closeSheet(); home(); }
  return {
    act, dress, sheet, stop, plain,
    async open(tools) {
      kit = tools; if (!window.CinemaMysteryStories) throw Error('Open this game in the Android app.');
      for (const file of ['engine/clues', 'engine/cases', 'engine/game', 'engine/bots']) await load('scripts/mystery/' + file + '.js');
      Game = window.CinemaMysteryGame; Bots = window.CinemaMysteryBots(Game); JSON.parse(window.CinemaMysteryStories.load()).stories.forEach(files => { stories[files.story.id] = Game.assemble(files); }); ctx = { stories, random };
      options = Object.assign({ story: 'silent-mirror', mode: 'quick', difficulty: 'easy', bots: 5, name: '' }, read(KEY)); if (!stories[options.story]) options.story = 'silent-mirror'; home();
    }
  };
})();
