(function(){
 'use strict';
 const $=id=>document.getElementById(id), native=window.CinemaLocalParty;
 const names={lobby:'Party lobby',bid:'Cinema Auction',trivia:'Trivia Break',codewords:'Cinema Codewords'};
 const pages={bid:'multiplayer.html',trivia:'trivia-lan.html',codewords:'codewords-lan.html'};
 let ws,session=null,snapshot=null,frameKey='',retryTimer,request=null,retries=0,frameReady=false,hostIp='';
 const params=new URLSearchParams(location.search);
 const status=text=>$('status').textContent=text;
 const send=m=>{if(ws&&ws.readyState===1)ws.send(JSON.stringify(m));};
 function save(){try{sessionStorage.setItem('cinema-party-session',JSON.stringify(session));}catch(e){}}
 function forget(){session=null;snapshot=null;request=null;save();clearTimeout(retryTimer);const old=ws;ws=null;if(old)old.close();clearFrame();$('room').hidden=true;$('start').hidden=false;$('standalone').hidden=false;}
 function clearFrame(){frameKey='';frameReady=false;$('frame').hidden=true;$('frame').removeAttribute('src');}
 function initFrame(){
   if(!frameReady||!session||!snapshot||snapshot.game==='lobby')return;
   $('frame').contentWindow.postMessage({type:'cinema_party_init',host:session.host,token:session.token,name:session.name,code:session.code,round:snapshot.round,address:session.address,settings:session.host?{mode:$('auctionMode').value,seconds:$('roundSeconds').value,difficulty:$('triviaDifficulty').value,triviaIndustry:$('triviaIndustry').value,codeIndustry:$('codeIndustry').value,assignment:$('codeAssignment').value}:null},location.protocol==='file:'?'*':location.origin);
 }
 window.addEventListener('message',e=>{
   if(e.source!==$('frame').contentWindow||!e.data||e.data.type!=='cinema_party_ready')return;
   if(location.protocol!=='file:'&&e.origin!==location.origin)return;
   frameReady=true;initFrame();
 });
 function render(s){
   if(!session||s.code!==session.code)return;
   snapshot=s;$('start').hidden=true;$('standalone').hidden=true;$('room').hidden=false;$('organizer').hidden=!session.host;$('exit').hidden=session.host;
   $('partyCode').textContent=s.code;$('members').textContent=s.members.length+' players · '+s.members.map(m=>m.name).join(', ');
   $('current').textContent=names[s.game]+(s.game==='lobby'?' · Choose a game on the organizer phone.':s.ready?' · Ready':' · Preparing game…');
   $('restart').hidden=s.game==='lobby';
   document.querySelectorAll('[data-game]').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.game===s.game)));
   if(session.host){
     $('allowTv').checked=!!s.tvControl;
     $('tvStatus').textContent=s.tvConnected?'TV display connected':'TV not connected · choose a connection method below.';
     const ip=native.address();
     if(ip&&hostIp!==ip){hostIp=ip;$('tvLink').textContent='http://'+ip+':8080/tv.html?mode=party&code='+s.code;
       const link='http://'+ip+':8080/party-modes.html?code='+s.code;$('joinLink').textContent=link;
       const qr=native.qr(link);if(qr){$('qr').src=qr;$('qr').hidden=false;}
     }
   }
   const history=s.results||[];$('history').hidden=!history.length;$('results').replaceChildren();
   history.forEach(r=>{const row=document.createElement('p');const entries=r.results||r.players||[];
     row.textContent=names[r.game]+': '+(r.winner?r.winner+' team won':entries.map(p=>p.name+' · '+(p.score!=null?p.score+' pts':'ROI '+p.roi+'%')).join(' | '));$('results').appendChild(row);});
   // The organizer opens the existing game module first; participants join as soon as the server confirms readiness.
   if(s.game==='lobby'||(!session.host&&!s.ready)){clearFrame();return;}
   const key=s.game+':'+s.round;
   if(frameKey!==key){frameKey=key;frameReady=false;$('frame').src=pages[s.game]+'?party=1';$('frame').hidden=false;}
 }
 function connect(first){
   request=first;clearTimeout(retryTimer);const old=ws;ws=null;if(old)old.close();
   const address=first.type==='party_create'||first.type==='party_resume'?'127.0.0.1':first.address||location.hostname;
   if(!address){status('Open the organizer’s QR link in your browser.');return;}
   let accepted=false;const current=new WebSocket('ws://'+address+':3000/ws');ws=current;
   current.onopen=()=>{if(ws===current)send(first);};
   current.onmessage=e=>{
     if(ws!==current)return;let m;try{m=JSON.parse(e.data);}catch(e){return;}
     if(m.type==='error'){if(!accepted&&(first.type==='party_resume'||first.type==='party_join'&&first.token)){if(first.type==='party_join'){try{sessionStorage.removeItem('cinema-party-member-'+first.address+'-'+first.code);}catch(e){}}forget();}status(m.message);if(!session){current.close();}return;}
     if(m.type==='room_ended'){forget();status(m.message);return;}
     if(m.type==='party_created'||m.type==='party_joined'){
       accepted=true;session={host:m.type==='party_created',code:m.code||first.code,token:m.token,name:m.name||first.name||'',address:first.address||location.hostname};save();if(!session.host){try{sessionStorage.setItem('cinema-party-member-'+session.address+'-'+session.code,JSON.stringify(session));}catch(e){}}retries=0;hostIp='';status('Party connected.');return;
     }
     if(m.type==='party_state'){render(m);status('Party connected.');}
   };
   current.onerror=()=>{if(ws===current)status('Network connection interrupted. Check Wi-Fi.');};
   current.onclose=()=>{if(ws!==current)return;
     if(!session){status('Could not connect. Check the room code and Wi-Fi.');return;}
     status('Reconnecting to party…');retryTimer=setTimeout(resume,Math.min(8000,1000*Math.pow(1.5,retries++)));};
 }
 function resume(){if(!session)return;connect(session.host?{type:'party_resume',token:session.token}:{type:'party_join',code:session.code,name:session.name,token:session.token,address:session.address});}
 $('create').hidden=!native;$('addressLabel').hidden=!native;
 $('create').onclick=()=>{const ip=native.start();if(!ip||ip.indexOf('ERROR:')===0){status(ip||'Connect to Wi-Fi.');return;}connect({type:'party_create'});};
 $('join').onclick=()=>{const code=$('code').value.trim(),name=$('name').value.trim();if(!/^\d{6}$/.test(code)||!name){status('Enter your name and six-digit room code.');return;}const address=native?$('address').value.trim():location.hostname;if(native&&(!/^\d{1,3}(\.\d{1,3}){3}$/.test(address)||address.split('.').some(x=>Number(x)>255))){status('Enter the organizer IP address shown on the host phone.');return;}let saved;try{saved=JSON.parse(sessionStorage.getItem('cinema-party-member-'+address+'-'+code)||'null');}catch(e){}connect({type:'party_join',code,name,address,token:saved&&saved.name===name?saved.token:''});};
 function switchGame(game,restart){if(!session||!session.host||!snapshot)return;if(snapshot.game===game&&!restart)return;if(snapshot.game!=='lobby'&&!confirm('End the current round and '+(restart?'restart it':'switch games')+'? Players and TV stay connected.'))return;send({type:'party_switch',game,token:session.token,restart:!!restart});}
 document.querySelectorAll('[data-game]').forEach(b=>b.onclick=()=>switchGame(b.dataset.game,false));
 $('restart').onclick=()=>{if(snapshot)switchGame(snapshot.game,true);};
 $('allowTv').onchange=()=>{if(session&&session.host)send({type:'party_tv_control',token:session.token,enabled:$('allowTv').checked});};
 $('exit').onclick=()=>{if(confirm('Leave this party on this device?')){forget();status('Left party.');}};
 $('end').onclick=()=>{if(session&&confirm('End this party for all players and TV?'))send({type:'party_end',token:session.token});};
 if(params.has('code'))$('code').value=params.get('code');
 if(!native)$('partyBack').hidden=true;
 try{session=JSON.parse(sessionStorage.getItem('cinema-party-session')||'null');}catch(e){}
 if(session&&(!params.has('code')||params.get('code')===session.code))resume();else session=null;
})();
