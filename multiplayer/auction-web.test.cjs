const {strict: assert} = require('node:assert');
const {readFileSync} = require('node:fs');
const {join} = require('node:path');
const {test} = require('node:test');
const {runInNewContext} = require('node:vm');

function loadPage(name,party=null,search=null,cast=false) {
  const source = readFileSync(join(__dirname, '../app/src/main/assets', name + '.html'), 'utf8');
  const external = {'codewords-lan':'scripts/codewords/lan.js','trivia-lan':'scripts/trivia/lan.js','multiplayer':'scripts/auction/lan.js','tv':'scripts/tv/display.js'}[name];
  const script = external ? readFileSync(join(__dirname, '../app/src/main/assets', external), 'utf8') : [...source.matchAll(/<script>(.*?)<\/script>/gs)][0][1];
  const elements = new Map();
  const intervals = new Set();
  let socket, request, onMessage; const parent={postMessage(){}};
  const timeouts = new Map();
  let now = 100000;
  let wallClockOffset = 0;

  function element(id) {
    if (elements.has(id)) return elements.get(id);
    const classes = new Set();
    const node = {
      dataset: {}, value: '', textContent: '', selections: [], children: [],
      classList: {
        add(name) { classes.add(name); },
        remove(name) { classes.delete(name); },
        toggle(name, on) { if (on) classes.add(name); else classes.delete(name); },
        contains(name) { return classes.has(name); },
      },
      querySelector(selector){return element(id+' '+selector);}, click(){if(node.onclick)node.onclick();}, addEventListener() {}, focus() {}, setAttribute() {}, removeAttribute() {},
      replaceChildren() { node.children = []; },
      appendChild(child) { node.children.push(child); }, remove() {},
      append(...children) { node.children.push(...children); },
      contains(child) { return node.children.includes(child); },
    };
    Object.defineProperty(node, 'innerHTML', {
      get() { return node.html || ''; },
      set(html) { node.html = html; node.selections = []; },
    });
    elements.set(id, node);
    return node;
  }

  class FakeSocket {
    static OPEN = 1;
    constructor() { socket = this; this.readyState = 1; this.sent = []; }
    send(message) { this.sent.push(JSON.parse(message)); }
    close() { this.readyState = 3; }
  }

  class FakeRequest {
    constructor(){request=this;}
    open(method,url){this.url=url;}
    send(){}
    abort(){this.aborted=true;}
    respond(status,data){this.readyState=4;this.status=status;this.responseText=JSON.stringify(data);this.onreadystatechange();}
  }
  runInNewContext(script, {
    CineCredits: require('../app/src/main/assets/scripts/cine-credits.js'),
    document: {
      getElementById: element,
      createElement: () => element(Symbol()),
      querySelector: () => null,
      createTextNode: text => ({textContent: text}),
      activeElement: {dataset: {}},
      body: element('body'),head:element('head'),
    },
    window: {matchMedia:()=>({matches:false}),addEventListener:(event,fn)=>{onMessage=fn;},CinemaCastTransport:cast?{connect:()=>new FakeSocket()}:undefined,CinemaLocalParty:party&&party.host?{start:()=>'192.168.1.4',address:()=>'192.168.1.4',qr:()=>''}:undefined}, parent, WebSocket: FakeSocket, XMLHttpRequest: FakeRequest,
    INDUSTRY_ROSTERS: {}, TELUGU_D: [], TELUGU_H: [], TELUGU_F: [],
    location: {href: 'http://host.local:8080/' + name + '.html', protocol: 'http:', hostname: 'host.local', search: search===null?(party?`?party=1&round=${party.round}&attempt=${party.attempt}`:''):search,origin:'http://host.local:8080'},
    sessionStorage: {getItem() {}, setItem() {}},
    URL, URLSearchParams, Date: {now: () => now + wallClockOffset}, performance: {now: () => now},
    setInterval(callback) { intervals.add(callback); return callback; },
    clearInterval(callback) { intervals.delete(callback); },
    setTimeout(callback,delay) { timeouts.set(callback,now+delay); return callback; },
    clearTimeout(callback) { timeouts.delete(callback); },
    fetch: async () => ({ok: false}),
  });
  return {
    element,
    initialize(){onMessage({source:parent,origin:'http://host.local:8080',data:party});socket.onopen();},
    connectPlayer() { element('code').value = '123456'; element('joinConfirm').onclick(); },
    connectTv(mode='bid') { element('mode').value = mode; element('room').value = '123456'; element('join').onclick(); },
    disconnectTv(){socket.onerror();},
    httpRequest(){return request;},
    joinParty() {
      element('code').value = '123456';
      element('name').value = 'Player';
      element('playerName').value = 'Player';
      element('join').onclick();
    },
    receive(message) { socket.onmessage({data: JSON.stringify(message)}); },
    adjustWallClock(milliseconds) { wallClockOffset += milliseconds; },
    advance(milliseconds) { now += milliseconds; for (const [cb,due] of [...timeouts]) if (due<=now){timeouts.delete(cb);cb();} intervals.forEach(callback => callback()); },
    sent() { return socket.sent; },
  };
}

