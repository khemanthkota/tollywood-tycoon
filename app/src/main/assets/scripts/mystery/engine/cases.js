/*
 * The rules of the nine stories that are not about a possessed guest. Each kind is a different game, built from the same
 * moments: a task on every phone, news on the TV, a discussion, and sometimes a vote. Nobody is sent out of the game before
 * the end. Like the rest of the engine this runs only on the host's side, and all state is plain data in s.k.
 */
(function (root, make) { if (typeof module === 'object' && module.exports) module.exports = make(require('./clues.js')); else root.CinemaMysteryCases = make(root.CinemaMysteryClues); })(typeof self !== 'undefined' ? self : this, function (Clues) {
  'use strict';
  const { list, pick, shuffle } = Clues;
  const range = n => Array.from({ length: n }, (_, i) => i);
  /** T: the tools of game.js (enter, note, show, text, finish, living, villains, player, nameOf). */
  return function (T) {
    const { enter, note, show, text, finish, living, villains, player, nameOf, fail } = T;
    const TASK = 50, NEWS = 15;
    const names = (s, ids) => ids.map(id => nameOf(s, id));
    const quick = s => s.settings.mode === 'quick', level = s => s.settings.difficulty;
    const scene = (s, ctx) => T.scene(s, ctx);
    const option = (id, icon, words) => ({ id: String(id), icon: icon || '', text: words || '' });
    const people = (id, label, ids, count) => ({ id, label, people: true, count: count || 1, options: ids.map(x => option(x)) });
    const choose = (id, label, options, more) => Object.assign({ id, label, count: 1, options }, more);

    /** Asks the players something. make(p) gives the form of one player, or null for somebody who only waits. */
    function task(s, now, head, make, seconds) {
      enter(s, 'task', seconds || TASK, now); s.head = head; s.forms = {};
      s.players.forEach(p => { const form = make(p); if (form) s.forms[p.id] = form; else p.done = true; });
    }
    function news(s, now, head, seconds) { enter(s, 'news', seconds || NEWS, now); s.head = head; }
    function talk(s, now, head, part) { s.players.forEach(p => { p.shares = 0; }); enter(s, 'discussion', Math.max(40, Math.round(s.settings.talk * (part || 1))), now); s.head = head; }
    function vote(s, now) { s.head = null; enter(s, 'vote', T.SECONDS.vote, now); }
    /** What everybody chose. Somebody who did nothing in time gets a random answer that the rules allow. */
    function answers(s, random) {
      const out = {};
      Object.keys(s.forms).forEach(id => { const p = player(s, id), given = p.act && p.act.answer; out[id] = {};
        s.forms[id].parts.forEach(part => { out[id][part.id] = given ? given[part.id] : shuffle(part.options.map(o => o.id), random).slice(0, part.count); }); });
      return out;
    }
    const totals = values => { const n = {}; values.forEach(v => { n[v] = (n[v] || 0) + 1; }); return n; };
    function most(values, random, count) { const n = totals(values), order = shuffle(Object.keys(n), random).sort((a, b) => n[b] - n[a]); return count ? order.slice(0, count) : order[0]; }
    const point = p => { p.points = (p.points || 0) + 1; };
    const clue = (s, words, ids) => show(s, { kind: 'clue', sign: '', text: words, people: ids || [] });
    const why = (s, words, means) => { s.k.why.push({ text: words, means }); };

    const kinds = {
      // ------------------------------------------------------------------ The Missing Hour: break a false alibi
      alibi: {
        bad: n => n < 8 ? 1 : 2,
        begin(s, ctx) {
          const r = ctx.random, c = scene(s, ctx), n = s.players.length, places = c.places.slice(0, n < 8 ? 4 : 5), hours = c.hours.slice(0, quick(s) ? 3 : 4), H = r(hours.length), X = r(places.length), bad = villains(s).map(p => p.id);
          const where = hours.map((_, h) => { const w = {}; s.players.forEach(p => { w[p.id] = r(places.length); });
            if (h === H) { const rest = shuffle(s.players.filter(p => p.role !== 'villain').map(p => p.id), r), others = range(places.length).filter(i => i !== X); rest.forEach((id, i) => { w[id] = i < others.length ? others[i] : pick(others, r); }); bad.forEach(id => { w[id] = X; }); }
            return w; });
          s.k = { places, hours, H, X, where, claims: [], why: [] };
          s.players.forEach(p => hours.forEach((hour, h) => {
            const with_ = s.players.filter(q => q !== p && where[h][q.id] === where[h][p.id]).map(q => q.name), at = 'At ' + hour + ' you were in ' + places[where[h][p.id]].name + (with_.length ? ' with ' + list(with_) + '.' : '. You were alone.');
            note(s, p, h === H && p.role === 'villain' ? '🤫' : '🕰️', h === H && p.role === 'villain' ? 'The truth: at ' + hour + ' you were in ' + places[X].name + '. That is when it happened. Say something else!' : at, { proof: h === H && p.role === 'villain' });
          }));
          if (level(s) === 'easy') clue(s, text(s, ctx, 'both', { what: c.what, room: places[X].name, hour: hours[H] })); else clue(s, text(s, ctx, 'room', { what: c.what, room: places[X].name }));
        },
        ask(s, ctx, now) {
          const k = s.k, h = k.claims.length, spots = k.places.map((p, i) => option(i, p.icon, p.name.replace(/^the /, '')));
          task(s, now, { title: 'Where were you at ' + k.hours[h] + '?', sub: 'Answer on your phone. Then everybody sees every answer.' }, p => {
            const mine = k.where[h][p.id], liar = p.role === 'villain';
            return { title: 'Where were you at ' + k.hours[h] + '?', text: liar ? (h === k.H ? 'You did it at this hour. Choose a place where you were NOT.' : 'You were in ' + k.places[mine].name + '. You may tell the truth.') : 'Your memory is clear. Tell it to everybody.',
              parts: [choose('room', '', liar ? (h === k.H ? spots.filter((_, i) => i !== k.X) : spots) : [spots[mine]])], button: 'Say it' };
          });
        },
        start(s, ctx, now) { this.ask(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random;
          if (s.phase === 'task') {
            const got = answers(s, r), h = k.claims.length, said = {}; Object.keys(got).forEach(id => { said[id] = Number(got[id].room[0]); }); k.claims.push(said);
            const real = i => s.players.filter(p => k.where[h][p.id] === i).length, claimed = i => s.players.filter(p => said[p.id] === i).length, odd = range(k.places.length).filter(i => i !== k.X && real(i) !== claimed(i)), other = range(k.places.length).filter(i => !(h === k.H && i === k.X));
            const spot = odd.length && level(s) !== 'hard' ? pick(odd, r) : pick(other, r);
            clue(s, text(s, ctx, 'count', { room: k.places[spot].name, hour: k.hours[h], n: real(spot) }));
            if (h === k.H) villains(s).forEach(p => why(s, p.name + ' said: “At ' + k.hours[h] + ' I was in ' + k.places[said[p.id]].name + '.”', 'A lie. ' + p.name + ' was in ' + k.places[k.X].name + '.'));
            else if (villains(s).some(p => said[p.id] !== k.where[h][p.id])) villains(s).filter(p => said[p.id] !== k.where[h][p.id]).forEach(p => why(s, p.name + ' also lied about ' + k.hours[h] + '.', 'The truth was ' + k.places[k.where[h][p.id]].name + '.'));
            news(s, now, { title: 'What everybody says', sub: 'Were you in the same place? Then you know who is lying.' }); return;
          }
          if (s.phase === 'news') {
            if (k.claims.length < k.hours.length) { this.ask(s, ctx, now); return; }
            if (level(s) === 'medium') clue(s, text(s, ctx, 'hour', { what: scene(s, ctx).what, hour: k.hours[k.H] }));
            if (level(s) === 'hard') { const pair = [k.H, pick(range(k.hours.length).filter(h => h !== k.H), r)].sort(); clue(s, text(s, ctx, 'two', { what: scene(s, ctx).what, hour: k.hours[pair[0]], other: k.hours[pair[1]] })); }
            talk(s, now, { title: 'Whose alibi is false?', sub: 'Who was with you? Who was not?' }); return;
          }
          vote(s, now);
        },
        view(s) { const k = s.k; return { table: k.claims.length ? { head: k.hours.slice(0, k.claims.length), rows: s.players.map(p => ({ id: p.id, cells: k.claims.map(c => k.places[c[p.id]].icon) })), key: k.places.map(p => p.icon + ' ' + p.name.replace(/^the /, '')) } : null }; }
      },

      // ------------------------------------------------------------------ Three Faces: the mask moves to somebody new every night
      mask: {
        bad: n => n < 11 ? 1 : 2, team: false,
        begin(s, ctx) { const n = s.players.length; s.k = { places: scene(s, ctx).places.slice(0, n < 8 ? 3 : n < 12 ? 4 : 5), nights: quick(s) ? 3 : 4, night: 0, path: [villains(s).map(p => p.id)], why: [] }; },
        ask(s, ctx, now) {
          const k = s.k; k.night++; s.night = k.night;
          task(s, now, { title: 'Night ' + k.night + ' of ' + k.nights, sub: 'Choose where you go. The mask jumps to somebody in the same place.' }, p => ({ title: 'Night ' + k.night + ': where do you go?', text: p.role === 'villain' ? '🎭 You wear the mask now. It will jump to somebody who goes where you go.' : 'If the mask is there, it can jump to you.', parts: [choose('room', '', k.places.map((x, i) => option(i, x.icon, x.name.replace(/^the /, ''))))], button: 'Go there' }));
        },
        start(s, ctx, now) { this.ask(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random;
          if (s.phase === 'task') {
            const got = answers(s, r), where = {}; Object.keys(got).forEach(id => { where[id] = Number(got[id].room[0]); });
            s.players.forEach(p => { const others = s.players.filter(q => q !== p && where[q.id] === where[p.id]).map(q => q.name); note(s, p, '👣', 'Night ' + k.night + ': you were in ' + k.places[where[p.id]].name + (others.length ? ' with ' + list(others) + '.' : '. Nobody else came.')); });
            (k.trail = k.trail || []).push(where);
            const holders = villains(s).map(p => p.id), next = [], moved = [];
            holders.forEach(id => { const free = s.players.filter(p => holders.indexOf(p.id) < 0 && next.indexOf(p.id) < 0 && where[p.id] === where[id]); if (free.length) { next.push(pick(free, r).id); moved.push(where[id]); } else next.push(id); });
            holders.filter(id => next.indexOf(id) < 0).forEach(id => { const p = player(s, id); p.role = 'guest'; note(s, p, '😌', 'The mask left your face in ' + k.places[where[id]].name + '. You did not see who has it now. You play for the guests again!', { proof: true, d: { left: k.night, group: s.players.filter(q => q !== p && where[q.id] === where[id]).map(q => q.id) } }); });
            next.filter(id => holders.indexOf(id) < 0).forEach(id => { const p = player(s, id); p.role = 'villain'; note(s, p, '🎭', 'Night ' + k.night + ': the mask is on YOUR face now! Hide it.', { proof: true }); });
            holders.forEach((id, i) => why(s, 'Night ' + k.night + ', ' + k.places[where[id]].name, next[i] === id ? 'The mask stayed with ' + nameOf(s, id) + '.' : 'The mask went from ' + nameOf(s, id) + ' to ' + nameOf(s, next[i]) + '.'));
            k.path.push(next);
            const quiet = range(k.places.length).filter(i => moved.indexOf(i) < 0);
            if (!moved.length) clue(s, text(s, ctx, 'stay', {}));
            else if (level(s) === 'easy') clue(s, text(s, ctx, 'moved', { room: k.places[pick(moved, r)].name }));
            else if (level(s) === 'medium') { const pair = shuffle([pick(moved, r), pick(quiet, r)], r); clue(s, text(s, ctx, 'either', { room: k.places[pair[0]].name, other: k.places[pair[1]].name })); }
            else clue(s, text(s, ctx, 'quiet', { room: k.places[pick(quiet, r)].name }));
            news(s, now, { title: 'Morning after night ' + k.night, sub: 'Look at your phone. Is the mask on your face now?' }, 14); return;
          }
          if (s.phase === 'news') { if (k.night < k.nights && quick(s)) { this.ask(s, ctx, now); return; } talk(s, now, { title: k.night < k.nights ? 'Where is the mask now?' : 'Who wears the mask NOW?', sub: 'Did it leave you? Say who was in the room!' }, k.night < k.nights ? .5 : 1); return; }
          if (k.night < k.nights) this.ask(s, ctx, now); else vote(s, now);
        },
        view(s) { const k = s.k; return { slots: range(k.nights).map(i => ({ icon: i < k.night ? '🎭' : '🌙', text: 'Night ' + (i + 1), on: i < k.night })) }; }
      },

      // ------------------------------------------------------------------ The Last Witness: testimony that does not fit
      testimony: {
        bad: n => n < 7 ? 1 : n < 11 ? 2 : 3,
        begin(s, ctx) {
          const r = ctx.random, c = scene(s, ctx), questions = shuffle(c.questions, r).slice(0, quick(s) ? 4 : 5), truth = questions.map(() => r(3)), good = s.players.filter(p => p.role !== 'villain').map(p => p.id);
          const seen = questions.map(q => ({})); questions.forEach((_, q) => shuffle(good, r).forEach((id, i) => { if (i < 2 || r(100) < 55) seen[q][id] = truth[q]; }));
          good.forEach(id => { while (seen.filter(x => id in x).length < 2) seen[r(questions.length)][id] = null; }); seen.forEach((x, q) => Object.keys(x).forEach(id => { x[id] = truth[q]; }));
          // Honest people can be wrong too. They know that they are not sure.
          const blurry = {}; shuffle(good, r).slice(0, level(s) === 'easy' ? 0 : level(s) === 'medium' || good.length < 6 ? 1 : 2).forEach(id => { const q = shuffle(range(questions.length), r).filter(i => !(id in seen[i]) || Object.keys(seen[i]).length > 2)[0]; if (q === undefined) return; blurry[id] = q; seen[q][id] = (truth[q] + 1 + r(2)) % 3; });
          s.k = { questions, truth, seen, blurry, said: [], photos: shuffle(range(questions.length), r).slice(0, level(s) === 'easy' ? 3 : level(s) === 'medium' ? 2 : 1), why: [] };
          s.players.forEach(p => questions.forEach((q, i) => {
            if (p.role === 'villain') note(s, p, '🤫', q.ask + ' The truth is “' + q.options[truth[i]] + '”.', { proof: true });
            else if (p.id in seen[i]) note(s, p, blurry[p.id] === i ? '🌫️' : '👁️', q.ask + ' You saw “' + q.options[seen[i][p.id]] + '”.' + (blurry[p.id] === i ? ' But it was dark. You may be wrong.' : ''));
          }));
        },
        ask(s, ctx, now) {
          const k = s.k, i = k.said.length, q = k.questions[i], left = k.questions.length - i;
          task(s, now, { title: q.ask, sub: 'Every witness answers at the same time.' }, p => {
            const all = q.options.map((x, o) => option(o, '', x)), unsure = option('x', '🤷', 'I did not see it');
            if (p.role !== 'villain') return { title: q.ask, text: p.id in k.seen[i] ? (k.blurry[p.id] === i ? 'It was dark. You think this is right, but you are not sure.' : 'You saw this clearly.') : 'You did not see it.', parts: [choose('say', '', (p.id in k.seen[i] ? [all[k.seen[i][p.id]]] : []).concat(unsure))], button: 'Answer' };
            const lies = k.said.filter((x, j) => x[p.id] !== 'x' && Number(x[p.id]) !== k.truth[j]).length, must = 2 - lies >= left;
            return { title: q.ask, text: 'The truth is “' + q.options[k.truth[i]] + '”. ' + (must ? 'Now you must lie!' : 'You must lie ' + (2 - lies > 0 ? (2 - lies === 1 ? 'once more' : 'twice') : 'no more. You may tell the truth') + '.'), parts: [choose('say', '', must ? all.filter((_, o) => o !== k.truth[i]) : all.concat(unsure))], button: 'Answer' };
          });
        },
        start(s, ctx, now) { this.ask(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random;
          if (s.phase === 'task') {
            const got = answers(s, r), said = {}, i = k.said.length, q = k.questions[i]; Object.keys(got).forEach(id => { said[id] = got[id].say[0]; }); k.said.push(said);
            villains(s).filter(p => said[p.id] !== 'x' && Number(said[p.id]) !== k.truth[i]).forEach(p => why(s, q.ask + ' ' + p.name + ' said “' + q.options[said[p.id]] + '”.', 'A lie. It was “' + q.options[k.truth[i]] + '”.'));
            if (k.photos.indexOf(i) >= 0) clue(s, text(s, ctx, 'photo', { ask: q.ask, answer: '“' + q.options[k.truth[i]] + '”' }));
            news(s, now, { title: q.ask, sub: k.photos.indexOf(i) >= 0 ? 'The proof is on the screen!' : 'Do the answers fit together?' }, 13); return;
          }
          if (s.phase === 'news') { if (k.said.length < k.questions.length) this.ask(s, ctx, now); else talk(s, now, { title: 'Who is a false witness?', sub: 'A wrong answer can be an honest mistake. Two are not.' }); return; }
          vote(s, now);
        },
        view(s) { const k = s.k; return { table: k.said.length ? { head: k.questions.slice(0, k.said.length).map(q => q.short), rows: s.players.map(p => ({ id: p.id, cells: k.said.map((x, i) => x[p.id] === 'x' ? '–' : k.questions[i].options[x[p.id]]) })) } : null }; }
      },

      // ------------------------------------------------------------------ The Sealed Shrine: put the stones in order, with a thief in the group
      shrine: {
        bad: n => n < 8 ? 1 : n < 12 ? 2 : 3,
        rules(size) {
          const out = [], all = range(size);
          all.forEach(a => { out.push({ kind: 'at', a, i: 0 }, { kind: 'at', a, i: size - 1 }); all.forEach(i => out.push({ kind: 'notAt', a, i })); all.forEach(b => { if (a !== b) out.push({ kind: 'before', a, b }); if (a < b) out.push({ kind: 'next', a, b }, { kind: 'apart', a, b }); if (a !== b) out.push({ kind: 'after1', a, b }); }); });
          return out;
        },
        fits(c, order) { const a = order.indexOf(c.a), b = order.indexOf(c.b); return c.kind === 'at' ? a === c.i : c.kind === 'notAt' ? a !== c.i : c.kind === 'before' ? a < b : c.kind === 'next' ? Math.abs(a - b) === 1 : c.kind === 'apart' ? Math.abs(a - b) > 1 : b - a === 1; },
        words(s, ctx, c) { const stones = s.k.stones, n = stones.length, place = i => i === 0 ? 'first' : i === n - 1 ? 'last' : ['first', 'second', 'third', 'fourth', 'fifth'][i]; return text(s, ctx, c.kind, { a: stones[c.a].icon + ' ' + stones[c.a].name, b: c.b === undefined ? '' : stones[c.b].icon + ' ' + stones[c.b].name, place: c.i === undefined ? '' : place(c.i) }); },
        orders(size) { const out = [], go = (left, done) => { if (!left.length) out.push(done); left.forEach(x => go(left.filter(y => y !== x), done.concat(x))); }; go(range(size), []); return out; },
        begin(s, ctx) {
          const r = ctx.random, size = quick(s) ? 4 : 5, order = shuffle(range(size), r); s.k = { stones: scene(s, ctx).stones.slice(0, size), order, tries: [], max: level(s) === 'hard' ? 2 : 3, used: [], why: [] };
          const direct = level(s) === 'easy' ? 2 : level(s) === 'medium' ? 1 : 0, truths = shuffle(this.rules(size).filter(c => this.fits(c, order)), r).sort((a, b) => Number(b.kind === 'at') * (direct > 0) - Number(a.kind === 'at') * (direct > 0));
          let left = this.orders(size), key = [], ats = 0;
          for (const c of truths) { if (left.length === 1) break; if (c.kind === 'at' && ats >= direct) continue; const next = left.filter(o => this.fits(c, o)); if (next.length < left.length) { left = next; key.push(c); if (c.kind === 'at') ats++; } }
          const good = shuffle(s.players.filter(p => p.role !== 'villain'), r), spare = shuffle(truths.filter(c => key.indexOf(c) < 0 && c.kind !== 'at'), r), deal = key.concat(spare.slice(0, Math.max(0, good.length - key.length)));
          deal.forEach((c, i) => { note(s, good[i % good.length], '📜', this.words(s, ctx, c), { d: { c } }); });
          key.forEach(c => why(s, this.words(s, ctx, c), 'True.'));
          villains(s).forEach(p => { { const c = pick(spare, r); note(s, p, '📜', this.words(s, ctx, c), { d: { c } }); } const lie = pick(this.rules(size).filter(c => c.kind !== 'notAt' && !this.fits(c, order)), r), words = this.words(s, ctx, lie); note(s, p, '🎭', words, { forged: true, d: { c: lie } }); note(s, p, '🤫', 'The real order is ' + order.map(i => s.k.stones[i].icon).join(' ') + '. Do not let them find it!', { proof: true }); why(s, p.name + ' had: ' + words, 'A fake card!'); });
        },
        discuss(s, now) { const left = s.k.max - s.k.tries.length; talk(s, now, { title: 'In which order do the stones go?', sub: 'Everybody has a piece of the rule. ' + (left === 1 ? 'This is the last try!' : left + ' tries are left.') }, s.k.tries.length ? .6 : 1); },
        start(s, ctx, now) { this.discuss(s, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random, size = k.stones.length;
          if (s.phase === 'discussion') { task(s, now, { title: 'Press the stones', sub: 'Tap them in order on your phone. The group’s choice counts.' }, () => ({ title: 'Tap the stones in order', text: 'First stone first.', parts: [choose('order', '', k.stones.map((x, i) => option(i, x.icon, x.name)), { count: size, order: true })], button: 'Press the stones' })); return; }
          if (s.phase === 'task') {
            const got = answers(s, r), votes = Object.keys(got).map(id => got[id].order.map(Number)), order = [];
            range(size).forEach(i => { order.push(Number(most(votes.map(v => v[i]).filter(x => order.indexOf(x) < 0).concat(range(size).filter(x => order.indexOf(x) < 0 && !votes.some(v => v[i] === x)).slice(0, votes.some(v => order.indexOf(v[i]) < 0) ? 0 : 1)), r))); });
            Object.keys(got).forEach((id, j) => { if (votes[j].every((x, i) => x === k.order[i])) point(player(s, id)); });
            const ok = order.map((x, i) => x === k.order[i]); k.tries.push({ order, ok, right: ok.filter(Boolean).length });
            news(s, now, ok.every(Boolean) ? { title: 'The door opens! ✨', sub: 'Every stone is in its place.' } : { title: (ok.filter(Boolean).length || 'No') + (ok.filter(Boolean).length === 1 ? ' stone is right' : ' stones are right'), sub: k.tries.length < k.max ? 'The door stays shut. Think again!' : 'The door closes forever.' }, 12); return;
          }
          const last = k.tries[k.tries.length - 1];
          if (last.right === size) finish(s, ctx, 'guests', now); else if (k.tries.length >= k.max) finish(s, ctx, 'villains', now); else this.discuss(s, now);
        },
        view(s) { const k = s.k, last = k.tries[k.tries.length - 1]; return { slots: last && s.phase !== 'task' ? last.order.map((x, i) => ({ icon: k.stones[x].icon, text: String(i + 1), on: last.right === k.stones.length || level(s) === 'easy' && last.ok[i] })) : k.stones.map(x => ({ icon: x.icon, text: x.name, on: false })), table: k.tries.length ? { head: ['Order', 'Right'], rows: k.tries.map((t, i) => ({ label: 'Try ' + (i + 1), cells: [t.order.map(x => k.stones[x].icon).join(' '), String(t.right)] })) } : null, meter: { good: 0, bad: k.tries.filter(t => t.right < k.stones.length).length, need: k.max, badText: 'Tries used', goodText: '' } }; }
      },

      // ------------------------------------------------------------------ The Seventh Case: six old files, one hand behind four of them
      cases: {
        bad: n => n < 10 ? 1 : n < 16 ? 2 : 3,
        begin(s, ctx) {
          const r = ctx.random, c = scene(s, ctx), traits = c.traits, bad = villains(s), profile = {}, guilty = traits.map(() => r(3));
          bad.forEach(p => { profile[p.id] = guilty.slice(); });
          s.players.filter(p => p.role !== 'villain').forEach((p, i) => { let mine; if (i < 4) { mine = guilty.slice(); mine[i] = (mine[i] + 1 + r(2)) % 3; } else do mine = traits.map(() => r(3)); while (mine.every((x, j) => x === guilty[j])); profile[p.id] = mine; });
          const linked = shuffle(range(6), r).slice(0, 4), order = shuffle(range(4), r), files = range(6).map(f => { const i = linked.indexOf(f), t = i >= 0 ? order[i] : r(4); return { linked: i >= 0, sign: i >= 0 ? c.sign : c.other, trait: t, value: i >= 0 ? guilty[t] : (guilty[t] + 1 + r(2)) % 3 }; });
          s.k = { traits, profile, files, names: c.files, rounds: quick(s) ? 2 : 3, round: 0, open: [], sign: c.sign, guilty, why: [] };
          clue(s, text(s, ctx, 'seventh', { sign: c.sign }));
          files.forEach((f, i) => { if (f.linked) why(s, 'File ' + (i + 1) + ', ' + c.files[i] + ': ' + f.sign + '.', 'The same hand. The person ' + traits[f.trait].values[f.value].clue + '.'); });
        },
        sign(s, ctx, f) { return text(s, ctx, 'sign', { file: 'File ' + (f + 1), place: s.k.names[f], sign: s.k.files[f].sign }); },
        trait(s, ctx, f) { const x = s.k.files[f]; return text(s, ctx, 'trait', { file: 'File ' + (f + 1), place: s.k.names[f], clue: s.k.traits[x.trait].values[x.value].clue }); },
        deal(s, ctx, now) {
          const k = s.k, r = ctx.random; k.round++; s.night = k.round;
          const pages = []; range(6).forEach(f => { if (f % 2 === (k.round - 1) % 2 || k.round > 2) pages.push(['sign', f]); }); range(6).forEach(f => { if (f % 2 === k.round % 2 || k.round > 2) pages.push(['trait', f]); });
          const good = shuffle(s.players.filter(p => p.role !== 'villain'), r), order = good.concat(villains(s)), stack = shuffle(pages, r);
          stack.forEach((x, i) => note(s, good[i % good.length], '🗂️', this[x[0]](s, ctx, x[1]), { d: { t: x[0], f: x[1] } }));
          order.slice(stack.length).concat(stack.length < good.length ? [] : villains(s)).filter((p, i, all) => all.indexOf(p) === i).forEach(p => { const x = pick(stack, r); note(s, p, '🗂️', this[x[0]](s, ctx, x[1]), { d: { t: x[0], f: x[1] } }); });
          task(s, now, { title: 'Which file do we open?', sub: 'Round ' + k.round + ' of ' + k.rounds + '. The file with the most votes opens for everybody.' }, () => ({ title: 'Which file do we open?', text: 'Case 7 had this sign: ' + k.sign + '. Look for files with the same sign.', parts: [choose('file', '', range(6).filter(f => k.open.indexOf(f) < 0).map(f => option(f, '🗂️', 'File ' + (f + 1) + ': ' + k.names[f])))], button: 'Open it' }));
        },
        start(s, ctx, now) { this.deal(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random;
          if (s.phase === 'task') {
            const got = answers(s, r), f = Number(most(Object.keys(got).map(id => got[id].file[0]), r)); k.open.push(f); Object.keys(got).forEach(id => { if (k.files[Number(got[id].file[0])].linked) point(player(s, id)); });
            clue(s, this.sign(s, ctx, f)); clue(s, this.trait(s, ctx, f)); news(s, now, { title: 'File ' + (f + 1) + ' is open', sub: k.names[f] }, 14); return;
          }
          if (s.phase === 'news') { talk(s, now, { title: k.round < k.rounds ? 'Which files belong together?' : 'Who fits every linked file?', sub: 'Share your pages. Trust only files with the sign of Case 7.' }, k.round < k.rounds ? .6 : 1); return; }
          if (k.round < k.rounds) this.deal(s, ctx, now); else vote(s, now);
        },
        view(s) { const k = s.k; return { table: { head: k.traits.map(t => t.name), rows: s.players.map(p => ({ id: p.id, cells: k.profile[p.id].map((v, i) => k.traits[i].values[v].icon) })), key: [].concat(...k.traits.map(t => t.values.map(v => v.icon + ' ' + v.text))) } }; }
      },

      // ------------------------------------------------------------------ The Palace Oath: guess who is next, and protect them
      oath: {
        bad: n => n < 8 ? 1 : n < 12 ? 2 : n < 16 ? 3 : 4,
        begin(s, ctx) { const n = s.players.length; s.k = { need: quick(s) ? 2 : 3, saved: 0, struck: 0, past: [], night: 0, lamps: n < 14 ? 1 : 2, target: '', why: [] }; },
        plot(s, ctx, now) {
          const k = s.k, bad = villains(s).map(p => p.id); k.night++; s.night = k.night;
          task(s, now, { title: 'Night ' + k.night + ': the oath wakes', sub: 'Everybody chooses one person on the phone.' }, p => p.role === 'villain'
            ? { title: 'Who does the curse take tonight?', text: 'You and your team decide. Later, lead the guests to the wrong person.', parts: [people('who', '', s.players.filter(q => bad.indexOf(q.id) < 0 && k.past.indexOf(q.id) < 0).map(q => q.id))], button: 'Choose' }
            : { title: 'Who do you watch tonight?', text: 'You will feel if the curse is coming for this person.', parts: [people('who', '', s.players.filter(q => q !== p).map(q => q.id))], button: 'Watch' });
        },
        start(s, ctx, now) { this.plot(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random, bad = villains(s).map(p => p.id);
          if (s.phase === 'task' && !k.target) {
            const got = answers(s, r); k.target = most(bad.map(id => got[id].who[0]), r);
            s.players.filter(p => p.role !== 'villain').forEach(p => { const who = got[p.id].who[0], hit = who === k.target, cold = hit || bad.indexOf(who) >= 0; note(s, p, '🪔', level(s) === 'hard' ? 'You watched ' + nameOf(s, who) + '. ' + (cold ? 'It felt ice cold. The curse is near this person, or IN this person.' : 'It felt warm and safe.') : 'You watched ' + nameOf(s, who) + '. ' + (hit ? 'The curse IS coming for this person tonight!' : 'The curse is not coming for this person tonight.'), { d: { who, hot: level(s) === 'hard' ? cold : hit, night: k.night } }); });
            const n = s.players.length, size = Math.max(3, Math.round(n * (level(s) === 'easy' ? .34 : level(s) === 'medium' ? .45 : .5))), others = shuffle(s.players.filter(p => p.id !== k.target).map(p => p.id), r).slice(0, size - 1), set = shuffle(others.concat(k.target), r);
            k.omen = text(s, ctx, 'omen', { names: names(s, set) }); clue(s, k.omen, set);
            talk(s, now, { title: 'Who is in danger tonight?', sub: 'You can protect ' + (k.lamps === 1 ? 'one person' : k.lamps + ' people') + '. Somebody here wants you to be wrong.' }, .6); return;
          }
          if (s.phase === 'discussion') { task(s, now, { title: 'Light a lamp', sub: k.lamps === 1 ? 'The person with the most lamps is safe tonight.' : 'The ' + k.lamps + ' people with the most lamps are safe tonight.' }, () => ({ title: 'Who do you protect?', text: 'Nobody sees your choice.', parts: [people('who', '', s.players.map(p => p.id))], button: 'Light the lamp' }), 40); return; }
          if (s.phase === 'task') {
            const got = answers(s, r), safe = most(Object.keys(got).map(id => got[id].who[0]), r, k.lamps), t = k.target, hit = safe.indexOf(t) >= 0; Object.keys(got).forEach(id => { if (got[id].who[0] === t) point(player(s, id)); });
            k.past.push(t); k.target = ''; if (hit) k.saved++; else k.struck++; k.lines = (k.lines || []).concat({ id: t, hit });
            why(s, 'Night ' + k.night + ': the curse came for ' + nameOf(s, t) + '.', hit ? 'Your lamps held.' : 'The lamps were with ' + list(names(s, safe)) + '.');
            clue(s, text(s, ctx, hit ? 'saved' : 'struck', { name: nameOf(s, t) }), [t]); news(s, now, { title: hit ? nameOf(s, t) + ' is safe! 🪔' : 'The curse took ' + nameOf(s, t) + '’s luck 💀', sub: hit ? 'The lamps burned all night.' : nameOf(s, t) + ' stays in the game. A seal of the palace is broken.' }, 13); return;
          }
          if (k.saved >= k.need) finish(s, ctx, 'guests', now); else if (k.struck >= k.need) finish(s, ctx, 'villains', now); else this.plot(s, ctx, now);
        },
        view(s) { const k = s.k; return { meter: { good: k.saved, bad: k.struck, need: k.need, goodText: 'Saved', badText: 'Broken seals' } }; }
      },

      // ------------------------------------------------------------------ Tomorrow's Broadcast: decode the prediction before it happens
      broadcast: {
        bad: n => n < 7 ? 1 : n < 11 ? 2 : 3,
        begin(s, ctx) {
          const r = ctx.random, c = scene(s, ctx), rounds = quick(s) ? 3 : 5, pm = shuffle(range(4), r), em = shuffle(range(4), r), ps = shuffle(range(4), r), es = shuffle(range(4), r);
          s.k = { places: c.places, events: c.events, ps: c.placeSigns, es: c.eventSigns, pm, em, plan: range(rounds).map(i => [ps[i % 4], es[(i + (i > 3 ? 1 : 0)) % 4]]), rounds, need: quick(s) ? 2 : 3, round: 0, good: 0, bad: 0, last: null, why: [] };
        },
        show(s, ctx, now) {
          const k = s.k, r = ctx.random, [p, e] = k.plan[k.round]; k.round++; k.last = null; s.night = k.round;
          const means = (part, sign, x) => text(s, ctx, 'means', { sign: (part ? k.es : k.ps)[sign].icon + ' ' + (part ? k.es : k.ps)[sign].name, thing: (part ? k.events : k.places)[x].name }), not = (part, sign, x) => text(s, ctx, 'not', { sign: (part ? k.es : k.ps)[sign].icon + ' ' + (part ? k.es : k.ps)[sign].name, thing: (part ? k.events : k.places)[x].name });
          const card = (yes, part, sign, x) => ({ text: (yes ? means : not)(part, sign, x), d: { part, sign, x, yes } }), nots = [].concat(range(4).filter(x => x !== k.pm[p]).map(x => card(false, 0, p, x)), range(4).filter(x => x !== k.em[e]).map(x => card(false, 1, e, x))), half = r(2), good = shuffle(s.players.filter(x => x.role !== 'villain'), r);
          const deck = (level(s) === 'easy' ? [card(true, 0, p, k.pm[p]), card(true, 1, e, k.em[e])] : level(s) === 'medium' ? [half ? card(true, 1, e, k.em[e]) : card(true, 0, p, k.pm[p])] : []).concat(level(s) === 'medium' ? shuffle(nots.slice(half ? 0 : 3, half ? 3 : 6), r).concat(shuffle(nots.slice(half ? 3 : 0, half ? 6 : 3), r)) : shuffle(nots, r));
          range(Math.max(good.length, Math.min(6, deck.length))).forEach(i => note(s, good[i % good.length], '📻', deck[i % deck.length].text, { d: deck[i % deck.length].d }));
          const wrong = r(2), x = wrong ? (k.em[e] + 1 + r(3)) % 4 : (k.pm[p] + 1 + r(3)) % 4, fake = card(true, wrong, wrong ? e : p, x);
          villains(s).forEach(v => { note(s, v, '🎭', fake.text, { forged: true, d: fake.d }); note(s, v, '🤫', 'The truth: ' + k.events[k.em[e]].name + ', ' + k.places[k.pm[p]].name + '. Make them believe something else!', { proof: true }); });
          talk(s, now, { title: 'Broadcast ' + k.round + ': ' + k.ps[p].icon + ' and ' + k.es[e].icon, sub: 'Where will it happen, and what? Your phones know some of the signs.' }, .6);
        },
        start(s, ctx, now) { this.show(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random, [p, e] = k.plan[k.round - 1];
          if (s.phase === 'discussion') { task(s, now, { title: 'What happens tomorrow?', sub: 'Choose a place and an event. The group’s choice counts.' }, () => ({ title: k.ps[p].icon + ' ' + k.ps[p].name + ' and ' + k.es[e].icon + ' ' + k.es[e].name, text: 'What does the broadcast mean?', parts: [choose('place', 'Where?', k.places.map((x, i) => option(i, x.icon, x.name.replace(/^(at|in|on) (the )?/, '')))), choose('event', 'What?', k.events.map((x, i) => option(i, x.icon, x.name)))], button: 'This will happen' })); return; }
          if (s.phase === 'task') {
            const got = answers(s, r), ids = Object.keys(got), a = Number(most(ids.map(id => got[id].place[0]), r)), b = Number(most(ids.map(id => got[id].event[0]), r)), hit = a === k.pm[p] && b === k.em[e]; ids.forEach(id => { if (Number(got[id].place[0]) === k.pm[p] && Number(got[id].event[0]) === k.em[e]) point(player(s, id)); });
            if (hit) k.good++; else k.bad++; k.last = { a, b, hit };
            why(s, 'Broadcast ' + k.round + ': ' + k.ps[p].icon + ' ' + k.es[e].icon, 'It was: ' + k.events[k.em[e]].name + ', ' + k.places[k.pm[p]].name + '.');
            clue(s, text(s, ctx, hit ? 'stopped' : 'happened', { event: k.events[k.em[e]].name, place: k.places[k.pm[p]].name })); news(s, now, { title: hit ? 'You stopped it! 🎉' : 'It happened… 📺', sub: k.events[k.em[e]].name + ', ' + k.places[k.pm[p]].name }, 13); return;
          }
          if (k.good >= k.need) finish(s, ctx, 'guests', now); else if (k.bad >= k.need) finish(s, ctx, 'villains', now); else this.show(s, ctx, now);
        },
        view(s) { const k = s.k, [p, e] = k.plan[Math.max(0, k.round - 1)], done = !!k.last; return { slots: [{ icon: done ? k.places[k.pm[p]].icon : k.ps[p].icon, text: done ? k.ps[p].icon + ' = ' + k.places[k.pm[p]].name : k.ps[p].name, on: done }, { icon: done ? k.events[k.em[e]].icon : k.es[e].icon, text: done ? k.es[e].icon + ' = ' + k.events[k.em[e]].name : k.es[e].name, on: done }], meter: { good: k.good, bad: k.bad, need: k.need, goodText: 'Stopped', badText: 'Came true' } }; }
      },

      // ------------------------------------------------------------------ The Forgotten Night: nobody knows who did it, not even that person
      forgotten: {
        bad: () => 1, team: false, blind: true, self: true,
        begin(s, ctx) {
          const r = ctx.random, c = scene(s, ctx), slots = c.memories, key = slots.map(() => r(3)), culprit = villains(s)[0].id, facts = {}, good = shuffle(s.players.filter(p => p.id !== culprit).map(p => p.id), r); facts[culprit] = key.slice();
          good.forEach((id, i) => { const same = level(s) === 'easy' ? i % 2 : level(s) === 'medium' ? (i % 3 === 0 ? 2 : i % 3 === 1 ? 1 : 0) : (i % 3 === 2 ? 1 : 2), at = shuffle([0, 1, 2], r).slice(0, same); facts[id] = key.map((x, j) => at.indexOf(j) >= 0 ? x : (x + 1 + r(2)) % 3); });
          s.k = { slots, key, facts, culprit, ring: shuffle(s.players.map(p => p.id), r), round: 0, why: [] };
        },
        say(s, ctx, id, j) { return text(s, ctx, 'memory', { name: nameOf(s, id), thing: s.k.slots[j].options[s.k.facts[id][j]] }); },
        remember(s, ctx, now) {
          const k = s.k, j = k.round++, n = k.ring.length; s.night = k.round;
          k.ring.forEach((id, i) => { [1, 2].forEach(d => { const about = k.ring[(i + d * (j + 1)) % n === i ? (i + d) % n : (i + d * (j + 1)) % n]; note(s, player(s, id), '💭', this.say(s, ctx, about, j), { d: { id: about, j } }); }); });
          task(s, now, { title: 'Memory ' + k.round + ' of 3: ' + k.slots[j].name, sub: 'Nobody remembers their own night. Others remember you.' }, p => ({ title: 'Who do you try to remember?', text: 'You get one more memory about this person. You cannot remember yourself.', parts: [people('who', '', s.players.filter(q => q !== p).map(q => q.id))], button: 'Remember' }));
        },
        start(s, ctx, now) { this.remember(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random, j = k.round - 1;
          if (s.phase === 'task') { const got = answers(s, r); Object.keys(got).forEach(id => { const words = this.say(s, ctx, got[id].who[0], j), p = player(s, id); if (got[id].who[0] === k.culprit) point(p); note(s, p, '💡', words, { proof: true, d: { id: got[id].who[0], j } }); });
            const thing = k.slots[j].options[k.key[j]]; clue(s, text(s, ctx, 'proof', { thing })); why(s, nameOf(s, k.culprit) + ' had ' + thing + '.', 'It fits the person who did it.'); news(s, now, { title: 'A new proof!', sub: 'The person who did it had ' + thing + '.' }, 13); return; }
          if (s.phase === 'news') { if (k.round < 3 && quick(s)) { this.remember(s, ctx, now); return; } talk(s, now, { title: k.round < 3 ? 'What do you remember about each other?' : 'Who has all three proofs?', sub: 'It could be you! Ask what the others remember about you.' }, k.round < 3 ? .5 : 1); return; }
          if (k.round < 3) this.remember(s, ctx, now); else vote(s, now);
        },
        view(s) { const k = s.k; return { slots: k.slots.map((x, j) => { const open = j < k.round - (s.phase === 'task' ? 1 : 0); return { icon: open ? '🔎' : '❔', text: open ? x.options[k.key[j]] : x.name, on: open }; }) }; }
      },

      // ------------------------------------------------------------------ The Empty Studio: choose crews, and somebody ruins the scene
      studio: {
        bad: n => n < 11 ? 2 : n < 14 ? 3 : n < 17 ? 4 : 5,
        crew(s, i) { const n = s.players.length; return (n < 8 ? [2, 3, 2, 3, 3] : n < 12 ? [3, 3, 3, 4, 4] : n < 16 ? [3, 4, 4, 4, 4] : [4, 4, 4, 5, 5])[i]; },
        begin(s, ctx) { s.k = { scenes: scene(s, ctx).scenes, max: quick(s) ? 3 : 5, need: quick(s) ? 2 : 3, turn: 0, order: shuffle(s.players.map(p => p.id), ctx.random), crew: [], takes: [], why: [] }; },
        director(s) { return s.k.order[s.k.turn % s.k.order.length]; },
        choose(s, ctx, now) {
          const k = s.k, d = this.director(s), size = this.crew(s, k.turn); k.crew = []; s.night = k.turn + 1;
          task(s, now, { title: nameOf(s, d) + ' is the director', sub: 'Tell ' + nameOf(s, d) + ' who you trust! ' + size + ' people film scene ' + (k.turn + 1) + ': ' + k.scenes[k.turn] + '.' }, p => p.id === d ? { title: 'You are the director! Choose ' + size, text: 'Ask the others who they trust. You may choose yourself.', parts: [people('crew', '', s.players.map(q => q.id), size)], button: 'This is my crew' } : null, 75);
        },
        start(s, ctx, now) { this.choose(s, ctx, now); },
        step(s, ctx, now) {
          const k = s.k, r = ctx.random;
          if (s.phase === 'task' && !k.crew.length) {
            const got = answers(s, r); k.crew = got[Object.keys(got)[0]].crew;
            task(s, now, { title: 'Scene ' + (k.turn + 1) + ': ' + k.scenes[k.turn], sub: 'Filming: ' + list(names(s, k.crew)) + '. Quiet, please!' }, p => k.crew.indexOf(p.id) < 0 ? null : { title: 'Action! 🎬', text: p.role === 'villain' ? 'Ruin the scene, or play well to look honest. Nobody sees which one you chose.' : 'Do your best. Honest people never ruin a scene.', parts: [choose('take', '', p.role === 'villain' ? [option('good', '🌟', 'Play it well'), option('ruin', '💥', 'Ruin it')] : [option('good', '🌟', 'Play it well')])], button: 'Done' }, 35); return;
          }
          if (s.phase === 'task') {
            const got = answers(s, r), n = Object.keys(got).filter(id => got[id].take[0] === 'ruin').length; k.takes.push({ crew: k.crew, n });
            if (n) why(s, 'Scene ' + (k.turn + 1) + ' was ruined. Crew: ' + list(names(s, k.crew)) + '.', list(names(s, k.crew.filter(id => player(s, id).role === 'villain'))) + (k.crew.filter(id => player(s, id).role === 'villain').length > 1 ? ' belong' : ' belongs') + ' to the conspiracy.');
            else why(s, 'Scene ' + (k.turn + 1) + ' was good. Crew: ' + list(names(s, k.crew)) + '.', k.crew.some(id => player(s, id).role === 'villain') ? list(names(s, k.crew.filter(id => player(s, id).role === 'villain'))) + ' only pretended.' : 'All honest.');
            if (!n) k.crew.forEach(id => { if (player(s, id).role !== 'villain') point(player(s, id)); });
            clue(s, text(s, ctx, n ? 'ruined' : 'good', { scene: k.scenes[k.turn], names: names(s, k.crew), n }), k.crew);
            news(s, now, n ? { title: 'The scene is ruined! 💥', sub: n === 1 ? 'One person in the crew did it.' : n + ' people in the crew did it.' } : { title: 'A perfect take! 🌟', sub: 'Was everybody honest, or did somebody only pretend?' }, 13); k.turn++; return;
          }
          if (s.phase === 'news') { const bad = k.takes.filter(t => t.n).length, good = k.takes.length - bad; if (good >= k.need) { finish(s, ctx, 'guests', now); return; } if (bad >= k.need) { finish(s, ctx, 'villains', now); return; } talk(s, now, { title: 'Who do you trust?', sub: 'Next director: ' + nameOf(s, this.director(s)) + '.' }, .6); return; }
          this.choose(s, ctx, now);
        },
        view(s) { const k = s.k, bad = k.takes.filter(t => t.n).length; return { table: k.takes.length ? { head: ['Result', 'Crew'], rows: k.takes.map((t, i) => ({ label: 'Scene ' + (i + 1), cells: [t.n ? '💥 ' + t.n : '🌟', names(s, t.crew).join(', ')] })) } : null, meter: { good: k.takes.length - bad, bad, need: k.need, goodText: 'Good scenes', badText: 'Ruined' } }; }
      }
    };
    /** Checks one player's answer against the form this player really has. */
    function submit(s, p, m) {
      const form = s.forms && s.forms[p.id]; if (!form) fail('Wait for the others.');
      const given = m.answer && typeof m.answer === 'object' ? m.answer : {}, out = {};
      form.parts.forEach(part => { const v = Array.isArray(given[part.id]) ? given[part.id].map(String) : []; if (v.length !== part.count || new Set(v).size !== v.length || v.some(x => !part.options.some(o => o.id === x))) fail(part.count > 1 ? 'Choose ' + part.count + '.' : 'Choose one.'); out[part.id] = v; });
      p.act = { answer: out }; p.done = true;
    }
    return { kinds, submit };
  };
});
