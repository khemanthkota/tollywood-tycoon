
(() => {
  'use strict';

  const $ = id => document.getElementById(id);
  const params = new URLSearchParams(location.search);
  const connected = () => socket?.readyState === WebSocket.OPEN;
  const status = message => { $('status').textContent = message; $('status').dataset.quiet = String(message === 'Connected'); };
  let partyContext=null; let socket, reconnectTimer;
  let host = false, ip = '', state = null, roomCode = '', playerName = '', retry = 0;
  let deadline = 0, pendingAnswer = false;
  const roomToken = () => sessionStorage.getItem('trivia-token-' + roomCode) || '';
  const joinRequest = () => ({type: 'trivia_join', code: roomCode, name: playerName, token: roomToken()});

  function send(message) {
    if (!connected()) return false;
    if(partyContext&&(message.type==="trivia_create"||message.type==="trivia_join"))message=Object.assign({},message,{partyToken:partyContext.host?partyContext.token:"",partyMemberToken:partyContext.host?"":partyContext.token,partyRound:partyContext.round});
    socket.send(JSON.stringify(message));
    return true;
  }

  function leaveRoom(message) {
 if(partyContext)parent.postMessage({type:'cinema_party_failed',round:partyContext.round,attempt:partyContext.attempt,message:message},location.protocol==='file:'?'*':location.origin);
    clearTimeout(reconnectTimer);
    const previous = socket;
    socket = null;
    previous?.close();
    state = null;
    deadline = 0;
    pendingAnswer = false;
    $('setup').classList.remove('hidden');
    $('game').classList.add('hidden');
    $('join').focus();
    status(message);
  }

  function connect(address, first) {
    clearTimeout(reconnectTimer);
    if (socket) {
      socket.onclose = null;
      socket.close();
    }
    const current = partyContext?.socketUrl ? CinemaPartySocket.open(partyContext.socketUrl) : new WebSocket('ws://' + address + ':3000/ws');
    socket = current;
    let accepted = false;
    current.onopen = () => { if (socket === current) send(first); };
    current.onerror = () => {
      if (socket === current) status(partyContext?.socketUrl ? 'Connection failed. Check your internet.' : 'Connection failed. Confirm both devices are on the same Wi-Fi.');
    };
    current.onclose = () => {
      if (socket !== current) return;
      pendingAnswer = false;
      if (state) render();
      if(partyContext && retry<4){status('Reconnecting to game…');reconnectTimer=setTimeout(()=>connect(address,first),Math.min(4000,500*2**retry++));} else if (!partyContext && !host && roomCode && roomToken() && retry < 10) {
        const delay = Math.min(10000, 1000 * Math.pow(1.6, retry++));
        status('Connection lost. Reconnecting…');
        reconnectTimer = setTimeout(() => connect(address, joinRequest()), delay);
      } else {
        leaveRoom(partyContext ? 'Game connection lost. Retry without leaving the party.' : host ? 'Host disconnected. Start a new room when ready.' : 'Disconnected. Check Wi-Fi and rejoin.');
      }
    };
    current.onmessage = event => {
      if (socket !== current) return;
      let message;
      try { message = JSON.parse(event.data); } catch (_) { return; }
      if (message.type === 'room_ended' || (message.type === 'error' && !accepted)) {
        leaveRoom(message.message);
        return;
      }
      if (message.type === 'error') {
        pendingAnswer = false;
        if (state) render();
        status(message.message);
      } else if (message.type === 'trivia_created') {
        accepted = true;
        retry=0;
        roomCode = message.code;
        if(partyContext)return;
        const link = 'http://' + ip + ':8080/trivia-lan.html?code=' + encodeURIComponent(roomCode);
        $('tvLink').textContent = 'TV: http://' + ip + ':8080/tv.html?mode=trivia&code=' + roomCode + ' · Players: ' + link;
        const qr = window.CinemaLocalParty?.qr?.(link);
        if (qr) {
          $('qr').src = qr;
          $('qr').classList.remove('hidden');
        }
      } else if (message.type === 'trivia_joined') {
        accepted = true;
        retry = 0;
        if (message.token) sessionStorage.setItem('trivia-token-' + roomCode, message.token);
        status('Joined the room.');
      } else if (message.type === 'trivia_state') {
        receiveState(message);
      }
    };
  }

  function receiveState(message) {
    const previous = state;
    state = message;
    if (state.index !== previous?.index || state.revealed || state.yourAnswer >= 0) pendingAnswer = false;
    deadline = state.deadline && !state.revealed ? Math.max(0, Number.isFinite(state.remainingMs) ?
      performance.now() + state.remainingMs : performance.now() + state.deadline - Date.now()) : 0;
    $('setup').classList.add('hidden');
    $('game').classList.remove('hidden');
    render();
    if (previous?.code !== state.code || $('status').textContent !== 'Connected') status('Connected');
    $('leave').textContent = host ? 'End room' : 'Leave room';
    if (previous?.code !== state.code) return;
    if (state.finished && !previous.finished) {
      window.CinemaFeedback?.show($('scores'), 'victory');
    } else if (state.index === previous.index && state.revealed && !previous.revealed && state.yourAnswer >= 0) {
      window.CinemaFeedback?.show($('feedback'), state.yourAnswer === state.correct ? 'correct' : 'incorrect');
    }
  }

  function updateClock() {
    const remaining = deadline ? Math.max(0, Math.ceil((deadline - performance.now()) / 1000)) : 0;
    const text = deadline ? remaining + 's' : '';
    if ($('countdown').textContent !== text) $('countdown').textContent = text;
    if (deadline && remaining === 0) {
      document.querySelectorAll('#answers button').forEach(button => { button.disabled = true; });
    }
  }

  /** The one button the organizer needs next. The party page also shows it while the organizer is on the Play view. */
  function shareHostAction() {
    if (!partyContext?.host) return;
    const s = state, asking = s && s.index >= 0 && !s.revealed;
    // While a question is open, the button waits until everyone has answered, so nobody is cut off by a stray tap.
    const id = !s || !connected() || s.finished ? '' : !asking ? 'next' : s.players.length && s.players.every(player => player.answered) ? 'reveal' : '';
    parent.postMessage({type:'cinema_host_action',round:partyContext.round,attempt:partyContext.attempt,id,label:id&&!$(id).disabled?$(id).textContent:'',actions:!s||!connected()||s.finished?[]:[asking?'reveal':'next'].filter(key=>!$(key).disabled).map(key=>({id:key,label:$(key).textContent}))},location.protocol==='file:'?'*':location.origin);
  }

  function render() {
    const s = state;
    $('room').textContent = s.code;
    const answered = s.players.filter(player => player.answered).length;
    $('progress').textContent = s.finished ? 'Round complete' : s.index < 0 ? 'Waiting to start' :
      `Question ${s.index+1} of ${s.total} · ${answered} answered`;
    $('visualClue').classList.toggle('hidden', !s.visual || s.finished);
    $('visualClue').textContent = s.visual || '';
    $('game').toggleAttribute?.('data-long', !s.finished && ((s.question || '').length > 75 || (s.options || []).some(o => String(o).length > 32)));
    $('question').textContent = s.finished ? 'Final leaderboard' : s.question || (host || partyContext?.hostPlaying ? 'Tap “Start round” when everyone is here' : 'Waiting for the host to start');
    $('hostControls').classList.toggle('hidden', !host);
    $('next').textContent = s.index < 0 ? 'Start round' : s.index+1 === s.total ? 'See final scores' : 'Next question';
    $('next').disabled = !connected() || s.finished || (s.index >= 0 && !s.revealed);
    $('reveal').disabled = !connected() || s.finished || s.index < 0 || s.revealed;

    const answers = $('answers');
    const hadFocus = answers.contains(document.activeElement);
    const previous = Number(document.activeElement.dataset?.answer);
    answers.replaceChildren();
    if (!s.finished) s.options.forEach((option, i) => {
      const button = document.createElement('button');
      button.type = 'button';button.dataset.answer = i;
      button.textContent = String.fromCharCode(65+i) + '. ' + option;
      button.disabled = !connected() || host || s.revealed || pendingAnswer || s.yourAnswer >= 0 ||
        s.index < 0 || (deadline && performance.now() >= deadline);
      const correct = s.revealed && s.correct === i;
      const wrong = s.revealed && s.yourAnswer === i && s.correct !== i;
      button.className = (s.yourAnswer === i ? 'chosen ' : '') + (correct ? 'correct' : wrong ? 'wrong' : '');
      if (correct || wrong) button.setAttribute('aria-label', option + (correct ? ', correct answer' : ', incorrect answer'));
      button.onclick = () => {
        if (state.index !== s.index || button.disabled || pendingAnswer) return;
        pendingAnswer = send({type: 'trivia_answer', answer: i, index: s.index});
        if (pendingAnswer) render();
      };
      answers.appendChild(button);
    });
    if (hadFocus && answers.children[previous] && !answers.children[previous].disabled) {
      answers.children[previous].focus({preventScroll:true});
    }

    const feedback = s.finished ? '' : s.revealed ? 'Correct answer: ' + s.options[s.correct] :
      s.yourAnswer >= 0 ? 'Answer submitted. Waiting for reveal.' : pendingAnswer ? 'Submitting answer…' :
        s.index < 0 || host ? '' : 'Choose one answer.';
    if ($('feedback').textContent !== feedback) $('feedback').textContent = feedback;
    const scores = $('scores');
    scores.replaceChildren();
    let rank = 0;
    s.players.forEach((player, i) => {
      if (i === 0 || player.score !== s.players[i-1].score) rank = i+1;
      const entry = document.createElement('div');entry.className = 'score';
      entry.textContent = rank + '. ' + player.name + ' · ' + player.score + ' pts' + (player.answered && !s.finished ? ' ✓' : '');
      scores.append(entry);
    });
    updateClock();
    shareHostAction();
  }

  $('host').onclick = () => {
    ip = partyContext?.host?'127.0.0.1':window.CinemaLocalParty?.start?.();
    if (!ip || ip.startsWith('ERROR:')) { status(ip || 'Host from the Android app.');return; }
    host = true;state = null;
    connect('127.0.0.1', {type: 'trivia_create', seconds: Number($('seconds').value),
      industry: $('industry').value, difficulty: $('difficulty').value});
  };
  $('join').onclick = () => {
    const code = $('code').value.trim(), name = $('name').value.trim();
    if (!/^\d{6}$/.test(code) || !name) { status('Enter your 6-digit room code and player name.');return; }
    const address = params.get('host') || location.hostname;
    if (!address || location.protocol === 'file:') { status('Scan the host QR code or open the shared room link.');return; }
    host = false;state = null;roomCode = code;playerName = name;retry = 0;
    connect(address, joinRequest());
  };
  $('leave').onclick = () => { if (confirm(host ? 'End this room for everyone?' : 'Leave this trivia room?')) leaveRoom(host ? 'Room ended.' : 'You left the room.'); };
  $('next').onclick = () => send({type:'trivia_next'});
  $('reveal').onclick = () => send({type:'trivia_reveal'});
  if (params.has('code')) $('code').value = params.get('code');
  $('host').classList.toggle('hidden', !window.CinemaLocalParty);
  setInterval(updateClock, 250);
if(new URLSearchParams(location.search).get('party')==='1'&&parent!==window){
   document.body.classList.add('shared-party-game');
   const style=document.createElement('style');style.textContent=".shared-party-game main>a[href=\"party-modes.html\"],.shared-party-game #setup,.shared-party-game #leave,.shared-party-game #tvLink,.shared-party-game #qrSection,.shared-party-game #partyJoinDetails,.shared-party-game main>h1,.shared-party-game main>p.muted{display:none!important}.shared-party-game main{padding:4px!important}.shared-party-game #status{margin:4px 0}.shared-party-game #joinInfo{display:none!important}";document.head.appendChild(style);
   let initialized=false;
   const frameParams=new URLSearchParams(location.search);
   const frameRound=Number(frameParams.get('round')),frameAttempt=Number(frameParams.get('attempt'));
   window.addEventListener('message',event=>{
     if(event.source===parent&&event.data?.type==='cinema_host_do'&&partyContext?.host&&event.data.round===frameRound&&event.data.attempt===frameAttempt&&(location.protocol==='file:'||event.origin===location.origin)){const id=event.data.id;if(['next','reveal'].includes(id)&&!$(id).disabled)$(id).click();return;}
     if(event.source!==parent||initialized||!event.data||event.data.type!=='cinema_party_init'||event.data.round!==frameRound||event.data.attempt!==frameAttempt)return;
     if(location.protocol!=='file:'&&event.origin!==location.origin)return;
     initialized=true;partyContext=event.data;
     if(partyContext.host){$('seconds').value=partyContext.settings.seconds;$('difficulty').value=partyContext.settings.difficulty;$('industry').value=partyContext.settings.triviaIndustry;$('host').click();}
     else{roomCode=partyContext.code;playerName=partyContext.name;host=false;connect(partyContext.address||location.hostname,joinRequest());}
   });
   parent.postMessage({type:'cinema_party_ready',round:frameRound,attempt:frameAttempt},location.protocol==='file:'?'*':location.origin);
 }

})();
