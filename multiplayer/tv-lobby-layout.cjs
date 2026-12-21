// Geometry smoke test using the real TV styles and lobby markup in headless Chrome.
const assert = require('node:assert/strict');
const {execFileSync} = require('node:child_process');
const {readFileSync, writeFileSync, mkdtempSync, rmSync} = require('node:fs');
const {tmpdir} = require('node:os');
const {join,dirname,resolve} = require('node:path');
const {pathToFileURL} = require('node:url');
const assets = join(__dirname, '../app/src/main/assets');
const page = readFileSync(join(assets, 'tv.html'), 'utf8');
const styles = [...page.matchAll(/<link rel="stylesheet" href="([^"]+)"[^>]*>/g)].map(m => {
  const path = join(assets,m[1]);
  const css = readFileSync(path,'utf8').replace(/url\("(\.\.[^"]+)"\)/g,(_,relative)=>'url("'+pathToFileURL(resolve(dirname(path),relative)).href+'")');
  return '<style>'+css+'</style>';
}).join('\n');
const lobby = page.match(/<section id="tvLobby"[\s\S]*?<\/section>/)[0].replace('note hidden', 'note').replace('id="partyGames" class="hidden"','id="partyGames"');
const temp = mkdtempSync(join(tmpdir(), 'tv-lobby-'));
try {
  const file = join(temp,'lobby.html');
  writeFileSync(file, '<!doctype html><meta charset="utf-8">' + styles +
    '<body class="tv-waiting"><main><section id="display"><div class="header"><strong>CINEMA TYCOON</strong><span class="tag">PARTY 842612</span><span class="tag">0 PLAYERS</span></div><div id="stage" class="stage">CHOOSE A GAME ON THE ORGANIZER PHONE</div>' + lobby +
    '</section></main><script>document.getElementById("lobbyRoomCode").textContent="842612";document.getElementById("lobbyPlayers").textContent="0 players joined · Scan once to play all games";document.getElementById("tvJoinUrl").textContent="http://192.168.12.39:8080/party-modes.html?code=842612";var qr=document.getElementById("tvQR");qr.src="data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22210%22 height=%22210%22%3E%3C/svg%3E";qr.onload=function(){var r=qr.getBoundingClientRect(),c=document.getElementById("lobbyRoomCode").getBoundingClientRect();var portrait=innerWidth<=innerHeight;var ok=r.width>=(portrait?innerWidth*.55:innerHeight*.40)&&Math.abs(r.width-r.height)<2&&r.right<=innerWidth&&r.bottom<=innerHeight&&c.right<=innerWidth&&c.bottom<=innerHeight&&document.documentElement.scrollWidth<=innerWidth;document.body.setAttribute("data-layout",ok?"pass":"fail");document.body.setAttribute("data-dimensions",[innerWidth,innerHeight,r.width,r.height,r.bottom,c.right].join(","));};</script>');
  for (const [width,height] of [[1280,720],[1920,1080],[3840,2160],[500,900]]) {
    const html = execFileSync(process.env.CHROME_BIN || 'google-chrome', ['--headless','--no-sandbox','--disable-dev-shm-usage','--hide-scrollbars','--no-first-run','--disable-background-networking','--user-data-dir='+join(temp,'profile'),'--window-size='+width+','+height,'--dump-dom','file://'+file], {encoding:'utf8',timeout:30000,stdio:['ignore','pipe','ignore']});
    const dimensions = html.match(/data-dimensions="([^"]+)"/);
    assert.match(html,/data-layout="pass"/,width+'x'+height+' QR geometry: '+(dimensions && dimensions[1]));
    console.log('Lobby layout passed:',width+'x'+height,dimensions[1]);
  }
} finally {rmSync(temp,{recursive:true,force:true});}
