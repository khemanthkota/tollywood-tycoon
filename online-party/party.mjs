/*
 * One online party room. It answers the same messages as LocalPartyServer.kt, so the party, game and TV pages
 * work with either server. It knows nothing about Cloudflare: worker.mjs feeds it messages, time and storage.
 * Connections are plain ids, and all state is plain data, so a sleeping room wakes up exactly as it was.
 */
import { fail, text, whole, credits, newLots, lots, publicEntry, newContestant, publicContestant, award, submitMovie, rankMovies,
  newBoard, newCodewords, codewords, newTrivia, trivia } from './rules.mjs';
import * as tv from './tv-remote.mjs';

export const MAX_PLAYERS = 20, MAX_TVS = 5, MAX_CONNECTIONS = 140;   // a full room twice over, for when everyone reconnects at once
export const STALE_MS = 80_000;             // two missed pings; a page in the background only pings once a minute
const SWEEP_MS = 45_000;
export const EMPTY_MS = 30 * 60_000;        // nobody connected
export const IDLE_MS = 3 * 60 * 60_000;     // connected, but nobody did anything
export const MAX_AGE_MS = 12 * 60 * 60_000;
const GAMES = ['lobby', 'bid', 'codewords', 'trivia', 'mystery'];
const INDUSTRIES = ['tollywood', 'bollywood', 'hollywood', 'kollywood', 'mollywood', 'sandalwood', 'mix'];
const PLAYED_IDS = 200;
export const HOST_AWAY_MS = 15_000;       // a host who is gone this long can be replaced by a player

export class Party {
  /** io: send(conn, message), uuid(), random(n), selectTrivia(settings, history), mystery: {Game, stories} */
  constructor(state, io) {
    this.s = state; this.io = io; this.ended = false;
    state.remote ??= tv.newRemote(); state.formerHosts ??= {}; state.hostGoneAt ??= 0; // a room saved by an earlier version
  }

  static create(code, message, conn, now, io) {
    const party = new Party({ code, organizerToken: io.uuid(), organizer: null, game: 'lobby', revision: 0, round: 0, members: [], results: [],
      hubs: [], memberConns: {}, organizerConns: [], hidden: [], left: [], tvs: [], locked: false, created: now, active: now, emptySince: 0,
      sweepAt: now + SWEEP_MS, history: playedIds(message.history), played: playedIds(message.history), removed: [], hostGoneAt: 0, formerHosts: {}, remote: tv.newRemote(), bid: null, codewords: null, trivia: null, mystery: null }, io);
    const name = text(message.hostName).trim();
    if (name) party.s.organizer = party.addMember(name).id;
    party.s.hubs.push(conn); party.s.organizerConns.push(conn);
    party.welcomeOrganizer(conn);
    party.broadcast();
    return party;
  }

  // ------------------------------------------------------------- Members
  addMember(raw) {
    const s = this.s, name = text(raw).trim();
    if (!name || name.length > 24) fail('Enter a name of 1–24 characters');
    if (s.members.length >= MAX_PLAYERS) fail('Room full');
    if (s.members.some(m => m.name.toLowerCase() === name.toLowerCase())) fail('Name already in use');
    const member = { id: this.io.uuid(), name, token: this.io.uuid() };
    s.members.push(member); s.revision++;
    return member;
  }
  join(message) {
    const s = this.s, token = text(message.token);
    if (token) return s.members.find(m => m.token === token) ?? fail('Invalid reconnect credential');
    const name = text(message.name).trim();
    // Someone whose browser lost its place may take back their own empty seat.
    const seat = s.members.find(m => m.name.toLowerCase() === name.toLowerCase() && m.id !== s.organizer && !s.removed.includes(m.id) && !Object.values(s.memberConns).includes(m.id));
    // A name is not a secret, so a locked party also asks for the seat's own credential.
    if (seat && !s.locked) return seat;
    if (s.locked) fail('The host locked this party. Ask them to unlock it.');
    return this.addMember(name);
  }
  removeMember(id) {
    const s = this.s, before = s.members.length;
    if (id !== s.organizer) s.members = s.members.filter(m => m.id !== id);
    if (s.members.length !== before) s.revision++;
  }
  requireOrganizer(message, why) { if (text(message.token) !== this.s.organizerToken) fail(why); }
  presence(id) {
    const s = this.s, conns = Object.keys(s.memberConns).filter(c => s.memberConns[c] === id);
    if (id === s.organizer) conns.push(...s.organizerConns);
    return conns.some(c => !s.hidden.includes(c)) ? 'here' : conns.length ? 'away' : s.left.includes(id) ? 'left' : 'offline';
  }
  welcomeOrganizer(conn) {
    const s = this.s, me = s.members.find(m => m.id === s.organizer);
    this.io.send(conn, { type: 'party_created', code: s.code, token: s.organizerToken,
      ...(me ? { hostPlayer: { id: me.id, name: me.name, token: me.token } } : {}), locked: s.locked });
  }

