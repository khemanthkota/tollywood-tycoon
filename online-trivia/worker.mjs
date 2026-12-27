import selector from './scripts/trivia/selector.js';
import bankData from './bank.json';
import { newRoom, update, RoomError, ROOM_IDLE_MS } from './room.mjs';

const bank = selector.createBank(bankData);
const roomPattern = /^\/api\/rooms\/([A-F0-9]{8})$/;
const industryOptions = new Set(['all', ...Object.values(bankData.categories).flat().map(q => q.industry)]);
const token = () => crypto.randomUUID();
const headers = { 'Cache-Control': 'no-store', 'Referrer-Policy': 'no-referrer', 'X-Content-Type-Options': 'nosniff' };
const reply = (body, status = 200) => Response.json(body, { status, headers });
const fail = error => error instanceof RoomError
  ? reply({ error: error.message }, error.status) : reply({ error: 'Online Trivia is temporarily unavailable.' }, 500);

const dependencies = {
  token,
  select(fields, history) {
    const industry = fields.industry ?? 'all';
    const difficulty = fields.difficulty ?? 'balanced';
    if (!industryOptions.has(industry) || !Object.hasOwn(selector.MIXES, difficulty)) throw new RoomError('Invalid round settings.', 400);
    return selector.selectRound(bank, {
      industry, difficulty, history, seed: crypto.getRandomValues(new Int32Array(1))[0]
    });
  }
};

export default {
  async fetch(request, env) {
    const path = new URL(request.url).pathname;
    if (!path.startsWith('/api/')) {
      if (request.method !== 'GET' && request.method !== 'HEAD') return reply({ error: 'Method not allowed.' }, 405);
      const result = await env.ASSETS.fetch(request);
      return new Response(result.body, { status: result.status, headers: {
        ...Object.fromEntries(result.headers), 'Referrer-Policy': 'no-referrer',
        'Content-Security-Policy': "default-src 'self'; img-src 'self' data:; object-src 'none'; frame-ancestors 'none'; base-uri 'none'"
      } });
    }
    if (request.method !== 'POST') return reply({ error: 'Method not allowed.' }, 405);
    if (path === '/api/rooms') {
      const code = token().slice(0, 8).toUpperCase();
      return env.ROOMS.getByName(code).fetch('https://room.internal/create', { method: 'POST', body: code });
    }
    const match = roomPattern.exec(path);
    if (!match) return reply({ error: 'Room not found.' }, 404);
    const reader = request.body?.getReader();
    let body = '';
    let size = 0;
    const decoder = new TextDecoder();
    if (reader) {
      for (;;) {
        const { done, value } = await reader.read();
        if (done) break;
        size += value.byteLength;
        if (size > 2048) { await reader.cancel(); return reply({ error: 'Request too large.' }, 413); }
        body += decoder.decode(value, { stream: true });
      }
      body += decoder.decode();
    }
    return env.ROOMS.getByName(match[1]).fetch('https://room.internal/action', {
      method: 'POST', headers: { Authorization: request.headers.get('Authorization') ?? '' }, body
    });
  }
};

export class TriviaRoom {
  constructor(ctx) { this.storage = ctx.storage; }

  async fetch(request) {
    try {
      const body = await request.text();
      const creating = new URL(request.url).pathname === '/create';
      let fields;
      if (!creating) {
        try { fields = JSON.parse(body); }
        catch { throw new RoomError('Invalid request.', 400); }
        if (!fields || typeof fields.action !== 'string') throw new RoomError('Invalid action.', 400);
      }
      const now = Date.now();
      return await this.storage.transaction(async txn => {
        let room = await txn.get('room');
        if (creating) {
          if (room) throw new RoomError('Room code collision. Try again.');
          room = newRoom(body, now, token());
          await txn.put('room', room);
          await txn.setAlarm(now + ROOM_IDLE_MS);
          return reply({ code: room.code, token: room.hostToken }, 201);
        }
        if (!room) throw new RoomError('Room not found.', 404);
        const auth = request.headers.get('Authorization') ?? '';
        const result = update(room, fields.action, auth.startsWith('Bearer ') ? auth.slice(7) : '', fields, now, dependencies);
        await txn.put('room', room);
        return reply(fields.action === 'join' ? result : { state: result.state });
      });
    } catch (error) {
      return fail(error);
    }
  }

  async alarm() {
    await this.storage.transaction(async txn => {
      const room = await txn.get('room');
      if (!room) return;
      const expires = room.activeAt + ROOM_IDLE_MS;
      if (Date.now() >= expires) await txn.delete('room');
      else await txn.setAlarm(expires);
    });
  }
}
