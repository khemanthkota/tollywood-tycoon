/*
 * Cinema Mystery: the whole game, without any screen or network. It runs on the host's side only: in the host's page during a
 * Wi-Fi party, and on the server during an online party. All state is plain data. Players and TVs receive publicView() and
 * personalView(); nothing else ever leaves the host.
 */
(function (root, make) {
  if (typeof module === 'object' && module.exports) module.exports = make(require('./clues.js'), require('./cases.js')); else root.CinemaMysteryGame = make(root.CinemaMysteryClues, root.CinemaMysteryCases);
})(typeof self !== 'undefined' ? self : this, function (Clues, makeCases) {
  'use strict';
  const { fill, list, pick, shuffle, holds, suspects } = Clues;
  class MysteryError extends Error {}
  const fail = message => { throw new MysteryError(message); };

  const MIN = 5, MAX = 20, EXTRA = 60000;
  const TALK = [60, 120, 180, 240, 300];
  const SECONDS = { roles: 90, night: 60, morning: 16, investigate: 50, vote: 45, runoff: 35, verdict: 20 };
  const SHAPES = ['round', 'square', 'diamond', 'arch'];
  const SYMBOLS = ['🌙', '⭐', '🌹', '🔔', '🔑', '👑', '🐘', '🐯', '🐟', '🌴', '⚓', '🍎', '🎵', '💎', '🌻', '🐝', '🐢', '🌵', '🍄', '🎈'];
  const badge = i => ({ shape: SHAPES[i % 4], symbol: SYMBOLS[i], color: i % 5 });
  /** How a story talks about its secret player. A story can bring its own words. */
  const WORDS = { icon: '🪞', who: 'the spirit', one: 'One guest is hiding a spirit.', many: '{n} guests are hiding a spirit.', ask: 'Who is the spirit?', was: 'was the spirit! 👻', innocent: 'was innocent. 💔', caught: 'SPIRIT CAUGHT!', wrong: 'WRONG GUEST!', win: 'THE SPIRIT WINS!', face: '👻', villain: '👻 Spirit', investigator: '🔍 Investigator', guest: '🕯️ Guest', card: 'Palace clue', crew: '👻 Your team' };
  const villainCount = n => n < 8 ? 1 : n < 12 ? 2 : n < 16 ? 3 : 4;
  const roomCount = n => n < 8 ? 3 : n < 12 ? 4 : n < 16 ? 5 : 6;
  const DEFAULTS = { story: 'silent-mirror', scenario: '', mode: 'quick', difficulty: 'easy', talk: 120 };

  /** ctx: {stories:{id:story}, random(n)}. Stories are the assembled data files; they are never stored in the state. */
  const storyOf = (s, ctx) => ctx.stories[s.settings.story] || fail('This story is not available.');
  const sceneOf = (s, ctx) => storyOf(s, ctx).scenarios.filter(x => x.id === s.scenario)[0];
  const player = (s, id) => s.players.filter(p => p.id === id)[0];
  const living = s => s.players.filter(p => p.alive);
  const villains = s => s.players.filter(p => p.role === 'villain');
  const nameOf = (s, id) => player(s, id).name;
  const names = (s, ids) => ids.map(id => nameOf(s, id));
  const label = p => p.name;

  function create(settings) { return { version: 1, settings: clean(settings || {}, DEFAULTS), phase: 'lobby', roster: [], players: [], played: [], step: 0, until: 0, pausedLeft: null }; }
  function clean(next, old) {
    const out = Object.assign({}, old);
    if (typeof next.story === 'string' && next.story !== out.story) { out.story = next.story.slice(0, 40); out.scenario = ''; }
    if (typeof next.scenario === 'string') out.scenario = next.scenario.slice(0, 40);
    if (next.mode === 'quick' || next.mode === 'classic') out.mode = next.mode;
    if (['easy', 'medium', 'hard'].indexOf(next.difficulty) >= 0) out.difficulty = next.difficulty;
    if (TALK.indexOf(Number(next.talk)) >= 0) out.talk = Number(next.talk);
    return out;
  }
  /** Someone opened the game. Before the start they take a place; later they watch until the next mystery. */
  function seat(s, id, name) {
    const known = s.roster.filter(p => p.id === id)[0];
    if (known) { if (known.name === name) return false; known.name = name; return true; }
    s.roster.push({ id, name }); return true;
  }
  function unseat(s, id) { const n = s.roster.length; s.roster = s.roster.filter(p => p.id !== id); return s.roster.length !== n; }

  /** What a character says at a big moment. The words are ours, not from any film. */
  function line(s, ctx, kind) { const lines = (storyOf(s, ctx).lines || {})[kind]; return lines && lines.length ? pick(lines, ctx.random) : null; }

  // ---------------------------------------------------------------- Phases
  function enter(s, phase, seconds, now) { s.phase = phase; s.step++; s.length = seconds * 1000; s.until = seconds ? now + seconds * 1000 : 0; s.pausedLeft = null; s.players.forEach(p => { p.done = false; p.act = null; }); }
  /** The rules of a story that has its own game, or null for the possessed guest. */
  const kindOf = story => story && story.kind ? cases.kinds[story.kind] : null;
  const kind = (s, ctx) => kindOf(ctx.stories[s.settings.story]);
  function beginCase(s, ctx, story, scene, rules, seats, now) {
    const bad = new Set(shuffle(s.roster, ctx.random).slice(0, rules.bad(s.roster.length)).map(p => p.id));
    s.players = s.roster.map((p, i) => { const role = bad.has(p.id) ? 'villain' : 'guest'; return { id: p.id, name: p.name, badge: badge(seats[i]), role, first: role, alive: true, out: null, done: false, act: null, notes: [], hinted: true, checked: false, shares: 0, points: 0 }; });
    s.rooms = []; s.night = 0; s.tv = []; s.facts = []; s.history = []; s.where = null; s.result = null; s.last = null; s.runoff = null; s.verdict = null; s.noteId = 0; s.used = {}; s.head = null; s.forms = {}; s.mirror = null;
    rules.begin(s, ctx);
    enter(s, 'roles', SECONDS.roles, now);
  }
  function begin(s, ctx, now) {
    const story = storyOf(s, ctx), n = s.roster.length;
    if (n < Math.max(MIN, story.min)) fail('This mystery needs at least ' + Math.max(MIN, story.min) + ' players. ' + n + ' joined.');
    if (n > Math.min(MAX, story.max)) fail('This mystery is for up to ' + Math.min(MAX, story.max) + ' players.');
    const fresh = story.scenarios.filter(x => s.played.indexOf(x.id) < 0), wanted = story.scenarios.filter(x => x.id === s.settings.scenario)[0];
    const scene = wanted || pick(fresh.length ? fresh : story.scenarios, ctx.random);
    s.scenario = scene.id; s.played = s.played.filter(id => id !== scene.id && (story.scenarios.some(x => x.id === id) || s.played.length < 90)).concat(scene.id); while (s.played.filter(id => story.scenarios.some(x => x.id === id)).length > story.scenarios.length - 1) s.played.splice(s.played.findIndex(id => story.scenarios.some(x => x.id === id)), 1);
    const order = shuffle(s.roster, ctx.random), bad = villainCount(n), seats = shuffle(order.map((_, i) => i), ctx.random);
    const rules = kindOf(story); if (rules) { beginCase(s, ctx, story, scene, rules, seats, now); return; }
    const roles = {}; order.forEach((p, i) => { roles[p.id] = i < bad ? 'villain' : i === bad ? 'investigator' : 'guest'; });
    s.players = s.roster.map((p, i) => ({ id: p.id, name: p.name, badge: badge(seats[i]), role: roles[p.id], first: roles[p.id], alive: true, out: null, done: false, act: null, notes: [], hinted: false, checked: false, shares: 0 }));
    s.k = null; s.forms = {}; s.rooms = scene.rooms.slice(0, roomCount(n)); s.night = 0; s.tv = []; s.facts = []; s.history = []; s.where = null; s.result = null; s.last = null; s.runoff = null; s.verdict = null; s.noteId = 0; s.used = {};
    enter(s, 'roles', SECONDS.roles, now);
  }
  function text(s, ctx, kind, values) {
    const options = storyOf(s, ctx).clues[kind] || fail('Missing clue text: ' + kind), used = s.used[kind] || [];
    const left = options.map((_, i) => i).filter(i => used.indexOf(i) < 0), i = pick(left.length ? left : options.map((_, j) => j), ctx.random);
    s.used[kind] = (left.length ? used : []).concat(i);
    return fill(options[i], values);
  }
  const roomName = (s, id) => s.rooms.filter(r => r.id === id)[0].name;
  function note(s, p, icon, words, more) { p.notes.push(Object.assign({ id: 'n' + ++s.noteId, night: s.night, icon, text: words }, more)); }
  function show(s, item) { s.tv.push(Object.assign({ id: 't' + ++s.noteId, night: s.night }, item)); }
  function learn(s, fact, more) { s.facts.push(Object.assign({}, fact, more)); }
  /** Everybody whose side nobody knows yet, and how many villains are among them. */
  function open(s) { return { unknown: living(s).map(p => p.id), left: living(s).filter(p => p.role === 'villain').length }; }
  function pool(s, extra) {
    const o = open(s), gone = new Set(villains(s).filter(p => !p.alive).map(p => p.id));
    const facts = s.facts.concat(extra || []).map(f => Object.assign({}, f, { set: f.set.filter(id => o.unknown.indexOf(id) >= 0), done: f.set.filter(id => gone.has(id)).length }));
    return suspects(facts, o.unknown, o.left);
  }

  function resolveNight(s, ctx, now) {
    const { random } = ctx, everyone = living(s), bad = new Set(villains(s).map(p => p.id)), rooms = s.rooms.map(r => r.id), before = s.where;
    everyone.forEach(p => {
      p.act = p.act || {};
      if (rooms.indexOf(p.act.room) < 0) p.act.room = pick(rooms, random);
      if (!p.act.person) p.act.person = pick(everyone.filter(x => x !== p && !(p.role === 'villain' && x.role === 'villain')), random).id;
    });
    const votes = {}; everyone.filter(p => p.role === 'villain').forEach(p => { votes[p.act.person] = (votes[p.act.person] || 0) + 1; });
    const top = Math.max(...Object.keys(votes).map(id => votes[id])), victim = player(s, pick(Object.keys(votes).filter(id => votes[id] === top), random));
    const where = {}; everyone.forEach(p => { where[p.id] = p.act.room; });
    const ids = everyone.map(p => p.id), night = { ids, bad, where, rooms, before, victim: victim.id, random, badge: id => player(s, id).badge, order: shuffle(ids, random), partners: shuffle(ids, random) };
    s.where = where; s.night++;

    // What each person remembers. Villains get the same true memories, so all phones look alike.
    everyone.forEach(p => {
      const others = ids.filter(id => id !== p.id && where[id] === where[p.id]);
      note(s, p, '👣', 'You were in ' + roomName(s, where[p.id]) + (others.length ? ' with ' + list(names(s, others)) + '.' : '. Nobody else was there.'));
      const seen = player(s, p.act.person);
      note(s, p, '👁️', 'You saw ' + seen.name + ' go to ' + roomName(s, where[seen.id]) + '.');
    });
    const sign = sceneOf(s, ctx).sign;
    if (sign === 'bell') night.order.forEach((id, i) => note(s, player(s, id), '🔔', 'You were number ' + (i + 1) + ' through the gate.'));
    if (sign === 'dance') for (let i = 0; i + 1 < night.partners.length; i += 2) [[0, 1], [1, 0]].forEach(([a, b]) => note(s, player(s, night.partners[i + a]), '💃', 'You danced with ' + nameOf(s, night.partners[i + b]) + '.'));

    victim.alive = false; victim.out = { how: 'night', night: s.night };
    s.last = { victim: victim.id, line: fill(pick(sceneOf(s, ctx).taken, random), { name: victim.name }) };
    // The magnifying glass is never lost: a guest finds it, and nobody else is told.
    let finder = living(s).filter(p => p.role === 'investigator')[0], record = everyone.filter(p => p.role === 'investigator')[0];
    if (!finder) {
      const guests = living(s).filter(p => p.role === 'guest');
      if (guests.length) { finder = pick(guests, random); finder.role = 'investigator'; note(s, finder, '🔍', storyOf(s, ctx).texts.inherit); }
    }
    s.mirror = finder && record ? { who: finder.id, room: where[record.id], set: ids.filter(id => where[id] === where[record.id]) } : null;

    const made = publicClue(s, ctx, night, sign);
    made.facts.forEach(f => learn(s, f, { shown: true, text: made.text }));
    show(s, { kind: 'clue', sign: made.kind || sign, text: made.text, people: made.shown });
    // Enough to solve it, but not more: innocent people are cleared until few suspects are left.
    const hard = s.settings.difficulty, n = living(s).length, o = open(s), room = hard === 'easy' ? 0 : hard === 'medium' ? 1 : 2;
    const target = Math.max(o.left + room, Math.ceil(n * (s.settings.mode === 'quick' ? .34 : [.45, .55, .65][room]))), ahead = s.mirror ? [Clues.exact(night, s.mirror.set, true)] : [];
    for (let extra = 0; extra < (hard === 'easy' ? 2 : 1); extra++) {
      const left = pool(s, ahead), clear = [...left].filter(id => !bad.has(id));
      if (left.size <= target || !clear.length) break;
      const set = shuffle(clear, random).slice(0, Math.max(1, Math.min(left.size - target, Math.ceil(n / 6)))), words = text(s, ctx, 'vouch', { names: names(s, set) });
      learn(s, Clues.exact(night, set, true), { shown: true, text: words });
      show(s, { kind: 'clue', sign: 'vouch', text: words, people: set });
    }
    // On Hard, each villain receives a false card. The seal check exposes it.
    if (hard === 'hard') living(s).filter(p => p.role === 'villain').forEach(p => {
      const others = shuffle(living(s).filter(x => x !== p), random).slice(0, 1 + random(2)).map(x => x.id), set = shuffle([p.id].concat(others), random);
      note(s, p, '🎭', text(s, ctx, 'forged', { names: names(s, set), room: pick(s.rooms, random).name }), { forged: true });
    });
    enter(s, 'morning', SECONDS.morning + 5 * (s.tv.filter(t => t.night === s.night).length - 1), now);
  }
  function publicClue(s, ctx, night, sign) {
    const found = Clues.sign(night, sign), hard = s.settings.difficulty === 'hard';
    if (!found) {
      const clear = shuffle(living(s).filter(p => p.role !== 'villain'), night.random).slice(0, 1).map(p => p.id);
      return { kind: 'vouch', facts: [Clues.exact(night, clear, true)], shown: clear, text: text(s, ctx, 'vouch', { names: names(s, clear) }) };
    }
    const real = found.kind, v = Object.assign({}, found.values);
    ['room', 'from', 'to'].forEach(k => { if (typeof v[k] === 'string' && v[k]) v[k] = roomName(s, v[k]); });
    ['out', 'lit', 'rooms', 'loud', 'quiet'].forEach(k => { if (v[k]) v[k] = v[k].map(id => roomName(s, id)); });
    const named = found.people && (found.always || !hard);
    if (found.people) v.names = names(s, found.people);
    if (found.extra) v.extra = names(s, found.extra);
    return { kind: real, facts: found.facts, shown: named ? found.people.concat(found.extra || []) : [], text: text(s, ctx, real + (found.trail ? 'Trail' : '') + (named || !found.people ? '' : 'Hard'), v) };
  }

  function startInvestigation(s, ctx, now) {
    enter(s, 'investigate', SECONDS.investigate, now);
    const m = s.mirror, p = m && player(s, m.who);
    s.second = false;
    if (!p || !p.alive) return;
    const bad = new Set(villains(s).map(x => x.id)), n = m.set.filter(id => bad.has(id)).length, seen = m.set.length - n, t = storyOf(s, ctx).texts;
    learn(s, { set: m.set, op: '=', n }, { known: true, holder: p.id });
    note(s, p, '🪞', fill(t.record, { room: roomName(s, m.room), names: names(s, m.set), n: m.set.length, k: seen }), { proof: true });
    // Wrong room: the small hand mirror gives a second chance. On Easy it always does.
    s.second = n === 0 || s.settings.difficulty === 'easy';
  }
  function finishInvestigation(s, ctx, now) {
    const bad = new Set(villains(s).map(x => x.id));
    living(s).forEach(p => {
      const two = p.act && p.act.people; if (!two) return;
      p.looked = (p.looked || 0) + 1; if (two.some(id => bad.has(id))) p.found = (p.found || 0) + 1;
      if (p.role === 'investigator' && s.second) {
        const n = two.filter(id => bad.has(id)).length, t = storyOf(s, ctx).texts;
        learn(s, { set: two, op: '=', n }, { known: true, holder: p.id });
        note(s, p, '🔍', fill(t.hand, { names: names(s, two), k: 2 - n }), { proof: true });
      } else {
        const together = s.where[two[0]] === s.where[two[1]];
        note(s, p, '🤔', together ? 'You remember now: ' + list(names(s, two)) + ' were in the same room last night.' : list(names(s, two)) + ' were in different rooms last night.');
      }
    });
    s.players.forEach(p => { p.shares = 0; });
    enter(s, 'discussion', s.settings.talk, now);
  }
  function finishVote(s, ctx, now) {
    const totals = {}; living(s).forEach(p => { const id = p.act && p.act.person; if (id) totals[id] = (totals[id] || 0) + 1; });
    const ids = Object.keys(totals), top = ids.length ? Math.max(...ids.map(id => totals[id])) : 0, first = ids.filter(id => totals[id] === top), again = s.phase === 'runoff';
    s.history.push({ night: s.night, runoff: again, totals: ids.sort((a, b) => totals[b] - totals[a]).map(id => ({ id, votes: totals[id] })), silent: living(s).length - ids.reduce((sum, id) => sum + totals[id], 0) });
    if (first.length > 1 && !again) { s.runoff = first; enter(s, 'runoff', SECONDS.runoff, now); return; }
    s.runoff = null;
    const out = first.length === 1 ? player(s, first[0]) : null;
    if (out) { out.alive = false; out.out = { how: 'vote', night: s.night }; }
    s.verdict = { id: out ? out.id : null, villain: !!out && out.role === 'villain', tie: first.length > 1, tally: s.history[s.history.length - 1].totals.map(t => ({ id: t.id, n: t.votes })) };
    s.verdict.line = line(s, ctx, !out ? 'tie' : s.verdict.villain ? 'caught' : 'innocent');
    s.history[s.history.length - 1].out = s.verdict.id;
    enter(s, 'verdict', SECONDS.verdict, now);
  }
  function winner(s) {
    const bad = living(s).filter(p => p.role === 'villain').length, good = living(s).length - bad;
    return bad === 0 ? 'guests' : bad >= good ? 'villains' : null;
  }
  /** Fun prizes for the end, one for each player at most. Votes are secret, so no prize says how somebody voted. */
  function awards(s, ctx, won) {
    const got = {}, out = [], votes = {}, count = (n, one) => n + ' ' + one + (n === 1 ? '' : 's');
    s.history.forEach(h => h.totals.forEach(t => { votes[t.id] = (votes[t.id] || 0) + t.votes; }));
    const most = (list, value) => { const free = list.filter(p => !got[p.id] && value(p) > 0), top = Math.max(0, ...free.map(value)); return free.filter(p => value(p) === top)[0]; };
    const give = (p, icon, title, text) => { if (p) { got[p.id] = true; out.push({ id: p.id, icon, title, text }); } };
    const bad = villains(s).slice().sort((a, b) => Number(b.alive) - Number(a.alive) || (votes[a.id] || 0) - (votes[b.id] || 0))[0], good = s.players.filter(p => p.role !== 'villain');
    const rules = kind(s, ctx), w = words(s, ctx);
    if (!rules || !rules.blind) give(bad, '🎭', 'Best Liar', !s.history.length ? (won === 'villains' ? 'Fooled everybody to the very end!' : 'Almost got away with it.') : votes[bad.id] ? (votes[bad.id] < 3 ? 'Only ' : '') + count(votes[bad.id], 'vote') + ' against ' + w.who + '.' : 'Not one vote against ' + w.who + '!');
    const poor = most(good, p => votes[p.id] || 0); if (poor) give(poor, '😇', 'Most Suspected Innocent', count(votes[poor.id], 'vote') + ', and all of them wrong!');
    const sharp = most(good, p => p.points || 0); if (sharp) { give(sharp, '🧠', 'Sharpest Mind', count(sharp.points, 'right choice') + ' tonight.'); give(good.filter(p => !got[p.id] && !p.points)[0], '🌫️', 'Lost in the Fog', 'Not one right choice tonight!'); }
    give(most(good, p => p.found || 0), '🦅', 'Eagle Eye', 'Looked straight at the spirit.');
    give(most(good, p => p.found ? 0 : p.looked || 0), '🙈', 'Worst Detective', 'Checked everybody except the spirit.');
    const loud = most(good, p => p.told || 0); if (loud) give(loud, '📢', 'Star Witness', 'Showed ' + count(loud.told, 'clue') + ' to everybody.');
    give(most(good, p => p.hinted ? 1 : 0), '🌫️', 'Helpful Ghost', 'Kept helping from the other side.');
    return out.slice(0, 4);
  }
  function words(s, ctx) { const story = ctx.stories[s.settings.story]; return Object.assign({}, WORDS, story && story.words); }
  function finish(s, ctx, won, now) {
    if (s.k) s.players.forEach(p => { p.first = p.role; });
    const bad = villains(s), t = storyOf(s, ctx).texts, seen = new Set();
    // Which clues pointed where, in the order they appeared.
    const why = s.k ? s.k.why.slice(0, 40) : s.facts.filter(f => f.shown && !seen.has(f.text) && seen.add(f.text)).map(f => {
      const guilty = bad.filter(p => s.facts.some(g => g.shown && g.text === f.text && g.set.indexOf(p.id) >= 0 && g.n > 0));
      return { text: f.text, means: guilty.length ? list(guilty.map(label)) + (guilty.length > 1 ? ' were there.' : ' was the one.') : t.cleared };
    });
    s.result = { winner: won, title: won === 'guests' ? t.guestsWin : t.villainsWin, why: why.slice(-6), ending: sceneOf(s, ctx).ending, villains: bad.map(p => p.id), line: won === 'guests' && s.verdict && s.verdict.line || line(s, ctx, won === 'guests' ? 'caught' : 'won'), awards: awards(s, ctx, won) };
    enter(s, 'reveal', 0, now);
  }

  /** Moves on when time is up, or when everybody who can act has acted. */
  function advance(s, ctx, now) {
    const rules = kind(s, ctx);
    if (rules && s.phase === 'roles') { rules.start(s, ctx, now); return; }
    if (rules && ['task', 'news', 'discussion'].indexOf(s.phase) >= 0) { rules.step(s, ctx, now); return; }
    if (rules && s.phase === 'verdict') { finish(s, ctx, s.verdict.villain ? 'guests' : 'villains', now); return; }
    if (s.phase === 'roles') enter(s, 'night', SECONDS.night, now);
    else if (s.phase === 'night') resolveNight(s, ctx, now);
    else if (s.phase === 'morning') { const won = winner(s); if (won) finish(s, ctx, won, now); else startInvestigation(s, ctx, now); }
    else if (s.phase === 'investigate') finishInvestigation(s, ctx, now);
    else if (s.phase === 'discussion') enter(s, 'vote', SECONDS.vote, now);
    else if (s.phase === 'vote' || s.phase === 'runoff') finishVote(s, ctx, now);
    else if (s.phase === 'verdict') {
      const won = s.settings.mode === 'quick' ? (s.verdict.villain ? 'guests' : 'villains') : winner(s);
      if (won) finish(s, ctx, won, now); else enter(s, 'night', SECONDS.night, now);
    }
  }
  const WAITING = ['roles', 'task', 'night', 'investigate', 'discussion', 'vote', 'runoff'];
  function settle(s, ctx, now) { if (WAITING.indexOf(s.phase) >= 0 && living(s).every(p => p.done)) advance(s, ctx, now); }
  function tick(s, ctx, now) {
    if (!s.until || s.pausedLeft !== null || now < s.until) return false;
    advance(s, ctx, now); return true;
  }
  /** After the host's phone was away, the clock continues where it stopped. */
  function restore(s, savedAt, now) { if (s.until && s.pausedLeft === null) s.until = Math.max(now + 5000, s.until + Math.max(0, now - savedAt)); return s; }

  // ---------------------------------------------------------------- What players may do
  const other = (s, p, id, choices) => { const x = player(s, id); if (!x || !x.alive || x === p || (choices && choices.indexOf(id) < 0)) fail('Choose another player.'); return id; };
  function act(s, ctx, id, m, now) {
    const p = player(s, id);
    if (s.phase === 'lobby' || !p) fail('Wait for the next mystery to start.');
    if (m.step !== s.step) fail('That moment has passed.');
    if (s.pausedLeft !== null) fail('The host paused the game.');
    if (s.until && now >= s.until) fail('Time is up.');
    if (m.do === 'hint') return hint(s, ctx, p, m);
    if (!p.alive) fail('Ghosts can only send one hint.');
    if (m.do === 'share') return share(s, p, m);
    if (m.do === 'check') return check(s, p, m);
    if (p.done) fail('You have already chosen.');
    if (s.phase === 'roles' && m.do === 'ready' || s.phase === 'discussion' && m.do === 'ready') p.done = true;
    else if (s.phase === 'task' && m.do === 'task') cases.submit(s, p, m);
    else if (s.phase === 'night' && m.do === 'night') {
      if (!s.rooms.some(r => r.id === m.room)) fail('Choose a room.');
      other(s, p, m.person); if (p.role === 'villain' && player(s, m.person).role === 'villain') fail('Choose a guest, not your own team.');
      p.act = { room: m.room, person: m.person }; p.done = true;
    } else if (s.phase === 'investigate' && m.do === 'compare') {
      const two = Array.isArray(m.people) ? m.people : [];
      if (two.length !== 2 || two[0] === two[1]) fail('Choose two players.');
      p.act = { people: two.map(x => other(s, p, x)) }; p.done = true;
    } else if ((s.phase === 'vote' || s.phase === 'runoff') && m.do === 'vote') {
      p.act = { person: m.person ? (kind(s, ctx) && kind(s, ctx).self && m.person === p.id && (!s.runoff || s.runoff.indexOf(p.id) >= 0) ? p.id : other(s, p, m.person, s.runoff)) : null }; p.done = true;
    } else fail('That is not possible now.');
    settle(s, ctx, now);
  }
  function share(s, p, m) {
    if (s.phase !== 'discussion') fail('Share clues during the discussion.');
    const n = p.notes.filter(x => x.id === m.note)[0] || fail('Clue not found.');
    if (n.shared) fail('Everybody already sees this clue.');
    if (p.shares >= 2) fail('You can share two clues a day.');
    n.shared = true; p.shares++; p.told = (p.told || 0) + 1;
    show(s, { kind: 'shared', from: p.id, text: '“' + n.text + '”', forged: !!n.forged, note: n.id });
  }
  /** Hard only: one look at the wax seal of a shared card. */
  function check(s, p, m) {
    if (s.settings.difficulty !== 'hard' || s.phase !== 'discussion') fail('There is no seal to check.');
    if (p.checked) fail('You have already used your seal check.');
    const item = s.tv.filter(x => x.id === m.card && x.kind === 'shared' && x.from !== p.id)[0] || fail('Choose a card shared by someone else.');
    p.checked = true;
    note(s, p, '🔏', item.forged ? 'The seal is FALSE. ' + nameOf(s, item.from) + '’s card is a fake: ' + item.text : 'The seal is real. ' + nameOf(s, item.from) + '’s card is true: ' + item.text, { proof: true });
  }
  const HINTS = ['investigate', 'discussion'];
  /** Three true hints. None of them names the culprit. */
  function hints(s, ctx, p) {
    const alive = living(s), bad = alive.filter(x => x.role === 'villain'), good = alive.filter(x => x.role !== 'villain'), seed = (s.night * 31 + p.badge.symbol.codePointAt(0)) % 997, at = (items, k) => items[(seed + k * 7) % items.length];
    if (!bad.length || good.length < 2) return [];
    const one = at(bad, 0), pair = [good[seed % good.length], good[(seed + 1) % good.length]], three = [one].concat(pair).sort((a, b) => a.name < b.name ? -1 : 1);
    const corners = one.badge.shape === 'square' || one.badge.shape === 'diamond', same = alive.filter(x => (x.badge.shape === 'square' || x.badge.shape === 'diamond') === corners), t = storyOf(s, ctx).texts;
    const out = [{ id: 'clear', text: fill(t.hintClear, { name: at(good, 2).name }), set: [at(good, 2).id], op: '=', n: 0 }, { id: 'three', text: fill(t.hintThree, { names: three.map(label) }), set: three.map(x => x.id), op: '>=', n: 1 }];
    if (same.length > 1) out.push({ id: 'shape', text: corners ? t.hintCorners : t.hintRound, set: same.map(x => x.id), op: '>=', n: 1 });
    return out;
  }
  const canHint = (s, p) => !p.alive && p.role !== 'villain' && !p.hinted && HINTS.indexOf(s.phase) >= 0;
  function hint(s, ctx, p, m) {
    if (!canHint(s, p)) fail(p.hinted ? 'You have already sent your hint.' : 'You cannot send a hint now.');
    const h = hints(s, ctx, p).filter(x => x.id === m.hint)[0] || fail('Choose one of the hints.');
    p.hinted = true; learn(s, { set: h.set, op: h.op, n: h.n }, { known: true, shown: true, text: h.text });
    show(s, { kind: 'ghost', from: p.id, text: h.text });
  }

  // ---------------------------------------------------------------- What the host may do
  function command(s, ctx, m, now) {
    const running = s.phase !== 'lobby' && s.phase !== 'reveal';
    switch (m.do) {
      case 'set': if (running) fail('Settings can change between mysteries.'); s.settings = clean(m, s.settings); break;
      case 'start': if (s.phase !== 'lobby') fail('The mystery has already started.'); begin(s, ctx, now); break;
      case 'pause': if (!running || s.pausedLeft !== null) fail('Nothing to pause.'); s.pausedLeft = Math.max(0, s.until - now); break;
      case 'resume': if (s.pausedLeft === null) fail('The game is not paused.'); s.until = now + Math.max(3000, s.pausedLeft); s.pausedLeft = null; break;
      case 'extend': if (s.phase !== 'discussion') fail('More time is for the discussion.'); if (s.pausedLeft === null) s.until += EXTRA; else s.pausedLeft += EXTRA; break;
      case 'next': if (!running) fail('Nothing to skip.'); s.pausedLeft = null; advance(s, ctx, now); break;
      case 'again': case 'stop': if (s.phase === 'lobby') fail('Already in the lobby.'); s.phase = 'lobby'; s.step++; s.until = 0; s.pausedLeft = null; s.players = []; s.result = null; s.k = null; s.forms = {}; break;
      default: fail('Unknown host action.');
    }
  }

  // ---------------------------------------------------------------- What leaves the host
  const face = p => ({ id: p.id, name: p.name, badge: p.badge, alive: p.alive, out: p.out ? p.out.how : '' });
  function publicView(s, ctx, now) {
    const story = ctx.stories[s.settings.story], base = { type: 'mystery_state', phase: s.phase, step: s.step, settings: s.settings, story: story && { id: story.id, title: story.title, tagline: story.tagline, min: story.min, max: story.max, how: story.how || null, length: story.length || null, type: story.type || '' }, words: words(s, ctx),
      total: s.length || null, paused: s.pausedLeft !== null, left: s.pausedLeft !== null ? s.pausedLeft : s.until ? Math.max(0, s.until - now) : null };
    if (s.phase === 'lobby') return Object.assign(base, { stories: Object.keys(ctx.stories).map(id => { const x = ctx.stories[id]; return { id, title: x.title, type: x.type || '', icon: x.words ? x.words.icon : WORDS.icon, min: x.min, max: x.max }; }), players: s.roster.map(p => ({ id: p.id, name: p.name })) });
    const scene = sceneOf(s, ctx), alive = living(s), quiet = ['roles', 'task', 'night', 'investigate', 'discussion', 'vote', 'runoff'].indexOf(s.phase) >= 0;
    const rules = kind(s, ctx), acting = s.phase === 'task' ? alive.filter(p => s.forms[p.id]) : alive;
    const out = Object.assign(base, { night: s.night, scene: { title: scene.title, opening: scene.opening }, rooms: s.rooms.map(r => ({ id: r.id, name: r.name, icon: r.icon })),
      players: s.players.map(face), villains: villains(s).length, done: quiet ? acting.filter(p => p.done).length : 0, of: acting.length,
      board: s.tv.map(t => ({ id: t.id, night: t.night, kind: t.kind, sign: t.sign || '', text: t.text, from: t.from || '', people: t.people || [] })) });
    if (rules && ['task', 'news', 'discussion', 'vote', 'runoff'].indexOf(s.phase) >= 0) out.stage = Object.assign({ head: s.head }, rules.view(s, ctx));
    if (s.phase === 'morning') out.morning = s.last;
    if (s.phase === 'runoff') out.runoff = s.runoff;
    if (s.phase === 'verdict') out.verdict = s.verdict;
    if (s.phase === 'reveal') out.result = Object.assign({}, s.result, { roles: s.players.map(p => ({ id: p.id, role: p.first })), votes: s.history });
    return out;
  }
  function personalView(s, ctx, id, now) {
    const rules = kind(s, ctx);
    const p = player(s, id);
    if (s.phase === 'lobby' || !p) return { watching: s.phase !== 'lobby' };
    const story = storyOf(s, ctx), shown = rules && rules.blind ? 'guest' : p.role, role = story.roles[shown], me = { role: shown, title: role.title, icon: role.icon, goal: role.goal, alive: p.alive, done: p.done,
      notes: p.notes.map(n => ({ id: n.id, night: n.night, icon: n.icon, text: n.text, shared: !!n.shared, forged: !!n.forged, proof: !!n.proof })), shares: Math.max(0, 2 - p.shares) };
    if (!p.alive) { me.title = story.roles.ghost.title; me.icon = story.roles.ghost.icon; me.goal = story.roles.ghost.goal; if (canHint(s, p)) me.hints = hints(s, ctx, p).map(h => ({ id: h.id, text: h.text })); me.hinted = p.hinted; return me; }
    if (s.phase === 'task') me.form = p.done ? null : s.forms[p.id] || null;
    if (p.role === 'villain' && (!rules || rules.team !== false)) me.team = villains(s).filter(x => x !== p).map(x => ({ id: x.id, name: x.name, alive: x.alive, picked: s.phase === 'night' && x.act ? x.act.person : '' }));
    if (s.phase === 'night') { me.ask = role.night; me.choices = living(s).filter(x => x !== p && !(p.role === 'villain' && x.role === 'villain')).map(x => x.id); }
    if (s.phase === 'investigate') { me.ask = p.role === 'investigator' && s.second ? story.texts.askHand : story.texts.askCompare; me.choices = living(s).filter(x => x !== p).map(x => x.id); }
    if (s.phase === 'vote' || s.phase === 'runoff') me.choices = living(s).filter(x => (x !== p || rules && rules.self) && (!s.runoff || s.runoff.indexOf(x.id) >= 0)).map(x => x.id);
    if (s.phase === 'discussion') { me.canShare = p.shares < 2; me.canCheck = s.settings.difficulty === 'hard' && !p.checked; }
    if (p.act && p.done) me.chose = { room: p.act.room || '', person: p.act.person || '', people: p.act.people || [] };
    return me;
  }
  const cases = makeCases({ enter, note, show, text, finish, living, villains, player, nameOf, fail, scene: sceneOf, SECONDS });
  const inProgress = s => s.phase !== 'lobby' && s.phase !== 'reveal';

  /** Joins a story's data files. Only listed scenarios are playable. */
  function assemble(files) { return Object.assign({}, files.story, { roles: files.roles, clues: files.clues.clues, texts: files.clues.texts, scenarios: files.scenarios }); }
  return { create, seat, unseat, act, command, tick, restore, publicView, personalView, inProgress, assemble, villainCount, roomCount, MysteryError, MIN, MAX,
    inside: { pool, holds, villains, living, player, cases: cases.kinds } };
});
