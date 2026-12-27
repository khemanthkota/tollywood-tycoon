
(()=>{'use strict';const $=id=>document.getElementById(id);let partyContext=null;let ws,state,role,id,clock,qrRoom='',retries=0,resume=null,reconnectTimer,castMarkup=null;const show=(id,on)=>$(id).classList.toggle('hide',!on),esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])),send=x=>{if(partyContext&&(x.type==='create'||x.type==='join'))x=Object.assign({},x,{partyToken:partyContext.host?partyContext.token:'',partyMemberToken:partyContext.host?'':partyContext.token,partyRound:partyContext.round});if(ws?.readyState===1)ws.send(JSON.stringify(x))},message=s=>$('status').textContent=s;
const roles={director:'d',actor:'h',actress:'f'},roleNames={director:'Director',actor:'Actor',actress:'Actress'};
const allRosters=Object.assign({tollywood:{d:TELUGU_D,h:TELUGU_H,f:TELUGU_F}},INDUSTRY_ROSTERS);
const baseCelebrityName=name=>String(name).replace(/ · Contract [2-6]$/,'');
const reducedMotion=()=>window.CinemaFeedback?.reducedMotion?.()??window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
/** The same order as the one-phone auction. Mix & Match takes turns between the industries. */
function roster(industry,kind){
 const lists=(industry==='mix'?Object.values(allRosters):[allRosters[industry]||allRosters.tollywood]).map(r=>r[roles[kind]]||[]),seen=new Set(),out=[];
 for(let i=0;i<Math.max(0,...lists.map(l=>l.length));i++)for(const list of lists)if(list[i]&&!seen.has(list[i][0])){seen.add(list[i][0]);out.push(list[i]);}
 return out;
}
/** Three directors, actors and actresses for every player, as in the one-phone auction. Same players and industry always give the same pool. */
function auctionPool(industry,playerCount){
 const lists=Object.keys(roles).map(kind=>[kind,roster(industry,kind)]),smallest=Math.max(1,Math.min(...lists.map(([,l])=>l.length)));
 const contracts=Math.max(1,Math.min(6,Math.ceil(playerCount*3/smallest)));
 return lists.flatMap(([kind,list])=>Array.from({length:contracts},(_,n)=>list.map(x=>({kind,name:x[0]+(n?' · Contract '+(n+1):'')}))).flat().slice(0,playerCount*3));
}
/** Stars nobody has seen yet, then one second chance for stars that went unsold. */
function starsLeft(){
 const times={};
 for(const h of state?.history||[]){const key=h.kind+'|'+h.lot,seen=times[key]||(times[key]={sold:false,unsold:0});if(h.outcome==='Unsold')seen.unsold++;else seen.sold=true;}
 const pool=auctionPool(state.industry,state.players.length),seen=c=>times[c.kind+'|'+c.name];
 const fresh=pool.filter(c=>!seen(c)),passed=pool.filter(c=>seen(c)&&!seen(c).sold&&seen(c).unsold===1);
 return {fresh,passed,next:fresh.length?fresh:passed};
}
// Ratings go to the host's server only. A name that is not in the rosters gets the server's average rating.
function starDetails(kind,name){
 const role=roles[kind],base=baseCelebrityName(name),details={};
 for(const region of [state?.industry].concat(Object.keys(allRosters))){const star=(allRosters[region]?.[role]||[]).find(x=>x[0].toLowerCase()===base.toLowerCase());if(star){details.rating=star[1];details.traits=star[2];break;}}
 if(typeof notableFilms!=='undefined'){details.films=(notableFilms[role]?.[base]||[]).join(' · ');details.wiki=wikiTitles[base]||'';}
 return details;
}
const openStar=(kind,name)=>send(Object.assign({type:'lot',kind,name},starDetails(kind,name)));
function revealNext(){
 if($('nextStar').disabled)return;
 const {next}=starsLeft();
 if(next.length){const star=next[Math.floor(Math.random()*next.length)];$('nextStar').disabled=true;openStar(star.kind,star.name);}
}
$('nextStar').onclick=revealNext;
function makeJoinLink(){const page=new URL(location.href),localHost=page.protocol==='file:';if(localHost){const ip=window.CinemaLocalParty?.address?.();if(!ip||/^10\.0\.2\./.test(ip))return null;page.href='http://'+ip+':8080/multiplayer.html'}page.searchParams.set('server',localHost?'ws://'+page.hostname+':3000/ws':$('server').value.trim());page.searchParams.set('code',qrRoom);return page.href}function updateQR(){if(role!=='host'||!qrRoom)return;const url=makeJoinLink();show('qrSection',!!url);if(!url){$('share').textContent='Room '+qrRoom+'. Android emulator detected: physical phones cannot reach its 10.0.2.x address. For PC testing, forward ports 8080 and 3000 with ADB and open http://127.0.0.1:8080/tv.html?mode=bid&code='+qrRoom+'. For phone-to-TV testing, host from a real Android phone on Wi-Fi.';return} $('joinLink').value=url;$('joinQR').src=window.CinemaLocalParty?.qr?.(url)||new URL('/auction-join-qr.svg?code='+encodeURIComponent(qrRoom),url).href;$('joinQR').onerror=()=>message('QR image unavailable. Copy and share the join link instead.')}$('copyJoin').onclick=()=>{const el=$('joinLink');el.select();if(navigator.clipboard?.writeText)navigator.clipboard.writeText(el.value).then(()=>message('Join link copied')).catch(()=>message('Select and copy the link manually'));else message('Select and copy the link manually')};const params=new URLSearchParams(location.search);const DEFAULT_SERVER='';$('connectionMode').addEventListener('change',()=>{$('connectionHint').textContent=$('connectionMode').value==='local'?'All players must use the same Wi-Fi. Hosting starts automatically in the Android app.':'Online mode requires a deployed server; it is not configured yet.'});$('server').value=DEFAULT_SERVER;if(params.has('server'))$('server').value=params.get('server');else if(location.protocol==='http:')$('server').value='ws://'+location.hostname+':3000/ws';if(params.has('code')){$('code').value=params.get('code');$('name').focus()}function leaveRoom(text) {
 if(partyContext)parent.postMessage({type:'cinema_party_failed',round:partyContext.round,attempt:partyContext.attempt,message:text},location.protocol==='file:'?'*':location.origin);
  clearTimeout(reconnectTimer);
  clearInterval(clock);
  const previous=ws;
  ws=null;
  previous?.close();
  state=role=id=resume=null;
  castMarkup=null;
  seenLot=seenSales=undefined;
  show('room',false);
  show('setup',true);
  message(text);
}
function connect(first,retry=false) {
  if (!retry) previousBidCue = null;
  if(!retry){retries=0;clearTimeout(reconnectTimer);}
  try {
    if(first.type==='create'&&$('connectionMode').value==='local'&&(partyContext?.host||window.CinemaLocalParty)){
      const ip=partyContext?.host?'127.0.0.1':window.CinemaLocalParty.start();
      if(ip.startsWith('ERROR:'))throw Error(ip.slice(6));
      $('server').value='ws://127.0.0.1:3000/ws';
    }
    if(partyContext?.socketUrl)$('server').value=partyContext.socketUrl;
    const raw=$('server').value.trim();
    if(!/^wss?:\/\//i.test(raw)){
      $('advanced').open=true;
      throw Error($('connectionMode').value==='local'
        ?'Use the Android app to host offline. In a browser, scan the host QR code.'
        :'Enter a deployed server address under Advanced settings.');
    }
    const url=new URL(raw);
    if(url.pathname==='/')url.pathname='/ws';
    $('server').value=url.toString();

    const previous=ws,socket=partyContext?.socketUrl?CinemaPartySocket.open(url.toString()):new WebSocket(url.toString());
    ws=socket;
    previous?.close();
    let accepted=false;
    socket.onopen=()=>{if(ws===socket)send(first)};
    socket.onerror=()=>{if(ws===socket)message(partyContext?.socketUrl?'Connection failed. Check your internet.':'Connection failed. Check the server and Wi-Fi.')};
    socket.onclose=()=>{
      if(ws!==socket)return;
      if(partyContext&&!resume&&retries<4){message('Reconnecting to game…');reconnectTimer=setTimeout(()=>connect(first,true),Math.min(4000,500*2**retries++));return;}
      if(!resume||retries>=6){leaveRoom(partyContext?'Game connection lost. Retry without leaving the party.':'Disconnected. Check Wi-Fi and try again.');return;}
      message('Disconnected. Trying to reconnect…');
      if(state)render();
      reconnectTimer=setTimeout(()=>connect(resume,true),Math.min(5000,1000*1.5**retries++));
    };
    socket.onmessage=e=>{
      if(ws!==socket)return;
      let m;try{m=JSON.parse(e.data)}catch{return;}
      if(m.type==='room_ended'||(m.type==='error'&&!accepted)){leaveRoom(m.message);return;}
      if(m.type==='error'){message(m.message);return;}
      if(m.type==='created'||m.type==='joined'){
        accepted=true;
        retries=0;
        role=m.type==='created'?'host':'player';
        id=m.id||null;
        if(role==='player'&&id){
          const token=m.token||id;
          sessionStorage.setItem('bid-id-'+m.code,token);
          resume={type:'join',code:m.code,name:$('name').value.trim(),token};
        }else if(role==='host'){
          if(m.token)resume={type:'resume_host',code:m.code,token:m.token};
          qrRoom=m.code;
          if(!partyContext)updateQR();
          const hostIp=window.CinemaLocalParty?.address?.();
          if(hostIp){
            const emulator=/^10\.0\.2\./.test(hostIp);
            $('tvLink').textContent=(emulator?'ADB forwarding required on this PC: ':'Smart TV: ')
              +'http://'+(emulator?'127.0.0.1':hostIp)+':8080/tv.html?mode=bid&code='+qrRoom;
          }
        }
        show('setup',false);
        show('room',true);
        message(role==='host'?'Room ready. Share the code with players.':'Connected to the auction.');
      }
      if(m.type==='state'){if(partyContext&&/^(Room ready|Connected to)/.test($('status').textContent))message('');state=m.state;if(m.you)id=m.you;render();}
    };
  } catch(error){message(error.message);}
}
$('create').onclick=()=>connect({type:'create',mode:$('mode').value,seconds:Number($('seconds').value)});$('join').onclick=()=>{show('joinFields',true);$('code').focus()};$('joinConfirm').onclick=()=>{if(!/^\d{6}$/.test($('code').value.trim())){message('Enter the 6-digit room code.');return}connect({type:'join',code:$('code').value.trim(),name:$('name').value.trim(),token:sessionStorage.getItem('bid-id-'+$('code').value.trim())||''})};
$('startGame').onclick=()=>{if(!state?.players?.length){message('At least one player must join first.');return}const industry=$('industry').value;send({type:'start',industry,poolTotal:auctionPool(industry,state.players.length).length})};$('allowTv').onchange=()=>send({type:'tv_control',enabled:$('allowTv').checked});$('bid').onclick=()=>{if(!$('bid').disabled)send({type:'bid',lotId:state.lot.id,amount:nextBid()})};
let bidStep=1;const nextBid=()=>(state?.high?.amount||0)+bidStep;
for(const step of [1,2,5])$('raise'+step).onclick=()=>{bidStep=step;if(state)render()};
$('reveal').onclick=()=>openStar($('kind').value,$('celebrity').value.trim());
$('close').onclick=()=>send(state?.high?{type:'close'}:{type:'close',pass:true});
$('pause').onclick=()=>send({type:'pause',paused:!state?.paused});
// The TV asks its own question first, so nothing waits for an answer on the phone.
let askedOnTv=false;const sure=text=>askedOnTv||confirm(text);
$('movies').onclick=()=>{if(state?.lot){message('Finish the current star first.');return}if(starsLeft().fresh.length&&!sure('Finish the auction now? '+starsLeft().fresh.length+' stars have not been revealed.'))return;send({type:'movies'})};$('results').onclick=()=>{
 const waiting=(state?.players||[]).filter(p=>!p.movie).map(p=>p.name);
 if(!waiting.length){send({type:'results'});return;}
 if(sure('No movie yet from '+waiting.join(', ')+'. Show results anyway? They will rank last and lose what they spent.'))send({type:'results',final:true});
};
// Explains why a player cannot make a movie, so nobody waits on a form that can never be accepted.
function movieProblem(me){
 const cheapest=kind=>Math.min(...me.contracts.filter(c=>c.kind===kind).map(c=>c.price)),missing=['director','actor','actress'].filter(kind=>cheapest(kind)===Infinity);
 const stuck=' You cannot make a movie this time, so you will lose what you spent. Wait for the host to show results.';
 if(missing.length)return 'You did not win '+missing.map(k=>(k==='director'?'a ':'an ')+k).join(' or ')+'.'+stuck;
 const need=Math.ceil((cheapest('director')+cheapest('actor')+cheapest('actress'))*.3);
 return me.budget<need?'You have '+CineCredits.format(me.budget)+' left, but your cheapest movie needs '+CineCredits.format(need)+' for production.'+stuck:'';
}
$('submit').onclick=()=>send({type:'submit',ids:[...document.querySelectorAll('.movieCheck:checked')].map(x=>Number(x.value)),production:CineCredits.crores($('production').value),title:$('movieTitle').value.trim()});
let previousBidCue = null;
let productionSuggested = false; // The first suggestion never exceeds the money left.
// Photos need internet. Without it the card shows the star's initials, as in the one-phone auction.
const initials=name=>baseCelebrityName(name).split(/[ .]+/).filter(Boolean).slice(0,2).map(x=>x[0]).join('').toUpperCase();
const photos=new Map();
function findPhoto(name,wiki){
 const title=wiki||baseCelebrityName(name);
 if(!photos.has(title))photos.set(title,fetch('https://en.wikipedia.org/w/api.php?action=query&format=json&formatversion=2&prop=pageimages&pilicense=free&piprop=thumbnail%7Cname&pithumbsize=420&redirects=1&origin=*&titles='+encodeURIComponent(title))
  .then(r=>r.ok?r.json():null).then(data=>{const page=data?.query?.pages?.[0];return page?.thumbnail?.source&&page.pageimage?{url:page.thumbnail.source,file:page.pageimage}:null;}).catch(()=>{photos.delete(title);return null;}));
 return photos.get(title);
}
function showPhoto(img,name,wiki,then){
 if(img.dataset.star===name)return;
 img.dataset.star=name;img.hidden=true;img.removeAttribute('src');then?.(null);if(!name)return;
 findPhoto(name,wiki).then(photo=>{if(!photo||img.dataset.star!==name)return;img.alt='Photo of '+baseCelebrityName(name);img.onload=()=>{if(img.dataset.star===name){img.hidden=false;then?.(photo);}};img.onerror=()=>{img.hidden=true};img.src=photo.url;});
}
let coverTimer;
function showCover(id,millis){clearTimeout(coverTimer);for(const other of ['starReveal','soldCover'])show(other,other===id);coverTimer=setTimeout(()=>show(id,false),reducedMotion()?1100:millis);}
let seenLot,seenSales;
/** The spotlight and SOLD moments play once, and never for something that happened before this page opened. */
function playMoments(sold){
 const lotId=state.lot?.id||'';
 if(seenLot!==undefined&&lotId&&lotId!==seenLot){
  $('revealRole').textContent=roleNames[state.lot.kind]||'';$('revealName').textContent=baseCelebrityName(state.lot.name);$('revealInitials').textContent=initials(state.lot.name);
  showPhoto($('revealPhoto'),state.lot.name,state.lot.wiki);showCover('starReveal',3000);
 }
 if(seenSales!==undefined&&state.history.length>seenSales&&sold){
  const unsold=sold.outcome==='Unsold';$('soldCover').classList.toggle('unsold',unsold);
  $('soldResult').textContent=unsold?'UNSOLD':'SOLD!';$('soldDetail').textContent=sold.lot+(unsold?' · No winning bids':' · '+sold.outcome);showCover('soldCover',2500);
 }
 seenLot=lotId;seenSales=state.history.length;
}
const callNames=['Going once','Going twice','Third and final call'];
/** Seconds on the clock and the words next to it. */
function clockText(millis){
 if(state.hostConnected===false)return ['','Waiting for host to reconnect'];
 if(!state.lot)return ['',''];
 if(state.remaining===null||state.remaining===undefined)return ['','Bidding open · host closes'];
 const paused=state.paused?' · Paused':'';
 if(!state.callSeconds)return [Math.ceil(millis/1000)+'s','Bidding open'+paused];
 const call=state.callSeconds*1000,stage=Math.min(2,Math.max(0,3-Math.ceil(millis/call)));
 return [Math.min(state.callSeconds,Math.ceil((millis-(2-stage)*call)/1000))+'s',callNames[stage]+paused];
}
/** Every host button that works right now, for the host menu on the TV. */
function hostActions(){
 if(!state||ws?.readyState!==1)return [];
 const asks={movies:'Finish the auction and make movies? No more stars can be sold.',results:'Show the results now? Players without a movie rank last.'};
 return ['startGame','nextStar','close','pause','movies','results'].filter(key=>!$(key).disabled&&!$(key).closest('.hide')).map(key=>({id:key,label:$(key).textContent,ask:asks[key]||''}));
}
/** The one button the organizer needs next. The party page also shows it while the organizer is on the Play view. */
function shareHostAction(){
 if(!partyContext?.host)return;
 const id=!state||ws?.readyState!==1?'':state.phase==='lobby'?'startGame':state.phase!=='auction'?'':state.lot?(state.remaining==null?'close':''):$('nextStar').disabled?'':'nextStar';
 parent.postMessage({type:'cinema_host_action',round:partyContext.round,attempt:partyContext.attempt,id,label:id&&!$(id).disabled?$(id).textContent:'',actions:hostActions()},location.protocol==='file:'?'*':location.origin);
}
function render(){
 if(!state)return;
 const host=role==='host',me=state.players.find(p=>p.id===id),connected=ws?.readyState===1,hostPresent=state.hostConnected!==false;
 const auction=state.phase==='auction',lot=auction?state.lot:null,leading=Boolean(id&&state.high?.id===id);
 const last=state.history[state.history.length-1]||null,sold=auction&&!lot?last:null,shown=lot||(sold&&sold.outcome!=='Unsold'?{kind:sold.kind,name:sold.lot,wiki:sold.wiki}:null);
 const bidCue=lot&&state.high?[state.code,lot.id,state.high.amount].join(':'):'';
 if(previousBidCue!==null&&bidCue&&bidCue!==previousBidCue)window.CinemaFeedback?.show($('high'),'bid');
 if(previousBidCue!==null&&bidCue.split(':')[1]!==previousBidCue.split(':')[1])bidStep=1;
 previousBidCue=bidCue;
 playMoments(last);

 const room=$('room').dataset,lotState=lot?'live':shown?'sold':'waiting';
 if(room.phase!==state.phase)$('partyJoinDetails').open=state.phase==='lobby';
 room.phase=state.phase;room.lot=lotState;room.role=role||'';
 $('roomCode').textContent=state.code;$('share').textContent='Share room code '+state.code+' and server address with players.';
 $('phase').textContent=state.phase==='lobby'?'LOBBY — waiting for host to start':state.phase.toUpperCase();
 $('lot').textContent=lot?lot.kind+': '+lot.name:'No active celebrity';$('high').textContent=state.high?'Highest: '+state.high.name+' · '+CineCredits.format(state.high.amount):'No bids yet';

 // The floor: clock, star, bids and studios.
 show('floor',auction);show('floorPlayers',auction);show('mysteryCard',!shown);show('livePartyStage',!!shown);
 const left=auction?starsLeft():null,progress=state.poolTotal?'REVEALED '+Math.min(state.revealed,state.poolTotal)+' / '+state.poolTotal:'';
 $('mysteryText').textContent=sold?sold.lot+' went unsold. '+(host?'Reveal the next star when everyone is ready.':'The host reveals the next star.'):host?'Reveal the next director, actor or actress.':'The host reveals the next director, actor or actress.';
 $('partyRole').textContent=shown?roleNames[shown.kind]||shown.kind:'';$('partyCelebrity').textContent=shown?shown.name:'';$('partyInitials').textContent=shown?initials(shown.name):'';
 $('partyFilms').textContent=lot?.films?'Known films: '+lot.films:'';$('partyProgress').textContent=progress;show('partyProgress',!!progress);
 showPhoto($('partyPortrait'),shown?shown.name:'',shown?.wiki,photo=>{$('partyPhotoCredit').hidden=!photo;if(photo)$('partyPhotoCredit').href='https://en.wikipedia.org/wiki/File:'+encodeURIComponent(photo.file.replaceAll(' ','_'));});
 const winner=sold&&state.players.find(p=>p.id===sold.winner);
 $('partyAmountLabel').textContent=sold?'Winning price':'Current highest bid';$('partyAmount').textContent=sold?CineCredits.format(sold.price||0):state.high?CineCredits.format(state.high.amount):'—';
 $('partyLeader').textContent=sold?'Winner: '+(winner?.name||''):state.high?'Leading: '+state.high.name:'No bids yet';
 $('partyNextLabel').textContent=sold?'Remaining budget':'Next bid';$('partyNext').textContent=sold?CineCredits.format(winner?.budget||0):CineCredits.format(nextBid());
 $('partyBudget').textContent=sold?'SOLD':state.high?'+'+CineCredits.format(bidStep):'Opening offer';
 const order=me?[me].concat(state.players.filter(p=>p!==me)):state.players;
 $('floorPlayers').dataset.many=String(order.length>6);
 $('floorPlayers').innerHTML=order.map(p=>'<div class="floor-player'+(state.high?.id===p.id?' leading':'')+'"><b>'+esc(p.name)+(p===me?' (you)':'')+'</b><strong>'+(state.high?.id===p.id?'♛ LEADING':p.contracts.length+(p.contracts.length===1?' star':' stars'))+'</strong><small>'+CineCredits.format(p.budget)+' left</small></div>').join('');

 // Bidding.
 const showBid=role==='player'&&!!lot;
 show('bidBar',showBid);show('bid',showBid);
 for(const step of [1,2,5]){$('raise'+step).setAttribute('aria-pressed',String(step===bidStep));$('raise'+step).disabled=!me||me.budget<(state.high?.amount||0)+step;}
 $('bid').textContent=leading?'♛ You are leading':me&&me.budget<nextBid()?'Bid exceeds your budget':'Bid '+CineCredits.format(nextBid());
 const deadline=performance.now()+(state.remainingMillis??(state.remaining||0)*1000);
 function tick(){
  const millis=state.paused?(state.remainingMillis||0):Math.max(0,deadline-performance.now()),[seconds,words]=clockText(millis);
  if($('clockSeconds').textContent!==seconds)$('clockSeconds').textContent=seconds;
  if($('clockWords').textContent!==words)$('clockWords').textContent=words;
  $('bid').disabled=!showBid||!connected||!hostPresent||!me||leading||state.paused||me.budget<nextBid()||(state.remaining!=null&&millis===0);
 }
 clearInterval(clock);show('clock',!!lot||!hostPresent);tick();clock=setInterval(tick,250);

 // Organizer.
 show('hostControls',host);show('hostStart',host&&state.phase==='lobby');show('hostFloor',host&&auction);show('hostTools',host&&auction);show('hostResults',host&&state.phase==='movies');
 $('startGame').disabled=!connected||state.phase!=='lobby'||state.players.length===0;$('allowTv').checked=!!state.tvControlEnabled;
 if(state.phase!=='lobby')$('industry').value=state.industry||'tollywood';
 if(left){
  show('nextStar',!lot);$('nextStar').disabled=!connected||!!lot||!left.next.length;
  $('nextStar').textContent=left.fresh.length?(state.history.length?'✦ Next surprise':'✦ Reveal next surprise'):left.passed.length?'✦ Second chance · '+left.passed.length+' unsold':'Every star has been revealed';
 }
 show('close',!!lot);$('close').disabled=!connected||!lot;$('close').textContent=state.high?'🔨 Award highest bid':'Pass — no sale';
 show('pause',!!lot&&state.remaining!=null);$('pause').disabled=!connected;$('pause').textContent=state.paused?'▶ Resume':'⏸ Pause';
 $('reveal').disabled=!connected||!auction||!!lot;show('movies',auction&&!lot);$('movies').disabled=!connected||!auction||!!lot;$('results').disabled=!connected||state.phase!=='movies';
 const waiting=state.players.filter(p=>!p.movie).map(p=>p.name);$('movieWait').textContent=waiting.length?'Still making a movie: '+waiting.join(', '):'Every movie is ready.';

 // Studios, movies and results.
 show('playerControls',role==='player'&&state.phase!=='results');show('playersCard',!auction&&state.phase!=='results');
 $('players').innerHTML=state.players.map(p=>'<p>'+esc(p.name)+' · '+CineCredits.format(p.budget)+' · '+p.contracts.length+' contracts'+(p.movie?.submitted?' · 🎬 Submitted':'')+'</p>').join('')||'<p>Waiting for players…</p>';
 $('purchases').innerHTML=state.players.map(p=>'<h4>'+esc(p.name)+' · '+CineCredits.format(p.budget)+' left</h4>'+(p.contracts.map(c=>'<p>'+esc(roleNames[c.kind]||c.kind)+' · '+esc(c.name)+' · '+CineCredits.format(c.price)+'</p>').join('')||'<p class="muted">No purchases yet</p>')).join('');show('purchasesCard',auction);
 if(me){
  $('budget').textContent='Available: '+CineCredits.format(me.budget);
  $('contracts').innerHTML=(me.contracts.map(c=>'<p>'+esc(roleNames[c.kind]||c.kind)+' · '+esc(c.name)+' · '+CineCredits.format(c.price)+'</p>').join('')||'<p>No purchases yet</p>')+(me.movie?'<p>✓ Movie submitted</p>':'');
  if(state.phase==='movies'&&!productionSuggested){productionSuggested=true;$('production').value=CineCredits.thousands(Math.min(me.budget,20));}
  const problem=state.phase==='movies'&&!me.movie?movieProblem(me):'';
  show('movieForm',state.phase==='movies'&&!me.movie&&!problem);$('movieProblem').textContent=problem;show('movieProblem',!!problem);$('submit').disabled=!connected;
  const markup=me.contracts.map((c,i)=>'<label><input type="checkbox" class="movieCheck" value="'+i+'" style="width:auto"> '+esc(roleNames[c.kind]||c.kind)+' · '+esc(c.name)+' ('+CineCredits.format(c.price)+')</label>').join('');
  if(markup!==castMarkup){$('movieContracts').innerHTML=markup;castMarkup=markup;}
 }
 const results=state.phase==='results'&&state.results?.length?state.results:null;
 show('winnerCard',!!results);
 if(results){
  const best=results[0],top=best.noMovie?[]:results.filter(p=>!p.noMovie&&Math.abs(p.profit-best.profit)<.005);
  $('winnerTitle').textContent=!top.length?'No winner':top.length>1?'Joint winners':'Winner';$('winnerName').textContent=top.map(p=>p.name).join(' & ')||'Nobody finished a movie';$('winnerProfit').textContent=top.length?CineCredits.format(best.profit):'—';
 }
 $('historyTitle').textContent=results?'Studio rankings':'Auction history';show('historyCard',!!results||auction);
 $('history').innerHTML=results?results.map((p,i)=>'<p>'+(results.length>1&&!p.noMovie?'#'+(i+1)+' ':'')+esc(p.name)+(p.noMovie?' · No movie':' · '+esc(p.title))+' · Cost '+CineCredits.format(p.totalCost)+' · Profit '+CineCredits.format(p.profit)+' · ROI '+p.roi+'% · Collections '+CineCredits.format(p.collections)+'</p>').join(''):state.history.slice().reverse().map(h=>'<p>'+esc(h.lot)+' → '+esc(h.outcome)+'</p>').join('')||'<p class="muted">No stars sold yet.</p>';
 shareHostAction();
}

