/* The movie poster of a finished mystery. Everything is drawn here, so the picture can be shared and nothing comes from a real film. */
(() => {
  'use strict';
  const W = 1080, H = 1620, serif = 'Georgia, "Noto Serif", serif', sans = 'system-ui, sans-serif';
  function draw(view) {
    const canvas = document.createElement('canvas'), c = canvas.getContext('2d'), r = view.result, won = r.winner === 'guests'; canvas.width = W; canvas.height = H;
    const who = id => view.players.filter(p => p.id === id)[0] || { name: '', badge: { symbol: '' } };
    /** Writes text in the middle, smaller if it is too wide, on at most `lines` lines. Returns where the next text can start. */
    function write(text, y, size, style, color, lines = 1, width = W - 120) {
      let rows; for (;; size -= 2) {
        c.font = style.replace('$', size + 'px'); rows = ['']; for (const word of text.split(' ')) { const last = rows[rows.length - 1], next = last ? last + ' ' + word : word; if (c.measureText(next).width > width && last) rows.push(word); else rows[rows.length - 1] = next; }
        if (size <= 20 || rows.length <= lines && rows.every(row => c.measureText(row).width <= width)) break;
      }
      c.fillStyle = color; c.textAlign = 'center'; c.textBaseline = 'top'; rows.forEach((row, i) => c.fillText(row, W / 2, y + i * size * 1.2)); return y + rows.length * size * 1.2;
    }
    const glow = (x, y, from, to, inner, outer) => { const g = c.createRadialGradient(x, y, from, x, y, to); g.addColorStop(0, inner); g.addColorStop(1, outer); return g; };
    const looks = { 'missing-hour': ['#1d3b5c', '#3f7fa0'], 'three-faces': ['#5c1d58', '#c2457a'], 'last-witness': ['#23413a', '#6f9a5a'], 'sealed-shrine': ['#5a3a12', '#d59a35'], 'seventh-case': ['#2b2f3f', '#7a7f95'], 'palace-oath': ['#5c1420', '#c23a2f'], 'tomorrows-broadcast': ['#123f4a', '#2fa7a0'], 'forgotten-night': ['#3b2a5c', '#e28a6a'], 'empty-studio': ['#4a2f14', '#e0b03a'] }, look = looks[view.story && view.story.id];
    const sky = c.createLinearGradient(0, 0, 0, H); [[0, '#12082e'], [.42, look ? look[0] : won ? '#7a2b4d' : '#2c1560'], [.6, look ? look[1] : won ? '#d9743a' : '#4a1f3f'], [1, '#0b0518']].forEach(([at, color]) => sky.addColorStop(at, color)); c.fillStyle = sky; c.fillRect(0, 0, W, H);
    c.fillStyle = '#fff'; for (let i = 0; i < 90; i++) { const x = Math.abs(Math.sin(i * 12.9898) * 43758.5453) % 1 * W, y = Math.abs(Math.sin(i * 78.233) * 12543.123) % 1 * 620; c.globalAlpha = .25 + i % 5 * .12; c.fillRect(x, y, 2 + i % 3, 2 + i % 3); } c.globalAlpha = 1;
    // The palace: towers with domes, and lit windows.
    c.fillStyle = '#160a2a'; c.fillRect(0, 900, W, 260);
    for (const [x, top, wide] of [[90, 760, 120], [270, 820, 100], [810, 820, 100], [990, 760, 120]]) { c.fillRect(x - wide / 2, top, wide, 330); c.beginPath(); c.moveTo(x - wide / 2 - 8, top); c.quadraticCurveTo(x - wide / 2, top - wide * .75, x, top - wide); c.quadraticCurveTo(x + wide / 2, top - wide * .75, x + wide / 2 + 8, top); c.fill(); c.fillRect(x - 3, top - wide - 34, 6, 40); }
    c.fillStyle = '#ffc65a'; for (const x of [90, 270, 810, 990]) for (const y of [880, 960]) { c.beginPath(); c.arc(x, y, 14, Math.PI, 0); c.rect(x - 14, y, 28, 30); c.fill(); }
    // The mirror, with the spirit in it.
    const mx = W / 2, my = 800, ghost = r.villains.map(who); c.fillStyle = glow(mx, my, 60, 430, won ? '#ffd98acc' : '#b07bffcc', '#0000'); c.fillRect(mx - 430, my - 430, 860, 860);
    c.beginPath(); c.ellipse(mx, my, 200, 275, 0, 0, Math.PI * 2); c.fillStyle = '#1b0f38'; c.fill(); c.lineWidth = 26; c.strokeStyle = '#e8ae43'; c.stroke(); c.lineWidth = 5; c.strokeStyle = '#fff0bd'; c.stroke();
    c.textAlign = 'center'; c.textBaseline = 'middle'; c.fillStyle = '#fff'; c.font = '170px ' + sans; c.fillText(view.words.face, mx, my - 60); c.font = '64px ' + sans; c.fillText(ghost.slice(0, 5).map(p => p.badge.symbol).join(' '), mx, my + 90); write(ghost.map(p => p.name).join(' & '), my + 140, ghost.length > 2 ? 32 : 46, '800 $ ' + sans, '#ffe3a1', 3, 270);
    const shade = c.createLinearGradient(0, 1040, 0, 1140); shade.addColorStop(0, '#0b051800'); shade.addColorStop(1, '#0b0518'); c.fillStyle = shade; c.fillRect(0, 1040, W, H - 1040);
    write('A CINEMA MYSTERY', 60, 34, '700 $ ' + sans, '#ffd98a'); write(view.story ? view.story.title : '', 108, 128, '900 $ ' + serif, '#ffe9b0'); write(view.scene.title, 262, 50, 'italic 700 $ ' + serif, '#fff');
    write(won ? view.words.caught : view.words.win, 345, 88, '900 $ ' + serif, won ? '#ffd95e' : '#d9b8ff');
    let y = 1110; if (r.line) y = write('“' + r.line.say + '”', y, 46, 'italic 800 $ ' + serif, '#fff', 2) + 14;
    y = write('STARRING', y, 26, '700 $ ' + sans, '#ffd98a') + 4; y = write(view.players.map(p => p.name).join('  ·  '), y, 40, '800 $ ' + sans, '#fff', 3) + 18;
    for (const a of (r.awards || []).slice(0, 4)) y = write(a.icon + ' ' + a.title + ': ' + who(a.id).name, y, 34, '700 $ ' + sans, '#ffe3a1') + 6;
    write('Played on Cinema Tycoon', H - 62, 32, '800 $ ' + sans, '#fff4dc');
    return canvas.toDataURL('image/jpeg', .9);
  }
  /** Opens the phone's share list. False means the player has to save the picture by hand. */
  async function share(picture, title) {
    try {
      const native = window.CinemaLocalParty; if (native && native.sharePoster) { native.sharePoster(picture.split(',')[1], title); return true; }
      const bytes = Uint8Array.from(atob(picture.split(',')[1]), x => x.charCodeAt(0)), file = new File([bytes], 'cinema-mystery.jpg', { type: 'image/jpeg' });
      if (navigator.canShare && navigator.canShare({ files: [file] })) { await navigator.share({ files: [file], text: 'Our Cinema Mystery!' }); return true; }
    } catch (e) { return e && e.name === 'AbortError'; }
    return false;
  }
  window.CinemaMysteryPoster = Object.freeze({ draw, share });
})();