function player(id) { return {id, name: id, budget: 100, contracts: []}; }
function auctionState(phase, overrides = {}) {
  return {phase, code: '123456', players: [player('one'), player('two')], history: [], remaining: null, ...overrides};
}

test('a teammate submitting their movie preserves the selected cast', () => {
  const page = loadPage('multiplayer');
  page.connectPlayer();
  page.receive({type: 'joined', id: 'one', code: '123456', token: 'private-token'});
  const state = auctionState('movies');
  state.players[0].contracts = [{kind: 'director', name: 'Director', price: 3}];
  page.receive({type: 'state', state, you: 'one'});
  page.element('movieContracts').selections.push('0');

  state.players[1].movie = {submitted: true};
  page.receive({type: 'state', state, you: 'one'});

  assert.deepEqual(page.element('movieContracts').selections, ['0']);
});

test('phone confirms the displayed price for the active lot and disables self-bids', () => {
  const page = loadPage('multiplayer');
  page.connectPlayer();
  page.receive({type: 'joined', id: 'one', code: '123456', token: 'private-token'});
  const state = auctionState('auction', {lot: {id: 'lot-id', kind: 'director', name: 'Director'}});
  page.receive({type: 'state', state, you: 'one'});
  assert.equal(page.element('bid').disabled, false);
  assert.equal(page.element('partyNext').textContent, '100K CC');
  page.element('bid').onclick();
  assert.deepEqual(page.sent(), [{type: 'bid', lotId: 'lot-id', amount: 1}]);

  state.high = {id: 'one', name: 'one', amount: 1};
  page.receive({type: 'state', state, you: 'one'});
  assert.equal(page.element('bid').disabled, true);
  page.element('bid').onclick();
  assert.equal(page.sent().length, 1);
});

test('TV uses a local join QR and updates the auction timer without new packets', () => {
  const page = loadPage('tv');
  page.connectTv();
  page.receive({type: 'state', state: auctionState('lobby')});
  assert.equal(page.element('tvQR').src, '/auction-join-qr.svg?code=123456');
  assert.equal(page.element('lobbyRoomCode').textContent, '123456');
  page.element('tvQR').onerror();
  assert.equal(page.element('tvQR').hidden,true);
  assert.match(page.element('qrHint').textContent,/join link/);
  page.element('tvQR').onload();
  assert.equal(page.element('tvQR').hidden,false);

  const state = auctionState('auction', {lot: {kind: 'director', name: 'Director'}, remaining: 5, remainingMillis: 5000});
  page.receive({type: 'state', state});
  state.high = {id: 'one', name: 'Maya', amount: 2};
  page.receive({type: 'state', state});
  assert.equal(page.element('bid').textContent, '200K CC');
  assert.equal(page.element('bidLeader').textContent, 'Leading: Maya');
  assert.equal(page.element('nextBid').textContent, '300K CC');
  page.adjustWallClock(3_600_000);
  page.advance(2000);
  assert.equal(page.element('clockSeconds').textContent, '3s');

  state.hostConnected = false;
  page.receive({type: 'state', state});
  page.advance(4000);
  assert.equal(page.element('clockWords').textContent, 'Waiting for host to reconnect');
});

