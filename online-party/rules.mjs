/*
 * Game rules for online parties. They follow the Kotlin engines in engines/auction, engines/codewords and
 * engines/trivia step for step, so a party plays the same online and on Wi-Fi. parity.test.mjs replays the same
 * games against the Android server and compares every public message. Change a rule in both places.
 * All state is plain data, because a room is saved after every change.
 */
export const fail = message => { throw new GameError(message); };
export class GameError extends Error {}

const text = value => value === undefined || value === null ? '' : String(value);
const whole = (value, fallback) => {
  const n = typeof value === 'number' ? value : typeof value === 'string' && value.trim() !== '' ? Number(value) : NaN;
  return Number.isFinite(n) ? Math.trunc(n) : fallback;
};
export { text, whole };
export const credits = amount => Math.trunc(amount) * 100 + 'K CC';

// ---------------------------------------------------------------- Auction
export const DEFAULT_RATING = 80;
const CALLS = 3, REVEAL_MS = 4000;
export const newLots = () => ({ lot: null, highId: null, highAmount: 0, deadline: 0, callMillis: 0, pausedLeft: null, history: [], used: [] });
const lotKey = lot => lot.kind + '|' + lot.name;

export const lots = {
  open(a, id, message, { automatic, threeCalls, seconds, now }) {
    if (a.lot) fail('Finish current auction first');
    const kind = text(message.kind), name = text(message.name).trim().slice(0, 40);
    if (!['director', 'actor', 'actress'].includes(kind) || !name) fail('Enter a valid celebrity');
    const lot = { id, kind, name };
    if (a.used.includes(lotKey(lot))) fail('This exact contract has already been auctioned. Choose another contract or celebrity.');
    a.used.push(lotKey(lot));
    const rating = whole(message.rating, DEFAULT_RATING);
    a.lot = { ...lot, rating: rating >= 1 && rating <= 100 ? rating : DEFAULT_RATING, traits: text(message.traits).slice(0, 80),
      films: text(message.films).slice(0, 120), wiki: text(message.wiki).slice(0, 80) };
    a.highId = null; a.highAmount = 0; a.pausedLeft = null;
    a.callMillis = threeCalls ? seconds * 1000 : 0;
    a.deadline = threeCalls ? now + REVEAL_MS + CALLS * a.callMillis : automatic ? now + seconds * 1000 : 0;
  },
  bid(a, player, message, automatic, now) {
    if (!a.lot) fail('Bidding unavailable');
    if (a.pausedLeft !== null) fail('The host paused the auction');
    if (lots.expired(a, now)) fail('Auction closed');
    if (player.id === a.highId) fail('You already lead this auction');
    const amount = message.amount === undefined ? a.highAmount + 1 : whole(message.amount, -1);
    if ((message.lotId !== undefined && text(message.lotId) !== a.lot.id) || amount <= a.highAmount) fail('The lot or price changed. Review the current bid.');
    if (player.budget < amount) fail('Insufficient budget');
    a.highId = player.id; a.highAmount = amount;
    if (a.callMillis > 0) a.deadline = now + CALLS * a.callMillis;
    else if (automatic && a.deadline - now < 5000) a.deadline = now + 5000;
  },
  remaining: (a, now) => a.deadline > 0 ? a.pausedLeft ?? Math.max(0, a.deadline - now) : null,
  expired: (a, now) => a.deadline > 0 && a.pausedLeft === null && now >= a.deadline,
  pause(a, now) { if (a.pausedLeft === null) a.pausedLeft = lots.remaining(a, now); },
  unpause(a, now) { if (a.pausedLeft !== null) a.deadline = now + a.pausedLeft; a.pausedLeft = null; },
  resume(a, waited) { if (a.deadline > 0) a.deadline += Math.max(0, waited); },
  call: (a, now) => a.callMillis === 0 ? null
    : Math.min(CALLS - 1, Math.max(0, CALLS - Math.ceil((lots.remaining(a, now) ?? 0) / a.callMillis))),
  revealed(a) {
    const seen = new Set(a.history.map(h => h.kind + '|' + h.lot));
    if (a.lot) seen.add(lotKey(a.lot));
    return seen.size;
  },
  close(a, outcome) {
    const unsold = outcome === 'Unsold', { kind, name, wiki } = a.lot;
    a.history.push({ lot: name, kind, wiki, outcome, price: unsold ? 0 : a.highAmount, winner: unsold ? '' : a.highId });
    if (unsold) a.used = a.used.filter(key => key !== lotKey(a.lot));
    Object.assign(a, { lot: null, highId: null, highAmount: 0, deadline: 0, callMillis: 0, pausedLeft: null });
  }
};

