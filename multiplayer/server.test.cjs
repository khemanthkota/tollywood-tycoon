const {strict: assert} = require('node:assert');
const {EventEmitter} = require('node:events');
const {readFileSync} = require('node:fs');
const {join} = require('node:path');
const {test} = require('node:test');
const {runInNewContext} = require('node:vm');

function runServer() {
  let wss, tick;
  let now = 10000;
  class FakeServer extends EventEmitter {
    constructor() { super(); wss = this; }
  }
  runInNewContext(readFileSync(join(__dirname, 'server.js'), 'utf8'), {
    require: name => ({
      '../app/src/main/assets/scripts/cine-credits.js': require('../app/src/main/assets/scripts/cine-credits.js'),
      'node:http': {createServer: () => Object.assign(new EventEmitter(), {listen() {}})},
      'node:crypto': require('node:crypto'),
      ws: {WebSocketServer: FakeServer, WebSocket: {OPEN: 1}},
    })[name],
    process: {env: {}},
    Date: {now: () => now},
    setInterval: handler => { tick = handler; },
  });
  return {
    connect() {
      const inbox = [];
      const socket = Object.assign(new EventEmitter(), {
        readyState: 1, send: raw => inbox.push(JSON.parse(raw)),
      });
      wss.emit('connection', socket);
      return {
        last: () => inbox.at(-1),
        first: () => inbox[0],
        state: () => inbox.findLast(message => message.type === 'state')?.state,
        request: (type, fields = {}) => socket.emit('message', JSON.stringify({type, ...fields})),
        disconnect() { socket.readyState = 3; socket.emit('close'); },
      };
    },
    advance(ms) { now += ms; tick(); },
  };
}

test('standalone server admits players only in the lobby and validates price and TV control', () => {
  const server = runServer();
  const host = server.connect(), player = server.connect(), rival = server.connect(), tv = server.connect();
  host.request('create', {mode: 'auto', seconds: 15});
  const {code, token} = host.first();
  host.request('movies');
  assert.equal(host.last().type, 'error');
  player.request('join', {code, name: 'Player'});
  rival.request('join', {code, name: 'Rival'});
  tv.request('watch', {code});
  assert.equal(tv.state().hostToken, undefined);
  assert.equal(tv.state().host, undefined);
  tv.request('start');
  assert.equal(tv.last().type, 'error');
  host.request('tv_control', {enabled: true});
  tv.request('start');
  assert.equal(tv.state().phase, 'auction');

  const guest = server.connect();
  guest.request('join', {code, token: player.first().id});
  assert.equal(guest.last().type, 'error');
  tv.request('lot', {kind: 'director', name: 'Director'});
  const {id: lotId} = tv.state().lot;
  player.request('bid', {lotId, amount: 1});
  player.request('bid', {lotId, amount: 2});
  assert.equal(player.last().type, 'error');
  rival.request('bid', {lotId, amount: 1});
  assert.equal(rival.last().type, 'error');
  rival.request('bid', {lotId, amount: 2});
  assert.equal(tv.state().high.amount, 2);

  host.disconnect();
  assert.equal(tv.state().hostConnected, false);
  server.advance(16000);
  assert.equal(tv.state().history.length, 0);
  const returned = server.connect();
  returned.request('resume_host', {code, token});
  assert.equal(tv.state().hostConnected, true);
  assert.equal(tv.state().remaining, 15);
  tv.request('close');
  tv.request('close');
  assert.equal(tv.state().history.length, 1);
  assert.equal(tv.state().players[1].budget, 98);
  guest.request('join', {code, token: rival.first().token});
  assert.equal(guest.first().id, undefined);
  assert.equal(guest.last().you, rival.first().id);
});
