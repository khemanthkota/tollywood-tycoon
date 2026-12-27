'use strict';

const $ = id => document.getElementById(id);
const params = new URLSearchParams(location.search);
const native = window.CinemaOnlineTrivia;
const roomCode = (params.get('room') || '').toUpperCase();
const host = !roomCode && (!!native || params.get('host') === '1');
const storageKey = host ? 'cinema-online-trivia-host' : 'cinema-online-trivia-seat-' + roomCode;
let session;
try { session = JSON.parse(localStorage.getItem(storageKey)); } catch (_) {}
let state;
let busy = false;
let timer;
let shownQuestion = '';
let shownPlayers = '';

$('back').hidden = !native;
$('server-row').hidden = !(host && native);
$('name-row').hidden = host;
$('forget').hidden = !session;
$('connect').textContent = session ? 'Reconnect' : host ? 'Create room' : 'Join room';
$('invite').hidden = !host;
$('host-controls').hidden = !host;
if (session && native) $('server').value = session.origin;
if (!host && !/^[A-F0-9]{8}$/.test(roomCode)) {
  $('setup').hidden = true;
  $('status').textContent = 'Open the invitation link from your host.';
}

function saveSession(value) {
  session = value;
  try {
    if (value) localStorage.setItem(storageKey, JSON.stringify(value));
    else localStorage.removeItem(storageKey);
  } catch (_) { /* This page can still play if browser storage is disabled. */ }
  $('forget').hidden = !value;
}

async function request(origin, path, token, fields) {
  const body = JSON.stringify(fields);
  let data;
  if (native) {
    // Let the busy state paint before invoking the bundled page's Android bridge.
    await new Promise(resolve => setTimeout(resolve, 0));
    data = JSON.parse(native.post(origin, path, token || '', body));
  } else {
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers.Authorization = 'Bearer ' + token;
    const response = await fetch(origin + path, { method: 'POST', headers, body,
      redirect: 'error', cache: 'no-store', signal: AbortSignal.timeout(6000) });
    data = await response.json();
    data.httpStatus = response.status;
  }
  if (data.error) {
    const error = new Error(data.error);
    error.status = data.httpStatus;
    throw error;
  }
  return data;
}

function render(next) {
  state = next;
  $('setup').hidden = true;
  $('room').hidden = false;
  $('room-title').textContent = 'Room ' + next.code;
  $('count').textContent = '(' + next.players.length + '/20)';
  const playerKey = JSON.stringify(next.players) + next.phase;
  if (playerKey !== shownPlayers) {
    shownPlayers = playerKey;
    $('players').replaceChildren(...next.players.map(player => {
      const li = document.createElement('li');
      li.textContent = player.name + ' · ' + (next.phase === 'lobby'
        ? (player.ready ? 'Ready' : 'Getting ready') : player.score + ' points' + (player.answered ? ' · answered' : ''));
      return li;
    }));
  }
  const lobby = next.phase === 'lobby', complete = next.phase === 'finished';
  const questionOpen = next.phase === 'question', revealed = next.phase === 'revealed';
  const ended = next.phase === 'ended';
  $('settings').hidden = !(lobby || complete);
  $('start').hidden = !(lobby || complete);
  $('start').disabled = !next.players.length || (lobby && next.players.some(player => !player.ready));
  $('start').textContent = complete ? 'Start another round' : 'Start round';
  $('reveal').hidden = !questionOpen;
  $('advance').hidden = !revealed;
  $('end').hidden = ended;
  $('ready').hidden = host || !lobby;
  $('ready').textContent = next.me?.ready ? 'Not ready' : 'Ready';
  $('round-status').textContent = ended ? 'The host ended this room.'
    : !next.hostOnline ? 'Host disconnected. Waiting for them to return.'
    : lobby ? 'Ask everyone to tap Ready.'
    : complete ? 'Final scores'
    : 'Question ' + (next.index + 1) + ' of ' + next.total +
      (questionOpen ? ' · ' + Math.ceil(next.remainingMs / 1000) + 's' : ' · Answer revealed');
  const question = complete ? null : next.question;
  $('question').hidden = !question;
  $('question').textContent = question?.prompt || '';
  const questionKey = JSON.stringify(question) + next.index + next.paused + next.me?.answered + next.phase + (next.remainingMs > 0);
  if (questionKey !== shownQuestion) {
    shownQuestion = questionKey;
    $('answers').replaceChildren(...(question?.options || []).map((option, index) => {
      const button = document.createElement('button');
      button.type = 'button';
      button.disabled = host || !questionOpen || next.paused || next.remainingMs <= 0 || !!next.me?.answered;
      button.textContent = question.correct === index ? option + ' ✓ Correct' : option;
      button.classList.toggle('correct', question.correct === index);
      button.onclick = () => action('answer', { answer: index, index: next.index });
      return button;
    }));
  }
}

