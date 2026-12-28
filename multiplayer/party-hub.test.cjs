const {test}=require('node:test');
const assert=require('node:assert/strict');
const {readFileSync}=require('node:fs');
const vm=require('node:vm');
const script=readFileSync(require.resolve('../app/src/main/assets/scripts/party-hub.js'),'utf8');
function hub(host,network={addresses:['192.168.1.4'],hotspotAddresses:[]}) {
  const elements=new Map(),sockets=[],frames=[],messages=[],playerFrames=[],playerMessages=[],copied=[],saved=[],qrCalls=[];
  const frameWindow={postMessage:m=>messages.push(m)},playerWindow={postMessage:m=>playerMessages.push(m)};
  function element(id){
    if(!elements.has(id)){
      const e={value:'',hidden:false,dataset:{},textContent:'',children:[],checked:false,contentWindow:id==='playerFrame'?playerWindow:frameWindow,
        removeAttribute(k){delete this[k];},setAttribute(){},replaceChildren(){this.children=[];},appendChild(c){this.children.push(c);}};
      if(id==='frame'||id==='playerFrame')Object.defineProperty(e,'src',{get(){return this.url},set(v){this.url=v;(id==='frame'?frames:playerFrames).push(v)}});
      elements.set(id,e);
    }return elements.get(id);
  }
  const games=['bid','trivia','codewords','lobby'].map(game=>({dataset:{game},setAttribute(){}}));
  let onWindowMessage;
  class Socket {
    constructor(url){this.readyState=1;this.sent=[];this.url=url;sockets.push(this);}
    send(raw){this.sent.push(JSON.parse(raw));}
    close(){this.readyState=3;}
    receive(m){this.onmessage({data:JSON.stringify(m)});}
  }
  const loc={hostname:host?'':'192.168.1.4',protocol:host?'file:':'http:',origin:host?'null':'http://192.168.1.4:8080',search:host?'':'?code=123456'};
  const bridge=host?{start:()=>network.addresses[0]||'ERROR: No local network',address:()=>network.addresses[0]||'',networkDiagnostics:()=>JSON.stringify(network),qr:url=>{qrCalls.push(url);return 'qr:'+url;},copyPartyLink:(...args)=>copied.push(args),openHotspotSettings:()=>copied.push(['settings'])}:undefined;
  vm.runInNewContext(script,{window:{CinemaLocalParty:bridge,addEventListener:(event,fn)=>{onWindowMessage=fn;}},document:{getElementById:element,querySelectorAll:selector=>selector==='[data-game]'?games:[],createElement:()=>element(Symbol())},location:loc,URLSearchParams,WebSocket:Socket,sessionStorage:{getItem:()=>null,setItem(...args){saved.push(args);}},setTimeout:()=>1,clearTimeout(){},confirm:()=>true});
  return {element,games,sockets,frames,messages,playerFrames,playerMessages,copied,saved,qrCalls,playerReady(overrides={}){const q=new URLSearchParams(playerFrames.at(-1).split('?')[1]);onWindowMessage({source:playerWindow,origin:loc.origin,data:{type:'cinema_party_ready',round:Number(q.get('round')),attempt:Number(q.get('attempt')),...overrides}});},frameReady(overrides={}){const q=new URLSearchParams(frames.at(-1).split('?')[1]);onWindowMessage({source:frameWindow,origin:loc.origin,data:{type:'cinema_party_ready',round:Number(q.get('round')),attempt:Number(q.get('attempt')),...overrides}});}};
}
const state=(game,round,ready)=>({type:'party_state',code:'123456',game,round,ready,members:[{name:'Maya'}],results:[]});
test('organizer starts one room, selects games and initializes each module without showing independent hosting',()=>{
  const h=hub(true);h.element('create').onclick();const ws=h.sockets[0];ws.onopen();
  assert.equal(ws.sent[0].type,'party_create');
  ws.receive({type:'party_created',code:'123456',token:'organizer-secret'});
  ws.receive(state('lobby',0,false));
  assert.match(h.element('tvLink').textContent,/mode=party&code=123456/);
  assert.match(h.element('joinLink').textContent,/party-modes.html\?code=123456/);
  h.games[0].onclick();assert.equal(ws.sent[1].game,'bid');
  ws.receive(state('bid',1,false));h.frameReady();
  assert.equal(h.frames[0],'multiplayer.html?party=1&round=1&attempt=1');assert.equal(h.messages[0].token,'organizer-secret');
  ws.receive(state('bid',1,true));assert.equal(h.frames.length,1);
  h.games[1].onclick();ws.receive(state('trivia',2,false));h.frameReady();
  assert.equal(h.frames[1],'trivia-lan.html?party=1&round=2&attempt=2');assert.equal(h.messages[1].round,2);assert.equal(h.sockets.length,1);
});
test('player joins once and follows every ready game without new party join or entering name again',()=>{
  const h=hub(false);h.element('name').value='Maya';h.element('join').onclick();const ws=h.sockets[0];ws.onopen();
  assert.equal(ws.sent[0].type,'party_join');
  ws.receive({type:'party_joined',token:'member-secret'});ws.receive(state('bid',1,false));assert.equal(h.frames.length,0);
  assert.equal(h.element('organizer').hidden,true);
  assert.equal(h.games.every(b=>b.disabled),true);
  h.games[1].onclick();h.element('restart').onclick();h.element('end').onclick();
  assert.equal(ws.sent.length,1);
  ws.receive(state('bid',1,true));h.frameReady();assert.equal(h.messages[0].name,'Maya');
  ws.receive(state('codewords',2,false));ws.receive(state('codewords',2,true));h.frameReady();
  assert.equal(h.frames[1],'codewords-lan.html?party=1&round=2&attempt=2');assert.equal(h.messages[1].token,'member-secret');
  assert.equal(h.sockets.length,1);assert.equal(ws.sent.length,1);
});