  // ------------------------------------------------------------- What everyone sees
  display(now) {
    const { game, code } = this.s;
    if (game === 'bid' && this.s.bid) return { type: 'state', state: this.bidState(now) };
    if (game === 'codewords' && this.s.codewords?.hostConn) return codewords.snapshot(this.s.codewords, code, false);
    if (game === 'trivia' && this.s.trivia?.hostConn) return trivia.snapshot(this.s.trivia, code, now);
    if (game === 'mystery' && this.s.mystery) return this.io.mystery.Game.publicView(this.s.mystery.game, this.mysteryContext(), now);
    return null;
  }
  snapshot(display) {
    const s = this.s, ready = display !== null, b = s.bid, c = s.codewords, t = s.trivia, y = s.mystery?.game;
    const inProgress = ready && (s.game === 'bid' ? b.phase === 'auction' || b.phase === 'movies' : s.game === 'codewords' ? codewords.inProgress(c) : s.game === 'mystery' ? this.io.mystery.Game.inProgress(y) : t.index >= 0 && !t.finished);
    const finished = ready && (s.game === 'bid' ? b.phase === 'results' : s.game === 'codewords' ? c.winner !== '' : s.game === 'mystery' ? y.phase === 'reveal' : t.finished);
    return { type: 'party_state', inProgress, finished, code: s.code, round: s.round, tvControl: s.remote.approved.length > 0, hostConnected: s.organizerConns.length > 0, tvConnected: s.tvs.length > 0, ready, display,
      results: s.results, game: s.game, revision: s.revision, locked: s.locked, members: s.members.map(({ id, name }) => ({ id, name, status: this.presence(id) })) };
  }
  /** Phones already get the game on their own connection, so only a TV needs the full display. */
  broadcast(now = this.now) {
    const s = this.s, full = this.snapshot(this.display(now)), brief = { ...full, display: null };
    for (const conn of s.hubs) this.io.send(conn, s.tvs.includes(conn) ? full : brief, s.tvs.includes(conn) ? undefined : 'party');
  }
  bidState(now) {
    const b = this.s.bid, a = b.lots, time = b.hostConn ? now : b.hostGoneAt, left = lots.remaining(a, time);
    const high = b.players.find(p => p.id === a.highId);
    return { code: this.s.code, mode: b.mode, seconds: b.seconds, phase: b.phase, tvControlEnabled: false, lot: a.lot ? publicEntry(a.lot) : null,
      high: high ? { id: high.id, name: high.name, amount: a.highAmount } : null, hostConnected: !!b.hostConn, industry: b.industry, poolTotal: b.pool,
      revealed: lots.revealed(a), paused: a.pausedLeft !== null, call: lots.call(a, time), callSeconds: Math.floor(a.callMillis / 1000),
      remainingMillis: left, remaining: left === null ? null : Math.ceil(left / 1000), players: b.players.map(publicContestant), history: a.history, results: b.results };
  }
  bidBroadcast() {
    const b = this.s.bid, state = this.bidState(this.now);
    if (b.hostConn) this.io.send(b.hostConn, { type: 'state', state });
    for (const [conn, id] of Object.entries(b.conns)) this.io.send(conn, { type: 'state', state, you: id });
    this.broadcast();
  }
  codeBroadcast() {
    const c = this.s.codewords, open = codewords.snapshot(c, this.s.code, false), secret = codewords.snapshot(c, this.s.code, true);
    if (c.hostConn) this.io.send(c.hostConn, open);
    for (const [conn, id] of Object.entries(c.conns)) this.io.send(conn, c.members.find(m => m.id === id)?.role.endsWith('Captain') ? secret : open);
    this.broadcast();
  }
  triviaBroadcast() {
    const t = this.s.trivia, state = trivia.snapshot(t, this.s.code, this.now);
    if (t.hostConn) this.io.send(t.hostConn, state);
    for (const p of t.players) if (p.conn) this.io.send(p.conn, { ...state, yourAnswer: p.answer });
    this.broadcast();
  }

