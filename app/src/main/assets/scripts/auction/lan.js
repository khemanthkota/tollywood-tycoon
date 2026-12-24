
(()=>{'use strict';const $=id=>document.getElementById(id);let partyContext=null;let ws,state,role,id,clock,qrRoom='',retries=0,resume=null,reconnectTimer,castMarkup=null;const show=(id,on)=>$(id).classList.toggle('hide',!on),esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])),send=x=>{if(partyContext&&(x.type==='create'||x.type==='join'))x=Object.assign({},x,{partyToken:partyContext.host?partyContext.token:'',partyMemberToken:partyContext.host?'':partyContext.token,partyRound:partyContext.round});if(ws?.readyState===1)ws.send(JSON.stringify(x))},message=s=>$('status').textContent=s;
const celebrityCatalog=Object.fromEntries(Object.entries(INDUSTRY_ROSTERS).map(([region,roster])=>[region,{director:(roster.d||[]).map(x=>x[0]),actor:(roster.h||[]).map(x=>x[0]),actress:(roster.f||[]).map(x=>x[0])}]));celebrityCatalog.tollywood={director:TELUGU_D.map(x=>x[0]),actor:TELUGU_H.map(x=>x[0]),actress:TELUGU_F.map(x=>x[0])};
// Ratings go to the host's server only. A name that is not in the rosters gets the server's average rating.
function starDetails(kind,name){
 const role={director:'d',actor:'h',actress:'f'}[kind],base=baseCelebrityName(name).toLowerCase(),selected=$('industry').value;
 const rosters=Object.assign({tollywood:{d:TELUGU_D,h:TELUGU_H,f:TELUGU_F}},INDUSTRY_ROSTERS);
 for(const region of [selected].concat(Object.keys(rosters))){const star=(rosters[region]?.[role]||[]).find(x=>x[0].toLowerCase()===base);if(star)return {rating:star[1],traits:star[2]};}
 return {};
}
let autoPool=[],lastAutoPickBase='',autoPoolInitialized=false;function baseCelebrityName(name){return String(name).replace(/ · Contract [2-6]$/,'')}function buildAutoPool(playerCount){const sold=new Set((state?.players||[]).flatMap(p=>(p.contracts||[]).map(c=>c.kind+'|'+c.name)));const industry=$('industry').value,regions=industry==='mix'?Object.keys(celebrityCatalog):[industry],roster={director:[],actor:[],actress:[]};for(const region of regions)for(const kind of Object.keys(roster))for(const name of (celebrityCatalog[region]?.[kind]||[]))if(!roster[kind].includes(name))roster[kind].push(name);const minRoster=Math.min(...Object.values(roster).map(x=>x.length));const contractCount=Math.max(1,Math.min(6,Math.ceil(playerCount*3/Math.max(1,minRoster))));autoPool=Object.entries(roster).flatMap(([kind,names])=>{const entries=[];for(let n=1;n<=contractCount;n++)for(const name of names)entries.push({kind,name:name+(n===1?'':' · Contract '+n)});return entries.slice(0,playerCount*3)}).filter(entry=>!sold.has(entry.kind+'|'+entry.name));lastAutoPickBase='';autoPoolInitialized=true;$('pickHint').textContent='Automatic pool: '+playerCount+' players · '+contractCount+' contract(s) per celebrity · '+playerCount*3+' entries per category.'}function pickCelebrity(){if(!autoPoolInitialized){buildAutoPool(Math.max(1,state?.players?.length||1));}if(!autoPool.length){$('pickHint').textContent='All available contracts have been selected. No repeats remain.';return}const available=autoPool.filter(c=>baseCelebrityName(c.name)!==lastAutoPickBase);if(!available.length){$('pickHint').textContent='All available contracts have been selected. No repeats remain.';return}const chosen=available[Math.floor(Math.random()*available.length)];autoPool.splice(autoPool.indexOf(chosen),1);lastAutoPickBase=baseCelebrityName(chosen.name);$('kind').value=chosen.kind;$('celebrity').value=chosen.name;$('pickHint').textContent='Selected '+chosen.name+'. Press Reveal celebrity to begin.'} $('autoPick').onclick=pickCelebrity;
function makeJoinLink(){const page=new URL(location.href),localHost=page.protocol==='file:';if(localHost){const ip=window.CinemaLocalParty?.address?.();if(!ip||/^10\.0\.2\./.test(ip))return null;page.href='http://'+ip+':8080/multiplayer.html'}page.searchParams.set('server',localHost?'ws://'+page.hostname+':3000/ws':$('server').value.trim());page.searchParams.set('code',qrRoom);return page.href}function updateQR(){if(role!=='host'||!qrRoom)return;const url=makeJoinLink();show('qrSection',!!url);if(!url){$('share').textContent='Room '+qrRoom+'. Android emulator detected: physical phones cannot reach its 10.0.2.x address. For PC testing, forward ports 8080 and 3000 with ADB and open http://127.0.0.1:8080/tv.html?mode=bid&code='+qrRoom+'. For phone-to-TV testing, host from a real Android phone on Wi-Fi.';return} $('joinLink').value=url;$('joinQR').src=window.CinemaLocalParty?.qr?.(url)||new URL('/auction-join-qr.svg?code='+encodeURIComponent(qrRoom),url).href;$('joinQR').onerror=()=>message('QR image unavailable. Copy and share the join link instead.')}$('copyJoin').onclick=()=>{const el=$('joinLink');el.select();if(navigator.clipboard?.writeText)navigator.clipboard.writeText(el.value).then(()=>message('Join link copied')).catch(()=>message('Select and copy the link manually'));else message('Select and copy the link manually')};const params=new URLSearchParams(location.search);const DEFAULT_SERVER='';$('connectionMode').addEventListener('change',()=>{$('connectionHint').textContent=$('connectionMode').value==='local'?'All players must use the same Wi-Fi. Hosting starts automatically in the Android app.':'Online mode requires a deployed server; it is not configured yet.'});$('server').value=DEFAULT_SERVER;if(params.has('server'))$('server').value=params.get('server');else if(location.protocol==='http:')$('server').value='ws://'+location.hostname+':3000/ws';if(params.has('code')){$('code').value=params.get('code');$('name').focus()}function leaveRoom(text) {
 if(partyContext)parent.postMessage({type:'cinema_party_failed',round:partyContext.round,attempt:partyContext.attempt,message:text},location.protocol==='file:'?'*':location.origin);
  clearTimeout(reconnectTimer);
  clearInterval(clock);
  const previous=ws;
  ws=null;
  previous?.close();
  state=role=id=resume=null;
  castMarkup=null;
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

    const previous=ws,socket=new WebSocket(url.toString());
    ws=socket;
    previous?.close();
    let accepted=false;
    socket.onopen=()=>{if(ws===socket)send(first)};
    socket.onerror=()=>{if(ws===socket)message('Connection failed. Check the server and Wi-Fi.')};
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
      if(m.type==='state'){state=m.state;if(m.you)id=m.you;render();}
    };
  } catch(error){message(error.message);}
}
$('create').onclick=()=>connect({type:'create',mode:$('mode').value,seconds:Number($('seconds').value)});$('join').onclick=()=>{show('joinFields',true);$('code').focus()};$('joinConfirm').onclick=()=>{if(!/^\d{6}$/.test($('code').value.trim())){message('Enter the 6-digit room code.');return}connect({type:'join',code:$('code').value.trim(),name:$('name').value.trim(),token:sessionStorage.getItem('bid-id-'+$('code').value.trim())||''})};
$('startGame').onclick=()=>{if(!state?.players?.length){message('At least one player must join first.');return}buildAutoPool(state.players.length);send({type:'start'})};$('allowTv').onchange=()=>send({type:'tv_control',enabled:$('allowTv').checked});$('bid').onclick=()=>{if(!$('bid').disabled)send({type:'bid',lotId:state.lot.id,amount:(state.high?.amount||0)+1})};$('reveal').onclick=()=>{const kind=$('kind').value,name=$('celebrity').value.trim();autoPool=autoPool.filter(c=>!(c.kind===kind&&c.name===name));lastAutoPickBase=baseCelebrityName(name);send(Object.assign({type:'lot',kind,name},starDetails(kind,name)))};$('close').onclick=()=>send({type:'close'});$('movies').onclick=()=>send({type:'movies'});$('results').onclick=()=>{
 const waiting=(state?.players||[]).filter(p=>!p.movie).map(p=>p.name);
 if(!waiting.length){send({type:'results'});return;}
 if(confirm('No movie yet from '+waiting.join(', ')+'. Show results anyway? They will rank last and lose what they spent.'))send({type:'results',final:true});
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
let portraitName='',portraitSeq=0;async function updatePartyPortrait(name){if(name===portraitName)return;portraitName=name;const seq=++portraitSeq,img=$('partyPortrait'),credit=$('partyPhotoCredit');img.hidden=true;img.removeAttribute('src');credit.hidden=true;if(!name)return;try{const base=baseCelebrityName(name);const api='https://en.wikipedia.org/w/api.php?action=query&format=json&formatversion=2&prop=pageimages&pilicense=free&piprop=thumbnail%7Cname&pithumbsize=420&redirects=1&origin=*&titles='+encodeURIComponent(base);const response=await fetch(api);if(!response.ok)return;const data=await response.json(),p=data.query?.pages?.[0];if(seq!==portraitSeq||!p?.thumbnail?.source||!p.pageimage)return;img.alt='Photo of '+base;img.onload=()=>{if(seq===portraitSeq){img.hidden=false;credit.hidden=false}};img.onerror=()=>{if(seq===portraitSeq){img.hidden=true;credit.hidden=true}};credit.href='https://en.wikipedia.org/wiki/File:'+encodeURIComponent(p.pageimage.replaceAll(' ','_'));img.src=p.thumbnail.source}catch(_){}}
function render(){if(!state)return;
const bidCue = state.lot && state.high ? [state.code, state.lot.id, state.high.amount].join(':') : '';
if (previousBidCue !== null && bidCue && bidCue !== previousBidCue) window.CinemaFeedback?.show($('high'), 'bid');
previousBidCue = bidCue;$('roomCode').textContent=state.code;$('share').textContent='Share room code '+state.code+' and server address with players.';$('phase').textContent='Stage: '+(state.phase==='lobby'?'LOBBY — waiting for host to start':state.phase.toUpperCase());$('lot').textContent=state.lot?'🎭 '+state.lot.kind+': '+state.lot.name:'No active celebrity';$('high').textContent=state.high?'Highest: '+state.high.name+' · '+CineCredits.format(state.high.amount):'No bids yet';
const me=state.players.find(p=>p.id===id),nextBid=(state.high?.amount||0)+1;
const active=state.phase==='auction'&&!!state.lot;if(String(active)!==$('room').dataset.live){$('partyJoinDetails').open=!active;$('room').dataset.live=String(active);}show('livePartyStage',active);$('partyRole').textContent=active?state.lot.kind:'';$('partyCelebrity').textContent=active?state.lot.name:'';$('partyAmount').textContent=state.high?CineCredits.format(state.high.amount):'—';$('partyLeader').textContent=state.high?'Leading: '+state.high.name:'No bids yet';$('partyNext').textContent=CineCredits.format(nextBid);$('partyBudget').textContent=me?'Your budget: '+CineCredits.format(me.budget):'';updatePartyPortrait(active?state.lot.name:'');
const hostPresent=state.hostConnected!==false,connected=ws?.readyState===1;
const deadline=performance.now()+(state.remainingMillis??(state.remaining||0)*1000);
const showBid=role==='player'&&state.phase==='auction'&&!!state.lot;
const leading=Boolean(id&&state.high?.id===id);
function tick(){
  const timeLeft=Math.max(0,Math.ceil((deadline-performance.now())/1000));
  const text=!hostPresent?'Waiting for host to reconnect':!state.lot?'':state.remaining===null?'Manual auction':'Timer: '+timeLeft+'s';
  if($('clock').textContent!==text)$('clock').textContent=text;
  $('bid').disabled=!showBid||!connected||!hostPresent||!me||leading
    ||me.budget<nextBid||(state.remaining!==null&&timeLeft===0);
}
clearInterval(clock);tick();clock=setInterval(tick,250);
show('hostControls',role==='host');$('startGame').disabled=!connected||state.phase!=='lobby'||state.players.length===0;if(state.phase==='lobby'){autoPool=[];autoPoolInitialized=false;}$('startGame').classList.toggle('hide',state.phase!=='lobby');$('allowTv').checked=!!state.tvControlEnabled;show('playerControls',role==='player');show('bid',showBid);$('bid').textContent=leading?'You lead this auction':me&&me.budget<nextBid?'Bid exceeds your budget':'Bid '+CineCredits.format(nextBid);$('reveal').disabled=!connected||!!state.lot||state.phase!=='auction';$('close').disabled=!connected||!state.lot||state.phase!=='auction';$('movies').disabled=!connected||!!state.lot||state.phase!=='auction';$('results').disabled=!connected||state.phase!=='movies';$('players').innerHTML=state.players.map(p=>'<p class="'+(state.high?.id===p.id?'leading':'')+'">'+esc(p.name)+' · '+CineCredits.format(p.budget)+' · '+p.contracts.length+' contracts'+(p.movie?.submitted?' · 🎬 Submitted':'')+'</p>').join('')||'<p>Waiting for players…</p>';if(me){$('budget').textContent='Available: '+CineCredits.format(me.budget);$('contracts').innerHTML=me.contracts.map(c=>'<p>'+esc(c.kind)+' · '+esc(c.name)+' · '+CineCredits.format(c.price)+'</p>').join('')||'<p>No purchases yet</p>';if(state.phase==='movies'&&!productionSuggested){productionSuggested=true;$('production').value=CineCredits.thousands(Math.min(me.budget,20));}const problem=state.phase==='movies'&&!me.movie?movieProblem(me):'';show('movieForm',state.phase==='movies'&&!me.movie&&!problem);$('movieProblem').textContent=problem;show('movieProblem',!!problem);$('submit').disabled=!connected;const markup=me.contracts.map((c,i)=>'<label><input type="checkbox" class="movieCheck" value="'+i+'" style="width:auto"> '+esc(c.kind)+' · '+esc(c.name)+' ('+CineCredits.format(c.price)+')</label>').join('');if(markup!==castMarkup){$('movieContracts').innerHTML=markup;castMarkup=markup;}if(me.movie)$('contracts').innerHTML+='<p>✓ Movie submitted</p>'}const hist=state.history.map(h=>'<p>'+esc(h.lot)+' → '+esc(h.outcome)+'</p>').join('');$('history').innerHTML=state.results?state.results.map(p=>'<p>'+esc(p.name)+(p.noMovie?' · No movie':' · '+esc(p.title))+' · Cost '+CineCredits.format(p.totalCost)+' · Profit '+CineCredits.format(p.profit)+' · ROI '+p.roi+'% · Collections '+CineCredits.format(p.collections)+'</p>').join(''):hist}

if(new URLSearchParams(location.search).get('party')==='1'&&parent!==window){
   document.body.classList.add('shared-party-game');
   const style=document.createElement('style');style.textContent=".shared-party-game main>a[href=\"party-modes.html\"],.shared-party-game #setup,.shared-party-game #leave,.shared-party-game #tvLink,.shared-party-game #qrSection,.shared-party-game #partyJoinDetails,.shared-party-game main>h1,.shared-party-game main>p.muted{display:none!important}.shared-party-game main{padding:4px!important}.shared-party-game #status{margin:4px 0}.shared-party-game #joinInfo{display:none!important}";document.head.appendChild(style);
   let initialized=false;
   const frameParams=new URLSearchParams(location.search);
   const frameRound=Number(frameParams.get('round')),frameAttempt=Number(frameParams.get('attempt'));
   window.addEventListener('message',event=>{
     if(event.source!==parent||initialized||!event.data||event.data.type!=='cinema_party_init'||event.data.round!==frameRound||event.data.attempt!==frameAttempt)return;
     if(location.protocol!=='file:'&&event.origin!==location.origin)return;
     initialized=true;partyContext=event.data;
     if(partyContext.host){$('mode').value=partyContext.settings.mode;$('seconds').value=partyContext.settings.seconds;$('create').click();}
     else{$('connectionMode').value='local';$('server').value='ws://'+(partyContext.address||location.hostname)+':3000/ws';$('code').value=partyContext.code;$('name').value=partyContext.name;connect({type:'join',code:partyContext.code,name:partyContext.name,token:partyContext.token});}
   });
   parent.postMessage({type:'cinema_party_ready',round:frameRound,attempt:frameAttempt},location.protocol==='file:'?'*':location.origin);
 }
})();
