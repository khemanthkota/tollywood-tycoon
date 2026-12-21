const CineCredits = require('../app/src/main/assets/scripts/cine-credits.js');
// Optional Cinema Tycoon Bid WebSocket server. Node 20+, npm install, npm start.
const http = require('node:http');
const crypto = require('node:crypto');
const {WebSocketServer, WebSocket} = require('ws');

const PORT = Number(process.env.PORT || 3000);
const HOST_RECONNECT_MS = 30_000;
const rooms = new Map();
const clients = new Map();
const safe = (value, limit = 40) => String(value ?? '').trim().slice(0, limit);
const secondsFor = value => [15, 30, 45, 60].includes(Number(value)) ? Number(value) : 30;
const online = socket => socket?.readyState === WebSocket.OPEN;
const send = (socket, message) => { if (online(socket)) socket.send(JSON.stringify(message)); };

function publicState(room) {
  const auctionTime = room.hostDisconnectedAt ?? Date.now();
  const remainingMillis = room.deadline ? Math.max(0, room.deadline - auctionTime) : null;
  return {
    code: room.code, mode: room.mode, seconds: room.seconds, lot: room.lot, phase: room.phase,
    hostConnected: online(room.hostSocket), tvControlEnabled: room.tvControlEnabled,
    remainingMillis, remaining: remainingMillis === null ? null : Math.ceil(remainingMillis / 1000),
    players: [...room.players.values()].map(p => ({
      id: p.id, name: p.name, budget: p.budget, contracts: p.contracts,
      movie: p.movie ? {submitted: true} : null,
    })),
    high: room.high ? {id: room.high.id, name: room.players.get(room.high.id)?.name, amount: room.high.amount} : null,
    history: room.history,
    results: room.phase === 'results' ? room.results : null,
  };
}
function broadcast(room) {
  const data = {type: 'state', state: publicState(room)};
  send(room.hostSocket, data);
  for (const player of room.players.values()) send(player.socket, {...data, you: player.id});
  for (const watcher of room.watchers) send(watcher, data);
}
function endLot(room) {
  if (room.phase !== 'auction' || !room.lot) return;
  const player = room.players.get(room.high?.id);
  let outcome = 'Unsold';
  if (player && player.budget >= room.high.amount) {
    player.budget -= room.high.amount;
    player.contracts.push({...room.lot, price: room.high.amount});
    outcome = player.name + ' · ' + CineCredits.format(room.high.amount);
  } else {
    room.usedLots.delete(room.lot.kind + '|' + room.lot.name);
  }
  room.history.push({lot: room.lot.name, outcome});
  room.lot = room.high = null;
  room.deadline = 0;
  broadcast(room);
}
function startLot(room, kind, name) {
  if (room.phase !== 'auction' || room.lot) throw Error('Start the game and close the current lot first');
  if (!['director', 'actor', 'actress'].includes(kind) || !name) throw Error('Select a celebrity category and name');
  const key = kind + '|' + name;
  if (room.usedLots.has(key)) throw Error('This contract has already been auctioned');
  room.usedLots.add(key);
  room.lot = {id: crypto.randomUUID(), kind, name};
  room.high = null;
  room.deadline = room.mode === 'auto' ? Date.now() + room.seconds * 1000 : 0;
  broadcast(room);
}
function create(ws, message) {
  let code;
  do { code = String(crypto.randomInt(100000, 1000000)); } while (rooms.has(code));
  const room = {
    code, hostToken: crypto.randomUUID(), hostSocket: ws, hostDisconnectedAt: null,
    players: new Map(), watchers: new Set(), usedLots: new Set(), phase: 'lobby',
    mode: message.mode === 'auto' ? 'auto' : 'manual', seconds: secondsFor(message.seconds),
    lot: null, high: null, deadline: 0, history: [], results: null, tvControlEnabled: false,
  };
  rooms.set(code, room);
  clients.set(ws, {code, role: 'host'});
  send(ws, {type: 'created', code, token: room.hostToken});
  broadcast(room);
}
function joinRoom(ws, message) {
  const room = rooms.get(String(message.code || ''));
  if (!room) throw Error('Room not found');
  if (message.type === 'watch') {
    if (room.watchers.size >= 5) throw Error('Too many TV displays');
    room.watchers.add(ws);
    clients.set(ws, {code: room.code, role: 'watch'});
    send(ws, {type: 'state', state: publicState(room)});
    return;
  }
  if (message.type === 'resume_host') {
    if (message.token !== room.hostToken ||
        (room.hostDisconnectedAt !== null && Date.now() - room.hostDisconnectedAt >= HOST_RECONNECT_MS)) {
      throw Error('Host session has expired. Create a new room.');
    }
    clients.delete(room.hostSocket);
    if (room.deadline && room.hostDisconnectedAt !== null) room.deadline += Date.now() - room.hostDisconnectedAt;
    room.hostSocket = ws;
    room.hostDisconnectedAt = null;
    clients.set(ws, {code: room.code, role: 'host'});
    send(ws, {type: 'created', code: room.code, token: room.hostToken});
    broadcast(room);
    return;
  }
  if (message.type !== 'join') throw Error('Create or join a room first');

  let player = [...room.players.values()].find(entry => entry.token === message.token);
  if (player) {
    clients.delete(player.socket);
  } else {
    if (room.phase !== 'lobby') throw Error('Auction has already started. Returning players can reconnect from their original tab.');
    if (room.players.size >= 20) throw Error('Room full');
    const id = crypto.randomUUID();
    player = {id, token: crypto.randomUUID(), name: safe(message.name) || 'Player ' + (room.players.size + 1),
      budget: 100, contracts: [], movie: null};
    room.players.set(id, player);
  }
  player.socket = ws;
  clients.set(ws, {code: room.code, role: 'player', id: player.id});
  send(ws, {type: 'joined', code: room.code, id: player.id, token: player.token});
  broadcast(room);
}
function submitMovie(room, player, message) {
  if (!player || room.phase !== 'movies') throw Error('Movie submissions are closed');
  const ids = Array.isArray(message.ids) ? message.ids : [];
  if (ids.some(id => !Number.isInteger(id) || !player.contracts[id])) throw Error('Invalid cast');
  const chosen = ids.map(id => player.contracts[id]);
  if (chosen.filter(c => c.kind === 'director').length !== 1 ||
      !chosen.some(c => c.kind === 'actor') || !chosen.some(c => c.kind === 'actress')) {
    throw Error('Select exactly one director and at least one actor and actress');
  }
  const unique = new Set(chosen.map(c => c.kind + '|' + c.name.replace(/ · Contract [2-6]$/, '')));
  if (unique.size !== chosen.length) throw Error('Select each celebrity only once per role');
  const castCost = chosen.reduce((total, contract) => total + contract.price, 0);
  const production = Number(message.production);
  if (!Number.isInteger(production) || production < Math.ceil(castCost * .3) || production > player.budget) {
    throw Error('Production must be at least 30% of cast cost and within budget');
  }
  player.movie = {production, castCost, title: safe(message.title, 70) || 'Untitled Film'};
  broadcast(room);
}
function handleAction(room, session, message) {
  const isHost = session.role === 'host';
  const controlsAuction = isHost || (session.role === 'watch' && room.tvControlEnabled && online(room.hostSocket));
  const player = room.players.get(session.id);
  switch (message.type) {
    case 'start':
      if (!controlsAuction) throw Error('Host only');
      if (room.phase !== 'lobby') throw Error('Game has already started');
      if (![...room.players.values()].some(p => online(p.socket))) throw Error('Wait for at least one player');
      for (const p of room.players.values()) if (!online(p.socket)) room.players.delete(p.id);
      room.phase = 'auction';
      broadcast(room);
      break;
    case 'lot':
      if (!controlsAuction) throw Error('Host only');
      startLot(room, safe(message.kind), safe(message.name));
      break;
    case 'bid': {
      if (!player || room.phase !== 'auction' || !room.lot || !online(room.hostSocket)) throw Error('Bidding unavailable');
      if (room.deadline && Date.now() >= room.deadline) { endLot(room); throw Error('Auction closed'); }
      if (room.high?.id === player.id) throw Error('You already lead this auction');
      const amount = (room.high?.amount || 0) + 1;
      if ((message.lotId !== undefined && message.lotId !== room.lot.id) ||
          (message.amount !== undefined && message.amount !== amount)) {
        throw Error('The lot or price changed. Review the current bid.');
      }
      if (player.budget < amount) throw Error('Not enough budget');
      room.high = {id: player.id, amount};
      if (room.mode === 'auto' && room.deadline - Date.now() < 5000) room.deadline = Date.now() + 5000;
      broadcast(room);
      break;
    }
    case 'close':
      if (!controlsAuction || room.phase !== 'auction') throw Error('Host only during auction');
      endLot(room);
      break;
    case 'movies':
      if (!controlsAuction || room.phase !== 'auction' || room.lot) throw Error('Finish the auction first');
      room.phase = 'movies';
      broadcast(room);
      break;
    case 'mode':
      if (!isHost || room.lot) throw Error('Host only, between lots');
      room.mode = message.mode === 'auto' ? 'auto' : 'manual';
      room.seconds = secondsFor(message.seconds);
      broadcast(room);
      break;
    case 'tv_control':
      if (!isHost) throw Error('Host only');
      room.tvControlEnabled = message.enabled === true;
      broadcast(room);
      break;
    case 'submit':
      submitMovie(room, player, message);
      break;
    case 'results': {
      if (!isHost || room.phase !== 'movies') throw Error('Host only during movie making');
      if ([...room.players.values()].some(p => !p.movie)) throw Error('All players must submit movies');
      room.phase = 'results';
      room.results = [...room.players.values()].map(p => {
        const {castCost, production, title} = p.movie;
        const totalCost = castCost + production;
        const collections = production * 2 + castCost * 1.25 + 22;
        const profit = collections - totalCost;
        return {name: p.name, title, totalCost, collections, profit, roi: Math.round(profit / totalCost * 10000) / 100};
      }).sort((a, b) => b.profit - a.profit);
      broadcast(room);
      break;
    }
    default:
      throw Error('Unknown action');
  }
}

