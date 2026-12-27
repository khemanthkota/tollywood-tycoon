/*
 * Online party server for Cloudflare. Pages and pictures are static files and never reach this code.
 * One Durable Object holds one room. It sleeps between messages, so an idle room costs nothing.
 */
import { DurableObject } from 'cloudflare:workers';
import qrcode from 'qrcode-generator';
import selector from './assets/scripts/trivia/selector.js';
import bankData from './bank.json';
import storyData from './stories.json';
import Mystery from './assets/scripts/mystery/engine/game.js';
import { Party, MAX_CONNECTIONS, STALE_MS } from './party.mjs';
import { GameError, fail } from './rules.mjs';

const CODE = /^[1-9]\d{5}$/, MAX_MESSAGE = 8192;
const stories = Object.fromEntries(storyData.stories.map(files => [files.story.id, Mystery.assemble(files)]));
const plain = (body, status) => new Response(body, { status, headers: { 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' } });
const random = bound => {
  const limit = Math.floor(2 ** 32 / bound) * bound, box = new Uint32Array(1);
  do crypto.getRandomValues(box); while (box[0] >= limit);
  return box[0] % bound;
};
const allowed = async (limiter, key) => !limiter || (await limiter.limit({ key })).success;
/** Browsers cannot read a refused connection, so the reason is sent on one that closes at once. */
function refuse(message) {
  const [client, server] = Object.values(new WebSocketPair());
  server.accept(); server.send(JSON.stringify({ type: 'error', message })); server.close(4004, 'refused');
  return new Response(null, { status: 101, webSocket: client });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url), code = url.searchParams.get('code') ?? '';
    const invite = /^\/(?:j\/)?([1-9]\d{5})$/.exec(url.pathname);
    if (url.pathname === '/' || invite) return Response.redirect(url.origin + '/party-modes.html' + (invite ? '?code=' + invite[1] : ''), 302);
    if (url.pathname === '/tv') return Response.redirect(url.origin + '/tv.html?mode=party' + (CODE.test(code) ? '&code=' + code : ''), 302);
    if (url.pathname === '/party-join-qr.svg') {
      if (!CODE.test(code)) return plain('Not found', 404);
      const qr = qrcode(0, 'M');
      qr.addData(url.origin + '/' + code); qr.make();
      return new Response(qr.createSvgTag({ scalable: true, margin: 4 }), { headers: { 'Content-Type': 'image/svg+xml', 'Cache-Control': 'public, max-age=86400' } });
    }
    if (url.pathname !== '/ws') return plain('Not found', 404);
    if (request.headers.get('Upgrade') !== 'websocket') return plain('WebSocket only', 426);
    const origin = request.headers.get('Origin');
    // The app's own pages are local files, whose origin is "null" or file://. Other websites may not use the server.
    if (origin && !['null', 'file://', url.origin].includes(origin)) return plain('Forbidden', 403);
    const visitor = request.headers.get('CF-Connecting-IP') ?? 'local';
    if (url.searchParams.get('create') === '1') {
      if (!await allowed(env.CREATE_LIMIT, visitor)) return refuse('Too many new parties. Wait a minute and try again.');
      for (let attempt = 0; attempt < 6; attempt++) {
        const next = String(100000 + random(900000));
        const answer = await env.PARTIES.getByName(next).fetch(new Request('https://room/ws?create=1&code=' + next, request));
        if (answer.status === 101) return answer;
      }
      return refuse('The server is busy. Try again.');
    }
    if (!CODE.test(code)) return refuse('Enter the six-digit room code.');
    if (!await allowed(env.JOIN_LIMIT, visitor)) return refuse('Too many tries. Wait a minute and try again.');
    const answer = await env.PARTIES.getByName(code).fetch(new Request('https://room/ws?code=' + code, request));
    return answer.status === 101 ? answer : refuse(answer.status === 429 ? 'This party has too many connections.' : 'Room not found. Check the code with your host.');
  }
};

let bank;
function selectTrivia({ industry, difficulty }, room) {
  bank ??= selector.createBank(bankData);
  if (!Object.hasOwn(selector.MIXES, difficulty)) difficulty = 'balanced';
  const seen = room.history, round = selector.selectRound(bank, { industry, difficulty, seed: crypto.getRandomValues(new Int32Array(1))[0],
    history: { seen, recent: seen.slice(-50) } });
  if (!round.ok) fail('Not enough questions for this industry: ' + round.missing.join(', '));
  room.history = [...seen, ...round.questions.map(q => q.id)].slice(-400);
  return round.questions.map(({ id, category, question, options, correct }) => ({ id, category, question, options, correct }));
}

export class PartyRoom extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.sockets = new Map(); this.sent = new Map(); this.budget = new Map();
    this.io = {
      uuid: () => crypto.randomUUID(), random, selectTrivia, mystery: { Game: Mystery, stories },
      send: (id, message, topic) => {
        const ws = this.sockets.get(id);
        if (!ws) return;
        let body = this.bodies.get(message);
        if (!body) this.bodies.set(message, body = JSON.stringify(message));
        // The party list goes out after every answer and bid. Phones skip it when nothing in it changed.
        if (topic) { if (this.sent.get(id) === body) return; this.sent.set(id, body); }
        try { ws.send(body); } catch { /* closing; webSocketClose follows */ }
      },
      close: id => { try { this.sockets.get(id)?.close(4001, 'removed'); } catch { /* already closed */ } }
    };
    this.bodies = new WeakMap();
    // Answered by Cloudflare without waking the room.
    ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair('ping', 'pong'));
    ctx.blockConcurrencyWhile(async () => {
      for (const ws of ctx.getWebSockets()) this.sockets.set(ws.deserializeAttachment().id, ws);
      const state = await ctx.storage.get('room');
      this.party = state ? new Party(state, this.io) : null;
      this.alarmAt = await ctx.storage.getAlarm();
      // After a server update every connection is gone. Seats stay, and phones reconnect by themselves.
      const lost = this.party ? [...this.party.connections()].filter(id => !this.sockets.has(id)) : [];
      if (lost.length) { this.party.disconnect(lost, Date.now()); await this.save(); }
    });
  }
  async fetch(request) {
    const url = new URL(request.url), creating = url.searchParams.get('create') === '1';
    if (creating ? this.party || this.sockets.size : !this.party) return new Response(null, { status: creating ? 409 : 404 });
    if (this.sockets.size >= MAX_CONNECTIONS) return new Response(null, { status: 429 });
    const [client, server] = Object.values(new WebSocketPair()), id = crypto.randomUUID().slice(0, 13);
    this.ctx.acceptWebSocket(server);
    server.serializeAttachment({ id, at: Date.now(), code: url.searchParams.get('code') });
    this.sockets.set(id, server);
    if (!this.party) await this.setAlarm(Date.now() + 30_000);
    return new Response(null, { status: 101, webSocket: client });
  }
  /** Bursts are fine. A page or script that never stops is disconnected. */
  flooding(id, now) {
    const b = this.budget.get(id) ?? { left: 40, at: now };
    b.left = Math.min(40, b.left + (now - b.at) / 1000 * 10) - 1; b.at = now;
    this.budget.set(id, b);
    return b.left < 0;
  }
  async webSocketMessage(ws, raw) {
    const { id, code } = ws.deserializeAttachment(), now = Date.now();
    if (this.flooding(id, now)) { ws.close(4008, 'too many messages'); return this.gone(ws); }
    try {
      if (typeof raw !== 'string' || raw.length > MAX_MESSAGE) fail('Message too large');
      let message;
      try { message = JSON.parse(raw); } catch { fail('Invalid request'); }
      if (!message || typeof message !== 'object' || Array.isArray(message)) fail('Invalid request');
      if (!this.party) {
        if (message.type !== 'party_create') fail('Room not found');
        this.party = Party.create(code, message, id, now, this.io);
      } else { this.party.tick(now); this.party.handle(id, message, now); }
    } catch (error) {
      if (!(error instanceof GameError)) console.error('party error', error?.stack ?? String(error));
      this.io.send(id, { type: 'error', message: error instanceof GameError ? error.message : 'Something went wrong. Try again.' });
    }
    await this.save();
  }
  async webSocketClose(ws) {
    try { ws.close(1000, 'bye'); } catch { /* already closed */ }   // completes the goodbye, so the phone is not left waiting
    await this.gone(ws);
  }
  async webSocketError(ws) { await this.gone(ws); }
  async gone(ws) {
    const { id } = ws.deserializeAttachment();
    if (!this.sockets.delete(id)) return;
    this.sent.delete(id); this.budget.delete(id);
    if (this.party?.disconnect([id], Date.now())) await this.save();
  }
  async alarm() {
    this.alarmAt = null;
    const now = Date.now(), party = this.party;
    if (!party) {
      for (const ws of this.sockets.values()) ws.close(4000, 'no party');
      this.sockets.clear();
      return this.ctx.storage.deleteAll();
    }
    // The clocks may have run past several deadlines.
    for (let step = 0; step < 30 && party.tick(now); step++);
    if (now >= party.expiry()) party.end('This party ended because nobody was playing.');
    else if (now >= party.s.sweepAt) this.sweep(now);
    await this.save();
  }
  /** A phone that loses its network says nothing. Its pings stop, so its connections are closed here. */
  sweep(now) {
    const party = this.party, joined = party.connections(), dead = [];
    for (const [id, ws] of this.sockets) {
      const seen = Math.max(ws.deserializeAttachment().at, this.ctx.getWebSocketAutoResponseTimestamp(ws)?.getTime() ?? 0);
      if (now - seen > (joined.has(id) ? STALE_MS : 30_000)) dead.push(id);
    }
    for (const id of dead) { try { this.sockets.get(id).close(4002, 'no answer'); } catch { /* gone */ } this.sockets.delete(id); this.sent.delete(id); }
    party.sweep(now);
    if (dead.length) party.disconnect(dead, now);
  }
  async setAlarm(at) {
    if (this.alarmAt === at) return;
    this.alarmAt = at;
    await this.ctx.storage.setAlarm(at);
  }
  async save() {
    const party = this.party;
    if (!party) return;
    if (party.ended) {
      this.party = null;
      for (const ws of this.sockets.values()) { try { ws.close(4000, 'party ended'); } catch { /* gone */ } }
      this.sockets.clear(); this.sent.clear();
      await this.ctx.storage.deleteAlarm();
      return this.ctx.storage.deleteAll();
    }
    // Values are copied, because storage keeps a reference until the write is done.
    await this.ctx.storage.put('room', JSON.parse(JSON.stringify(party.s)));
    // Alarms are billed as writes. The check for silent phones does not need to be exact.
    await this.setAlarm(party.nextWake());
  }
}