test('hotspot party prioritizes AP address, can select another, copies only public player URL and keeps one room',()=>{
 const network={addresses:['192.168.1.4','192.168.43.1'],hotspotAddresses:['192.168.43.1']};
 const h=hub(true,network);h.element('networkMode').value='hotspot';h.element('networkMode').onchange();
 assert.equal(h.element('hotspotHelp').hidden,false);h.element('hotspotSettings').onclick();
 h.element('create').onclick();const ws=h.sockets[0];ws.onopen();ws.receive({type:'party_created',code:'123456',token:'organizer-secret'});
 ws.receive(state('lobby',0,false));
 assert.match(h.element('joinLink').textContent,/192\.168\.43\.1/);
 assert.equal(h.element('tvOptions').open,false);
 assert.equal(h.element('tvLink').dataset.noAutoDiscover,'true');
 assert.equal(h.element('addressChoice').hidden,false);
 h.element('copyJoin').onclick();assert.deepEqual(h.copied,[['settings'],['123456','192.168.43.1']]);
 h.element('hostAddress').value='192.168.1.4';h.element('hostAddress').onchange();
 assert.match(h.element('joinLink').textContent,/192\.168\.1\.4/);
 for(const [game,i] of [['bid',1],['trivia',2],['codewords',3]]){
   ws.receive(state(game,i,true));h.frameReady();assert.equal(h.messages.at(-1).round,i);
 }
 assert.equal(h.sockets.length,1);
 network.addresses=['172.20.10.2'];network.hotspotAddresses=[];
 h.element('refreshAddress').onclick();assert.match(h.element('joinLink').textContent,/172\.20\.10\.2/);
 network.addresses=[];h.element('refreshAddress').onclick();assert.equal(h.element('joinLink').textContent,'');assert.equal(h.element('qr').hidden,true);
});
test('missing hotspot address does not create an unreachable party',()=>{
 const h=hub(true,{addresses:[],hotspotAddresses:[]});
 h.element('networkMode').value='hotspot';h.element('create').onclick();
 assert.equal(h.sockets.length,0);assert.match(h.element('status').textContent,/ERROR/);
});