  // ------------------------------------------------------------- Messages
  handle(conn, message, now) {
    this.now = now;
    const type = text(message.type);
    if (type !== 'party_presence') this.s.active = now;
    if (type.startsWith('party_')) this.partyMessage(conn, type, message);
    else if (type.startsWith('trivia_')) this.triviaMessage(conn, type, message);
    else if (type.startsWith('code_')) this.codeMessage(conn, type, message);
    else if (type.startsWith('mystery_')) this.mysteryMessage(conn, type, message);
    else this.bidMessage(conn, type, message);
  }
  partyMessage(conn, type, m) {
    const s = this.s, addHub = () => { if (!s.hubs.includes(conn)) s.hubs.push(conn); };
    switch (type) {
      case 'party_create': fail('Party already exists'); break;
      case 'party_resume': {
        const former = s.formerHosts[text(m.token)];
        if (former !== undefined) { this.formerHost(conn, former); break; }
        this.requireOrganizer(m, 'Invalid organizer credential'); this.moveHere(conn, s.organizerConns);
        addHub(); if (!s.organizerConns.includes(conn)) s.organizerConns.push(conn);
        s.hostGoneAt = 0; this.welcomeOrganizer(conn); break;
      }
      case 'party_take_host': this.takeHost(conn); break;
      case 'party_tv_ask': tv.ask(s.remote, conn, s.organizerConns, this.io.random, this.io.send); return;
      case 'party_tv_allow': this.requireOrganizer(m, 'Only the organizer can allow a TV'); tv.answer(s.remote, m, s.tvs, this.io.send); break;
      case 'party_panel': this.requireOrganizer(m, 'Host only'); tv.show(s.remote, m.panel, s.tvs, this.io.send); return;
      case 'party_remote': tv.press(s.remote, conn, m.action, s.organizerConns, this.io.send); return;
      case 'party_end': this.requireOrganizer(m, 'Only the organizer can end the party'); this.end('Party ended'); return;
      case 'party_join': {
        if (text(m.code) !== s.code) fail('Room not found');
        const member = this.join(m);
        this.moveHere(conn, Object.keys(s.memberConns).filter(c => s.memberConns[c] === member.id));
        s.memberConns[conn] = member.id; s.left = s.left.filter(id => id !== member.id); addHub();
        this.io.send(conn, { type: 'party_joined', id: member.id, name: member.name, token: member.token }); break;
      }
      case 'party_presence': {
        if (!s.memberConns[conn] && !s.organizerConns.includes(conn)) return;
        const hidden = s.hidden.includes(conn);
        if (!!m.away === hidden) return;
        s.hidden = hidden ? s.hidden.filter(c => c !== conn) : [...s.hidden, conn]; break;
      }
      case 'party_leave': {
        const id = s.memberConns[conn];
        if (!id) return;
        delete s.memberConns[conn]; s.hubs = s.hubs.filter(c => c !== conn); s.hidden = s.hidden.filter(c => c !== conn);
        s.left.push(id);
        // A round in progress still needs the seat. It goes when the next game starts.
        if (s.game === 'lobby') this.dropLeft(); break;
      }
      case 'party_remove': {
        this.requireOrganizer(m, 'Only the organizer can remove a player');
        const id = text(m.id);
        if (id === s.organizer || !s.members.some(x => x.id === id)) fail('Player not found');
        const conns = Object.keys(s.memberConns).filter(c => s.memberConns[c] === id);
        for (const c of [...conns, ...this.gameConns(id)]) this.io.send(c, { type: 'room_ended', message: 'The host removed you from this party.' });
        for (const c of [...conns, ...this.gameConns(id)]) { this.drop(c); this.io.close(c); }
        // The new token keeps the removed phone out. The seat itself goes when the next game starts.
        const member = s.members.find(x => x.id === id);
        member.token = this.io.uuid(); s.left.push(id); s.removed.push(id); s.locked = true;
        if (s.game === 'lobby') this.dropLeft(); break;
      }
      case 'party_lock': this.requireOrganizer(m, 'Only the organizer can lock the party'); s.locked = !!m.locked; break;
      case 'party_watch':
        if (text(m.code) !== s.code) fail('Party not found');
        if (s.memberConns[conn] || s.organizerConns.includes(conn) || this.inGame(conn)) fail('Use a separate TV connection');
        if (!s.tvs.includes(conn)) { if (s.tvs.length >= MAX_TVS) fail('Too many TV displays'); s.tvs.push(conn); }
        addHub(); tv.watch(s.remote, conn, m.key, this.io.send); break;
      case 'party_switch': {
        this.requireOrganizer(m, 'Only the organizer can switch games');
        const next = text(m.game).toLowerCase();
        if (!GAMES.includes(next)) fail('Unknown game');
        addHub();
        if (next !== s.game || m.restart) {
          this.resetGame(); this.dropLeft(); s.round++;
          if (s.game !== next) { s.game = next; s.revision++; }
        }
        break;
      }
      default: fail('Unknown party action');
    }
    this.broadcast();
  }
  /** Online, the game itself lives on the server, so another phone can take over the host's buttons. */
  takeHost(conn) {
    const s = this.s, id = s.memberConns[conn], me = s.members.find(m => m.id === id);
    if (!me || s.left.includes(id) || s.removed.includes(id)) fail('Join the party first');
    if (s.organizerConns.length || !s.hostGoneAt || this.now - s.hostGoneAt < HOST_AWAY_MS) fail('The host is still here');
    s.formerHosts[s.organizerToken] = s.organizer ?? '';
    s.organizerToken = this.io.uuid(); s.organizer = id; s.hostGoneAt = 0;
    delete s.memberConns[conn]; s.organizerConns.push(conn);
    // The new host's player page stays open on the phone, so the seat in the game is not touched.
    this.welcomeOrganizer(conn);
  }
  /** The first host is back: same seat and score, but as a player. */
  formerHost(conn, id) {
    const s = this.s, me = s.members.find(m => m.id === id);
    if (!me) fail('Not found: another player is the host now. Join with your name.');
    this.moveHere(conn, Object.keys(s.memberConns).filter(c => s.memberConns[c] === id));
    s.memberConns[conn] = id; s.left = s.left.filter(x => x !== id); if (!s.hubs.includes(conn)) s.hubs.push(conn);
    this.io.send(conn, { type: 'party_joined', id, name: me.name, token: me.token, hostNow: s.members.find(m => m.id === s.organizer)?.name ?? '' });
  }
  /** Someone opened the party again, for example by scanning the QR code twice. The old tab says so instead of standing still. */
  moveHere(conn, old) {
    for (const c of old.filter(c => c !== conn)) {
      this.io.send(c, { type: 'room_ended', moved: true, message: 'You opened this party in another tab. Continue there, or join again here.' });
      this.drop(c); this.io.close(c);
    }
  }
  dropLeft() { this.s.left.forEach(id => this.removeMember(id)); this.s.left = []; }
  gameConns(id) {
    const { bid, codewords: c, trivia: t, mystery: y } = this.s;
    return [...Object.entries(bid?.conns ?? {}), ...Object.entries(c?.conns ?? {}), ...Object.entries(y?.conns ?? {})].filter(([, x]) => x === id).map(([x]) => x)
      .concat((t?.players ?? []).filter(p => p.id === id && p.conn).map(p => p.conn));
  }
  inGame(conn) {
    const { bid, codewords: c, trivia: t, mystery: y } = this.s;
    return [bid?.hostConn, c?.hostConn, t?.hostConn, y?.hostConn].includes(conn) || !!y?.conns[conn] || !!bid?.conns[conn] || !!c?.conns[conn] || !!t?.players.some(p => p.conn === conn);
  }
  resetGame() {
    const s = this.s, ended = { type: 'room_ended', message: 'Party game changed' };
    const tell = conns => conns.filter(Boolean).forEach(c => this.io.send(c, ended));
    if (s.bid) {
      if (s.bid.phase === 'results') s.results.push({ game: 'bid', results: s.bid.results });
      tell([s.bid.hostConn, ...Object.keys(s.bid.conns)]); s.bid = null;
    }
    if (s.codewords) {
      if (s.codewords.winner) s.results.push({ game: 'codewords', winner: s.codewords.winner });
      tell([s.codewords.hostConn, ...Object.keys(s.codewords.conns)]); s.codewords = null;
    }
    if (s.trivia) {
      if (s.trivia.finished) s.results.push({ game: 'trivia', players: trivia.snapshot(s.trivia, s.code, this.now).players });
      tell([s.trivia.hostConn, ...s.trivia.players.map(p => p.conn)]); s.trivia = null;
    }
    if (s.mystery) {
      if (s.mystery.game.result) s.results.push({ game: 'mystery', winner: s.mystery.game.result.winner });
      tell([s.mystery.hostConn, ...Object.keys(s.mystery.conns)]); s.mystery = null;
    }
    s.results = s.results.slice(-20);
  }
  end(message) {
    this.resetGame();
    for (const conn of this.s.hubs) this.io.send(conn, { type: 'room_ended', message });
    this.ended = true;
  }
  requireGame(m, game) {
    this.requireOrganizer({ token: m.partyToken }, 'Invalid organizer credential');
    if (this.s.game !== game || whole(m.partyRound, -1) !== this.s.round) fail('Select this game in the party first');
  }
  gameMember(m, game) {
    if (text(m.code) !== this.s.code) fail('Room not found');
    if (this.s.game !== game || whole(m.partyRound, -1) !== this.s.round) fail('Party game changed');
    return this.s.members.find(x => x.token === text(m.partyMemberToken)) ?? fail('Invalid party member credential');
  }