for (const [name, prefix, hideClass, state] of [
  ['trivia-lan', 'trivia', 'hidden', {index: 0, total: 10, players: [], options: [], question: 'Question', deadline: 0}],
  ['codewords-lan', 'code', 'hide', {cards: [], members: [], turn: 'red', revealSeq: 0}],
]) {
  test(name + ' returns to setup after the host closes the room and ignores stale state', () => {
    const page = loadPage(name);
    page.joinParty();
    page.receive({type: prefix + '_joined', token: 'private-token', role: 'player'});
    page.receive({type: prefix + '_state', code: '123456', ...state});
    assert.equal(page.element('setup').classList.contains(hideClass), true);
    page.receive({type: 'room_ended', message: 'The host closed the room.'});
    assert.equal(page.element('game').classList.contains(hideClass), true);
    assert.equal(page.element('setup').classList.contains(hideClass), false);
    assert.equal(page.element('status').textContent, 'The host closed the room.');

    page.receive({type: prefix + '_state', code: '123456', ...state});
    assert.equal(page.element('game').classList.contains(hideClass), true);
  });
}

test('Cine Credits display auction amounts without changing saved crore values', () => {
  const credits = require('../app/src/main/assets/scripts/cine-credits.js');
  assert.equal(credits.format(0.01), '1K CC');
  assert.equal(credits.format(1), '100K CC');
  assert.equal(credits.format(100), '10,000K CC');
  assert.equal(credits.format(-0.25), '-25K CC');
  for (const price of [0, 0.01, 0.29, 1, 25.75, 100]) {
    assert.equal(credits.crores(credits.thousands(price)), price);
  }
});

test('TV falls back to public HTTP state when WebSocket is blocked, and disables host controls', () => {
  const page=loadPage('tv');
  page.connectTv();
  page.disconnectTv();
  const first=page.httpRequest();
  assert.match(first.url,/tv-state\.json\?mode=bid&code=123456/);
  first.respond(200,{type:'state',state:auctionState('lobby',{tvControlEnabled:true})});
  assert.equal(page.element('display').classList.contains('hidden'),false);
  assert.equal(page.element('tvControls').classList.contains('hidden'),true);
  assert.match(page.element('connectionStatus').textContent,/Compatibility connection/);
  page.advance(800);
  const next=page.httpRequest();
  assert.notEqual(first,next);
  next.respond(404,{type:'error'});
  assert.equal(page.element('setup').classList.contains('hidden'),false);
  assert.match(page.element('status').textContent,/Room not found/);
});
test('TV handshake times out into HTTP compatibility mode', () => {
  const page=loadPage('tv');
  page.connectTv('trivia');
  page.advance(5000);
  const request=page.httpRequest();
  assert.match(request.url,/mode=trivia&code=123456/);
  request.respond(200,{type:'trivia_state',index:0,total:1,players:[],question:'Public question',options:['A','B']});
  assert.equal(page.element('triviaQuestion').textContent,'Public question');
});
test('Codewords compatibility mode renders public cards only', () => {
  const page=loadPage('tv');
  page.connectTv('code');
  page.disconnectTv();
  const request=page.httpRequest();
  assert.match(request.url,/mode=code&code=123456/);
  request.respond(200,{type:'code_state',turn:'red',cards:[{name:'Movie',open:false}],revealSeq:0});
  assert.equal(page.element('board').children.length,1);
  assert.match(page.element('connectionStatus').textContent,/Compatibility connection/);
});

test('one TV switches between auction, trivia, codewords and lobby over the same connection', () => {
  const page=loadPage('tv'); page.connectTv('party');
  const party={type:'party_state',code:'123456',members:[{name:'Maya'}],round:0,game:'lobby',display:null};
  page.receive(party);
  assert.equal(page.element('tvQR').src,'/party-join-qr.svg?code=123456');
  assert.equal(page.element('lobbyRoomCode').textContent,'123456');
  assert.equal(page.element('tvLobby').classList.contains('hidden'),false);
  assert.equal(page.element('partyGames').classList.contains('hidden'),false);
  assert.match(page.element('stage').textContent,/CHOOSE A GAME/);
  page.receive({...party,round:1,game:'bid',display:{type:'state',state:auctionState('auction',{lot:{kind:'actor',name:'Star'}})}});
  assert.equal(page.element('celebrity').textContent,'Star');
  assert.equal(page.element('tvLobby').classList.contains('hidden'),true);
  assert.equal(page.element('partyGames').classList.contains('hidden'),true);
  page.receive({...party,round:2,game:'trivia',display:{type:'trivia_state',index:0,total:1,players:[],question:'Next question',options:['A','B']}});
  assert.equal(page.element('triviaQuestion').textContent,'Next question');
  assert.equal(page.element('bidView').classList.contains('hidden'),true);
  page.receive({...party,round:3,game:'codewords',display:{type:'code_state',turn:'red',cards:[{name:'Movie',open:false}],revealSeq:0}});
  assert.equal(page.element('board').children.length,1);
  assert.equal(page.element('triviaView').classList.contains('hidden'),true);
  page.receive({...party,round:4});
  assert.equal(page.element('board').classList.contains('hidden'),true);
  assert.equal(page.element('display').classList.contains('hidden'),false);
  assert.equal(page.element('tvControls').classList.contains('hidden'),true);
});

