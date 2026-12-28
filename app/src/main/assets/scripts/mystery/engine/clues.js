/*
 * Clues for Cinema Mystery. Every clue is made from what really happened during the night, never picked at random.
 * A clue carries a fact: "among these people, exactly / at least n are villains". The same facts let the engine check that
 * the clues never contradict the truth, and that together they really lead to the culprit.
 */
(function (root, make) { if (typeof module === 'object' && module.exports) module.exports = make(); else root.CinemaMysteryClues = make(); })(typeof self !== 'undefined' ? self : this, function () {
  'use strict';
  const NUMBERS = ['no', 'one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight', 'nine', 'ten'];
  const number = n => NUMBERS[n] || String(n);
  const list = names => names.length < 2 ? names.join('') : names.slice(0, -1).join(', ') + ' and ' + names[names.length - 1];
  const capital = text => text.replace(/(^|[.!?] +)([a-z])/g, (_, before, letter) => before + letter.toUpperCase());
  /** {names} and {n|person|people}: a word, or a number with the right singular or plural. */
  function fill(template, values) {
    return capital(template.replace(/\{(\w+)(?:\|([^|}]*)\|([^}]*))?\}/g, (_, key, one, many) => {
      if (!(key in values)) throw Error('Clue text needs ' + key);
      const value = values[key];
      return one === undefined ? (Array.isArray(value) ? list(value) : typeof value === 'number' ? number(value) : String(value)) : number(value) + ' ' + (value === 1 ? one : many);
    }));
  }
  const pick = (items, random) => items[random(items.length)];
  function shuffle(items, random) {
    const out = items.slice();
    for (let i = out.length - 1; i > 0; i--) { const j = random(i + 1), x = out[i]; out[i] = out[j]; out[j] = x; }
    return out;
  }

  // ---------------------------------------------------------------- What the group could work out together
  function holds(fact, villains) {
    const n = fact.set.filter(id => villains.has(id)).length;
    return fact.op === '=' ? n === fact.n : n >= fact.n;
  }
  /** People who could still be a villain, if everyone honest shared what they know. */
  function suspects(facts, unknown, left) {
    const known = facts.filter(f => f.known !== false), possible = new Set(), chosen = new Set(), base = new Set();
    (function choose(start, need) {
      if (!need) { if (known.every(f => holds({ op: f.op, n: f.n - (f.done || 0), set: f.set }, chosen))) chosen.forEach(id => possible.add(id)); return; }
      for (let i = start; i <= unknown.length - need; i++) { chosen.add(unknown[i]); choose(i + 1, need - 1); chosen.delete(unknown[i]); }
    })(0, left);
    return possible.size ? possible : base;
  }

  // ---------------------------------------------------------------- Ten ways the spirit gives itself away
  // night: {ids, bad:Set, where:{id:room}, rooms, badge(id), before:{id:room}|null, victim, random}
  const inRoom = (night, room) => night.ids.filter(id => night.where[id] === room);
  const count = (night, ids) => ids.filter(id => night.bad.has(id)).length;
  const exact = (night, set, known) => ({ set, op: '=', n: count(night, set), known });
  const some = (night, set, known) => ({ set, op: '>=', n: 1, known });
  const honest = (night, set) => set.some(id => !night.bad.has(id));
  /** The most useful of several true clues: one that points at a few people, never at a single one. */
  function best(night, options) {
    const good = options.filter(o => o.set.length > 1 && count(night, o.set) > 0 && honest(night, o.set) && o.set.some(id => id !== night.victim && !night.bad.has(id)));
    return good.length ? good.sort((a, b) => a.set.length - b.set.length)[night.random(Math.min(2, good.length))] : null;
  }
  const SIGNS = {
    reflection(night) {
      const found = best(night, night.rooms.map(room => ({ room, set: inRoom(night, room) })));
      if (!found) return alone(night);
      return { kind: 'reflection', facts: [exact(night, found.set, true)], people: found.set, values: { room: found.room, n: found.set.length, k: found.set.length - count(night, found.set) } };
    },
    candles(night) {
      const used = night.rooms.filter(room => inRoom(night, room).length), out = used.filter(room => count(night, inRoom(night, room)));
      const lit = used.filter(room => out.indexOf(room) < 0);
      if (!lit.length) return null;
      return { facts: out.map(room => some(night, inRoom(night, room), honest(night, inRoom(night, room)))).concat(lit.map(room => exact(night, inRoom(night, room), true))),
        people: [].concat(...lit.map(room => inRoom(night, room))), values: { out, lit } };
    },
    footprints(night) {
      const options = [];
      night.rooms.forEach((a, i) => night.rooms.slice(i + 1).forEach(b => { const one = inRoom(night, a), two = inRoom(night, b); if (one.length && two.length) options.push({ rooms: [a, b], set: one.concat(two) }); }));
      const found = best(night, options.filter(o => o.set.length < night.ids.length)) || best(night, options);
      if (!found) return null;
      return { facts: [exact(night, found.set, found.rooms.every(room => honest(night, inRoom(night, room))))], people: found.set, values: { rooms: found.rooms, n: found.set.length, k: found.set.length - count(night, found.set) } };
    },
    portrait(night) {
      const shapes = {}; night.ids.filter(id => id !== night.victim).forEach(id => (shapes[night.badge(id).shape] = shapes[night.badge(id).shape] || []).push(id));
      const found = best(night, Object.keys(shapes).map(shape => ({ shape, set: shapes[shape] })));
      return found && { facts: [some(night, found.set, true)], people: found.set, values: { shape: found.shape } };
    },
    bell(night) {
      const size = night.ids.length > 8 ? 4 : 3, options = [];
      for (let i = 0; i + size <= night.order.length; i++) options.push({ from: i + 1, set: night.order.slice(i, i + size) });
      const found = best(night, shuffle(options, night.random));
      return found && { facts: [some(night, found.set, true)], people: found.set, values: { from: found.from, to: found.from + size - 1 } };
    },
    dance(night) {
      const pairs = []; for (let i = 0; i + 1 < night.partners.length; i += 2) pairs.push({ set: night.partners.slice(i, i + 2) });
      const found = best(night, pairs);
      return found && { facts: [exact(night, found.set, true)], people: found.set, values: {} };
    },
    echo(night) {
      const half = shuffle(night.ids, night.random), size = Math.max(3, Math.round(half.length / 3)), groups = [];
      for (let i = 0; i + size <= half.length; i += size) groups.push({ set: half.slice(i, i + size) });
      const found = best(night, groups);
      return found && { facts: [exact(night, found.set, true)], people: found.set, always: true, values: { n: found.set.length, k: found.set.length - count(night, found.set) } };
    },
    cold(night) {
      const trails = night.ids.filter(id => night.bad.has(id)).map(id => {
        const from = night.before && night.before[id], to = night.where[id];
        return { from, to, set: night.ids.filter(x => night.where[x] === to && (!from || night.before[x] === from)), room: inRoom(night, to) };
      });
      const found = trails.filter(t => t.set.length > 1 && honest(night, t.set))[0] || trails.map(t => ({ to: t.to, set: t.room })).filter(t => t.set.length > 1 && honest(night, t.set))[0];
      if (!found) return alone(night);
      return { facts: [some(night, found.set, true)], people: found.set, trail: !!found.from, values: { from: found.from || '', to: found.to } };
    },
    wing(night) {
      const half = Math.ceil(night.rooms.length / 2), east = night.rooms.slice(0, half), west = night.rooms.slice(half), at = rooms => night.ids.filter(id => rooms.indexOf(night.where[id]) >= 0);
      const sides = [{ rooms: east, other: west }, { rooms: west, other: east }].filter(s => count(night, at(s.rooms)) && !count(night, at(s.other)) && at(s.other).length);
      if (!sides.length) return SIGNS.reflection(night);
      const side = sides[0];
      return { facts: [exact(night, at(side.other), true)], people: at(side.other), values: { loud: side.rooms, quiet: side.other } };
    },
    garland(night) {
      const bad = shuffle(night.ids.filter(id => night.bad.has(id)), night.random)[0], good = shuffle(night.ids.filter(id => !night.bad.has(id) && id !== night.victim), night.random);
      if (good.length < 3) return SIGNS.reflection(night);
      const set = shuffle([bad, good[0], good[1]], night.random);
      return { facts: [exact(night, set, true), exact(night, [good[2]], true)], people: set, always: true, extra: [good[2]], values: {} };
    }
  };
  /** The spirit was in a room by itself. Nobody is named, but everyone else can say where they were. */
  function alone(night) {
    const room = night.rooms.filter(r => inRoom(night, r).length && count(night, inRoom(night, r)) === inRoom(night, r).length)[0];
    return room ? { facts: [{ set: inRoom(night, room), op: '=', n: inRoom(night, room).length, known: false }], people: null, kind: 'alone', values: { room } } : null;
  }
  /** The scenario's own sign. If the night does not suit it, the mirrors speak instead. */
  function sign(night, name) {
    const found = SIGNS[name](night);
    return found ? Object.assign({ kind: name }, found) : SIGNS.reflection(night);
  }
  return { sign, SIGNS, fill, list, number, pick, shuffle, holds, suspects, count, exact, some };
});