const wss = new WebSocketServer({noServer: true});
const server = http.createServer((req, res) => {
  if (req.url === '/health') {
    res.writeHead(200, {'content-type': 'application/json'});
    res.end(JSON.stringify({ok: true, rooms: rooms.size}));
    return;
  }
  res.writeHead(404);
  res.end('Use multiplayer.html via a web server and connect to this WebSocket endpoint');
});
server.on('upgrade', (req, socket, head) => {
  if (req.url !== '/ws') { socket.destroy(); return; }
  wss.handleUpgrade(req, socket, head, ws => wss.emit('connection', ws, req));
});
wss.on('connection', ws => {
  ws.on('message', raw => {
    try {
      if (raw.length > 8192) throw Error('Message too large');
      const message = JSON.parse(raw);
      const session = clients.get(ws);
      if (!session) {
        if (message.type === 'create') create(ws, message);
        else joinRoom(ws, message);
        return;
      }
      const room = rooms.get(session.code);
      if (!room) throw Error('Room ended');
      handleAction(room, session, message);
    } catch (error) {
      send(ws, {type: 'error', message: error.message});
    }
  });
  ws.on('close', () => {
    const session = clients.get(ws);
    clients.delete(ws);
    const room = rooms.get(session?.code);
    if (!room) return;
    if (session.role === 'host') {
      room.hostSocket = null;
      room.hostDisconnectedAt = Date.now();
    } else if (session.role === 'watch') {
      room.watchers.delete(ws);
    } else {
      room.players.get(session.id).socket = null;
    }
    broadcast(room);
  });
});
setInterval(() => {
  for (const room of rooms.values()) {
    if (room.hostDisconnectedAt !== null && Date.now() - room.hostDisconnectedAt >= HOST_RECONNECT_MS) {
      const ended = {type: 'room_ended', message: 'Host did not reconnect. The room ended.'};
      for (const p of room.players.values()) { send(p.socket, ended); clients.delete(p.socket); }
      for (const watcher of room.watchers) { send(watcher, ended); clients.delete(watcher); }
      rooms.delete(room.code);
    } else if (online(room.hostSocket) && room.deadline && Date.now() >= room.deadline) {
      endLot(room);
    }
  }
}, 250);
server.listen(PORT, '0.0.0.0', () => console.log('Cinema multiplayer WebSocket server on port ' + PORT));