test('hotspot Wi-Fi QR is distinct from game QR, safely escapes credentials and keeps them out of network/storage',()=>{
 const h=hub(true,{addresses:['192.168.43.1'],hotspotAddresses:['192.168.43.1']});
 h.element('networkMode').value='hotspot';h.element('create').onclick();
 const ws=h.sockets[0];ws.onopen();ws.receive({type:'party_created',code:'123456',token:'organizer-secret'});ws.receive(state('lobby',0,false));
 assert.equal(h.element('hotspotInvite').hidden,false);
 assert.equal(h.element('gameQrTitle').textContent,'2. Join game');
 const join=h.element('joinLink').textContent;
 assert.match(join,/party-modes.html\?code=123456$/);
 h.element('wifiSsid').value='Cinema;A:1';h.element('wifiPassword').value='test\\pass,"word';
 h.element('makeWifiQr').onclick();
 assert.equal(h.qrCalls.at(-1),'WIFI:T:WPA;S:Cinema\\;A\\:1;P:test\\\\pass\\,\\"word;;');
 assert.equal(h.element('wifiQr').hidden,false);
 assert.equal(h.element('wifiPassword').value,'');
 assert.equal(h.element('wifiSsid').value,'');
 assert.equal(h.element('joinLink').textContent,join);
 assert.equal(h.element('qr').src,'qr:'+join);
 assert.doesNotMatch(JSON.stringify([ws.sent,h.saved,h.messages,h.copied]),/Cinema;A:1|test\\\\pass|WIFI:T/);
 ws.receive(state('codewords',1,true));
 assert.equal(h.element('wifiQr').hidden,false);
 h.element('clearWifiQr').onclick();
 assert.equal(h.element('wifiQr').hidden,true);assert.equal(h.element('wifiQr').src,undefined);
 h.element('wifiSsid').value='Local test';h.element('wifiPassword').value='Test-password';
 h.element('makeWifiQr').onclick();ws.receive({type:'room_ended',message:'Ended'});
 assert.equal(h.element('wifiQr').hidden,true);assert.equal(h.element('wifiQr').src,undefined);
});
test('Wi-Fi QR requires hotspot host and valid input',()=>{
 const h=hub(true);h.element('create').onclick();const ws=h.sockets[0];ws.onopen();
 ws.receive({type:'party_created',code:'123456',token:'organizer-secret'});ws.receive(state('lobby',0,false));
 assert.equal(h.element('hotspotInvite').hidden,true);
 h.element('wifiSsid').value='Home';h.element('wifiPassword').value='Test-password';h.element('makeWifiQr').onclick();
 assert.equal(h.qrCalls.length,1);
 const guest=hub(false);guest.element('makeWifiQr').onclick();assert.equal(guest.qrCalls.length,0);
 const hot=hub(true);hot.element('networkMode').value='hotspot';hot.element('create').onclick();const s=hot.sockets[0];s.onopen();
 s.receive({type:'party_created',code:'123456',token:'organizer-secret'});s.receive(state('lobby',0,false));
 hot.element('makeWifiQr').onclick();assert.match(hot.element('wifiQrStatus').textContent,/Enter the exact/);
 assert.equal(hot.qrCalls.length,1);
});

test('host game panels collapse, late iframe handshake ignored and retry preserves party identity',()=>{
 const h=hub(true);h.element('create').onclick();const ws=h.sockets[0];ws.onopen();
 ws.receive({type:'party_created',code:'123456',token:'organizer-secret'});ws.receive(state('lobby',0,false));
 assert.equal(h.element('gameMenu').open,true);assert.equal(h.element('invite').open,true);
 ws.receive(state('codewords',1,false));assert.equal(h.element('gameMenu').open,false);assert.equal(h.element('invite').open,false);
 h.frameReady({round:0});assert.equal(h.messages.length,0);
 h.frameReady();assert.equal(h.messages[0].round,1);assert.equal(h.messages[0].attempt,1);
 h.frameReady({type:'cinema_party_failed',message:'Disconnected'});
 assert.equal(h.element('gameFailure').hidden,false);h.element('retryGame').onclick();
 assert.equal(h.element('gameFailure').hidden,true);assert.equal(h.frames.length,2);
 h.frameReady({attempt:1});assert.equal(h.messages.length,1);
 h.frameReady();assert.equal(h.messages[1].attempt,2);assert.equal(h.messages[1].token,'organizer-secret');
 ws.receive(state('codewords',1,true));assert.equal(h.frames.length,2);assert.equal(h.sockets.length,1);
 ws.receive(state('lobby',2,false));assert.equal(h.element('gameMenu').open,true);
});

