(()=>{'use strict';const feedback=(element,kind)=>{if(window.CinemaFeedback)window.CinemaFeedback.show(element,kind)};let cinemaLastSeq=null;function cinemaReveal(s){if(typeof s.revealSeq!=='number')return;if(cinemaLastSeq===null){cinemaLastSeq=s.revealSeq;return}if(s.revealSeq<=cinemaLastSeq)return;cinemaLastSeq=s.revealSeq;const kind=s.revealKind||'neutral';feedback($('stage'),s.winner?'victory':kind==='correct'?'correct':'incorrect');if(window.CinemaFeedback&&window.CinemaFeedback.reducedMotion())return;const labels={correct:'✨ CORRECT! ✨',opponent:'⚡ OPPOSITE TEAM! ⚡',neutral:'🌫️ NEUTRAL CARD',black:'💀 BLACK CARD! GAME OVER'};document.querySelectorAll('.cinema-reveal').forEach(e=>e.remove());const el=document.createElement('div');el.className='cinema-reveal '+kind;const title=document.createElement('div');title.className='cinema-title';title.textContent=labels[kind]||'CARD REVEALED';el.appendChild(title);document.body.appendChild(el);setTimeout(()=>el.remove(),kind==='black'?2800:2200)};const $=id=>document.getElementById(id),params=new URLSearchParams(location.search);let socket,retry=0,retryTimer;const tvSend=m=>{if(socket&&socket.readyState===1)socket.send(JSON.stringify(m))};$('tvStart').onclick=()=>tvSend({type:'start'});$('tvReveal').onclick=()=>tvSend({type:'lot',kind:$('tvKind').value,name:$('tvName').value.trim()});$('tvClose').onclick=()=>tvSend({type:'close'});$('tvMovies').onclick=()=>tvSend({type:'movies'});$('changeRoom').onclick=()=>leaveConnection('Connect to a room on your Wi-Fi.');const pict={'Baahubali':'⚔️','RRR':'🔥','Pushpa':'🌲','Eega':'🐝','Kalki':'🚀','Salaar':'🗡️','Devara':'🌊','Jersey':'🏏','Sholay':'🔫','Dangal':'🤼','Krrish':'🦸','Queen':'👑','Titanic':'🚢','Avatar':'🌌','Batman':'🦇','Joker':'🃏','Iron Man':'🤖','Avengers':'🛡️','Spider-Man':'🕷️','Jurassic Park':'🦖','Harry Potter':'🪄','Hogwarts':'🏰','Star Wars':'🌠','Frozen':'❄️','Toy Story':'🧸','The Matrix':'💊','John Wick':'🐕','Barbie':'🎀','Interstellar':'🪐'};function leaveConnection(text) {
  document.body.classList.remove('tv-waiting');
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
function publicOnly(){return params.get('public')==='1';}
function joinHost(){var host=params.get('joinHost');return publicOnly()&&host&&/^(\d{1,3}\.){3}\d{1,3}$/.test(host)&&host.split('.').every(function(n){return Number(n)<=255;})?host:location.hostname;}
function qrHost(){return publicOnly()?'&joinHost='+encodeURIComponent(joinHost()):'';}
function renderLobbyJoin(code,partyMode){
 var joinUrl='http://'+joinHost()+':8080/'+(partyMode?'party-modes.html':'multiplayer.html')+'?code='+encodeURIComponent(code);
 $('lobbyRoomCode').textContent=code;
 var qr=$('tvQR');
 if(window.CinemaCastTransport){
  $('lobbyHeading').textContent='Join the party';qr.hidden=true;$('tvJoinUrl').textContent='';$('qrHint').textContent='Open the join link on the organizer phone';return;
 }
 $('lobbyHeading').textContent='Scan to join';
 $('tvJoinUrl').textContent=joinUrl;
 if(qr.dataset.url!==joinUrl){
  qr.dataset.url=joinUrl;
  qr.onerror=function(){qr.hidden=true;$('qrHint').textContent='Open the join link on your phone · same Wi-Fi';};
  qr.onload=function(){qr.hidden=false;$('qrHint').textContent='Open your phone camera · same Wi-Fi';};
  qr.hidden=false;
  qr.src=(partyMode?'/party-join-qr.svg?code=':'/auction-join-qr.svg?code=')+encodeURIComponent(code)+qrHost();
 }
}
let partyRoundSeen=null;
function renderParty(m,code,entering,readOnly){
 $('partyGames').classList.toggle('hidden',m.game!=='lobby');
 if(partyRoundSeen!==m.round){
  partyRoundSeen=m.round;cinemaLastSeq=null;previousLot=previousHigh=lastCall=previousTriviaFeedback='';previousHistory=-1;
  if(canSpeak)speechSynthesis.cancel();
 }
 if(m.display){renderConnected(m.display,code,entering,true);}
 else{
  $('setup').classList.add('hidden');$('display').classList.remove('hidden');$('roomLabel').textContent='PARTY '+code;
  ['bidView','triviaView','board','codeClue','voicePanel','tvControls'].forEach(function(id){$(id).classList.add('hidden');});
  $('stage').textContent=m.game==='lobby'?'CHOOSE A GAME ON THE ORGANIZER PHONE':'PREPARING GAME';
  $('meta').textContent=m.members.length+' PLAYERS';$('note').textContent=m.members.map(function(p){return p.name;}).join(' · ');
 }
 $('connectionStatus').textContent=params.get('preview')==='1'?'Public preview · connect with Smart View to mirror':'Party connected · organizer controls on phone';
 $('tvLobby').classList.toggle('hidden',!!m.display);
 if(!m.display||m.display.type==='state'&&m.display.state.phase==='lobby'){
  $('tvLobby').classList.remove('hidden');$('lobbyPlayers').textContent=m.members.length+' players joined · Scan once to play all games';
  renderLobbyJoin(code,true);
 }
 document.body.classList.toggle('tv-waiting',!$('tvLobby').classList.contains('hidden'));
 $('tvControls').classList.add('hidden');
}
function renderConnected(m,code,entering,readOnly){
 readOnly=readOnly||publicOnly();
 if(m.type==='party_state'){renderParty(m,code,entering,readOnly);return;}
 if($('mode').value!=='party')$('partyGames').classList.add('hidden');

 $('setup').classList.add('hidden');
 $('display').classList.remove('hidden');
 $('roomLabel').textContent='ROOM '+code;
 $('connectionStatus').textContent=readOnly?'Compatibility connection · TV display only. Use phone for controls.':'';
 $('voicePanel').classList.toggle('hidden',m.type!=='state');
 if(m.type==='code_state')renderCode(m);
 else if(m.type==='trivia_state')renderTrivia(m);
 else renderBid(m.state);
 document.body.classList.toggle('tv-waiting',!$('tvLobby').classList.contains('hidden'));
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
  const previous=socket,cast=!!window.CinemaCastTransport;
  let connection;
  try{
    connection=cast?window.CinemaCastTransport.connect(mode,code):new WebSocket('ws://'+location.hostname+':3000/ws');
  }catch(error){
    if(!cast)startCompatibility(mode,code);
    else leaveConnection('Cast connection unavailable. Reconnect the host.');
    return;
  }
  socket=connection;
  if(previous)previous.close();
  let accepted=false;
  $('status').textContent='Connecting to host…';
  if(!cast)retryTimer=setTimeout(function(){if(connection===socket&&!accepted)startCompatibility(mode,code);},5000);
  connection.onopen=()=>{
    if(connection===socket)tvSend({type:mode==='party'?'party_watch':mode==='code'?'code_watch':mode==='trivia'?'trivia_watch':'watch',code});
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
    if(retry>=6){leaveConnection('Disconnected. Check the host and try again.');return;}
    $('connectionStatus').textContent='TV disconnected. Reconnecting…';
    $('status').textContent='TV disconnected. Reconnecting…';
    retryTimer=setTimeout(()=>connect(true),Math.min(5000,1000*Math.pow(1.5,retry++)));
  };
  connection.onmessage=e=>{
    if(connection!==socket)return;
    let m;try{m=JSON.parse(e.data)}catch(error){return;}
    if(m.type==='room_ended'||(m.type==='error'&&!accepted)){leaveConnection(m.message);return;}
    if(m.type==='error'){$('connectionStatus').textContent=m.message;return;}
    if(matchingState(m,mode)){
      const entering=!accepted;
      accepted=true;retry=0;clearTimeout(retryTimer);
      renderConnected(m,code,entering,false);
      if(mode==='party')joinedParty=code;
    }
  };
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
let bidDeadline=null,bidLot='',bidHostPresent=true;
function updatePortrait(name,kind){
 const el=$('portrait'),request=++portraitRequest,icon=kind==='director'?'🎬':'🎭';
 el.replaceChildren();el.textContent=icon;
 if(!name)return;
 findPortrait(name).then(url=>{
  if(request!==portraitRequest||!url)return;
  const img=document.createElement('img');
  img.alt=name;img.style.cssText='width:100%;height:100%;object-fit:cover;object-position:center 20%;border-radius:16px';
  img.onerror=()=>{if(request===portraitRequest){el.replaceChildren();el.textContent=icon}};
  img.src=url;el.replaceChildren(img);
 });
}
function findPortrait(name){
 if(photoCache.has(name))return Promise.resolve(photoCache.get(name));
 const api='https://en.wikipedia.org/w/api.php?action=query&format=json&formatversion=2&prop=pageimages&piprop=thumbnail&pithumbsize=420&redirects=1&origin=*&titles='+encodeURIComponent(name);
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
function showWinner(lot,outcome){
 announce('Sold! '+lot+' to '+outcome.replace('·','for'));
 const shown=document.querySelector('.winnerFlash');if(shown)shown.remove();
 const overlay=document.createElement('div');
 overlay.className='winnerFlash';
 overlay.setAttribute('aria-hidden','true');
 overlay.textContent='🏆 SOLD';
 const detail=document.createElement('small');
 detail.textContent=lot+' → '+outcome;
 overlay.appendChild(detail);
 document.body.appendChild(overlay);
 setTimeout(()=>overlay.remove(),(window.CinemaFeedback?window.CinemaFeedback.reducedMotion():window.matchMedia('(prefers-reduced-motion: reduce)').matches)?1100:2200);
}
function renderBid(s){
 const lobby=s.phase==='lobby';$('tvLobby').classList.toggle('hidden',!lobby);$('lobbyPlayers').textContent=s.players.length+' players joined';if(lobby&&$('mode').value!=='party')renderLobbyJoin(s.code,false);$('tvControls').classList.toggle('hidden',(!s.tvControlEnabled||s.hostConnected===false));$('tvControlStatus').textContent=s.tvControlEnabled?'Host enabled TV controls':'TV controls require host permission';$('tvStart').classList.toggle('hidden',!lobby);$('tvStart').disabled=!s.players.length;$('tvAuctionControls').classList.toggle('hidden',s.phase!=='auction');$('tvReveal').disabled=!!s.lot;$('tvClose').disabled=!s.lot;$('tvMovies').disabled=!!s.lot;
 $('codeClue').classList.add('hidden');$('triviaView').classList.add('hidden');$('board').classList.add('hidden');$('bidView').classList.remove('hidden');$('bidView').dataset.phase=s.phase;
 $('stage').textContent=s.phase==='lobby'?'🎬 PLAYER LOBBY':s.phase==='auction'?'🔨 LIVE AUCTION':s.phase==='movies'?'🎬 MOVIE MAKING':'🏆 RESULTS';
 $('meta').textContent=s.players.length+' PLAYERS';
 $('category').textContent=s.lot?s.lot.kind.toUpperCase():'NEXT LOT';
 $('celebrity').textContent=s.phase==='results'&&s.results&&s.results.length?'🏆 '+s.results[0].name+' wins!':s.lot?s.lot.name:'Waiting for host…';
 if((s.lot?s.lot.name:'')!==previousLot)updatePortrait(s.lot?s.lot.name:'',s.lot?s.lot.kind:'');
 $('bid').textContent=s.phase==='results'&&s.results&&s.results.length?CineCredits.format(s.results[0].profit)+' profit':s.high?CineCredits.format(s.high.amount)+' · '+s.high.name:'Awaiting first bid';
 const high=s.high?s.high.name+':'+s.high.amount:'';
 if(high&&high!==previousHigh){if(previousHigh)announce('New bid, '+CineCredits.format(s.high.amount)+' by '+s.high.name);$('bid').classList.remove('pulse');void $('bid').offsetWidth;$('bid').classList.add('pulse')}
 previousHigh=high;
 bidHostPresent=s.hostConnected!==false;
 bidLot=s.lot?s.lot.name:'';
 bidDeadline=s.remaining==null?null:performance.now()+(s.remainingMillis==null?s.remaining*1000:s.remainingMillis);
 tickBidClock();
 $('players').replaceChildren();s.players.forEach(p=>{const d=document.createElement('div');d.className='player';d.textContent=p.name+' · '+CineCredits.format(p.budget);$('players').appendChild(d)});
 $('note').textContent=s.phase==='results'&&s.results&&s.results.length?s.results.map((p,i)=>(i+1)+'. '+p.name+' · '+p.title+' · ROI '+p.roi+'%').join('   |   '):s.history.length?'Latest: '+s.history[s.history.length-1].lot+' → '+s.history[s.history.length-1].outcome:'';
 const lot=s.lot?s.lot.name:'';if(lot&&lot!==previousLot){announce('Now presenting '+lot+'. Bidding is open.');lastCall=''}if(!lot)lastCall='';
 if(previousHistory>=0&&s.history.length>previousHistory){const last=s.history[s.history.length-1];if(last&&last.outcome&&last.outcome!=='Unsold')showWinner(last.lot,last.outcome)}
 previousHistory=s.history.length;previousLot=lot;previousPhase=s.phase;
}
function tickBidClock(){
 if($('bidView').classList.contains('hidden'))return;
 const remaining=bidDeadline===null?null:Math.max(0,Math.ceil((bidDeadline-performance.now())/1000));
 const text=!bidHostPresent?'Waiting for host to reconnect':!bidLot?'':
   remaining===null?'Manual auction · host closes the lot':'⏱ '+remaining+' seconds remaining';
 if($('clock').textContent!==text)$('clock').textContent=text;
 $('clock').classList.toggle('clockUrgent',bidHostPresent&&remaining>0&&remaining<=5);
 if(bidHostPresent&&bidLot&&remaining>0&&remaining<=3){
   const call=remaining===3?'Going once':remaining===2?'Going twice':'Final call';
   if(call!==lastCall){lastCall=call;announce(call+' for '+bidLot);}
 }
}
setInterval(tickBidClock,250);
if(params.has('code'))$('room').value=params.get('code');if(params.has('mode'))$('mode').value=params.get('mode');$('join').onclick=()=>connect();$('compatJoin').onclick=function(){const mode=$('mode').value,code=$('room').value.trim();if(window.CinemaCastTransport){connect();return;}if(!/^\d{6}$/.test(code)){$('status').textContent='Enter a six-digit room code.';return;}cinemaLastSeq=null;previousLot=previousHigh=lastCall=previousTriviaFeedback='';previousHistory=-1;startCompatibility(mode,code);};$('room').addEventListener('keydown',e=>{if(e.key==='Enter')connect()});window.CinemaTvReady=true;if(publicOnly())$('changeRoom').classList.add('hidden');if(!window.CinemaCastTransport&&(publicOnly()||$('mode').value==='party')&&/^\d{6}$/.test($('room').value))setTimeout(function(){connect();},0);})();