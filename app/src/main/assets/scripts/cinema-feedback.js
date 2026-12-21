/* Short procedural effects shared by the bundled games. */
(() => {
  'use strict';

  const storageKey = 'cinema-game-feedback-v1';
  const preferences = {sound: false, haptics: false, motion: true};
  try {
    const saved = JSON.parse(localStorage.getItem(storageKey));
    for (const key of Object.keys(preferences)) {
      if (saved && typeof saved[key] === 'boolean') preferences[key] = saved[key];
    }
  } catch (_) {}

  const systemMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  const reducedMotion = () => !preferences.motion || systemMotion.matches;
  const syncMotion = () => document.documentElement.toggleAttribute('data-cinema-reduced-motion', reducedMotion());
  syncMotion();
  if (systemMotion.addEventListener) systemMotion.addEventListener('change', syncMotion);

  const captions = {sound: 'Feedback sounds', haptics: 'Haptic feedback', motion: 'Motion effects'};
  const slot = document.querySelector('[data-feedback-settings]');
  if (slot) {
    const settings = document.createElement('details');
    settings.className = 'cinema-feedback-settings';
    const summary = document.createElement('summary');
    summary.textContent = 'Game feedback';
    settings.append(summary);
    for (const key of Object.keys(preferences)) {
      if (key === 'haptics' && !navigator.vibrate) continue;
      const label = document.createElement('label');
      const toggle = document.createElement('input');
      toggle.type = 'checkbox';
      toggle.checked = preferences[key];
      toggle.addEventListener('change', () => {
        preferences[key] = toggle.checked;
        if (key === 'motion') syncMotion();
        if (key === 'sound' && toggle.checked) play([523]);
        try { localStorage.setItem(storageKey, JSON.stringify(preferences)); } catch (_) {}
      });
      label.append(toggle, document.createTextNode(captions[key]));
      settings.append(label);
    }
    slot.append(settings);
  }

  let audio;
  function play(notes) {
    if (!preferences.sound || document.hidden) return;
    try {
      const Context = window.AudioContext || window.webkitAudioContext;
      if (!Context) return;
      if (!audio) audio = new Context();
      audio.resume().catch(() => {});
      const start = audio.currentTime;
      notes.forEach((frequency, index) => {
        const oscillator = audio.createOscillator();
        const envelope = audio.createGain();
        const time = start + index * .075;
        oscillator.type = 'triangle';
        oscillator.frequency.value = frequency;
        envelope.gain.setValueAtTime(.045, time);
        envelope.gain.exponentialRampToValueAtTime(.001, time + .14);
        oscillator.connect(envelope);
        envelope.connect(audio.destination);
        oscillator.onended = () => { oscillator.disconnect(); envelope.disconnect(); };
        oscillator.start(time);
        oscillator.stop(time + .15);
      });
    } catch (_) {}
  }

  const notes = {correct: [440, 587], incorrect: [370, 294], victory: [392, 494, 587], bid: [494, 660], reveal: [330, 440]};
  const feedbackTimers = new WeakMap();
  function show(element, kind) {
    if (!element || !Object.prototype.hasOwnProperty.call(notes, kind) || document.hidden) return;
    clearTimeout(feedbackTimers.get(element));
    element.dataset.cinemaFeedback = kind;
    element.classList.toggle('cinema-feedback-motion', !reducedMotion());
    feedbackTimers.set(element, setTimeout(() => {
      delete element.dataset.cinemaFeedback;
      element.classList.remove('cinema-feedback-motion');
    }, 650));
    play(notes[kind]);
    if (preferences.haptics && navigator.vibrate) navigator.vibrate(kind === 'victory' ? 35 : 12);
  }

  window.CinemaFeedback = Object.freeze({show, reducedMotion});
})();
