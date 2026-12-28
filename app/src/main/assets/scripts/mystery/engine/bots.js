/*
 * Computer players for the single-player Cinema Mystery. They play fair: each one uses only its own clues, what everybody
 * can see, and what somebody said or showed. The hidden players know what a human hidden player would know, and they lie.
 * `memory` keeps what was said: {claims: [{from, about, type, night}], wrong: {id: n}}.
 */
(function (root, make) { if (typeof module === 'object' && module.exports) module.exports = make(require('./clues.js')); else root.CinemaMysteryBots = make(root.CinemaMysteryClues); })(typeof self !== 'undefined' ? self : this, function (Clues) {
  'use strict';
  const { pick, shuffle, list } = Clues, range = n => Array.from({ length: n }, (_, i) => i);
  return function (Game) {
    const { pool, villains, living, player } = Game.inside;
    const memory = () => ({ claims: [], wrong: {}, talked: '' });
    const kindOf = (s, ctx) => ctx.stories[s.settings.story].kind || 'mirror';
    const nameOf = (s, id) => player(s, id).name, bad = p => p.role === 'villain';
    /** The clues this player may use: its own, and those that somebody put in front of everybody. */
    function known(s, me) { const open = new Set(s.tv.filter(t => t.kind === 'shared').map(t => t.note)); return [].concat(...s.players.map(p => p.notes.filter(n => n.d && (p === me || open.has(n.id))).map(n => ({ d: n.d, own: p === me, from: p.id })))); }
    const best = (scores, random) => { const ids = Object.keys(scores), top = Math.max(...ids.map(id => scores[id])); return pick(ids.filter(id => scores[id] > top - .01), random); };
    const said = (m, type, night) => m.claims.filter(c => c.type === type && (night === undefined || c.night === night));

    // ---------------------------------------------------------------- Who does this player suspect?
    const suspicion = {
      mirror(s, ctx, me) {
        const open = new Set(s.tv.filter(t => t.kind === 'shared').map(t => t.note)), showed = new Set(s.players.filter(p => p.notes.some(n => n.proof && open.has(n.id))).map(p => p.id)), facts = s.facts.filter(f => f.shown || f.holder === me.id || f.holder && showed.has(f.holder)), left = pool(Object.assign({}, s, { facts })), out = {};
        living(s).forEach(p => { out[p.id] = left.has(p.id) ? 3 : 0; }); return out;
      },
      alibi(s, ctx, me, m) {
        const k = s.k, out = {}; s.players.forEach(p => { out[p.id] = 0; });
        k.claims.forEach((c, h) => s.players.forEach(p => { if (p === me) return; const here = k.where[h][me.id]; if (Number(c[p.id]) === here && k.where[h][p.id] !== here) out[p.id] += 5; else if (k.where[h][p.id] === here && Number(c[p.id]) === here) out[p.id] -= .6; }));
        said(m, 'accuse').forEach(c => { if (c.from !== me.id && c.about !== me.id) out[c.about] += out[c.from] >= 5 ? 0 : 1.4; }); return out;
      },
      mask(s, ctx, me, m) {
        const k = s.k, out = {}; s.players.forEach(p => { out[p.id] = 0; });
        const told = said(m, 'left').concat(known(s, me).filter(x => x.d.left).map(x => ({ from: x.from, night: x.d.left, group: x.d.group }))), last = Math.max(0, ...told.map(c => c.night));
        told.forEach(c => { out[c.from] -= .8; if (c.night === last) c.group.forEach(id => { out[id] += c.from === me.id ? 6 : 2.5; }); });
        // The people who were with me tonight, when nobody told anything.
        if (!told.length) s.players.forEach(p => { if (k.trail[k.night - 1][p.id] !== k.trail[k.night - 1][me.id]) out[p.id] += .5; }); return out;
      },
      testimony(s, ctx, me, m) {
        const k = s.k, out = {}; s.players.forEach(p => { out[p.id] = 0; });
        k.said.forEach((x, i) => s.players.forEach(p => { const a = x[p.id]; if (a === 'x') { out[p.id] += .15; return; } if (k.photos.indexOf(i) >= 0) { if (Number(a) !== k.truth[i]) out[p.id] += 3; } else if (!bad(me) && me.id in k.seen[i] && k.blurry[me.id] !== i && Number(a) !== k.seen[i][me.id]) out[p.id] += 2.4; else { const same = s.players.filter(q => x[q.id] === a).length, others = s.players.filter(q => x[q.id] !== a && x[q.id] !== 'x').length; if (same < others) out[p.id] += .8; } })); return out;
      },
      cases(s, ctx, me) {
        const k = s.k, out = {}, pages = known(s, me).map(x => x.d), sign = {}, trait = {}; k.open.forEach(f => { pages.push({ t: 'sign', f }, { t: 'trait', f }); });
        pages.forEach(x => { if (x.t === 'sign') sign[x.f] = k.files[x.f].linked; else trait[x.f] = k.files[x.f]; });
        s.players.forEach(p => { out[p.id] = 0; Object.keys(trait).forEach(f => { if (sign[f] === false) return; const hit = k.profile[p.id][trait[f].trait] === trait[f].value; out[p.id] += (sign[f] ? 3 : .6) * (hit ? 1 : -1); }); }); return out;
      },
      forgotten(s, ctx, me) {
        const k = s.k, out = {}, open = s.phase === 'task' ? k.round - 1 : k.round, seen = {}; s.players.forEach(p => { out[p.id] = 0; });
        known(s, me).forEach(x => { const key = x.d.id + ':' + x.d.j; if (x.d.j >= open || seen[key]) return; seen[key] = true; out[x.d.id] += k.facts[x.d.id][x.d.j] === k.key[x.d.j] ? 2 : -5; }); return out;
      },
      studio(s, ctx, me) {
        const k = s.k, out = {}; s.players.forEach(p => { out[p.id] = 0; });
        k.takes.forEach(t => { const inside = t.crew.indexOf(me.id) >= 0 && !bad(me), others = t.crew.filter(id => id !== me.id); (inside ? others : t.crew).forEach(id => { out[id] += t.n ? 3 * t.n / Math.max(1, inside ? others.length : t.crew.length) : -.5; }); }); out[me.id] = bad(me) ? out[me.id] : -9; return out;
      }
    };
    function suspects(s, ctx, me, m) {
      const f = suspicion[kindOf(s, ctx)], out = f ? f(s, ctx, me, m) : {}; s.players.forEach(p => { out[p.id] = (out[p.id] || 0) + ctx.random(100) / 160; });
      // An open accusation has some weight, more from somebody who looks innocent.
      m.claims.filter(c => c.type === 'say' && c.from !== me.id && c.about !== me.id).slice(-3).forEach(c => { out[c.about] += out[c.from] > out[c.about] ? .3 : 1.5; }); return out;
    }
    /** Two answers when somebody is accused: by that person, and by another one. */
    function answer(s, ctx, bots, m, from, about) {
      m.claims.push({ from, about, type: 'say', night: s.night }); const r = ctx.random, out = [], p = player(s, about), rest = bots.filter(id => id !== about && player(s, id).alive);
      if (bots.indexOf(about) >= 0) out.push({ from: about, text: pick(['Me? No! Look at the clues again.', 'You are wrong. I can explain everything.', 'That is what the guilty one wants you to think!', 'I only tell the truth here.'], r) });
      if (rest.length) { const q = player(s, pick(rest, r)), see = suspects(s, ctx, q, m), order = Object.keys(see).filter(id => id !== q.id && player(s, id).alive).sort((a, b) => see[b] - see[a]), mate = bad(q) && bad(p); out.push({ from: q.id, text: !mate && order.indexOf(about) < 2 ? 'I also have a bad feeling about ' + p.name + '.' : 'Hmm. I am not so sure about ' + p.name + '.' }); }
      return out;
    }

    // ---------------------------------------------------------------- What does it do now?
    const forms = {
      alibi(s, ctx, me, form, m) { const k = s.k, h = k.claims.length, part = form.parts[0]; if (!bad(me)) return { room: [part.options[0].id] }; if (h !== k.H) return { room: [String(k.where[h][me.id])] }; return { room: [pick(part.options, ctx.random).id] }; },
      mask(s, ctx, me, form) { return { room: [pick(form.parts[0].options, ctx.random).id] }; },
      testimony(s, ctx, me, form) { const o = form.parts[0].options, truth = String(s.k.truth[s.k.said.length]); if (!bad(me)) return { say: [o[0].id] }; const lies = o.filter(x => x.id !== truth && x.id !== 'x'); return { say: [ctx.random(10) < 5 || !o.some(x => x.id === truth) ? pick(lies, ctx.random).id : truth] }; },
      shrine(s, ctx, me) {
        const k = s.k, size = k.stones.length, all = orders(size), rules = known(s, me).map(x => ({ c: x.d.c, w: x.own ? 1.5 : 1 })), fits = Game.inside.cases.shrine.fits;
        const fair = all.filter(o => k.tries.every(t => t.order.filter((x, i) => x === o[i]).length === t.right));
        if (bad(me)) return { order: pick(fair.filter(o => o.join() !== k.order.join()).concat(fair.length > 1 ? [] : all), ctx.random).map(String) };
        let top = -1, out = []; fair.forEach(o => { const n = rules.reduce((sum, r) => sum + (fits(r.c, o) ? r.w : 0), 0); if (n > top + .01) { top = n; out = [o]; } else if (n > top - .01) out.push(o); }); return { order: out[0].map(String) };
      },
      cases(s, ctx, me, form) { const k = s.k, signs = known(s, me).filter(x => x.d.t === 'sign' && k.files[x.d.f].linked).map(x => String(x.d.f)), o = form.parts[0].options.map(x => x.id), good = o.filter(x => signs.indexOf(x) >= 0), dull = o.filter(x => !k.files[x].linked); return { file: [bad(me) && dull.length ? pick(dull, ctx.random) : pick(good.length ? good : o, ctx.random)] }; },
      oath(s, ctx, me, form, m) {
        const k = s.k, o = form.parts[0].options.map(x => x.id); if (!k.target) return { who: [pick(o, ctx.random)] };
        const out = {}, omen = s.tv.filter(t => t.night === s.night && t.people && t.people.length > 1).slice(-1)[0]; o.forEach(id => { out[id] = (omen && omen.people.indexOf(id) >= 0 ? 2 : -3) + ctx.random(100) / 200; }); if (bad(me)) { out[k.target] = -99; const lie = said(m, 'watch', k.night).filter(c => c.hot && c.about !== k.target)[0]; if (lie) out[lie.about] += 9; return { who: [best(out, ctx.random)] }; }
        const heard = said(m, 'watch', k.night).concat(known(s, me).filter(x => x.d.night === k.night && x.d.who).map(x => ({ from: x.from, about: x.d.who, hot: x.d.hot, own: x.own })));
        heard.forEach(c => { const trust = c.own || c.from === me.id ? 6 : m.wrong[c.from] ? .2 : 2.2; out[c.about] += c.hot ? trust : -trust; }); return { who: [best(out, ctx.random)] };
      },
      broadcast(s, ctx, me) {
        const k = s.k, [p, e] = k.plan[k.round - 1], sum = [[0, 0, 0, 0], [0, 0, 0, 0]].map(x => x.map(() => ctx.random(100) / 200)); const once = {}; known(s, me).forEach(x => { const key = JSON.stringify(x.d); if (x.d.sign !== (x.d.part ? e : p) || once[key]) return; once[key] = true; sum[x.d.part][x.d.x] += (x.d.yes ? 2.4 : -3) * (x.own ? 1.4 : 1); });
        if (bad(me)) { const fake = me.notes.filter(n => n.forged && n.night === s.night)[0].d; return { place: [String(fake.part ? k.pm[p] : fake.x)], event: [String(fake.part ? fake.x : k.em[e])] }; }
        return { place: [String(sum[0].indexOf(Math.max(...sum[0])))], event: [String(sum[1].indexOf(Math.max(...sum[1])))] };
      },
      forgotten(s, ctx, me, form, m) { const out = suspects(s, ctx, me, m), o = form.parts[0].options.map(x => x.id); return { who: [s.k.round > 1 ? o.sort((a, b) => out[b] - out[a])[0] : pick(o, ctx.random)] }; },
      studio(s, ctx, me, form, m) {
        const k = s.k; if (form.parts[0].id === 'take') { const team = k.crew.filter(id => bad(player(s, id))).length, rush = k.takes.filter(t => t.n).length >= k.need - 1 || k.takes.length - k.takes.filter(t => t.n).length >= k.need - 1; return { take: [bad(me) && (rush || ctx.random(10) < (team > 1 ? 5 : 7)) ? 'ruin' : 'good'] }; }
        const out = suspects(s, ctx, me, m), size = form.parts[0].count; if (bad(me)) out[me.id] = -20; return { crew: s.players.map(p => p.id).sort((a, b) => out[a] - out[b]).slice(0, size) };
      }
    };
    function orders(size) { const out = [], go = (left, done) => { if (!left.length) out.push(done); left.forEach(x => go(left.filter(y => y !== x), done.concat(x))); }; go(range(size), []); return out; }

    /** The next move of a computer player, or null when it has nothing to do. */
    function decide(s, ctx, id, m) {
      const me = player(s, id), view = Game.personalView(s, ctx, id, 0), r = ctx.random;
      if (!me.alive) { return view.hints && view.hints.length ? { do: 'hint', hint: pick(view.hints, r).id } : null; }
      if (me.done) return null;
      if (s.phase === 'roles') return { do: 'ready' };
      if (s.phase === 'task') return view.form ? { do: 'task', answer: forms[kindOf(s, ctx)](s, ctx, me, view.form, m) } : null;
      if (s.phase === 'night') return { do: 'night', room: pick(s.rooms, r).id, person: pick(view.choices, r) };
      if (s.phase === 'investigate') { const out = suspects(s, ctx, me, m); return { do: 'compare', people: view.choices.slice().sort((a, b) => out[b] - out[a]).slice(0, 2) }; }
      if (s.phase === 'vote' || s.phase === 'runoff') {
        // Computer players also have hunches. So the vote of the person at the phone really counts.
        const hunch = { testimony: 15, forgotten: 15, cases: 22 }[kindOf(s, ctx)] || 0, out = suspects(s, ctx, me, m); Object.keys(out).forEach(x => { out[x] += r(1000) / 1000 * hunch; });
        const team = kindOf(s, ctx) === 'mask' || kindOf(s, ctx) === 'forgotten' ? [] : villains(s).map(p => p.id), free = view.choices.filter(x => x !== id && !(bad(me) && team.indexOf(x) >= 0));
        return { do: 'vote', person: (free.length ? free : view.choices.filter(x => x !== id)).sort((a, b) => out[b] - out[a])[0] || null };
      }
      return null;
    }

    // ---------------------------------------------------------------- What does it say?
    const FILL = { good: ['It was not me!', 'Let us think step by step.', 'Somebody here is too quiet.', 'I trust the clues, not the faces.', 'Look at the clues again.'], bad: ['Why does everybody look at me?', 'I am sure it is somebody else.', 'We should not rush this.', 'I trust everybody here. Almost.'] };
    /** The lines of one discussion: [{from, text}] or [{from, note}] for a clue that is put in front of everybody. */
    function talk(s, ctx, bots, m) {
      const kind = kindOf(s, ctx), r = ctx.random, k = s.k, out = [], say = (p, text, claim) => { out.push({ from: p.id, text }); if (claim) m.claims.push(Object.assign({ from: p.id, night: s.night }, claim)); }, show = (p, n) => { if (n && !n.shared && out.filter(x => x.from === p.id && x.note).length < 2) out.push({ from: p.id, note: n.id }); };
      const talkers = shuffle(bots.map(id => player(s, id)).filter(p => p.alive), r), fresh = p => p.notes.filter(n => !n.shared && !(n.proof && bad(p)));
      talkers.forEach(p => {
        const mine = fresh(p), others = s.players.filter(q => q !== p && q.alive), innocent = others.filter(q => !bad(q));
        if (kind === 'mirror') { const proof = mine.filter(n => n.proof)[0], fake = mine.filter(n => n.forged)[0]; if (bad(p)) { if (fake && r(2)) show(p, fake); else say(p, pick(innocent, r).name + ' was very quiet last night. Did you see that?'); } else if (proof) show(p, proof); else show(p, pick(mine.filter(n => n.night === s.night && n.icon !== '🤔').concat(mine.slice(-1)), r)); }
        else if (kind === 'alibi') {
          const lies = suspicion.alibi(s, ctx, p, { claims: [] }), found = others.filter(q => lies[q.id] >= 4);
          if (bad(p)) { const h = k.H, same = innocent.filter(q => Number(k.claims[h][q.id]) === Number(k.claims[h][p.id])), q = same.length ? pick(same, r) : pick(innocent, r); say(p, same.length ? 'At ' + k.hours[h] + ' I was in ' + k.places[k.claims[h][p.id]].name + ', but I did not see ' + q.name + ' there!' : 'I do not believe ' + q.name + '.', { type: 'accuse', about: q.id }); }
          else if (found.length) found.forEach(q => { const h = k.claims.findIndex((c, i) => Number(c[q.id]) === k.where[i][p.id] && k.where[i][q.id] !== k.where[i][p.id]); say(p, q.name + ' says: ' + k.places[k.claims[h][q.id]].name + ', at ' + k.hours[h] + '. I was there, and ' + q.name + ' was NOT!', { type: 'accuse', about: q.id }); });
          else { const h = r(k.claims.length), met = s.players.filter(q => q !== p && k.where[h][q.id] === k.where[h][p.id]); say(p, met.length ? 'At ' + k.hours[h] + ' I was with ' + list(met.map(q => q.name)) + '. That is true.' : 'At ' + k.hours[h] + ' I was alone. Nobody can prove it, I know.'); }
        } else if (kind === 'mask') {
          const left = p.notes.filter(n => n.d && n.d.left && !m.claims.some(c => c.from === p.id && c.type === 'left' && c.night === n.d.left)).slice(-1)[0];
          if (!bad(p) && left) say(p, 'Night ' + left.d.left + ': the mask left me! I was with ' + list(left.d.group.map(id => nameOf(s, id))) + (left.d.group.length > 1 ? '. One of them got it.' : '. Nobody else could get it!'), { type: 'left', night: left.d.left, group: left.d.group });
          else if (bad(p) && k.night > 1 && !r(4)) { const n = k.night, group = s.players.filter(q => q !== p && k.trail[n - 1][q.id] !== k.trail[n - 1][p.id]).slice(0, 3).map(q => q.id); if (group.length) say(p, 'The mask was on my face, but it left me on night ' + n + '. I was with ' + list(group.map(id => nameOf(s, id))) + '.', { type: 'left', night: n, group }); }
          else { const here = s.players.filter(q => q !== p && k.trail[k.night - 1][q.id] === k.trail[k.night - 1][p.id]); say(p, 'Last night I was in ' + k.places[k.trail[k.night - 1][p.id]].name + (here.length ? ' with ' + list(here.map(q => q.name)) + '.' : ', alone.')); }
        } else if (kind === 'testimony') {
          const clear = range(k.said.length).filter(i => !bad(p) && p.id in k.seen[i] && k.blurry[p.id] !== i), i = clear.filter(i => others.some(q => k.said[i][q.id] !== 'x' && Number(k.said[i][q.id]) !== k.seen[i][p.id]))[0];
          if (i !== undefined) { const q = others.filter(q => k.said[i][q.id] !== 'x' && Number(k.said[i][q.id]) !== k.seen[i][p.id])[0]; say(p, k.questions[i].ask + ' I saw “' + k.questions[i].options[k.seen[i][p.id]] + '” clearly. ' + q.name + ' said something else!'); }
          else if (bad(p)) say(p, 'I think ' + pick(innocent, r).name + ' only wants to be interesting.'); else say(p, pick(['Everything I said, I really saw.', 'Some of us did not see much. That is not a crime.', 'Count the wrong answers. Two are not a mistake.'], r));
        } else if (kind === 'shrine') { const fake = mine.filter(n => n.forged)[0]; if (bad(p) && fake) show(p, fake); else mine.filter(n => n.d).slice(0, 2).forEach(n => show(p, n)); if (!mine.length) say(p, pick(FILL.good, r)); }
        else if (kind === 'cases') { const useful = mine.filter(n => n.d && (n.d.t === 'sign' ? k.files[n.d.f].linked : true)), dull = mine.filter(n => n.d && !k.files[n.d.f].linked), take = (bad(p) ? dull : useful.length ? useful : mine).slice(-2); take.forEach(n => show(p, n)); if (!take.length) say(p, pick(FILL[bad(p) ? 'bad' : 'good'], r)); }
        else if (kind === 'oath') { const n = p.notes.filter(x => x.d && x.d.night === k.night)[0]; if (bad(p)) { const q = pick(innocent.filter(x => x.id !== k.target && k.past.indexOf(x.id) < 0).concat(innocent.slice(0, 1)), r); const hot = r(3) > 0; say(p, hot ? 'I watched ' + q.name + '. The curse IS coming for ' + q.name + '!' : 'I watched ' + nameOf(s, k.target) + '. All is quiet there.', { type: 'watch', about: hot ? q.id : k.target, hot }); } else if (n) say(p, 'I watched ' + nameOf(s, n.d.who) + '. ' + (n.d.hot ? (s.settings.difficulty === 'hard' ? 'It felt ice cold!' : 'The curse is coming for ' + nameOf(s, n.d.who) + '!') : 'It felt safe.'), { type: 'watch', about: n.d.who, hot: n.d.hot }); }
        else if (kind === 'broadcast') { const now = mine.filter(n => n.night === s.night && n.d), take = bad(p) ? now.filter(n => n.forged) : now; take.slice(0, 2).forEach(n => show(p, n)); if (!take.length) say(p, pick(FILL.good, r)); }
        else if (kind === 'forgotten') { const hot = mine.filter(n => n.d && n.d.j < k.round && k.facts[n.d.id][n.d.j] === k.key[n.d.j]), cold = mine.filter(n => n.d && hot.indexOf(n) < 0); hot.concat(cold).slice(0, 2).forEach(n => show(p, n)); if (!mine.length) say(p, 'What do you remember about ME?'); }
        else if (kind === 'studio') { const sus = suspicion.studio(s, ctx, p), q = (bad(p) ? innocent : others).slice().sort((a, b) => sus[b.id] - sus[a.id])[0]; say(p, sus[q.id] > .5 || bad(p) ? 'I do not trust ' + q.name + '. Look at the ruined scene!' : pick(['That was a good crew. Keep it!', 'I would like to film the next one.', 'Somebody may only be pretending.'], r)); }
      });
      return out;
    }
    /** After the curse was shown: who said something wrong last night? */
    function learn(s, ctx, m) { if (kindOf(s, ctx) !== 'oath' || !s.k || s.phase !== 'news') return; const night = s.k.night, t = s.k.past[s.k.past.length - 1]; if (m.learned === night) return; m.learned = night; if (s.settings.difficulty === 'hard') { said(m, 'watch', night).forEach(c => { if (!c.hot && c.about === t) m.wrong[c.from] = 1; }); return; } said(m, 'watch', night).forEach(c => { if (c.hot !== (c.about === t)) m.wrong[c.from] = 1; }); }
    return { memory, decide, talk, learn, answer };
  };
});