if(new URLSearchParams(location.search).get('party')==='1'&&parent!==window){
   document.body.classList.add('shared-party-game');
   const style=document.createElement('style');style.textContent=".shared-party-game main>a[href=\"party-modes.html\"],.shared-party-game #setup,.shared-party-game #leave,.shared-party-game #tvLink,.shared-party-game #qrSection,.shared-party-game #partyJoinDetails,.shared-party-game main>h1,.shared-party-game main>p.muted{display:none!important}.shared-party-game main{padding:4px!important}.shared-party-game #status{margin:4px 0}.shared-party-game #joinInfo{display:none!important}.shared-party-game main>details.card{display:none!important}.shared-party-game #status:empty{display:none}";document.head.appendChild(style);
   let initialized=false;
   const frameParams=new URLSearchParams(location.search);
   const frameRound=Number(frameParams.get('round')),frameAttempt=Number(frameParams.get('attempt'));
   window.addEventListener('message',event=>{
     if(event.source===parent&&event.data?.type==='cinema_host_do'&&partyContext?.host&&event.data.round===frameRound&&event.data.attempt===frameAttempt&&(location.protocol==='file:'||event.origin===location.origin)){const id=event.data.id;if(['startGame','nextStar','close','pause','movies','results'].includes(id)&&!$(id).disabled){askedOnTv=event.data.confirmed===true;try{$(id).click();}finally{askedOnTv=false;}}return;}
     if(event.source!==parent||initialized||!event.data||event.data.type!=='cinema_party_init'||event.data.round!==frameRound||event.data.attempt!==frameAttempt)return;
     if(location.protocol!=='file:'&&event.origin!==location.origin)return;
     initialized=true;partyContext=event.data;
     if(partyContext.host){$('mode').value=partyContext.settings.mode;$('seconds').value=partyContext.settings.callSeconds||'15';if(partyContext.settings.auctionIndustry)$('industry').value=partyContext.settings.auctionIndustry;$('create').click();}
     else{$('connectionMode').value='local';$('server').value='ws://'+(partyContext.address||location.hostname)+':3000/ws';$('code').value=partyContext.code;$('name').value=partyContext.name;connect({type:'join',code:partyContext.code,name:partyContext.name,token:partyContext.token});}
   });
   parent.postMessage({type:'cinema_party_ready',round:frameRound,attempt:frameAttempt},location.protocol==='file:'?'*':location.origin);
 }
})();