test('shared TV HTTP compatibility follows selected games but cannot switch them', () => {
  const page=loadPage('tv');page.connectTv('party');page.disconnectTv();
  const party={type:'party_state',code:'123456',members:[],round:0,game:'lobby',display:null,tvControl:true};
  page.httpRequest().respond(200,party);
  assert.equal(page.element('partyGames').classList.contains('hidden'),false);
  page.advance(800);
  page.httpRequest().respond(200,{...party,game:'bid',round:1,display:{type:'state',state:auctionState('lobby',{tvControlEnabled:true})}});
  assert.equal(page.element('tvControls').classList.contains('hidden'),true);
  assert.equal(page.element('partyGames').classList.contains('hidden'),true);
});

test('embedded host and player modules send authenticated requests automatically',()=>{
 const common={type:'cinema_party_init',code:'123456',name:'Maya',round:2,attempt:1,address:'192.168.1.4',settings:{mode:'manual',seconds:'30',difficulty:'hard',triviaIndustry:'all',codeIndustry:'tollywood',assignment:'auto'}};
 for(const [name,create,join] of [['multiplayer','create','join'],['trivia-lan','trivia_create','trivia_join'],['codewords-lan','code_create','code_join']]){
  const h=loadPage(name,{...common,host:true,token:'host-secret'});
  h.initialize();assert.equal(h.sent()[0].type,create);assert.equal(h.sent()[0].partyToken,'host-secret');assert.equal(h.sent()[0].partyRound,2);
  const p=loadPage(name,{...common,host:false,token:'member-secret'});
  p.initialize();assert.equal(p.sent()[0].type,join);assert.equal(p.sent()[0].partyMemberToken,'member-secret');assert.equal(p.sent()[0].partyRound,2);
 }
});


test('public Smart View preview is read-only, uses the LAN join QR, and is not a TV heartbeat',()=>{
  const page=loadPage('tv',null,'?mode=party&code=123456&public=1&preview=1&joinHost=192.168.12.39');
  page.advance(1);
  const request=page.httpRequest();
  assert.match(request.url,/mode=party&code=123456&preview=1/);
  request.respond(200,{type:'party_state',code:'123456',members:[],round:0,game:'lobby',display:null,tvControl:true});
  assert.equal(page.element('tvJoinUrl').textContent,'http://192.168.12.39:8080/party-modes.html?code=123456');
  assert.equal(page.element('tvQR').src,'/party-join-qr.svg?code=123456&joinHost=192.168.12.39');
  assert.equal(page.element('partyGames').classList.contains('hidden'),false);
  assert.equal(page.element('tvControls').classList.contains('hidden'),true);
  assert.match(page.element('connectionStatus').textContent,/Public preview/);
});
test('separate public TV display reports actual display polling but hides host controls',()=>{
  const page=loadPage('tv',null,'?mode=bid&code=123456&public=1&preview=0&joinHost=192.168.12.39');
  page.advance(1);const request=page.httpRequest();
  assert.doesNotMatch(request.url,/preview=1/);
  request.respond(200,{type:'state',state:auctionState('lobby',{tvControlEnabled:true})});
  assert.equal(page.element('tvControls').classList.contains('hidden'),true);
  assert.equal(page.element('tvQR').src,'/auction-join-qr.svg?code=123456&joinHost=192.168.12.39');
});