  // ------------------------------------------------------------- Trivia
  triviaMessage(conn, type, m) {
    const s = this.s, now = this.now, t = s.trivia, host = t && t.hostConn === conn;
    switch (type) {
      case 'trivia_create': {
        this.requireGame(m, 'trivia');
        if (!t) {
          const seconds = whole(m.seconds, 30);
          const deck = this.io.selectTrivia({ industry: text(m.industry) || 'all', difficulty: text(m.difficulty) || 'balanced' }, s);
          s.trivia = newTrivia(deck, [15, 30, 45, 60].includes(seconds) ? seconds : 30);
        }
        s.trivia.hostConn = conn;
        this.io.send(conn, { type: 'trivia_created', code: s.code }); break;
      }
      case 'trivia_join': {
        const member = this.gameMember(m, 'trivia');
        if (!t) fail('Room not found or game finished');
        let player = t.players.find(p => p.id === member.id);
        if (!player) {
          if (t.finished) fail('Round finished');
          player = { id: member.id, name: member.name, score: 0, answer: -1, conn: null };
          t.players.push(player);
        }
        player.conn = conn;
        this.io.send(conn, { type: 'trivia_joined', token: member.token }); break;
      }
      case 'trivia_next':
        if (!host) fail('Host only');
        if (t.finished) fail('Round finished');
        if (t.index >= 0 && !t.revealed) fail('Reveal answers first');
        this.nextQuestion(); break;
      case 'trivia_answer': {
        const player = t?.players.find(p => p.conn === conn) ?? fail('Join as a player first');
        if (!trivia.open(t, now) || player.answer >= 0) fail('Answer unavailable');
        if (m.index !== undefined && whole(m.index, -1) !== t.index) fail('Question has changed');
        const answer = whole(m.answer, -1);
        if (answer < 0 || answer > 3) fail('Invalid answer');
        player.answer = answer; break;
      }
      case 'trivia_reveal': if (!host) fail('Host only'); trivia.reveal(t, now); break;
      default: fail('Unknown Trivia action');
    }
    this.triviaBroadcast();
  }
  nextQuestion() {
    const s = this.s;
    trivia.next(s.trivia, this.now);
    if (!s.trivia.finished) return;
    // Lets the host's next party avoid these questions. Sent only now, because the host may be playing too.
    s.played = [...s.played, ...s.trivia.deck.map(q => q.id)].slice(-PLAYED_IDS);
    for (const conn of s.organizerConns) this.io.send(conn, { type: 'party_played', ids: s.played });
  }