test('all child modules reject stale round/attempt and automatically start only after current parent init',()=>{
 for(const [file,button] of [['scripts/codewords/lan.js','host'],['scripts/trivia/lan.js','host'],['scripts/auction/lan.js','create']]){
  const raw=readFileSync(require.resolve('../app/src/main/assets/'+file),'utf8');
  const start=raw.lastIndexOf("if(new URLSearchParams(location.search).get('party')==='1'&&parent!==window)");
  const end=raw.indexOf('})();</script>',start)>=0?raw.indexOf('})();</script>',start):raw.indexOf('})();',start);
  const fragment=raw.slice(start,end);
  const elements=new Map(),calls=[],out=[];let receive;
  const $=id=>{if(!elements.has(id))elements.set(id,{value:'',querySelector:()=>({}),click:()=>calls.push(id)});return elements.get(id);};
  const parent={postMessage:m=>out.push(m)},window={addEventListener:(e,cb)=>receive=cb};
  vm.runInNewContext(fragment,{$,parent,window,document:{body:{classList:{add(){}}},createElement:()=>({}),head:{appendChild(){}}},URLSearchParams,location:{search:'?party=1&round=3&attempt=2',protocol:'file:'},partyContext:null});
  assert.equal(out[0].round,3);assert.equal(out[0].attempt,2);
  const init={type:'cinema_party_init',round:3,attempt:2,host:true,settings:{codeIndustry:'tollywood',assignment:'auto',triviaIndustry:'all',difficulty:'hard',seconds:'30',mode:'manual'}};
  receive({source:parent,data:{...init,attempt:1}});assert.equal(calls.length,0);
  receive({source:parent,data:init});assert.deepEqual(calls,[button]);
  receive({source:parent,data:init});assert.deepEqual(calls,[button]);
 }
});

test('host can play with a distinct member credential and switch views without reloading either game',()=>{
 const h=hub(true);h.element('hostPlayerEnabled').checked=true;h.element('hostPlayerName').value='Hemanth';
 h.element('create').onclick();const ws=h.sockets[0];ws.onopen();assert.equal(ws.sent[0].hostName,'Hemanth');
 ws.receive({type:'party_created',code:'123456',token:'organizer-secret',hostPlayer:{id:'host-id',name:'Hemanth',token:'player-secret'}});
 ws.receive(state('lobby',0,false));ws.receive(state('bid',1,false));h.frameReady();
 assert.equal(h.messages[0].host,true);assert.equal(h.messages[0].token,'organizer-secret');
 assert.equal(h.playerFrames.length,0);assert.equal(h.element('room').hidden,true);assert.equal(h.element('frame').hidden,false);
 ws.receive(state('bid',1,true));h.playerReady();
 assert.equal(h.playerMessages[0].host,false);assert.equal(h.playerMessages[0].token,'player-secret');assert.equal(h.playerMessages[0].address,'127.0.0.1');
 assert.equal(h.element('playerFrame').hidden,false);assert.equal(h.element('frame').hidden,true);
 h.element('hostView').onclick();assert.equal(h.element('frame').hidden,false);assert.equal(h.element('playerFrame').hidden,true);
 h.element('partyMenu').onclick();assert.equal(h.element('room').hidden,false);assert.equal(h.element('frame').hidden,true);
 h.element('partyMenu').onclick();assert.equal(h.element('room').hidden,true);assert.equal(h.element('frame').hidden,false);
 h.element('playView').onclick();assert.equal(h.element('playerFrame').hidden,false);
 assert.equal(h.frames.length,1);assert.equal(h.playerFrames.length,1);
 h.playerReady({type:'cinema_party_failed',message:'Player failed'});assert.equal(h.element('gameFailure').hidden,false);
 h.element('retryGame').onclick();assert.equal(h.playerFrames.length,2);assert.equal(h.frames.length,1);
 ws.receive(state('trivia',2,false));assert.equal(h.element('playerFrame').hidden,true);h.frameReady();
 ws.receive(state('trivia',2,true));h.playerReady();assert.equal(h.playerMessages.at(-1).token,'player-secret');assert.equal(h.playerMessages.at(-1).round,2);
});
test('guest gameplay fills available viewport and menu does not reload game',()=>{
 const h=hub(false);h.element('name').value='Maya';h.element('join').onclick();const ws=h.sockets[0];ws.onopen();
 ws.receive({type:'party_joined',token:'member'});ws.receive(state('codewords',1,true));h.frameReady();
 assert.equal(h.element('partyMain').dataset.active,'true');assert.equal(h.element('room').hidden,true);assert.equal(h.element('gameToolbar').hidden,false);
 assert.equal(h.element('playView').hidden,true);assert.equal(h.element('hostView').hidden,true);
 h.element('partyMenu').onclick();assert.equal(h.element('room').hidden,false);assert.equal(h.element('frame').hidden,true);
 h.element('partyMenu').onclick();assert.equal(h.element('frame').hidden,false);assert.equal(h.frames.length,1);
});