test('Cast TV shows the lobby game list and room code without inventing a LAN QR or switch controls',()=>{
  const page=loadPage('tv',null,null,true);
  page.connectTv('party');
  page.receive({type:'party_state',code:'123456',members:[],round:0,game:'lobby',display:null,tvControl:true});
  assert.equal(page.element('tvLobby').classList.contains('hidden'),false);
  assert.equal(page.element('partyGames').classList.contains('hidden'),false);
  assert.equal(page.element('lobbyRoomCode').textContent,'123456');
  assert.equal(page.element('tvQR').hidden,true);
  assert.equal(page.element('tvJoinUrl').textContent,'');
  assert.equal(page.element('tvControls').classList.contains('hidden'),true);
  assert.equal(page.sent().some(m=>m.type==='party_tv_switch'),false);
});

test('a player who cannot make a movie is told why instead of waiting on the form', () => {
  const page = loadPage('multiplayer');
  page.connectPlayer();
  page.receive({type: 'joined', id: 'one', code: '123456', token: 'private-token'});
  const state = auctionState('movies');
  const won = (director, actor, actress) => [['director',director],['actor',actor],['actress',actress]].filter(x => x[1]).map(([kind,price]) => ({kind,price,name:kind}));
  state.players[0].contracts = won(40, 30, 0); state.players[0].budget = 30;
  page.receive({type: 'state', state, you: 'one'});
  assert.match(page.element('movieProblem').textContent, /did not win an actress/);
  state.players[0].contracts = won(40, 30, 20); state.players[0].budget = 10;
  page.receive({type: 'state', state, you: 'one'});
  assert.match(page.element('movieProblem').textContent, /1,000K CC left.*needs 2,700K CC/);
  state.players[0].contracts = won(10, 10, 10); state.players[0].budget = 70;
  page.receive({type: 'state', state, you: 'one'});
  assert.equal(page.element('movieProblem').textContent, '');
});

test('phones and the TV show the same three calls as the one-phone auction', () => {
  const lot = {id: 'lot-id', kind: 'director', name: 'Director'};
  const phone = loadPage('multiplayer'); phone.connectPlayer(); phone.receive({type: 'joined', id: 'one', code: '123456', token: 'private-token'});
  const tv = loadPage('tv'); tv.connectTv();
  const show = overrides => { const state = auctionState('auction', {lot, callSeconds: 15, remaining: 49, remainingMillis: 49000, ...overrides}); phone.receive({type: 'state', state, you: 'one'}); tv.receive({type: 'state', state}); };
  const clock = page => page.element('clockSeconds').textContent + ' ' + page.element('clockWords').textContent;
  show({});
  for (const [wait, expected] of [[0, '15s Going once'], [5000, '14s Going once'], [14500, '15s Going twice'], [15000, '15s Third and final call'], [14000, '1s Third and final call']]) {
    phone.advance(wait); tv.advance(wait);
    assert.equal(clock(phone), expected); assert.equal(clock(tv), expected);
  }
  assert.equal(phone.element('bid').disabled, false);
  show({paused: true, remaining: 20, remainingMillis: 20000});
  phone.advance(60000); tv.advance(60000);
  assert.equal(clock(phone), '5s Going twice · Paused'); assert.equal(clock(tv), '5s Going twice · Paused');
  assert.equal(phone.element('bid').disabled, true);
});

test('a bigger raise is sent once and the next star starts at the smallest raise', () => {
  const page = loadPage('multiplayer'); page.connectPlayer(); page.receive({type: 'joined', id: 'one', code: '123456', token: 'private-token'});
  const lot = {id: 'a', kind: 'actor', name: 'Actor'}, high = {id: 'two', name: 'two', amount: 4};
  page.receive({type: 'state', state: auctionState('auction', {lot, high}), you: 'one'});
  page.element('raise5').onclick();
  assert.equal(page.element('bid').textContent, 'Bid 900K CC');
  page.element('bid').onclick();
  assert.deepEqual(page.sent(), [{type: 'bid', lotId: 'a', amount: 9}]);
  page.receive({type: 'state', state: auctionState('auction', {lot: {...lot, id: 'b'}, high: {...high, amount: 1}}), you: 'one'});
  assert.equal(page.element('bid').textContent, 'Bid 200K CC');
});