/** Ratings stay on the server. Players and TVs see the star's name and price only. */
export const publicEntry = ({ rating, traits, ...entry }) => entry;
export const newContestant = (id, name, token) => ({ id, name, token, budget: 100, contracts: [], movie: null });
export const publicContestant = p => ({ id: p.id, name: p.name, budget: p.budget, contracts: p.contracts.map(publicEntry),
  movie: p.movie ? { submitted: true } : null });
export function award(player, lot, amount) {
  if (amount < 0 || amount > player.budget) return false;
  player.contracts.push({ ...lot, price: amount });
  player.budget -= amount;
  return true;
}
export function submitMovie(player, message) {
  const ids = Array.isArray(message.ids) ? message.ids : [], used = new Set(), selected = [];
  for (const raw of ids) {
    const n = whole(raw, -1);
    if (n < 0 || n >= player.contracts.length || used.has(n)) fail('Invalid cast');
    used.add(n); selected.push(player.contracts[n]);
  }
  const count = kind => selected.filter(x => x.kind === kind).length;
  if (count('director') !== 1 || !count('actor') || !count('actress')) fail('Select exactly one director and at least one actor and actress');
  const unique = new Set(selected.map(x => x.kind + '|' + x.name.replace(/ · Contract [2-6]$/, '')));
  if (unique.size !== selected.length) fail('Do not select duplicate contracts for the same celebrity in one role');
  const castCost = selected.reduce((sum, x) => sum + x.price, 0), production = whole(message.production, -1);
  if (production < Math.ceil(castCost * .3) || production > player.budget) fail('Invalid production budget');
  player.movie = { castCost, production, title: (message.title === undefined ? 'Untitled Film' : text(message.title)).trim().slice(0, 70), cast: selected };
}
const traitsOf = star => star.traits.split(' ').filter(Boolean);
const overlap = (a, b) => traitsOf(a).filter(t => traitsOf(b).includes(t)).length;
function hash(name) {
  let h = -2128831035;
  for (let i = 0; i < name.length; i++) h = Math.imul(h ^ name.charCodeAt(i), 16777619);
  return h >>> 0;
}
export function boxOffice(cast, production) {
  const stars = kind => cast.filter(x => x.kind === kind).sort((a, b) => b.rating - a.rating);
  const [director] = stars('director'), actors = stars('actor'), actresses = stars('actress'), [hero] = actors, [heroine] = actresses;
  const synergy = Math.min(10, 2.2 * overlap(director, hero) + 1.3 * overlap(director, heroine) + .8 * overlap(hero, heroine));
  const score = Math.max(12, 32 + 2.35 * (hero.rating - 75) + .55 * (heroine.rating - 75) + 2.2 * synergy);
  const sum = (list, rate, link) => list.slice(1).reduce((total, x) => total + Math.max(0, (x.rating - 70) * rate + overlap(director, x) * link), 0);
  const extras = sum(actors, .14, .5) + sum(actresses, .09, .3);
  const release = .9 + (hash([director, ...actors, ...actresses].map(x => x.name).join('|')) % 2100) / 10000;
  const directorFactor = Math.max(.55, 1 + (director.rating - 82) * .028);
  return Math.min(260, (score + Math.min(25, extras)) * 1.10 * (.65 + Math.min(.35, production / 25 * .35)) * release * directorFactor);
}
/** Kotlin rounds halves to the even number. */
function round(value) {
  const scaled = value * 100, down = Math.floor(scaled), part = scaled - down;
  return (part > .5 || (part === .5 && down % 2 !== 0) ? down + 1 : down) / 100;
}
export function rankMovies(players, final) {
  if (!final && players.some(p => !p.movie)) fail('Wait for all players');
  return players.map(p => {
    const totalCost = 100 - p.budget + (p.movie?.production ?? 0);
    const collections = round(p.movie ? boxOffice(p.movie.cast, p.movie.production) : 0), profit = round(collections - totalCost);
    return { name: p.name, title: p.movie ? p.movie.title : 'No movie', noMovie: !p.movie, totalCost, collections, profit,
      roi: round(totalCost > 0 ? profit / totalCost * 100 : 0) };
  }).sort((a, b) => a.noMovie - b.noMovie || b.profit - a.profit);
}

// ---------------------------------------------------------------- Codewords
const otherTeam = turn => turn === 'red' ? 'blue' : 'red';
export function newBoard(names, random) {
  if (!Array.isArray(names) || names.length !== 25) fail('Exactly 25 words required');
  const clean = new Set();
  for (const raw of names) {
    const word = text(raw).trim();
    if (!word || word.length > 60 || clean.has(word)) fail('Invalid or duplicate word');
    clean.add(word);
  }
  const colors = [...Array(9).fill('red'), ...Array(8).fill('blue'), ...Array(7).fill('neutral'), 'assassin'];
  for (let i = colors.length - 1; i > 0; i--) { const j = random(i + 1); [colors[i], colors[j]] = [colors[j], colors[i]]; }
  return [...clean].map((name, i) => ({ name, color: colors[i], open: false }));
}
export const newCodewords = (cards, autoAssign) => ({ cards, autoAssign, turn: 'red', winner: '', note: 'Red starts. Captains give clues.',
  clue: '', clueCount: 0, clueTeam: '', revealSeq: 0, revealKind: '', revealIndex: -1, members: [], hostConn: null, conns: {} });