function setInvite() {
  if (!host) return;
  const url = new URL('/', session.origin);
  url.searchParams.set('room', session.code);
  if ($('invite-link').value === url.href) return;
  $('invite-link').value = url.href; // Never include the host token.
  const qr = window.CinemaLocalParty?.qr(url.href);
  $('invite-qr').hidden = !qr;
  if (qr) $('invite-qr').src = qr;
}

function schedule() {
  clearTimeout(timer);
  if (session && !document.hidden && !$('room').hidden && state?.phase !== 'ended') {
    timer = setTimeout(() => action('state'), 1500);
  }
}

async function action(actionName, fields = {}) {
  if (busy || !session) return;
  busy = true;
  clearTimeout(timer);
  try {
    const data = await request(session.origin, '/api/rooms/' + session.code, session.token, { action: actionName, ...fields });
    if (actionName !== 'state' || $('status').dataset.network) $('status').textContent = '';
    delete $('status').dataset.network;
    setInvite();
    render(data.state);
  } catch (error) {
    $('status').textContent = error.message;
    if (actionName === 'state') $('status').dataset.network = 'true';
    if (error.status === 404 || error.status === 410) {
      $('room').hidden = true;
      $('setup').hidden = false;
    }
  } finally {
    busy = false;
    schedule();
  }
}

$('setup').onsubmit = async event => {
  event.preventDefault();
  if (busy) return;
  if (session) { await action('state'); return; }
  busy = true;
  $('connect').disabled = true;
  try {
    const origin = native ? new URL($('server').value).origin : location.origin;
    const data = host ? await request(origin, '/api/rooms', '', {})
      : await request(origin, '/api/rooms/' + roomCode, '', { action: 'join', name: $('name').value });
    saveSession({ origin, code: host ? data.code : roomCode, token: data.token });
    setInvite();
    if (data.state) render(data.state);
    $('status').textContent = '';
  } catch (error) {
    $('status').textContent = error.message;
  } finally {
    busy = false;
    $('connect').disabled = false;
    if (session) await action('state');
  }
};

$('start').onclick = () => action('start', { industry: $('industry').value,
  difficulty: $('difficulty').value, seconds: Number($('seconds').value) });
$('reveal').onclick = () => action('reveal', { index: state.index });
$('advance').onclick = () => action('advance', { index: state.index });
$('ready').onclick = () => action('ready', { ready: !state.me.ready });
$('end').onclick = () => { if (confirm('End the room for everyone?')) action('end'); };
$('leave').onclick = () => {
  $('room').hidden = true;
  $('setup').hidden = false;
  $('connect').textContent = 'Reconnect';
  clearTimeout(timer);
  if (state?.phase === 'ended') $('forget').click();
};
$('forget').onclick = () => {
  saveSession(null);
  $('connect').textContent = host ? 'Create room' : 'Join room';
};
$('copy').onclick = async () => {
  try { await navigator.clipboard.writeText($('invite-link').value); $('status').textContent = 'Invite link copied.'; }
  catch (_) {
    $('invite-link').select();
    if (document.execCommand('copy')) $('status').textContent = 'Invite link copied.';
    else $('status').textContent = 'Copy the selected link or scan the QR code.';
  }
};
document.addEventListener('visibilitychange', () => {
  if (document.hidden) clearTimeout(timer);
  else if (!$('room').hidden) action('state');
});
if (session) action('state');