  // ------------------------------------------------------------- Mystery
  /** The same engine that runs in the host's page during a Wi-Fi party. Here the secrets never leave the server. */
  mysteryContext() { return { stories: this.io.mystery.stories, random: this.io.random }; }
  mysteryRun(action) {
    try { return action(this.mysteryContext()); } catch (error) { if (error instanceof this.io.mystery.Game.MysteryError) fail(error.message); throw error; }
  }
  mysteryBroadcast() {
    const y = this.s.mystery, ctx = this.mysteryContext(), view = this.io.mystery.Game.publicView(y.game, ctx, this.now);
    if (y.hostConn) this.io.send(y.hostConn, { type: 'mystery_state', public: view });
    for (const [conn, id] of Object.entries(y.conns)) this.io.send(conn, { type: 'mystery_state', public: view, me: this.io.mystery.Game.personalView(y.game, ctx, id, this.now) });
    this.broadcast();
  }
  mysteryMessage(conn, type, m) {
    const s = this.s, y = s.mystery;
    switch (type) {
      case 'mystery_create':
        this.requireGame(m, 'mystery');
        if (!y) s.mystery = { game: this.io.mystery.Game.create(m.settings), hostConn: null, conns: {} };
        s.mystery.hostConn = conn;
        this.io.send(conn, { type: 'mystery_created', code: s.code, relay: false }); break;
      case 'mystery_join': {
        const member = this.gameMember(m, 'mystery');
        if (!y) fail('Room not found');
        for (const old of Object.keys(y.conns)) if (y.conns[old] === member.id) delete y.conns[old];
        y.conns[conn] = member.id; this.io.mystery.Game.seat(y.game, member.id, member.name);
        this.io.send(conn, { type: 'mystery_joined', id: member.id }); break;
      }
      case 'mystery_act': {
        const id = y?.conns[conn] ?? fail('Join as a player first');
        const action = m.action && typeof m.action === 'object' ? m.action : fail('Invalid action');
        this.mysteryRun(ctx => this.io.mystery.Game.act(y.game, ctx, id, action, this.now)); break;
      }
      case 'mystery_host':
        if (!y || y.hostConn !== conn) fail('Host only');
        this.mysteryRun(ctx => this.io.mystery.Game.command(y.game, ctx, m, this.now)); break;
      default: fail('Unknown Mystery action');
    }
    this.mysteryBroadcast();
  }