const clearClue = c => Object.assign(c, { clue: '', clueCount: 0, clueTeam: '' });
export const codewords = {
  inProgress: c => !c.winner && (c.revealSeq > 0 || c.clue !== '' || c.turn !== 'red'),
  automaticRole(roles) {
    const count = team => roles.filter(r => r === team || r === team + 'Captain').length;
    const team = count('red') <= count('blue') ? 'red' : 'blue';
    return roles.includes(team + 'Captain') ? team : team + 'Captain';
  },
  assign(c, id, role) {
    const member = c.members.find(m => m.id === id);
    if (!member) fail('Player not found');
    if (!['player', 'red', 'blue', 'redCaptain', 'blueCaptain'].includes(role)) fail('Invalid role');
    if (role.endsWith('Captain') && c.members.some(m => m.id !== id && m.role === role)) fail('Captain already assigned');
    member.role = role;
  },
  clue(c, word, count) {
    if (!word || word.length > 40 || /\s/.test(word)) fail('Enter one clue word (up to 40 characters)');
    if (count < 0 || count > 9) fail('Clue number must be between 0 and 9');
    Object.assign(c, { clue: word, clueCount: count, clueTeam: c.turn, note: c.turn.toUpperCase() + ' captain clue: ' + word + ' · ' + count });
  },
  endTurn(c) { c.turn = otherTeam(c.turn); c.note = 'Turn ended'; clearClue(c); },
  guess(c, index) {
    const card = c.cards[index];
    if (!card) fail('Invalid card');
    if (card.open) fail('Card already revealed');
    card.open = true;
    const { color } = card, turn = c.turn;
    c.revealSeq++; c.revealIndex = index;
    c.revealKind = color === 'assassin' ? 'black' : color === 'neutral' ? 'neutral' : color === turn ? 'correct' : 'opponent';
    if (color === 'assassin') { c.winner = otherTeam(turn); c.note = 'Black card! ' + c.winner + ' wins'; }
    else if (color !== 'neutral' && !c.cards.some(x => x.color === color && !x.open)) { c.winner = color; c.note = color + ' team completed all cards!'; }
    else if (color !== turn) { c.turn = otherTeam(turn); c.note = 'Wrong card. Turn switched'; clearClue(c); }
    else c.note = 'Correct! Guess again or end turn';
  },
  snapshot: (c, code, secret) => ({ type: 'code_state', code,
    cards: c.cards.map(({ name, color, open }) => ({ name, open, color: secret || open ? color : null })),
    turn: c.turn, winner: c.winner, note: c.note, revealSeq: c.revealSeq, revealKind: c.revealKind, revealIndex: c.revealIndex,
    clue: c.clue, clueCount: c.clueCount, clueTeam: c.clueTeam, autoAssign: c.autoAssign,
    members: c.members.map(({ id, name, role }) => ({ id, name, role, online: Object.values(c.conns).includes(id) })) })
};

// ---------------------------------------------------------------- Trivia
export const newTrivia = (deck, seconds) => ({ deck, seconds, index: -1, revealed: false, finished: false, deadline: 0, advanceAt: 0,
  players: [], hostConn: null });
export const trivia = {
  next(t, now) {
    t.advanceAt = 0;
    if (t.index + 1 >= t.deck.length) { t.finished = true; t.deadline = 0; return; }
    t.index++; t.revealed = false; t.deadline = now + t.seconds * 1000;
    for (const p of t.players) p.answer = -1;
  },
  reveal(t, now) {
    if (t.index < 0 || t.finished || t.revealed) fail('No active unanswered question');
    t.revealed = true; t.deadline = 0; t.advanceAt = now + 8000;
    for (const p of t.players) if (p.answer === t.deck[t.index].correct) p.score += 100;
  },
  open: (t, now) => t.index >= 0 && !t.revealed && !t.finished && now < t.deadline,
  snapshot(t, code, now) {
    const q = t.deck[t.index];
    return { type: 'trivia_state', code, index: t.index, total: t.deck.length, finished: t.finished, revealed: t.revealed,
      deadline: t.deadline || null, remainingMs: Math.max(0, t.deadline - now), question: q?.question ?? null, options: q?.options ?? [],
      category: q?.category ?? '', visual: '', questionType: 'text', correct: t.revealed && q ? q.correct : null,
      players: t.players.map(({ name, score, answer }) => ({ name, score, answered: answer >= 0 }))
        .sort((a, b) => b.score - a.score || (a.name < b.name ? -1 : a.name > b.name ? 1 : 0)) };
  }
};