test('host switches games in one step and is asked only while a round is still going',()=>{
 const h=hub(true);h.element('create').onclick();const ws=h.sockets[0];ws.onopen();
 ws.receive({type:'party_created',code:'123456',token:'organizer-secret'});ws.receive(state('lobby',0,false));
 assert.equal(h.element('switchGame').hidden,true);
 ws.receive({...state('bid',1,true),inProgress:false,finished:true});
 assert.equal(h.element('switchGame').hidden,false);assert.equal(h.element('nextGame').hidden,false);assert.equal(h.element('switchSheet').hidden,true);
 h.element('nextGame').onclick();assert.equal(h.element('switchSheet').hidden,false);
 h.games[1].onclick();assert.equal(ws.sent.at(-1).game,'trivia');assert.equal(h.element('switchSheet').hidden,true);
 ws.receive({...state('trivia',2,true),inProgress:true,finished:false});assert.equal(h.element('nextGame').hidden,true);
 h.element('switchGame').onclick();assert.match(h.element('switchNote').textContent,/still going/);
 const guest=hub(false);guest.element('name').value='Maya';guest.element('join').onclick();const g=guest.sockets[0];g.onopen();
 g.receive({type:'party_joined',token:'member'});g.receive({...state('bid',1,true),finished:true});
 assert.equal(guest.element('switchGame').hidden,true);assert.equal(guest.element('nextGame').hidden,true);
});
test('every phone lists who is here, with missing players first',()=>{
 const h=hub(false);h.element('name').value='Maya';h.element('join').onclick();const ws=h.sockets[0];ws.onopen();ws.receive({type:'party_joined',token:'member'});
 ws.receive({...state('lobby',0,false),members:[{name:'Maya',status:'here'},{name:'Ravi',status:'away'},{name:'Sita',status:'offline'}]});
 assert.deepEqual(h.element('people').children.map(c=>c.textContent),['1/3 here','Sita · disconnected','Ravi · away','Maya']);
});

test('the TV asks by number, and its buttons do exactly what the host buttons do',()=>{
 const h=hub(true);h.element('create').onclick();const ws=h.sockets[0];ws.onopen();
 h.element('triviaDifficulty').options=[{value:'balanced',textContent:'Balanced'},{value:'hard',textContent:'Harder'}];h.element('triviaDifficulty').value='balanced';
 ws.receive({type:'party_created',code:'123456',token:'organizer-secret'});ws.receive(state('trivia',1,false));h.frameReady();ws.receive({...state('trivia',1,true),tvControl:false,inProgress:false});
 assert.ok(!ws.sent.some(m=>m.type==='party_panel'),'nothing is sent before a TV is allowed');
 ws.receive({type:'party_tv_request',number:47});assert.equal(h.element('tvAsk').hidden,false);assert.equal(h.element('tvAskNumber').textContent,47);
 h.element('tvAllow').onclick();const {type,number,allow}=ws.sent.at(-1);assert.deepEqual([type,number,allow],['party_tv_allow',47,true]);assert.equal(h.element('tvAsk').hidden,true);
 ws.receive({...state('trivia',1,true),tvControl:true,inProgress:false});const panel=ws.sent.at(-1);assert.equal(panel.type,'party_panel');assert.equal(panel.panel.game,'trivia');assert.doesNotMatch(JSON.stringify(panel.panel),/secret|123456/);
 const count=ws.sent.length;ws.receive({...state('trivia',1,true),tvControl:true,inProgress:false});assert.equal(ws.sent.length,count,'an unchanged menu is not sent again');
 ws.receive({type:'party_remote',action:{do:'set',id:'triviaDifficulty',value:'impossible'}});assert.equal(h.element('triviaDifficulty').value,'balanced');
 ws.receive({type:'party_remote',action:{do:'set',id:'triviaDifficulty',value:'hard'}});assert.equal(h.element('triviaDifficulty').value,'hard');
 ws.receive({type:'party_remote',action:{do:'apply'}});assert.equal(ws.sent.at(-1).restart,true);assert.equal(ws.sent.at(-1).game,'trivia');
 ws.receive({type:'party_remote',action:{do:'press',id:'end'}});assert.equal(h.messages.length,1,'only buttons the game offers can be pressed');
 ws.receive({type:'party_remote',action:{do:'switch',game:'nothing'}});assert.equal(ws.sent.at(-1).game,'trivia');
 ws.receive({type:'party_remote',action:{do:'switch',game:'bid'}});assert.equal(ws.sent.at(-1).game,'bid');
});
