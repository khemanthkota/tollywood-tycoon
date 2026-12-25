const {test} = require('node:test');
const assert = require('node:assert/strict');
const {roomFrom} = require('../app/src/main/assets/scripts/tv-connect.js');
test('TV pairing parses all three public room links without including player URLs', () => {
  for (const mode of ['bid','code','trivia','party']) {
    const url = 'http://192.168.1.10:8080/tv.html?mode='+mode+'&code=123456';
    assert.deepEqual(roomFrom('TV: '+url+' · Players: http://192.168.1.10:8080/multiplayer.html?code=123456'), {url,mode,code:'123456'});
  }
});
test('TV pairing rejects malformed rooms and host addresses', () => {
  for (const text of ['', 'http://192.168.1.10:8080/multiplayer.html?code=123456', 'http://192.168.1.999:8080/tv.html?mode=bid&code=123456', 'http://192.168.1.10:8080/tv.html?mode=bid&code=1234567','http://192.168.1.10:8080/tv.html?mode=private&code=123456']) {
    assert.equal(roomFrom(text),null);
  }
});

const fs = require('node:fs');
const vm = require('node:vm');
const script = fs.readFileSync(require.resolve('../app/src/main/assets/scripts/tv-connect.js'),'utf8');
function panelFor(response,wireless=false,hotspot=false,vpn=undefined) {
  const calls=[];
  function element(tag) {
    return {tag,children:[],style:{},hidden:false,textContent:'',append(...children){this.children.push(...children);},appendChild(child){this.children.push(child);},setAttribute(){},after(child){this.children.push(child);}};
  }
  const link=element('p');
  link.textContent='Smart TV: http://192.168.1.10:8080/tv.html?mode='+(hotspot?'party':'code')+'&code=123456';link.dataset={noAutoDiscover:hotspot?'true':'false'};
  const bridge={
    discoverTvs(){if(hotspot)calls.push(['scan']);return JSON.stringify(response);},
    openCastPicker(...args){calls.push(['cast',...args]);},
    copyTvLink(...args){calls.push(['copy',...args]);},
    openSystemCastSettings(){calls.push(['mirror']);},
    networkDiagnostics(){return JSON.stringify({running:true,addresses:['192.168.1.20','192.168.1.10']});},
    copyTvAddress(...args){calls.push(['alternate',...args]);}
  };
  if(wireless){bridge.findWirelessDisplays=(...args)=>calls.push(["wireless",...args]);bridge.openPublicTv=(...args)=>calls.push(["public",...args]);bridge.stopPublicTv=()=>calls.push(["stop-public"]);bridge.isPublicTvProtected=()=>false;}
  if(vpn!==undefined)bridge.isVpnOn=()=>vpn;
  vm.runInNewContext(script,{window:{CinemaLocalParty:bridge},document:{getElementById:()=>link,createElement:element,createTextNode:text=>text},MutationObserver:class{observe(){}},setTimeout:fn=>fn()});
  const panel=link.children[0],actions=panel.children[1];
  return {vpn:link.children[1],calls,actions,status:panel.children[2],results:panel.children[3],diagnostic:panel.children[4]};
}
test('No-discovery result keeps Cast, copy and screen-sharing actions available', () => {
  const page=panelFor({devices:[],warnings:['Local TV scan unavailable']});
  page.actions.children[0].onclick();
  assert.match(page.status.textContent,/No TVs advertised/);
  assert.match(page.status.textContent,/Local TV scan unavailable/);
  for (const action of page.actions.children.slice(1,4)) {assert.equal(action.hidden,false);action.onclick();}
  assert.deepEqual(page.calls,[['cast','code','123456'],['alternate','code','123456','192.168.1.10'],['mirror']]);
});
test('AirPlay and Roku hints do not pretend to launch an unverified receiver', () => {
  const page=panelFor({devices:[{platform:'airplay',description:'Living Room'},{platform:'roku',description:'Roku'}]});
  page.actions.children[0].onclick();
  assert.match(page.results.children[0].children[1].textContent,/Apple device/);
  assert.match(page.results.children[1].children[1].textContent,/installed Cinema receiver/);
});

test('Network diagnostics report stale link and provide alternate local addresses', () => {
  const page=panelFor({devices:[]});
  page.actions.children[4].onclick();
  assert.match(page.diagnostic.children[0].textContent,/Host service is running/);
  assert.match(page.diagnostic.children[1].textContent,/stale/);
  page.diagnostic.children[2].onclick();
  assert.deepEqual(page.calls,[['alternate','code','123456','192.168.1.20']]);
});

test('Smart View discovery and public mirroring pass only the public game code',()=>{
 const page=panelFor({devices:[]},true);
 assert.equal(page.actions.children[5].hidden,false);
 page.actions.children[5].onclick();
 page.actions.children[3].onclick();
 page.actions.children[6].onclick();
 assert.deepEqual(page.calls,[['wireless','code','123456'],['public','code','123456'],['stop-public']]);
});

test('hotspot party does not scan for TVs until requested',()=>{const page=panelFor({devices:[]},false,true);assert.deepEqual(page.calls,[]);page.actions.children[0].onclick();assert.deepEqual(page.calls,[['scan']]);});

test('A VPN warning appears only while a VPN is on', () => {
  assert.equal(panelFor({devices:[]},false,false,true).vpn.hidden,false);
  assert.equal(panelFor({devices:[]},false,false,false).vpn.hidden,true);
  assert.equal(panelFor({devices:[]}).vpn.hidden,true);
});