  // ------------------------------------------------------------- Codewords
  codeMessage(conn, type, m) {
    const s = this.s, c = s.codewords, host = c && c.hostConn === conn, id = c?.conns[conn], role = c?.members.find(x => x.id === id)?.role;
    switch (type) {
      case 'code_create':
        this.requireGame(m, 'codewords');
        if (!c) s.codewords = newCodewords(newBoard(m.names, this.io.random), m.autoAssign === undefined || !!m.autoAssign);
        s.codewords.hostConn = conn;
        this.io.send(conn, { type: 'code_created', code: s.code }); break;
      case 'code_join': {
        const member = this.gameMember(m, 'codewords');
        if (!c) fail('Room not found');
        let seat = c.members.find(x => x.id === member.id);
        if (!seat) {
          seat = { id: member.id, name: member.name, role: c.autoAssign ? codewords.automaticRole(c.members.map(x => x.role)) : 'player' };
          c.members.push(seat);
        }
        for (const old of Object.keys(c.conns)) if (c.conns[old] === member.id) delete c.conns[old];
        c.conns[conn] = member.id;
        this.io.send(conn, { type: 'code_joined', role: seat.role, token: member.token }); break;
      }
      case 'code_assignment_mode': if (!host) fail('Only the organizer can change assignment mode'); c.autoAssign = m.autoAssign === undefined || !!m.autoAssign; break;
      case 'code_assign': {
        if (!host) fail('Only the organizer can assign roles');
        codewords.assign(c, text(m.id), text(m.role));
        for (const [other, member] of Object.entries(c.conns)) if (member === text(m.id)) {
          this.io.send(other, { type: 'code_joined', role: text(m.role), token: s.members.find(x => x.id === member)?.token ?? '' });
        }
        break;
      }
      case 'code_clue':
        if (!c || c.winner) fail('No active game');
        if (!host && role !== c.turn + 'Captain') fail('Only the current team captain can submit a clue');
        codewords.clue(c, text(m.clue).trim(), whole(m.count, -1)); break;
      case 'code_guess': case 'code_end':
        if (!c || c.winner) fail('No active game');
        if (!host && role !== c.turn && !(type === 'code_end' && role === c.turn + 'Captain')) fail('Only the active team can act');
        if (m.turn !== undefined && text(m.turn) !== c.turn) fail('Turn has changed');
        if (m.revealSeq !== undefined && whole(m.revealSeq, -1) !== c.revealSeq) fail('The board has changed');
        if (type === 'code_end') codewords.endTurn(c); else codewords.guess(c, whole(m.index, -1)); break;
      default: fail('Unknown Codewords action');
    }
    this.codeBroadcast();
  }

