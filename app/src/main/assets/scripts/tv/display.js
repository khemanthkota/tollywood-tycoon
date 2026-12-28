(()=>{'use strict';const feedback=(element,kind)=>{if(window.CinemaFeedback)window.CinemaFeedback.show(element,kind)};let cinemaLastSeq=null;function cinemaReveal(s){if(typeof s.revealSeq!=='number')return;if(cinemaLastSeq===null){cinemaLastSeq=s.revealSeq;return}if(s.revealSeq<=cinemaLastSeq)return;cinemaLastSeq=s.revealSeq;const kind=s.revealKind||'neutral';feedback($('stage'),s.winner?'victory':kind==='correct'?'correct':'incorrect');if(window.CinemaFeedback&&window.CinemaFeedback.reducedMotion())return;const labels={correct:'✨ CORRECT! ✨',opponent:'⚡ OPPOSITE TEAM! ⚡',neutral:'🌫️ NEUTRAL CARD',black:'💀 BLACK CARD! GAME OVER'};document.querySelectorAll('.cinema-reveal').forEach(e=>e.remove());const el=document.createElement('div');el.className='cinema-reveal '+kind;const title=document.createElement('div');title.className='cinema-title';title.textContent=labels[kind]||'CARD REVEALED';el.appendChild(title);document.body.appendChild(el);setTimeout(()=>el.remove(),kind==='black'?2800:2200)};const $=id=>document.getElementById(id),params=new URLSearchParams(location.search);let socket,retry=0,retryTimer;const tvSend=m=>{if(socket&&socket.readyState===1)socket.send(JSON.stringify(m))};$('tvStart').onclick=()=>tvSend({type:'start'});$('tvReveal').onclick=()=>tvSend({type:'lot',kind:$('tvKind').value,name:$('tvName').value.trim()});$('tvClose').onclick=()=>tvSend({type:'close'});$('tvMovies').onclick=()=>tvSend({type:'movies'});$('changeRoom').onclick=()=>leaveConnection('Connect to a room on your Wi-Fi.');const pict={'Baahubali':'⚔️','RRR':'🔥','Pushpa':'🌲','Eega':'🐝','Kalki':'🚀','Salaar':'🗡️','Devara':'🌊','Jersey':'🏏','Sholay':'🔫','Dangal':'🤼','Krrish':'🦸','Queen':'👑','Titanic':'🚢','Avatar':'🌌','Batman':'🦇','Joker':'🃏','Iron Man':'🤖','Avengers':'🛡️','Spider-Man':'🕷️','Jurassic Park':'🦖','Harry Potter':'🪄','Hogwarts':'🏰','Star Wars':'🌠','Frozen':'❄️','Toy Story':'🧸','The Matrix':'💊','John Wick':'🐕','Barbie':'🎀','Interstellar':'🪐'};function leaveConnection(text) {
  document.body.classList.remove('tv-waiting');document.body.classList.remove('tv-floor');renderSide(null,'');if(remote)remote.lost(null);
  clearTimeout(retryTimer);
  const previous=socket;
  socket=null;
  if(previous)previous.close();
  if(canSpeak)speechSynthesis.cancel();
  $('display').classList.add('hidden');
  $('setup').classList.remove('hidden');
  $('status').textContent=text;
  $('join').focus();
}
/** This page came from the online server, not from a phone on the same Wi-Fi. */
var onlineParty=!window.CinemaCastTransport&&!!window.CinemaPartySocket&&window.CinemaPartySocket.online();
function publicOnly(){return params.get('public')==='1';}
function joinHost(){var host=params.get('joinHost');return publicOnly()&&host&&/^(\d{1,3}\.){3}\d{1,3}$/.test(host)&&host.split('.').every(function(n){return Number(n)<=255;})?host:location.hostname;}
function qrHost(){return publicOnly()?'&joinHost='+encodeURIComponent(joinHost()):'';}
/** The host menu. Google Cast and the read-only fallback cannot send anything, so they do not have it. */
const remote=window.CinemaCastTransport?null:window.CinemaTvRemote;
function renderLobbyJoin(code,partyMode){
 var joinUrl=onlineParty?location.origin+'/'+encodeURIComponent(code):'http://'+joinHost()+':8080/'+(partyMode?'party-modes.html':'multiplayer.html')+'?code='+encodeURIComponent(code);
 $('lobbyRoomCode').textContent=code;
 var qr=$('tvQR');
 if(window.CinemaCastTransport){
  $('lobbyHeading').textContent='Join the party';qr.hidden=true;$('tvJoinUrl').textContent='';$('qrHint').textContent='Open the join link on the organizer phone';return;
 }
 $('lobbyHeading').textContent='Scan to join';
 $('tvJoinUrl').textContent=joinUrl;
 if(qr.dataset.url!==joinUrl){
  qr.dataset.url=joinUrl;
  if(onlineParty)$('qrHint').textContent='Open your phone camera · any internet connection';
  qr.onerror=function(){qr.hidden=true;$('qrHint').textContent='Open the join link on your phone'+(onlineParty?'':' · same Wi-Fi');};
  qr.onload=function(){qr.hidden=false;$('qrHint').textContent='Open your phone camera'+(onlineParty?' · any internet connection':' · same Wi-Fi');};
  qr.hidden=false;
  qr.src=(partyMode?'/party-join-qr.svg?code=':'/auction-join-qr.svg?code=')+encodeURIComponent(code)+(onlineParty?'':qrHost());
 }
}
let partyRoundSeen=null,partyStatus={};
const statusText={away:'away',offline:'disconnected',left:'left'};
/** Who is still here, in every game. Names appear only when someone is missing. */
function renderPresence(members){
 partyStatus={};members.forEach(function(p){partyStatus[p.id]=statusText[p.status]||'';});
 const missing=members.filter(function(p){return !!statusText[p.status];}).sort(function(a,b){return (a.status==='away')-(b.status==='away');}),el=$('presence');
 el.classList.toggle('hidden',!members.length);el.classList.toggle('missing',missing.length>0);
 el.textContent=missing.length?'⚠ '+missing.slice(0,3).map(function(p){return p.name+' '+statusText[p.status];}).join(' · ')+(missing.length>3?' +'+(missing.length-3):''):'● Everyone is here';
}
/** Cinema Mystery fills the whole screen with its own scene. */
function showMystery(state,code){
 document.body.classList.toggle('tv-mystery',!!state);
 if(!window.CinemaMysteryTv)return;
 if(state){
  if(state.phase==='lobby'&&!window.CinemaCastTransport)state.join={code:code,qr:'/party-join-qr.svg?code='+encodeURIComponent(code)+(onlineParty?'':qrHost())};
  window.CinemaMysteryTv.render(state);
 }else window.CinemaMysteryTv.hide();
}
/** The join code stays at the side during every game. Screens that already show a big code do not need it. */
function renderSide(m,code){
 const own=!m||!m.display||m.display.type==='state'&&m.display.state.phase==='lobby'||m.display.type==='mystery_state'&&m.display.phase==='lobby';
 const show=!own&&!window.CinemaCastTransport,full=show&&m.members.length>=20,closed=show&&(m.locked||full);
 $('tvSide').classList.toggle('hidden',!show);document.body.classList.toggle('tv-side',show);if(!show)return;
 const src='/party-join-qr.svg?code='+encodeURIComponent(code)+(onlineParty?'':qrHost());
 if($('sideQR').dataset.url!==src){$('sideQR').dataset.url=src;$('sideQR').onerror=function(){this.style.display='none';};$('sideQR').onload=function(){this.style.display='';};$('sideQR').src=src;}
 $('sideQR').classList.toggle('hidden',closed);$('sideCode').textContent=closed?'':code;$('sideTitle').textContent=closed?'Party '+code:'Join anytime';
 $('sideNote').textContent=full?'The party is full.':m.locked?'🔒 The host locked the party.':onlineParty&&m.hostConnected===false?'📵 The host is away. A player can take over on their phone.':'Scan with your phone camera'+(onlineParty?'':' · same Wi-Fi');
}
function renderParty(m,code,entering,readOnly){
 renderSide(m,code);
 renderPresence(m.members);
 $('partyGames').classList.toggle('hidden',m.game!=='lobby');
 if(partyRoundSeen!==m.round){
  partyRoundSeen=m.round;cinemaLastSeq=null;previousLot=previousHigh=lastCall=previousTriviaFeedback='';previousHistory=-1;
  if(canSpeak)speechSynthesis.cancel();
 }
 if(m.display){renderConnected(m.display,code,entering,true);}
 else{
  showMystery(null);
  $('setup').classList.add('hidden');$('display').classList.remove('hidden');$('roomLabel').textContent='PARTY '+code;
  ['bidView','triviaView','board','codeClue','voicePanel','tvControls'].forEach(function(id){$(id).classList.add('hidden');});
  $('stage').textContent=m.game==='lobby'?'CHOOSE A GAME ON THE HOST PHONE OR IN THE HOST MENU':'PREPARING GAME';
  $('meta').textContent=m.members.length+' PLAYERS';$('note').textContent=m.members.map(function(p){return (statusText[p.status]?'○ ':'● ')+p.name+(statusText[p.status]?' ('+statusText[p.status]+')':'');}).join('   ');
 }
 $('connectionStatus').textContent=params.get('preview')==='1'?'Public preview · connect with Smart View to mirror':'Party connected';
 $('tvLobby').classList.toggle('hidden',!!m.display);
 if(!m.display||m.display.type==='state'&&m.display.state.phase==='lobby'){
  $('tvLobby').classList.remove('hidden');$('lobbyPlayers').textContent=m.members.length+' players joined · Scan once to play all games';
  renderLobbyJoin(code,true);
 }
 document.body.classList.toggle('tv-waiting',!$('tvLobby').classList.contains('hidden'));
 document.body.classList.toggle('tv-floor',!$('bidView').classList.contains('hidden')&&$('bidView').dataset.phase!=='lobby');
 $('tvControls').classList.add('hidden');
}
function renderConnected(m,code,entering,readOnly){
 readOnly=readOnly||publicOnly();
 if(m.type==='party_state'){renderParty(m,code,entering,readOnly);return;}
 showMystery(m.type==='mystery_state'?m:null,code);
 if(m.type==='mystery_state'){
  $('setup').classList.add('hidden');$('display').classList.remove('hidden');$('roomLabel').textContent='ROOM '+code;$('meta').textContent=m.players.length+' PLAYERS';
  ['bidView','triviaView','board','codeClue','voicePanel','tvControls'].forEach(function(id){$(id).classList.add('hidden');});$('note').textContent='';
  return;
 }
 if($('mode').value!=='party'){$('partyGames').classList.add('hidden');$('presence').classList.add('hidden');}

 $('setup').classList.add('hidden');
 $('display').classList.remove('hidden');
 $('roomLabel').textContent='ROOM '+code;
 $('connectionStatus').textContent=readOnly?'Compatibility connection · TV display only. Use phone for controls.':'';
 $('voicePanel').classList.toggle('hidden',m.type!=='state');
 if(m.type==='code_state')renderCode(m);
 else if(m.type==='trivia_state')renderTrivia(m);
 else renderBid(m.state);
 document.body.classList.toggle('tv-waiting',!$('tvLobby').classList.contains('hidden'));
 document.body.classList.toggle('tv-floor',!$('bidView').classList.contains('hidden')&&$('bidView').dataset.phase!=='lobby');
 if(readOnly)$('tvControls').classList.add('hidden');
 if(entering)$('stage').focus({preventScroll:true});
}
function matchingState(m,mode){
 return m&&(mode==='party'?m.type==='party_state'&&Array.isArray(m.members):mode==='bid'?m.type==='state'&&!!m.state:mode==='code'?m.type==='code_state':m.type==='trivia_state');
}
let joinedParty='';
// HTTP polling is a public, read-only fallback for televisions that block WebSockets.
function startCompatibility(mode,code){
 clearTimeout(retryTimer);
 const previous=socket;
 let request=null,timer=null,stopped=false,accepted=false,failures=0;
 const connection={readyState:0,close:function(){
  stopped=true;clearTimeout(timer);
  if(request)request.abort();
 }};
 socket=connection;
 if(previous)previous.close();
 $('status').textContent='Live connection unavailable. Trying compatibility mode…';
 $('connectionStatus').textContent='Reconnecting in compatibility mode…';
 if(remote)remote.lost(mode==='party'&&!publicOnly()?function(){connect(true);}:null);
 $('tvControls').classList.add('hidden');
 function failed(){
  if(stopped||socket!==connection)return;
  failures++;
  // A party this TV was already showing can be resumed on the host phone, so wait about 30 minutes for it.
  const waiting=joinedParty===code&&mode==='party';
  if(failures>=(waiting?600:4)){leaveConnection('Host cannot be reached. Check the phone is awake, Wi-Fi and the TV link.');return;}
  $('connectionStatus').textContent='Compatibility connection interrupted. Retrying…';
  $('status').textContent='Compatibility connection interrupted. Retrying…';
  if(waiting&&failures>=4)$('connectionStatus').textContent=$('status').textContent='Game paused. Waiting for the host phone…';
  timer=setTimeout(poll,waiting&&failures>=4?3000:1000);
 }
 function poll(){
  if(stopped||socket!==connection)return;
  let finished=false;
  function finishFailure(){if(finished)return;finished=true;failed();}
  try{
   request=new XMLHttpRequest();
   request.open('GET','/tv-state.json?mode='+encodeURIComponent(mode)+'&code='+encodeURIComponent(code)+(params.get('preview')==='1'?'&preview=1':'')+'&_='+Date.now(),true);
   request.timeout=4000;
   request.onerror=finishFailure;request.ontimeout=finishFailure;
   request.onreadystatechange=function(){
    if(request.readyState!==4||finished||stopped||socket!==connection)return;
    if(request.status===404){finished=true;leaveConnection('Room not found or ended. Check the game and six-digit room code.');return;}
    if(request.status!==200){finishFailure();return;}
    let m;try{m=JSON.parse(request.responseText)}catch(error){finishFailure();return;}
    if(!matchingState(m,mode)){finishFailure();return;}
    finished=true;failures=0;renderConnected(m,code,!accepted,true);accepted=true;if(mode==='party')joinedParty=code;
    timer=setTimeout(poll,750);
   };
   request.send();
  }catch(error){finishFailure();}
 }
 poll();
}
function connect(isRetry=false) {
  const mode=$('mode').value,code=$('room').value.trim();
  if(!/^\d{6}$/.test(code)){$('status').textContent='Enter a six-digit room code.';return;}
  if(publicOnly()){startCompatibility(mode,code);return;}
  if(!isRetry){
    retry=0;clearTimeout(retryTimer);cinemaLastSeq=null;
    previousLot=previousHigh=lastCall=previousTriviaFeedback='';previousHistory=-1;
  }
  const previous=socket,cast=!!window.CinemaCastTransport||onlineParty; // no Wi-Fi fallback for either
  let connection;
  try{
    connection=onlineParty?window.CinemaPartySocket.open(window.CinemaPartySocket.address(location.origin,code)):cast?window.CinemaCastTransport.connect(mode,code):new WebSocket('ws://'+location.hostname+':3000/ws');
  }catch(error){
    if(!cast)startCompatibility(mode,code);
    else leaveConnection(onlineParty?'Could not connect. Check the internet and try again.':'Cast connection unavailable. Reconnect the host.');
    return;
  }
  socket=connection;
  if(previous)previous.close();
  let accepted=false;
  $('status').textContent=onlineParty?'Connecting…':'Connecting to host…';
  if(!cast)retryTimer=setTimeout(function(){if(connection===socket&&!accepted)startCompatibility(mode,code);},5000);
  connection.onopen=()=>{
    if(connection===socket)tvSend({type:mode==='party'?'party_watch':mode==='code'?'code_watch':mode==='trivia'?'trivia_watch':'watch',code,key:mode==='party'&&remote?remote.key():undefined});
  };
  connection.onerror=()=>{
    if(connection!==socket)return;
    if(!cast&&!accepted)startCompatibility(mode,code);
    else $('status').textContent='Connection interrupted. Checking host…';
  };
  connection.onclose=()=>{
    if(connection!==socket)return;
    clearTimeout(retryTimer);
    $('tvControls').classList.add('hidden');
    if(!cast){startCompatibility(mode,code);return;}
    if(retry>=(onlineParty?60:6)){leaveConnection('Disconnected. Check the host and try again.');return;}
    if(remote)remote.lost(null);
    $('connectionStatus').textContent='TV disconnected. Reconnecting…';
    $('status').textContent='TV disconnected. Reconnecting…';
    retryTimer=setTimeout(()=>connect(true),Math.min(5000,1000*Math.pow(1.5,retry++)));
  };
  connection.onmessage=e=>{
    if(connection!==socket)return;
    let m;try{m=JSON.parse(e.data)}catch(error){return;}
    if(remote&&remote.message(m))return;
    if(m.type==='room_ended'||(m.type==='error'&&!accepted)){leaveConnection(m.message);return;}
    if(m.type==='error'){$('connectionStatus').textContent=m.message;return;}
    if(matchingState(m,mode)){
      const entering=!accepted;
      accepted=true;retry=0;clearTimeout(retryTimer);
      renderConnected(m,code,entering,false);
      if(mode==='party'){joinedParty=code;if(entering&&remote)remote.connected(function(message){if(connection===socket)tvSend(message);});}
    }
  };
}
if(onlineParty){
 $('mode').value='party';$('mode').parentNode.classList.add('hidden');$('compatJoin').classList.add('hidden');$('setupHint').classList.add('hidden');
 document.querySelector('#setup p').textContent='Type the six-digit party code from the host’s phone.';
}
let triviaDeadline=0,previousTriviaFeedback='';setInterval(()=>{if($('triviaView').classList.contains('hidden'))return;$('triviaClock').textContent=triviaDeadline?'⏱ '+Math.max(0,Math.ceil((triviaDeadline-performance.now())/1000))+'s':''},250);function renderTrivia(s){
const feedbackKey=s.finished?'finished':s.revealed?'revealed:'+s.index:'question:'+s.index;
if(previousTriviaFeedback&&previousTriviaFeedback!==feedbackKey){
  if(s.finished)feedback($('triviaScores'),'victory');
  else if(s.revealed)feedback($('triviaQuestion'),'reveal');
}
previousTriviaFeedback=feedbackKey;
triviaDeadline=!s.deadline||s.revealed?0:performance.now()+(s.remainingMs==null?Math.max(0,s.deadline-Date.now()):s.remainingMs);$('codeClue').classList.add('hidden');$('board').classList.add('hidden');$('bidView').classList.add('hidden');$('triviaView').classList.remove('hidden');$('stage').textContent=s.finished?'🏆 FINAL RESULTS':s.index<0?'🎬 TRIVIA LOBBY':'🧠 QUESTION '+(s.index+1)+' / '+s.total;$('meta').textContent=s.players.filter(p=>p.answered).length+' / '+s.players.length+' ANSWERED';$('triviaQuestion').textContent=s.finished?'Congratulations!':s.question||'Waiting for host to start…';$('triviaOptions').replaceChildren();if(s.visual&&!s.finished){const visual=document.createElement('div');visual.className='triviaVisual';visual.textContent=s.visual;$('triviaOptions').appendChild(visual)}s.options.forEach((option,i)=>{const d=document.createElement('div');d.className='triviaoption'+(s.revealed&&s.correct===i?' correct':'');d.textContent=String.fromCharCode(65+i)+'. '+option;$('triviaOptions').appendChild(d)});$('triviaScores').replaceChildren();s.players.forEach((p,i)=>{const d=document.createElement('span');d.textContent=(i+1)+'. '+p.name+' · '+p.score+' pts';$('triviaScores').appendChild(d)});$('note').textContent=s.revealed?'Correct answer highlighted in green':s.finished?'Round complete':'Answer privately on your phone'}function renderCode(s){cinemaReveal(s);$('triviaView').classList.add('hidden');$('board').classList.remove('hidden');$('bidView').classList.add('hidden');$('stage').textContent=s.winner?'🏆 '+s.winner.toUpperCase()+' WINS!':'🔴 RED vs 🔵 BLUE · '+s.turn.toUpperCase()+' TURN';$('meta').textContent=s.cards.filter(c=>c.open).length+' / 25 REVEALED';$('codeClue').classList.remove('hidden');$('codeClue').textContent=s.clue?(s.clueTeam.toUpperCase()+' CAPTAIN CLUE: '+s.clue.toUpperCase()+' · '+s.clueCount):s.winner?'':'Waiting for captain clue';$('note').textContent=s.note||'Captains keep secret colors on their phones';$('board').replaceChildren();s.cards.forEach((c,i)=>{const d=document.createElement('div');d.className='tile'+(c.open&&c.color?' '+c.color:'')+(c.open?' revealed':'');if(pict[c.name]&&i%2===0){const icon=document.createElement('span');icon.className='picture';icon.textContent=pict[c.name];const name=document.createElement('span');name.className='caption';name.textContent=c.name;d.append(icon,name)}else d.textContent=c.name;
if(c.open&&c.color){
 const label=document.createElement('span');
 label.className='tv-card-team';
 const mark=document.createElement('span');mark.className='picked-mark';mark.textContent='✓';mark.setAttribute('aria-hidden','true');
 label.append(mark,document.createTextNode(c.color==='assassin'?'Black card':c.color));
 d.setAttribute('aria-label',c.name+', '+(c.color==='assassin'?'Black card':c.color)+', selected');
 d.append(label);
}
$('board').appendChild(d)})}let previousLot='',previousHigh='',previousHistory=-1,previousPhase='',voiceEnabled=false,lastCall='',portraitRequest=0;const photoCache=new Map();
let bidDeadline=null,bidLot='',bidHostPresent=true,bidCallMillis=0,bidPausedLeft=null;
const roleNames={director:'Director',actor:'Actor',actress:'Actress'};
function starName(name){return String(name).replace(/ · Contract [2-6]$/,'');}
function starInitials(name){return starName(name).split(/[ .]+/).filter(Boolean).slice(0,2).map(function(x){return x[0];}).join('').toUpperCase();}
/** Shows the star's initials until a photo arrives. Photos need internet. */
function fillPhoto(el,name,wiki,stillShown){
 const fallback=document.createElement('span');fallback.textContent=starInitials(name);
 el.replaceChildren(fallback);
 if(!name)return;
 findPortrait(wiki||starName(name)).then(url=>{
  if(!stillShown()||!url)return;
  const img=document.createElement('img');
  img.alt=starName(name);
  img.onerror=()=>{if(stillShown())el.replaceChildren(fallback)};
  img.src=url;el.replaceChildren(img);
 });
}
function updatePortrait(name,wiki){const request=++portraitRequest;fillPhoto($('portrait'),name,wiki,()=>request===portraitRequest);}
function findPortrait(name){
 if(photoCache.has(name))return Promise.resolve(photoCache.get(name));
 const api='https://en.wikipedia.org/w/api.php?action=query&format=json&formatversion=2&prop=pageimages&pilicense=free&piprop=thumbnail&pithumbsize=500&redirects=1&origin=*&titles='+encodeURIComponent(name);
 return fetch(api).then(res=>{if(!res.ok)throw Error('Photo unavailable');return res.json()}).then(data=>{
  const pages=data.query&&data.query.pages,thumbnail=pages&&pages[0]&&pages[0].thumbnail,url=thumbnail&&thumbnail.source||null;
  photoCache.set(name,url);return url;
 }).catch(()=>null);
}
const canSpeak='speechSynthesis' in window;
function announce(message){if(!voiceEnabled||!canSpeak)return;try{speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(message);u.rate=.95;u.pitch=.9;speechSynthesis.speak(u)}catch(e){console.warn('Auctioneer voice unavailable',e)}}
const voicePreference='cinema-tv-auctioneer-voice';
try{voiceEnabled=canSpeak&&localStorage.getItem(voicePreference)==='on'}catch(error){}
function updateVoiceToggle(){
 const toggle=$('voiceToggle');
 toggle.disabled=!canSpeak;
 toggle.setAttribute('aria-pressed',String(voiceEnabled));
 toggle.textContent=!canSpeak?'Auctioneer voice unavailable':voiceEnabled?'Mute auctioneer':'Enable auctioneer voice';
}
updateVoiceToggle();
$('voiceToggle').onclick=()=>{
 voiceEnabled=!voiceEnabled;
 try{localStorage.setItem(voicePreference,voiceEnabled?'on':'off')}catch(error){}
 updateVoiceToggle();
 if(voiceEnabled)announce('Auctioneer voice enabled.');
 else if(canSpeak)speechSynthesis.cancel();
};
if(document.addEventListener)document.addEventListener('visibilitychange',()=>{if(document.hidden&&canSpeak)speechSynthesis.cancel()});
/** A full-screen moment: the spotlight on a new star, or the hammer coming down. */
function showCover(kind,millis,parts){
 const shown=document.querySelector('.floor-cover');if(shown)shown.remove();
 const cover=document.createElement('div');cover.className='floor-cover '+kind;cover.setAttribute('aria-hidden','true');
 const box=document.createElement('div');box.className='floor-cover-box';
 parts.forEach(part=>{const el=document.createElement('div');el.className=part[0];el.textContent=part[1];box.appendChild(el);});
 cover.appendChild(box);document.body.appendChild(cover);
 const calm=window.CinemaFeedback?window.CinemaFeedback.reducedMotion():window.matchMedia('(prefers-reduced-motion: reduce)').matches;
 setTimeout(()=>cover.remove(),calm?1100:millis);
 return box;
}
function showReveal(lot){
 const box=showCover('spotlight',3200,[['cover-photo',''],['cover-role',roleNames[lot.kind]||''],['cover-name',starName(lot.name)]]);
 const photo=box.firstChild;if(photo)fillPhoto(photo,lot.name,lot.wiki,()=>!!photo.parentNode);
}
function showSale(sale){
 const unsold=sale.outcome==='Unsold';
 announce(unsold?sale.lot+' is unsold.':'Sold! '+sale.lot+' to '+sale.outcome.replace('·','for'));
 showCover(unsold?'unsold':'sold',2800,[['cover-hammer','🔨'],['cover-result',unsold?'UNSOLD':'SOLD!'],['cover-detail',sale.lot+(unsold?' · No winning bids':' → '+sale.outcome)]]);
}
function tile(name,main,small,leading,missing){
 const d=document.createElement('div');d.className='player'+(leading?' leading':'')+(missing?' missing':'');
 [['b',name],['strong',main],['small',small]].forEach(part=>{const el=document.createElement(part[0]);el.textContent=part[1];d.appendChild(el);});
 $('players').appendChild(d);
}
function renderBid(s){
 const lobby=s.phase==='lobby';$('tvLobby').classList.toggle('hidden',!lobby);$('lobbyPlayers').textContent=s.players.length+' players joined';if(lobby&&$('mode').value!=='party')renderLobbyJoin(s.code,false);$('tvControls').classList.toggle('hidden',(!s.tvControlEnabled||s.hostConnected===false));$('tvControlStatus').textContent=s.tvControlEnabled?'Host enabled TV controls':'TV controls require host permission';$('tvStart').classList.toggle('hidden',!lobby);$('tvStart').disabled=!s.players.length;$('tvAuctionControls').classList.toggle('hidden',s.phase!=='auction');$('tvReveal').disabled=!!s.lot;$('tvClose').disabled=!s.lot;$('tvMovies').disabled=!!s.lot;
 $('codeClue').classList.add('hidden');$('triviaView').classList.add('hidden');$('board').classList.add('hidden');$('bidView').classList.remove('hidden');
 const results=s.phase==='results'&&s.results&&s.results.length?s.results:null,last=s.history.length?s.history[s.history.length-1]:null;
 const sale=!s.lot&&s.phase==='auction'&&last&&last.outcome!=='Unsold'?last:null,star=s.lot||(sale?{name:sale.lot,kind:sale.kind,wiki:sale.wiki}:null);
 const buyer=sale?s.players.filter(p=>p.id===sale.winner)[0]:null;
 $('bidView').dataset.phase=s.phase;$('bidView').dataset.lot=s.lot?'live':sale?'sold':'waiting';
 $('stage').textContent=lobby?'🎬 PLAYER LOBBY':s.phase==='auction'?'🔨 LIVE AUCTION':s.phase==='movies'?'🎬 MOVIE MAKING':'🏆 RESULTS';
 $('meta').textContent=s.players.length+' PLAYERS';

 // The star on stage.
 const best=results?results[0]:null,winners=results?results.filter(p=>!p.noMovie&&!best.noMovie&&Math.abs(p.profit-best.profit)<.005):[];
 $('category').textContent=results?(winners.length>1?'Joint winners':winners.length?'Winner':'No winner'):star?roleNames[star.kind]||star.kind:s.phase==='movies'?'Movie studios':'';
 $('celebrity').textContent=results?(winners.length?'🏆 '+winners.map(p=>p.name).join(' & ')+(winners.length>1?' win!':' wins!'):'Nobody finished a movie'):star?star.name:s.phase==='movies'?'Make your movies on your phones':'Who’s stepping into the spotlight?';
 $('celebrity').classList.toggle('long',$('celebrity').textContent.length>20);
 $('films').textContent=results?(winners.length===1?best.title:''):s.lot&&s.lot.films?'Known films: '+s.lot.films:star?'':s.phase==='movies'?'Pick a director, an actor and an actress you won.':last&&last.outcome==='Unsold'?last.lot+' went unsold.':'';
 $('revealed').textContent=s.phase==='auction'&&s.poolTotal?'REVEALED '+Math.min(s.revealed,s.poolTotal)+' / '+s.poolTotal:'';
 const portraitKey=star?star.name:s.phase;
 if($('portrait').dataset.star!==portraitKey){$('portrait').dataset.star=portraitKey;if(star)updatePortrait(star.name,star.wiki);else{portraitRequest++;$('portrait').replaceChildren();$('portrait').textContent=results?'🏆':s.phase==='movies'?'🎬':'✦ ? ✦';}}

 // Money.
 $('bidLabel').textContent=results?'Total profit':sale?'Winning price':'Current highest bid';
 $('bid').textContent=results?(winners.length?CineCredits.format(best.profit):'—'):sale?CineCredits.format(sale.price||0):s.high?CineCredits.format(s.high.amount):'—';
 $('bidLeader').textContent=results?'':sale?'Winner: '+(buyer?buyer.name:''):s.high?'Leading: '+s.high.name:'No bids yet';
 $('nextLabel').textContent=results?'Collections':sale?'Remaining budget':'Next bid';
 $('nextBid').textContent=results?(winners.length?CineCredits.format(best.collections):'—'):sale?CineCredits.format(buyer?buyer.budget:0):CineCredits.format((s.high?s.high.amount:0)+1);
 $('nextDetail').textContent=results?'':sale?'SOLD':s.high?'or more':'Opening offer';
 const high=s.high?s.high.name+':'+s.high.amount:'';
 if(high&&high!==previousHigh){announce('New bid, '+CineCredits.format(s.high.amount)+' by '+s.high.name);$('bid').classList.remove('pulse');void $('bid').offsetWidth;$('bid').classList.add('pulse');lastCall='';}
 previousHigh=high;

 // Studios.
 $('players').replaceChildren();
 $('players').dataset.size=s.players.length>12?'many':s.players.length>8?'more':s.players.length>4?'some':'few';
 if(results)results.forEach((p,i)=>tile((p.noMovie?'':'#'+(i+1)+' ')+p.name,p.noMovie?'No movie':(p.profit>0?'+':'')+CineCredits.format(p.profit),p.noMovie?'Lost '+CineCredits.format(p.totalCost):p.title+' · ROI '+p.roi+'%',winners.indexOf(p)>=0));
 else s.players.forEach(p=>{
  const leads=!!s.high&&s.high.id===p.id,count=p.contracts.length;
  tile(p.name,s.phase==='movies'?(p.movie?'✓ Movie ready':'Choosing cast'):leads?'♛ LEADING':count+(count===1?' star':' stars'),partyStatus[p.id]||CineCredits.format(p.budget)+' left',s.phase==='movies'?!!p.movie:leads,!!partyStatus[p.id]);
 });
 $('note').textContent=s.phase==='auction'&&last?'Latest: '+last.lot+' → '+last.outcome:'';

 // Clock.
 bidHostPresent=s.hostConnected!==false;bidLot=s.lot?s.lot.name:'';bidCallMillis=(s.callSeconds||0)*1000;
 const left=s.remaining==null?null:s.remainingMillis==null?s.remaining*1000:s.remainingMillis;
 bidPausedLeft=s.paused?left:null;bidDeadline=left===null?null:performance.now()+left;

 const lotKey=s.lot?(s.lot.id||s.lot.name):'';
 if(lotKey&&lotKey!==previousLot){announce('Now presenting '+s.lot.name+'. Bidding is open.');lastCall='';if(previousHistory>=0)showReveal(s.lot);}
 if(!lotKey)lastCall='';
 if(previousHistory>=0&&s.history.length>previousHistory&&last&&!lotKey)showSale(last);
 previousHistory=s.history.length;previousLot=lotKey;previousPhase=s.phase;
 tickBidClock();
}
const callNames=['Going once','Going twice','Third and final call'];
function tickBidClock(){
 if($('bidView').classList.contains('hidden'))return;
 let seconds='',words='',urgent=false;
 if(!bidHostPresent)words='Waiting for host to reconnect';
 else if(bidLot&&bidDeadline===null)words='Bidding open · host closes';
 else if(bidLot){
  const millis=bidPausedLeft===null?Math.max(0,bidDeadline-performance.now()):bidPausedLeft;
  let left=Math.ceil(millis/1000);words='Bidding open';
  if(bidCallMillis){
   const stage=Math.min(2,Math.max(0,3-Math.ceil(millis/bidCallMillis)));
   left=Math.min(bidCallMillis/1000,Math.ceil((millis-(2-stage)*bidCallMillis)/1000));words=callNames[stage];urgent=stage===2;
   if(stage>0&&bidPausedLeft===null&&lastCall!==words){lastCall=words;announce(words+' for '+bidLot);}
  }else{
   urgent=left<=5;
   const call=left===3?'Going once':left===2?'Going twice':left===1?'Final call':'';
   if(call&&call!==lastCall){lastCall=call;announce(call+' for '+bidLot);}
  }
  seconds=left+'s';if(bidPausedLeft!==null)words+=' · Paused';
 }
 if($('clockSeconds').textContent!==seconds)$('clockSeconds').textContent=seconds;
 if($('clockWords').textContent!==words)$('clockWords').textContent=words;
 $('clock').classList.toggle('hidden',!seconds&&!words);
 $('clock').classList.toggle('clockUrgent',urgent);
}
setInterval(tickBidClock,250);
if(params.has('code'))$('room').value=params.get('code');if(params.has('mode'))$('mode').value=params.get('mode');$('join').onclick=()=>connect();$('compatJoin').onclick=function(){const mode=$('mode').value,code=$('room').value.trim();if(window.CinemaCastTransport){connect();return;}if(!/^\d{6}$/.test(code)){$('status').textContent='Enter a six-digit room code.';return;}cinemaLastSeq=null;previousLot=previousHigh=lastCall=previousTriviaFeedback='';previousHistory=-1;startCompatibility(mode,code);};$('room').addEventListener('keydown',e=>{if(e.key==='Enter')connect()});window.CinemaTvReady=true;if(publicOnly())$('changeRoom').classList.add('hidden');if(!window.CinemaCastTransport&&(publicOnly()||$('mode').value==='party')&&/^\d{6}$/.test($('room').value))setTimeout(function(){connect();},0);})();