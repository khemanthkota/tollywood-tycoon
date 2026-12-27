(function(){
 'use strict';
 const $=id=>document.getElementById(id), native=window.CinemaLocalParty;
 const names={lobby:'Party lobby',bid:'Cinema Auction',trivia:'Trivia Break',codewords:'Cinema Codewords'};
 const pages={bid:'multiplayer.html',trivia:'trivia-lan.html',codewords:'codewords-lan.html'};
 let ws,session=null,snapshot=null,frameKey='',retryTimer,request=null,retries=0,frameReady=false,hostIp='',chosenIp='',addressKey='',frameAttempt=0,frameTimer,activeKey='',playerKey='',playerAttempt=0,playerTimer,playerReady=false,hostError='',playerError='',reviveFrames=false,view='host',menuOpen=false,hostAction=null,switchOpen=false;
 const params=new URLSearchParams(location.search);
 const status=text=>{$('status').textContent=text;$('status').dataset.quiet=String(text==='Party connected.');};
 const send=m=>{if(ws&&ws.readyState===1)ws.send(JSON.stringify(m));};
 function mode(){return session&&session.host?(session.networkMode||'wifi'):$('networkMode').value||'wifi';}
 // Credentials are used only for a native, local QR image; never sent to the room server,
 // stored in sessionStorage or included in the game URL.
 function wifiEscape(value){return value.replace(/[\\;,:"]/g,ch=>'\\'+ch);}
 // The host phone keeps an unfinished party, so reopening the game can bring everyone back to it.
 function savedInfo(){try{return native&&native.savedParty?JSON.parse(native.savedParty()||'null'):null;}catch(e){return null;}}
 function showSavedParty(){
   const saved=session?null:savedInfo();$('savedParty').hidden=!saved;
   if(saved)$('savedPartyInfo').textContent='Room '+saved.code+' · '+names[saved.game]+' · '+saved.players+(saved.players===1?' player':' players')+' · saved '+(saved.minutes<1?'just now':saved.minutes<60?saved.minutes+' min ago':Math.round(saved.minutes/60)+' h ago')+'. Players reconnect by themselves if their page is still open.';
 }
 function rememberNetwork(){try{localStorage.setItem('cinema-party-network',$('networkMode').value);}catch(e){}}
 function clearWifiQr(){
   $('wifiQr').hidden=true;$('wifiQr').removeAttribute('src');$('wifiQrNetwork').hidden=true;$('wifiQrNetwork').textContent='';
   $('wifiSsid').value='';$('wifiPassword').value='';$('wifiQrFields').hidden=false;$('clearWifiQr').hidden=true;$('wifiQrStatus').textContent='';
 }
 function makeWifiQr(){
   if(!native||!session||!session.host||mode()!=='hotspot')return;
   const ssid=$('wifiSsid').value,password=$('wifiPassword').value;
   if(!ssid.trim()||!password||/[\x00-\x1f\x7f]/.test(ssid+password)){
     $('wifiQrStatus').textContent='Enter the exact hotspot name and password shown in its settings.';return;
   }
   const qr=native.qr('WIFI:T:WPA;S:'+wifiEscape(ssid)+';P:'+wifiEscape(password)+';;');
   if(!qr){$('wifiQrStatus').textContent='Unable to create Wi-Fi QR. Try connecting manually.';return;}
   $('wifiQr').src=qr;$('wifiQr').hidden=false;$('wifiQrNetwork').textContent=ssid;$('wifiQrNetwork').hidden=false;
   $('wifiQrFields').hidden=true;$('clearWifiQr').hidden=false;$('wifiPassword').value='';$('wifiSsid').value='';
   $('wifiQrStatus').textContent='Scan this QR first to connect. Then scan the game QR below.';
 }
 function updateInvite(){
   if(!native||!session||!session.host||!snapshot)return;
   $('hotspotInvite').hidden=mode()!=='hotspot';$('gameQrTitle').textContent=mode()==='hotspot'?'2. Join game':'Join game';
   let addresses=[];
   try{const info=JSON.parse(native.networkDiagnostics());addresses=mode()==='hotspot'&&info.hotspotAddresses&&info.hotspotAddresses.length?info.hotspotAddresses.concat(info.addresses||[]):info.addresses||[];}catch(e){}
   const fallback=native.address();if(fallback)addresses.push(fallback);
   addresses=Array.from(new Set(addresses)).filter(ip=>/^\d{1,3}(\.\d{1,3}){3}$/.test(ip)&&ip.split('.').every(n=>Number(n)<=255));
   const key=addresses.join(',');
   if(addressKey!==key){addressKey=key;$('hostAddress').replaceChildren();addresses.forEach(ip=>{const option=document.createElement('option');option.value=ip;option.textContent=ip;$('hostAddress').appendChild(option);});}
   const ip=addresses.includes(chosenIp)?chosenIp:addresses[0]||'';
   $('hostAddress').value=ip;$('addressChoice').hidden=addresses.length<2;
   $('networkHint').textContent=!ip?'No local address found. Enable the hotspot or join its Wi-Fi, then refresh.':mode()==='hotspot'?'Connect guests to the same hotspot first. If the QR does not open, select another address or use a different phone as the hotspot.':'Connect guests to the same Wi-Fi. If needed, select another local address.';
   $('copyJoin').hidden=!ip||!native.copyPartyLink;
   // Keep the current QR stable on every room-state update, but never show a stale address.
   if(ip&&ip===hostIp&&$('joinLink').textContent)return;
   hostIp=ip;
   $('tvLink').dataset.noAutoDiscover=mode()==='hotspot'?'true':'false';
   $('tvLink').textContent=ip?'http://'+ip+':8080/tv.html?mode=party&code='+snapshot.code:'';
   const link=ip?'http://'+ip+':8080/party-modes.html?code='+snapshot.code:'';
   $('joinLink').textContent=link;
   $('qr').hidden=true;
   if(link){const qr=native.qr(link);if(qr){$('qr').src=qr;$('qr').hidden=false;}}
 }
 // A player's seat in this room. The tab copy comes first; the browser copy lets a guest who closed the
 // tab or scanned the QR again return to the same seat instead of being refused as a duplicate name.
 const seatPrefix='cinema-party-member-',seatKey=(address,code)=>seatPrefix+address+'-'+code;
 function stores(){return ['sessionStorage','localStorage'].map(name=>{try{return window[name]||null;}catch(e){return null;}}).filter(Boolean);}
 function savedSeat(address,code){for(const store of stores()){try{const seat=JSON.parse(store.getItem(seatKey(address,code))||'null');if(seat&&seat.token&&seat.name)return seat;}catch(e){}}return null;}
 function forgetSeat(address,code){for(const store of stores()){try{store.removeItem(seatKey(address,code));}catch(e){}}}
 function saveSeat(seat){
   for(const store of stores()){try{
     for(let i=store.length-1;i>=0;i--){const old=store.key(i);if(old&&old.indexOf(seatPrefix)===0)store.removeItem(old);}
     store.setItem(seatKey(seat.address,seat.code),JSON.stringify(seat));
   }catch(e){}}
 }
 function save(){try{sessionStorage.setItem('cinema-party-session',JSON.stringify(session));}catch(e){}}
 function forget(){clearWifiQr();if(native&&native.setPartyActive)native.setPartyActive(false);session=null;snapshot=null;request=null;hostIp='';chosenIp='';addressKey='';save();clearTimeout(retryTimer);const old=ws;ws=null;if(old)old.close();clearFrame();renderPeople();$('room').hidden=true;$('start').hidden=false;$('standalone').hidden=false;showSavedParty();}
 const presenceText={away:'away',offline:'disconnected',left:'left'};
 /** Everyone in the party with a live dot. People who need attention come first. */
 function renderPeople(){
   const list=session&&snapshot?snapshot.members.map(m=>({name:m.name,status:presenceText[m.status]?m.status:'here'})):[];
   $('people').hidden=!list.length;$('people').replaceChildren();
   if(!list.length)return;
   const here=list.filter(m=>m.status==='here').length,rank={offline:0,left:1,away:2,here:3};
   const chip=(text,kind)=>{const el=document.createElement('span');el.textContent=text;el.className=kind;$('people').appendChild(el);};
   chip(here+'/'+list.length+' here','count');
   list.sort((a,b)=>rank[a.status]-rank[b.status]).forEach(m=>chip(m.name+(m.status==='here'?'':' · '+presenceText[m.status]),m.status));
 }
 function openSwitch(open){
   switchOpen=open;
   if(open&&snapshot){
     $('switchNote').textContent=snapshot.game==='lobby'?'Everyone moves to it together.':snapshot.inProgress?names[snapshot.game]+' is still going. Choosing another game ends it.':'Everyone moves to the new game together.';
     $('switchRestart').hidden=snapshot.game==='lobby';
   }
   renderLayout();
 }
 function renderLayout(){
   const active=!!(session&&snapshot&&snapshot.game!=='lobby'&&(session.host||snapshot.ready));
   const dual=!!(active&&session.host&&session.hostPlayer);
   const playing=dual&&view==='play';
   $('partyMain').dataset.active=String(active);
   $('gameToolbar').hidden=!active;
   $('gameTitle').textContent=active?names[snapshot.game]:'';
   $('playView').hidden=!dual;$('playView').disabled=!playerKey;
   $('hostView').hidden=!dual;
   $('gameToolbar').dataset.host=String(!!(session&&session.host));$('switchGame').hidden=!active||!session.host;
   if(!active||!session.host)switchOpen=false;
   $('switchSheet').hidden=!switchOpen;$('nextGame').hidden=!active||!session.host||menuOpen||!snapshot.finished;
   $('playView').setAttribute('aria-pressed',String(playing));$('hostView').setAttribute('aria-pressed',String(!playing));
   $('partyMenu').textContent=menuOpen?'Close':'☰ Menu';$('partyMenu').setAttribute('aria-expanded',String(menuOpen));
   $('room').hidden=!session||(active&&!menuOpen);
   $('frame').hidden=!active||menuOpen||playing||!frameKey;
   $('playerFrame').hidden=!active||menuOpen||!playing||!playerKey;
   // The organizer who also plays can reveal the next star without leaving the Play view.
   $('hostQuick').hidden=!playing||menuOpen||!hostAction;if(hostAction)$('hostQuick').textContent='Host: '+hostAction.label;
   const failure=playing?playerError:hostError;
   $('gameFailure').hidden=!active||menuOpen||!failure;$('gameFailureText').textContent=failure;
 }
 function clearFrame(){
   clearTimeout(frameTimer);clearTimeout(playerTimer);frameKey='';playerKey='';activeKey='';hostAction=null;frameReady=false;playerReady=false;hostError='';playerError='';view='host';menuOpen=false;
   for(const id of ['frame','playerFrame']){$(id).hidden=true;$(id).removeAttribute('src');}
   renderLayout();
 }
 function initFrame(player=false){
   if(!(player?playerReady:frameReady)||!session||!snapshot||snapshot.game==='lobby')return;
   const member=player?session.hostPlayer:session;
   if(!member)return;
   const organizer=!player&&session.host;
   $(player?'playerFrame':'frame').contentWindow.postMessage({type:'cinema_party_init',host:organizer,token:member.token,name:member.name,code:session.code,round:snapshot.round,attempt:player?playerAttempt:frameAttempt,address:player?'127.0.0.1':session.address,settings:organizer?{mode:$('auctionMode').value,auctionIndustry:$('auctionIndustry').value,seconds:$('roundSeconds').value,callSeconds:$('callSeconds').value,difficulty:$('triviaDifficulty').value,triviaIndustry:$('triviaIndustry').value,codeIndustry:$('codeIndustry').value,assignment:$('codeAssignment').value}:null},location.protocol==='file:'?'*':location.origin);
 }
 function showFrameFailure(message,player=false){
   clearTimeout(player?playerTimer:frameTimer);
   if(player)playerError=message||'Your player connection was interrupted. Retry without leaving.';
   else hostError=message||'Game connection interrupted. Retry without leaving this party.';
   renderLayout();
 }
 function openFrame(player=false){
   clearTimeout(player?playerTimer:frameTimer);
   if(player){playerReady=false;playerAttempt++;playerError='';}
   else{frameReady=false;frameAttempt++;hostError='';hostAction=null;}
   const expected=player?playerAttempt:frameAttempt;
   $(player?'playerFrame':'frame').src=pages[snapshot.game]+'?party=1&round='+snapshot.round+'&attempt='+expected;
   const timer=setTimeout(()=>{if((player?playerAttempt:frameAttempt)===expected&&!(player?playerReady:frameReady))showFrameFailure('Game did not load. Retry without leaving the party.',player);},10000);
   if(player)playerTimer=timer;else frameTimer=timer;
   renderLayout();
 }
 window.addEventListener('message',e=>{
   const player=e.source===$('playerFrame').contentWindow;
   if((!player&&e.source!==$('frame').contentWindow)||!e.data||!snapshot||!(player?playerKey:frameKey))return;
   if(location.protocol!=='file:'&&e.origin!==location.origin)return;
   if(e.data.round!==snapshot.round||e.data.attempt!==(player?playerAttempt:frameAttempt))return;
   if(e.data.type==='cinema_host_action'){if(!player&&session&&session.host){hostAction=e.data.label?{id:String(e.data.id),label:String(e.data.label).slice(0,60)}:null;renderLayout();}return;}
   if(e.data.type==='cinema_party_failed'){showFrameFailure(e.data.message,player);return;}
   if(e.data.type!=='cinema_party_ready')return;
   clearTimeout(player?playerTimer:frameTimer);if(player)playerReady=true;else frameReady=true;initFrame(player);
 });
 function render(s){
   if(!session||s.code!==session.code)return;
   snapshot=s;$('start').hidden=true;$('standalone').hidden=true;$('room').hidden=false;$('organizer').hidden=!session.host;$('exit').hidden=session.host;
   $('partyCode').textContent=s.code;$('members').textContent=s.members.length+' '+(s.members.length===1?'player':'players')+(s.members.length?' · '+s.members.map(m=>m.name+(presenceText[m.status]?' ('+presenceText[m.status]+')':'')).join(', '):'');renderPeople();
   $('current').textContent=names[s.game]+(s.game==='lobby'?' · Choose a game on the organizer phone.':s.ready?' · Ready':' · Preparing game…');
   $('restart').hidden=!session.host||s.game==='lobby';
   document.querySelectorAll('[data-game]').forEach(b=>{b.disabled=!session.host;b.setAttribute('aria-pressed',String(b.dataset.game===s.game));});
   if(session.host){
     $('tvStatus').textContent=s.tvConnected?'TV display connected':'TV not connected · choose a connection method below.';
     updateInvite();
   }
   const history=s.results||[];$('history').hidden=!history.length;$('results').replaceChildren();
   history.forEach(r=>{const row=document.createElement('p');const entries=r.results||r.players||[];
     row.textContent=names[r.game]+': '+(r.winner?r.winner+' team won':entries.map(p=>p.name+' · '+(p.score!=null?p.score+' pts':(p.noMovie?'no movie, ':'')+(p.profit<0?'lost ':'')+Math.round(Math.abs(p.profit)*100).toLocaleString('en-US')+'K CC'+(p.profit<0?'':' profit'))).join(' | '));$('results').appendChild(row);});
   // The organizer opens the existing game module first; participants join as soon as the server confirms readiness.
   if(s.game==='lobby'||(!session.host&&!s.ready)){if(s.game==='lobby'&&session.host&&activeKey!==s.game+':'+s.round){$('gameMenu').open=true;$('invite').open=true;}clearFrame();activeKey=s.game+':'+s.round;return;}activeKey=s.game+':'+s.round;
   const key=s.game+':'+s.round;
   if(frameKey!==key){
     clearTimeout(playerTimer);playerKey='';playerReady=false;playerError='';$('playerFrame').removeAttribute('src');
     frameKey=key;view='host';menuOpen=false;openFrame();
     if(session.host){$('gameMenu').open=false;$('invite').open=false;$('roundSettings').open=false;$('tvOptions').open=false;}
   }
   if(session.host&&session.hostPlayer&&s.ready&&playerKey!==key){playerKey=key;view='play';openFrame(true);}
   // Back after the host was away: reopen a game view that gave up waiting.
   if(reviveFrames){reviveFrames=false;if(hostError)openFrame();if(playerError)openFrame(true);}
   renderLayout();
 }
 function connect(first){
   request=first;clearTimeout(retryTimer);const old=ws;ws=null;if(old)old.close();
   const address=first.type==='party_create'||first.type==='party_resume'?'127.0.0.1':first.address||location.hostname;
   if(!address){status('Open the organizer’s QR link in your browser.');return;}
   let accepted=false;const current=new WebSocket('ws://'+address+':3000/ws');ws=current;
   current.onopen=()=>{if(ws===current)send(first);};
   current.onmessage=e=>{
     if(ws!==current)return;let m;try{m=JSON.parse(e.data);}catch(e){return;}
     if(m.type==='error'){if(!accepted&&(first.type==='party_resume'||first.type==='party_join'&&first.token)){if(first.type==='party_join')forgetSeat(first.address,first.code);forget();}status(m.message);if(!session){if(ws===current)ws=null;current.close();}return;}
     if(m.type==='room_ended'){forget();status(m.message);return;}
     if(m.type==='party_created'||m.type==='party_joined'){
       accepted=true;reviveFrames=true;session={host:m.type==='party_created',code:m.code||first.code,token:m.token,name:m.name||first.name||'',address:first.address||location.hostname,hostPlayer:m.type==='party_created'&&m.hostPlayer?m.hostPlayer:null,networkMode:first.networkMode||(session&&session.networkMode)||'wifi'};save();if(!session.host)saveSeat(session);if(document.hidden)send({type:'party_presence',away:true});retries=0;hostIp='';if(session.host&&native&&native.setPartyActive)native.setPartyActive(true);$('tvOptions').open=session.host&&mode()!=='hotspot';status('Party connected.');return;
     }
     if(m.type==='party_state'){render(m);status('Party connected.');}
   };
   current.onerror=()=>{if(ws===current)status('Network connection interrupted. Check Wi-Fi or hotspot.');};
   current.onclose=()=>{if(ws!==current)return;
     if(!session){status('Could not connect. Check the room code and same Wi-Fi / hotspot.');return;}
     status('Reconnecting to party…');retryTimer=setTimeout(resume,Math.min(8000,1000*Math.pow(1.5,retries++)));};
 }
 function resume(){if(!session)return;connect(session.host?{type:'party_resume',token:session.token,networkMode:session.networkMode}:{type:'party_join',code:session.code,name:session.name,token:session.token,address:session.address});}
 $('makeWifiQr').onclick=makeWifiQr;$('clearWifiQr').onclick=clearWifiQr;
 $('create').hidden=!native;$('hostSetup').hidden=!native;$('addressLabel').hidden=!native;
 $('networkMode').onchange=()=>{$('hotspotHelp').hidden=mode()!=='hotspot';};
 $('hotspotSettings').hidden=!native||!native.openHotspotSettings;
 $('hotspotSettings').onclick=()=>{if(native&&native.openHotspotSettings)native.openHotspotSettings();};
 $('refreshAddress').onclick=()=>{chosenIp='';hostIp='';updateInvite();};
 $('hostAddress').onchange=()=>{chosenIp=$('hostAddress').value;updateInvite();};
 $('copyJoin').onclick=()=>{if(session&&session.host&&hostIp&&native.copyPartyLink)native.copyPartyLink(session.code,hostIp);};
 $('create').onclick=()=>{const ip=native.start();if(!ip||ip.indexOf('ERROR:')===0){status(ip||'Enable hotspot or connect to Wi-Fi first.');return;}const hostName=$('hostPlayerEnabled').checked?$('hostPlayerName').value.trim():'';if($('hostPlayerEnabled').checked&&!hostName){status('Enter your player name or uncheck I want to play too.');return;}if(savedInfo()){if(!confirm('Start a new party? The saved party and its scores will be removed.'))return;native.discardSavedParty();}rememberNetwork();connect({type:'party_create',networkMode:mode(),hostName});};
 $('resumeParty').onclick=()=>{const token=native.resumeParty();if(!token||token.indexOf('ERROR:')===0){status(token||'Could not resume the party.');showSavedParty();return;}connect({type:'party_resume',token,networkMode:mode()});};
 $('join').onclick=()=>{const code=$('code').value.trim(),name=$('name').value.trim();if(!/^\d{6}$/.test(code)||!name){status('Enter your name and six-digit room code.');return;}const address=native?$('address').value.trim():location.hostname;if(native&&(!/^\d{1,3}(\.\d{1,3}){3}$/.test(address)||address.split('.').some(x=>Number(x)>255))){status('Enter the organizer IP address shown on the host phone.');return;}const saved=savedSeat(address,code);connect({type:'party_join',code,name,address,token:saved&&saved.name===name?saved.token:''});};
 function switchGame(game,restart){if(!session||!session.host||!snapshot)return;if(snapshot.game===game&&!restart){openSwitch(false);return;}if(snapshot.game!=='lobby'&&snapshot.inProgress!==false&&!confirm(names[snapshot.game]+' is still going. '+(restart?'Start it again from the beginning?':'End it and go to '+names[game]+'?')))return;openSwitch(false);send({type:'party_switch',game,token:session.token,restart:!!restart});}
 document.querySelectorAll('[data-game]').forEach(b=>b.onclick=()=>switchGame(b.dataset.game,false));
 $('hostPlayerEnabled').onchange=()=>{$('hostPlayerNameRow').hidden=!$('hostPlayerEnabled').checked;};
 $('switchGame').onclick=$('nextGame').onclick=()=>openSwitch(true);$('switchClose').onclick=()=>openSwitch(false);
 $('switchRestart').onclick=()=>{if(snapshot)switchGame(snapshot.game,true);};
 $('switchSettings').onclick=()=>{openSwitch(false);menuOpen=true;$('roundSettings').open=true;renderLayout();};
 $('switchSheet').onclick=e=>{if(e.target===$('switchSheet'))openSwitch(false);};
 $('partyMenu').onclick=()=>{menuOpen=!menuOpen;if(menuOpen)$('gameMenu').open=true;renderLayout();};
 $('playView').onclick=()=>{if(session?.hostPlayer&&playerKey){view='play';menuOpen=false;renderLayout();}};
 $('hostView').onclick=()=>{if(session?.host){view='host';menuOpen=false;renderLayout();}};
 $('hostQuick').onclick=()=>{if(hostAction&&frameReady&&snapshot)$('frame').contentWindow.postMessage({type:'cinema_host_do',id:hostAction.id,round:snapshot.round,attempt:frameAttempt},location.protocol==='file:'?'*':location.origin);};
 $('retryGame').onclick=()=>{if(session&&snapshot&&frameKey)openFrame(!!(session.hostPlayer&&view==='play'&&playerKey));};
 $('restart').onclick=()=>{if(snapshot)switchGame(snapshot.game,true);};
 $('exit').onclick=()=>{if(confirm('Leave this party on this device?')){send({type:'party_leave'});forgetSeat(session.address,session.code);forget();status('Left party.');}};
 $('end').onclick=()=>{if(session&&session.host&&confirm('End this party for all players and TV?'))send({type:'party_end',token:session.token});};
 // Tells the others when this phone is in the background, and reconnects at once when it is back.
 if(document.addEventListener)document.addEventListener('visibilitychange',()=>{
   if(!session)return;
   if(ws&&ws.readyState===1)send({type:'party_presence',away:!!document.hidden});
   else if(!document.hidden&&(!ws||ws.readyState>1)){clearTimeout(retryTimer);resume();}
 });
 if(params.has('code'))$('code').value=params.get('code');
 if(!native)$('partyBack').hidden=true;
 $('partyHelp').hidden=!native;
 try{session=JSON.parse(sessionStorage.getItem('cinema-party-session')||'null');}catch(e){}
 if(session&&(!params.has('code')||params.get('code')===session.code))resume();else session=null;
 try{const network=native&&localStorage.getItem('cinema-party-network');if(network==='hotspot'||network==='wifi')$('networkMode').value=network;}catch(e){}
 if(native){$('hotspotHelp').hidden=mode()!=='hotspot';showSavedParty();}
 if(!session&&!native&&params.has('code')){const seat=savedSeat(location.hostname,params.get('code'));if(seat){$('name').value=seat.name;status('Welcome back. Tap Join party to return to your place.');}}
})();
