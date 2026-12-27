// Mirrors TriviaRoundState and TriviaRoundRules. Ready is an online lobby feature.
export const HOST_GRACE_MS = 12_000;
export const ROOM_IDLE_MS = 60 * 60 * 1000;
const REVEAL_MS = 8000;

export class RoomError extends Error {
  constructor(message, status = 409) {
    super(message);
    this.status = status;
  }
}

export function newRoom(code, now, hostToken) {
  return { code, hostToken, hostSeen: now, activeAt: now, phase: 'lobby', players: [],
    deck: [], history: { seen: [], recent: [] }, index: -1, deadline: 0, nextAt: 0,
    paused: null, seconds: 30 };
}

function advance(room, at) {
  room.nextAt = 0;
  if (room.index + 1 >= room.deck.length) {
    room.phase = 'finished';
    return;
  }
  room.index++;
  room.deadline = at + room.seconds * 1000;
  room.phase = 'question';
  for (const player of room.players) player.answer = null;
}

function reveal(room, at) {
  room.phase = 'revealed';
  room.deadline = 0;
  room.nextAt = at + REVEAL_MS;
  for (const player of room.players) {
    if (player.answer === room.deck[room.index].correct) player.score += 100;
  }
}

function synchronize(room, now) {
  if (room.paused !== null || !['question', 'revealed'].includes(room.phase)) return;
  const hostLimit = room.hostSeen + HOST_GRACE_MS;
  const tickThrough = Math.min(now, hostLimit);
  while ((room.phase === 'question' && room.deadline <= tickThrough) ||
      (room.phase === 'revealed' && room.nextAt <= tickThrough)) {
    if (room.phase === 'question') reveal(room, room.deadline);
    else advance(room, room.nextAt);
  }
  if (now >= hostLimit && ['question', 'revealed'].includes(room.phase)) {
    room.paused = room.phase === 'question' ? room.deadline - hostLimit : room.nextAt - hostLimit;
  }
}

export function update(room, action, token, fields, now, dependencies) {
  if (now - room.activeAt >= ROOM_IDLE_MS) throw new RoomError('Room expired.', 404);
  const host = !!token && token === room.hostToken;
  const player = room.players.find(entry => entry.token === token);
  if (!host && !player && action !== 'join') throw new RoomError('Join the room first.', 403);
  if (!host && ['start', 'reveal', 'advance', 'end'].includes(action)) {
    throw new RoomError('Only the host can do that.', 403);
  }

  synchronize(room, now);
  if (host) {
    room.hostSeen = now;
    if (room.paused !== null) {
      if (room.phase === 'question') room.deadline = now + Math.max(room.paused, Math.min(15, room.seconds) * 1000);
      if (room.phase === 'revealed') room.nextAt = now + REVEAL_MS;
      room.paused = null;
    }
  }
  if (room.phase === 'ended' && action !== 'state') throw new RoomError('The host ended this room.', 410);
  switch (action) {
    case 'state': break;
    case 'join': {
      if (host || player) break;
      if (token) throw new RoomError('This saved seat was not found.', 403);
      if (room.phase !== 'lobby') throw new RoomError('The round already started.');
      const name = typeof fields.name === 'string' ? fields.name.trim().slice(0, 24) : '';
      if (!name) throw new RoomError('Enter your name.', 400);
      if (room.players.length >= 20) throw new RoomError('Room full (20 players).');
      if (room.players.some(entry => entry.name.toLowerCase() === name.toLowerCase())) throw new RoomError('Name already in use.');
      token = dependencies.token();
      room.players.push({ name, token, ready: false, score: 0, answer: null });
      break;
    }
    case 'ready':
      if (!player || room.phase !== 'lobby' || typeof fields.ready !== 'boolean') throw new RoomError('Ready is available in the lobby.');
      player.ready = fields.ready;
      break;
    case 'start': {
      const restarting = room.phase === 'finished';
      if (!['lobby', 'finished'].includes(room.phase) || !room.players.length ||
          (!restarting && room.players.some(entry => !entry.ready))) throw new RoomError('Wait for all players to be ready.');
      const deck = dependencies.select(fields, room.history);
      if (!deck.ok || deck.questions.length !== 10) throw new RoomError('Question shortage: ' + (deck.missing?.join(', ') || 'could not select ten categories.'));
      room.deck = deck.questions;
      room.history = deck.history;
      room.index = -1;
      room.seconds = [15, 30, 45, 60].includes(fields.seconds) ? fields.seconds : 30;
      for (const entry of room.players) entry.score = 0;
      advance(room, now);
      break;
    }
    case 'answer':
      if (!player || room.paused !== null || room.phase !== 'question' || now >= room.deadline ||
          fields.index !== room.index || player.answer !== null) throw new RoomError('Answer unavailable.');
      if (!Number.isInteger(fields.answer) || fields.answer < 0 || fields.answer >= room.deck[room.index].options.length) {
        throw new RoomError('Choose a valid answer.', 400);
      }
      player.answer = fields.answer;
      break;
    case 'reveal':
      if (room.phase !== 'question' || fields.index !== room.index) throw new RoomError('No matching question to reveal.');
      reveal(room, now);
      break;
    case 'advance':
      if (room.phase !== 'revealed' || fields.index !== room.index) throw new RoomError('Reveal answers first.');
      advance(room, now);
      break;
    case 'end':
      room.phase = 'ended';
      room.deck = [];
      room.deadline = room.nextAt = 0;
      room.paused = null;
      break;
    default: throw new RoomError('Unknown action.', 400);
  }
  if (host || action !== 'state') room.activeAt = now;
  return { token, state: snapshot(room, token, now) };
}

function snapshot(room, token, now) {
  const question = room.deck[room.index];
  const me = room.players.find(entry => entry.token === token);
  return {
    code: room.code, phase: room.phase, index: room.index, total: room.deck.length,
    hostOnline: now - room.hostSeen < HOST_GRACE_MS, paused: room.paused !== null,
    remainingMs: room.paused ?? (room.phase === 'question' ? Math.max(0, room.deadline - now) : 0),
    question: question ? {
      prompt: question.question, category: question.category, options: question.options,
      correct: ['revealed', 'finished'].includes(room.phase) ? question.correct : null
    } : null,
    players: room.players.map(({ name, ready, score, answer }) => ({ name, ready, score, answered: answer !== null }))
      .sort((a, b) => b.score - a.score || a.name.localeCompare(b.name)),
    me: me ? { ready: me.ready, answered: me.answer !== null } : null
  };
}