  // ------------------------------------------------------------- Auction
  setClock(b, m) {
    const mode = text(m.mode), seconds = whole(m.seconds, 30);
    b.mode = mode === 'calls' || mode === 'auto' ? mode : 'manual';
    b.seconds = [10, 15, 20, 30, 45, 60].includes(seconds) ? seconds : 30;
  }
  bidHost(conn) {
    const b = this.s.bid;
    // The bid clock waited while the host was away.
    if (!b.hostConn && b.hostGoneAt) lots.resume(b.lots, this.now - b.hostGoneAt);
    b.hostConn = conn; b.hostGoneAt = 0;
    this.io.send(conn, { type: 'created', code: this.s.code, token: b.hostToken });
    this.bidBroadcast();
  }
  endLot() {
    const b = this.s.bid, a = b.lots;
    if (!a.lot) return;
    const winner = b.players.find(p => p.id === a.highId);
    lots.close(a, winner && award(winner, a.lot, a.highAmount) ? winner.name + ' · ' + credits(a.highAmount) : 'Unsold');
    this.bidBroadcast();
  }
  bidMessage(conn, type, m) {
    const s = this.s, now = this.now;
    let b = s.bid;
    const host = b && b.hostConn === conn, player = b?.players.find(p => p.id === b.conns[conn]);
    if (!host && !player) {
      if (type === 'create') {
        this.requireGame(m, 'bid');
        if (!b) {
          b = s.bid = { mode: 'manual', seconds: 30, phase: 'lobby', industry: 'tollywood', pool: 0, lots: newLots(), players: [], conns: {},
            hostConn: null, hostGoneAt: 0, hostToken: this.io.uuid(), results: null };
          this.setClock(b, m);
        }
        this.bidHost(conn); return;
      }
      if (type === 'resume_host') {
        if (!b || text(m.token) !== b.hostToken || text(m.code) !== s.code) fail('Host session has expired. Create a new room.');
        this.bidHost(conn); return;
      }
      if (type === 'join') {
        // A reconnecting game page sends the party credential as its own token.
        const member = this.gameMember({ ...m, partyMemberToken: m.partyMemberToken || m.token }, 'bid');
        if (!b) fail('Room not found');
        let seat = b.players.find(p => p.id === member.id);
        if (!seat) {
          if (b.phase !== 'lobby' && b.phase !== 'auction') fail('The auction is over for this round. You play in the next game.');
          seat = newContestant(member.id, member.name); b.players.push(seat);
        }
        for (const old of Object.keys(b.conns)) if (b.conns[old] === member.id) delete b.conns[old];
        b.conns[conn] = member.id;
        this.io.send(conn, { type: 'joined', code: s.code, id: member.id, token: member.token });
        this.bidBroadcast(); return;
      }
      fail('Create or join first');
    }
    const a = b.lots, hostOnly = why => { if (!host) fail(why ?? 'Host only'); };
    switch (type) {
      case 'start': {
        hostOnly();
        if (b.phase !== 'lobby') fail('Game already started');
        const online = id => Object.values(b.conns).includes(id);
        if (s.organizer && !online(s.organizer)) fail('Open Play and wait for your player connection before starting.');
        if (!b.players.some(p => online(p.id))) fail('Wait for at least one player');
        // Over the internet a game page can take seconds to open. Everyone who is in the party gets a seat, also when their page is late.
        const inParty = id => Object.values(s.memberConns).includes(id);
        b.players = b.players.filter(p => online(p.id) || inParty(p.id));
        for (const m of s.members) if (inParty(m.id) && !b.players.some(p => p.id === m.id)) b.players.push(newContestant(m.id, m.name));
        b.industry = INDUSTRIES.includes(text(m.industry)) ? text(m.industry) : 'tollywood';
        b.pool = Math.min(1000, Math.max(0, whole(m.poolTotal, 0)));
        b.phase = 'auction'; break;
      }
      case 'lot':
        hostOnly();
        if (b.phase !== 'auction' || a.lot) fail('Finish current auction first');
        lots.open(a, this.io.uuid(), m, { automatic: b.mode !== 'manual', threeCalls: b.mode === 'calls', seconds: b.seconds, now }); break;
      case 'close':
        hostOnly();
        if (b.phase !== 'auction') fail('Auction not started');
        // A bid can arrive while the host is tapping Pass. The bid wins.
        if (m.pass && a.highId !== null) fail('A bid just came in, so this star was not passed.');
        this.endLot(); return;
      case 'movies': hostOnly(); if (b.phase !== 'auction' || a.lot) fail('Finish auction first'); b.phase = 'movies'; break;
      case 'bid':
        if (host || b.phase !== 'auction' || !a.lot || !b.hostConn) fail('Bidding unavailable');
        if (lots.expired(a, now)) { this.endLot(); fail('Auction closed'); }
        lots.bid(a, player, m, b.mode !== 'manual', now); break;
      case 'pause':
        if (!host || !a.lot || !a.deadline) fail('There is no running clock to pause');
        if (m.paused) lots.pause(a, now); else lots.unpause(a, now); break;
      case 'mode': hostOnly('Host only, between lots'); if (a.lot) fail('Host only, between lots'); this.setClock(b, m); break;
      case 'submit': if (host || b.phase !== 'movies') fail('Movie submissions unavailable'); submitMovie(player, m); break;
      case 'results': hostOnly('Host only during movie making'); if (b.phase !== 'movies') fail('Host only during movie making');
        b.results = rankMovies(b.players, !!m.final); b.phase = 'results'; break;
      default: fail('Unknown action');
    }
    this.bidBroadcast();
  }

