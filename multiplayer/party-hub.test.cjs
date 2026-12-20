const {test}=require('node:test');
const assert=require('node:assert/strict');
const {readFileSync}=require('node:fs');
const vm=require('node:vm');
const script=readFileSync(require.resolve('../app/src/main/assets/party-hub.js'),'utf8');
function hub(host,network={addresses:['192.168.1.4'],hotspotAddresses:[]}) {
  const elements=new Map(),sockets=[],frames=[],messages=[],copied=[],saved=[],qrCalls=[];
  const frameWindow={postMessage:m=>messages.push(m)};
  function element(id){
    if(!elements.has(id)){
      const e={value:'',hidden:false,dataset:{},textContent:'',children:[],checked:false,contentWindow:frameWindow,
        removeAttribute(k){delete this[k];},setAttribute(){},replaceChildren(){this.children=[];},appendChild(c){this.children.push(c);}};
      if(id==='frame')Object.defineProperty(e,'src',{get(){return this.url},set(v){this.url=v;frames.push(v)}});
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
  vm.runInNewContext(script,{window:{CinemaLocalParty:bridge,addEventListener:(event,fn)=>{onWindowMessage=fn;}},document:{getElementById:element,querySelectorAll:()=>games,createElement:()=>element(Symbol())},location:loc,URLSearchParams,WebSocket:Socket,sessionStorage:{getItem:()=>null,setItem(...args){saved.push(args);}},setTimeout:()=>1,clearTimeout(){},confirm:()=>true});
  return {element,games,sockets,frames,messages,copied,saved,qrCalls,frameReady(){onWindowMessage({source:frameWindow,origin:loc.origin,data:{type:'cinema_party_ready'}});}};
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
  assert.equal(h.frames[0],'multiplayer.html?party=1');assert.equal(h.messages[0].token,'organizer-secret');
  ws.receive(state('bid',1,true));assert.equal(h.frames.length,1);
  h.games[1].onclick();ws.receive(state('trivia',2,false));h.frameReady();
  assert.equal(h.frames[1],'trivia-lan.html?party=1');assert.equal(h.messages[1].round,2);assert.equal(h.sockets.length,1);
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
  assert.equal(h.frames[1],'codewords-lan.html?party=1');assert.equal(h.messages[1].token,'member-secret');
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