  // ------------------------------------------------------------- Connections and time
  connections() {
    const { hubs, bid, codewords: c, trivia: t, mystery: y } = this.s;
    return new Set([...hubs, bid?.hostConn, c?.hostConn, t?.hostConn, y?.hostConn, ...Object.keys(y?.conns ?? {}), ...Object.keys(bid?.conns ?? {}), ...Object.keys(c?.conns ?? {}),
      ...(t?.players ?? []).map(p => p.conn)].filter(Boolean));
  }
  /** Forgets a connection without telling anyone. Returns which screens changed. */
  drop(conn) {
    const s = this.s, changed = new Set(), { bid: b, codewords: c, trivia: t } = s;
    if (s.hubs.includes(conn)) {
      const wasHost = s.organizerConns.includes(conn); changed.add('party');
      for (const key of ['hubs', 'organizerConns', 'hidden', 'tvs']) s[key] = s[key].filter(x => x !== conn);
      delete s.memberConns[conn]; tv.drop(s.remote, conn);
      if (wasHost && !s.organizerConns.length) s.hostGoneAt = this.now;
    }
    if (b?.hostConn === conn) { b.hostConn = null; b.hostGoneAt = this.now; changed.add('bid'); }
    if (b?.conns[conn]) { delete b.conns[conn]; changed.add('bid'); }
    if (c?.hostConn === conn) { c.hostConn = null; changed.add('party'); }
    if (c?.conns[conn]) { delete c.conns[conn]; changed.add('code'); }
    if (t?.hostConn === conn) { t.hostConn = null; changed.add('party'); }
    if (s.mystery?.hostConn === conn) s.mystery.hostConn = null;
    if (s.mystery) delete s.mystery.conns[conn];
    for (const p of t?.players ?? []) if (p.conn === conn) p.conn = null;
    return changed;
  }
  disconnect(gone, now) {
    this.now = now;
    const changed = new Set(gone.flatMap(conn => [...this.drop(conn)]));
    this.s.emptySince = this.connections().size ? 0 : this.s.emptySince || now;
    if (changed.has('bid') && this.s.bid) this.bidBroadcast();
    else if (changed.has('code') && this.s.codewords) this.codeBroadcast();
    else if (changed.size) this.broadcast();
    return changed.size > 0;
  }
  /** Runs every clock that is due. A room that slept through several deadlines handles them in order. */
  tick(now) {
    this.now = now;
    const { bid: b, trivia: t, mystery: y } = this.s;
    let changed = false;
    if (y && this.io.mystery.Game.tick(y.game, this.mysteryContext(), now)) { this.mysteryBroadcast(); changed = true; }
    if (b?.hostConn && b.lots.lot && lots.expired(b.lots, now)) { this.endLot(); changed = true; }
    if (t && !t.finished && t.deadline && now >= t.deadline) { trivia.reveal(t, now); this.triviaBroadcast(); changed = true; }
    else if (t && !t.finished && t.advanceAt && now >= t.advanceAt) { this.nextQuestion(); this.triviaBroadcast(); changed = true; }
    return changed;
  }
  expiry() {
    const s = this.s, ends = [s.created + MAX_AGE_MS, s.active + IDLE_MS];
    if (!this.connections().size) ends.push((s.emptySince || s.active) + EMPTY_MS);
    return Math.min(...ends);
  }
  /** When this room next has to wake up. */
  nextWake() {
    const { bid: b, trivia: t, mystery: y, sweepAt } = this.s, times = [this.expiry()];
    if (y && y.game.until && y.game.pausedLeft === null) times.push(y.game.until);
    if (this.connections().size) times.push(sweepAt);
    if (b?.hostConn && b.lots.deadline && b.lots.pausedLeft === null) times.push(b.lots.deadline);
    if (t && !t.finished) times.push(...[t.deadline, t.advanceAt].filter(Boolean));
    return Math.min(...times);
  }
  sweep(now) { this.s.sweepAt = now + SWEEP_MS; }
}
function playedIds(ids) { return Array.isArray(ids) ? ids.filter(id => typeof id === 'string' && id.length <= 24).slice(-PLAYED_IDS) : []; }
