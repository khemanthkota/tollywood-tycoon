// Full party check: one host, two guests and a TV play Trivia, Codewords and Auction against the real server.
// 1. PARTY_SERVER_SECONDS=600 ./gradlew :app:testDebugUnitTest --tests '*PartyServerForBrowserTest' --rerun   (leave running)
// 2. npm install --no-save puppeteer-core && CHROME_PATH=/usr/bin/google-chrome node scripts/party-browser-e2e.cjs
const assert=require('node:assert/strict');const path=require('node:path');
const p=require('puppeteer-core');const R=path.resolve(__dirname,'../app/src/main/assets')+'/';
const S=ms=>new Promise(r=>setTimeout(r,ms));const errs=[];
const wait=async(f,fn,l,...a)=>{for(let i=0;i<60;i++){try{if(await f.evaluate(fn,...a))return true}catch(e){}await S(150)}throw Error('Timed out waiting for: '+l)};
const fr=async(pg,id)=>{for(let i=0;i<40;i++){const h=await pg.$('#'+id);const f=h&&await h.contentFrame();if(f&&f.url().includes('party=1'))return f;await S(150)}};
(async()=>{const br=await p.launch({executablePath:process.env.CHROME_PATH||'/usr/bin/google-chrome',args:['--no-sandbox','--allow-file-access-from-files']});
const mk=async(n)=>{const c=await br.createBrowserContext();const g=await c.newPage();await g.setViewport({width:390,height:844});g.on('pageerror',e=>errs.push(n+': '+e.message));g.on('dialog',d=>{errs.push(n+' dialog '+d.message());d.accept()});return g};
const host=await mk('host');await host.evaluateOnNewDocument(()=>{window.CinemaLocalParty={start:()=>'127.0.0.1',address:()=>'127.0.0.1',networkDiagnostics:()=>JSON.stringify({addresses:['127.0.0.1'],hotspotAddresses:['127.0.0.1'],running:true}),qr:()=>'data:image/gif;base64,R0lGODlhAQABAAAAACw=',discoverTvs:()=>'{"devices":[]}',setPartyActive(){},openHotspotSettings(){},copyPartyLink(){}}});
await host.goto('file://'+R+'party-modes.html');await host.select('#networkMode','hotspot');await host.evaluate(()=>{hostPlayerName.value='Hemanth';document.querySelector('#create').click()});
await wait(host,()=>/^\d{6}$/.test(partyCode.textContent),'party');const code=await host.$eval('#partyCode',e=>e.textContent);console.log('hotspot party created',!!code,'wifi QR step shown',await host.evaluate(()=>!hotspotInvite.hidden));
const gs=[];for(const n of ['Ravi','Sita']){const g=await mk(n);await g.goto('http://127.0.0.1:8080/party-modes.html?code='+code);await g.evaluate(n=>{document.querySelector('#name').value=n;document.querySelector('#join').click()},n);await wait(g,()=>/Party connected/.test(document.querySelector('#status').textContent),n);gs.push(g)}
// Every phone can open Help, also guests in a browser, and only once per screen.
for(const g of [host,...gs]){assert.equal(await g.evaluate(()=>document.querySelectorAll('#cinemaHelpButton').length),1);await g.evaluate(()=>cinemaHelpButton.click());await g.type('#cinemaHelpSearch','captain');assert.match(await g.$eval('#cinemaHelpSheet summary',e=>e.textContent),/captain/i);await g.evaluate(()=>cinemaHelpClose.click());assert.equal(await g.$eval('#cinemaHelpSheet',e=>e.open),false)}console.log('help opens on host and guest phones');
const tv=await mk('tv');await tv.setViewport({width:1280,height:720});await tv.goto('http://127.0.0.1:8080/tv.html?mode=party&code='+code);await S(1500);
console.log('members',await host.$eval('#members',e=>e.textContent),'| tv',await host.evaluate(()=>tvStatus.textContent),'|',(await tv.evaluate(()=>document.body.innerText)).replace(/\s+/g,' ').slice(0,160));
const sw=async g=>host.evaluate(g=>document.querySelector('[data-game='+g+']').click(),g);
// TRIVIA
await sw('trivia');let h=await fr(host,'frame'),me=await fr(host,'playerFrame');const pf=[me];for(const g of gs)pf.push(await fr(g,'frame'));
for(const f of pf)await wait(f,()=>/Connected/.test(document.querySelector('#status').textContent),'trivia join');
for(let q=0;q<10;q++){await h.evaluate(()=>document.querySelector('#next').click());for(const f of pf)await wait(f,q=>document.querySelector('#progress').textContent.startsWith('Question '+(q+1)),'q'+q,q);
 for(const f of pf)await f.evaluate(()=>document.querySelectorAll('#answers button')[0].click());await wait(h,()=>/3 answered/.test(document.querySelector('#progress').textContent),'answered');
 if(q==4){await gs[0].reload();pf[1]=await fr(gs[0],'frame');await wait(pf[1],()=>/Question 5/.test(document.querySelector('#progress').textContent),'refresh rejoin');console.log('phone refresh mid-round rejoined')}
 await h.evaluate(()=>document.querySelector('#reveal').click());await wait(h,()=>!document.querySelector('#next').disabled,'reveal')}
await h.evaluate(()=>document.querySelector('#next').click());await wait(h,()=>/complete/.test(document.querySelector('#progress').textContent),'fin');console.log('TRIVIA',await h.$eval('#scores',e=>e.innerText.replace(/\n/g,' | ')));
// CODEWORDS
await sw('codewords');await S(1500);h=await fr(host,'frame');const cp=[await fr(host,'playerFrame'),await fr(gs[0],'frame'),await fr(gs[1],'frame')];for(const f of cp)await wait(f,()=>/YOUR ROLE/.test(document.querySelector('#myRole').textContent),'role');
const roles=[];for(const f of cp)roles.push(await f.evaluate(()=>[document.querySelector('#myRole').textContent,document.querySelectorAll('.tile.secret').length]));console.log('CODEWORDS roles',JSON.stringify(roles),'host secret',await h.evaluate(()=>document.querySelectorAll('.tile.secret').length),'tv leaks',(await tv.evaluate(()=>/assassin/i.test(document.body.innerText))));
assert.equal(await h.evaluate(()=>document.querySelectorAll('.tile.secret').length),0,'host sees no secret colors');
const cap=cp[roles.findIndex(r=>/RED CAPTAIN/.test(r[0]))];await cap.evaluate(()=>{clueWord.value='Epic';clueCount.value='2';sendClue.click()});await wait(h,()=>/Epic/.test(clueDisplay.textContent),'clue');
let win='';for(let i=0;i<40&&!win;i++){win=await h.evaluate(()=>{if(/Winner/.test(turn.textContent))return turn.textContent;const b=[...document.querySelectorAll('.tile')].find(b=>!b.disabled);b&&b.click();return ''});await S(120)}assert.match(win,/Winner/);console.log('CODEWORDS end',win);
// AUCTION
await sw('bid');await S(1500);h=await fr(host,'frame');const bp=[await fr(host,'playerFrame'),await fr(gs[0],'frame'),await fr(gs[1],'frame')];for(const f of bp)await wait(f,()=>!document.querySelector('#room').classList.contains('hide'),'bid join');
await wait(h,()=>!document.querySelector('#startGame').disabled,'start');await S(500);await h.evaluate(()=>document.querySelector('#startGame').click());await S(500);
// Same rules as the one-phone auction: a surprise star, three calls on the phones and the TV, and a pass before any bid.
const T=(f,id)=>f.evaluate(id=>document.getElementById(id).textContent,id);
await h.evaluate(()=>nextStar.click());await wait(h,()=>document.querySelector('#room').dataset.lot==='live','surprise star');
const star=await T(h,'partyCelebrity');for(const f of [...bp,tv])await wait(f,n=>(document.querySelector('#partyCelebrity')||document.querySelector('#celebrity')).textContent===n,'same star everywhere',star);
assert.equal(await T(h,'close'),'Pass — no sale');assert.match(await T(tv,'clockWords'),/Going once/);assert.equal(await T(tv,'revealed'),'REVEALED 1 / 27');
assert.equal(await tv.evaluate(()=>!!document.querySelector('.floor-cover.spotlight')),true,'TV spotlight');
await h.evaluate(()=>pause.click());await wait(tv,()=>/Paused/.test(clockWords.textContent),'paused on TV');assert.equal(await bp[1].evaluate(()=>bid.disabled),true);await h.evaluate(()=>pause.click());await wait(bp[1],()=>!bid.disabled,'resumed');
await h.evaluate(()=>document.querySelector('#close').click());await wait(h,()=>document.querySelector('#room').dataset.lot==='waiting','passed');assert.match(await T(tv,'films'),/went unsold/);console.log('AUCTION surprise, pause and pass work');
// The organizer who also plays reveals the next star from the Play view.
await wait(host,()=>!hostQuick.hidden&&/Next surprise/.test(hostQuick.textContent),'quick button');await host.evaluate(()=>hostQuick.click());await wait(h,()=>document.querySelector('#room').dataset.lot==='live','quick reveal');await h.evaluate(()=>document.querySelector('#close').click());await wait(h,()=>!document.querySelector('#reveal').disabled,'second pass');
for(const kind of ['director','actor','actress'])for(let w=0;w<3;w++){if(kind==='actress'&&w===2)continue; // Sita misses out and cannot make a movie
 await h.evaluate((k,n)=>{kind.value=k;celebrity.value=n;document.querySelector('#reveal').click()},kind,{director:['S. S. Rajamouli','Teja','Maruthi'],actor:['Prabhas','Ashok Galla','Nani'],actress:['Anushka Shetty','Sakshi Vaidya','Eesha Rebba']}[kind][w]);await wait(bp[w],()=>!document.querySelector('#bid').disabled,'bid '+kind+w);await bp[w].evaluate(()=>document.querySelector('#bid').click());await wait(h,()=>/Highest/.test(document.querySelector('#high').textContent),'high');
 await h.evaluate(()=>document.querySelector('#close').click());await wait(h,()=>!document.querySelector('#reveal').disabled,'closed')}
await h.evaluate(()=>document.querySelector('#movies').click());for(const f of bp.slice(0,2)){await wait(f,()=>document.querySelectorAll('.movieCheck').length==3,'form');await f.evaluate(()=>{document.querySelectorAll('.movieCheck').forEach(c=>c.checked=true);movieTitle.value='Film';document.querySelector('#submit').click()})}await S(600);
await wait(bp[2],()=>/did not win an actress/.test(document.querySelector('#movieProblem').textContent),'reason shown to the player without a movie');
await h.evaluate(()=>document.querySelector('#results').click());await S(600);
assert.match(await h.$eval('#history',e=>e.innerText),/^#1 Hemanth[\s\S]*#2 Ravi[\s\S]*Sita · No movie/);assert.equal(await T(h,'winnerName'),'Hemanth');assert.match(await T(tv,'celebrity'),/Hemanth wins/);
console.log('AUCTION',await h.$eval('#history',e=>e.innerText.replace(/\n+/g,' | ')));
// leave and rejoin lobby
await sw('lobby');await S(800);console.log('history',await host.$eval('#results',e=>e.textContent));
await host.reload();await wait(host,()=>/Party connected/.test(document.querySelector('#status').textContent),'host reload');await wait(host,c=>partyCode.textContent===c,'party kept after host reload',code);console.log('host reload keeps party');
await host.evaluate(()=>document.querySelector('#end').click());await S(600);console.log('guest after end:',await gs[0].$eval('#status',e=>e.textContent));
assert.ok(errs.some(e=>/No movie yet from Sita/.test(e)),'host is asked before closing without a movie');
const bad=errs.filter(e=>!/dialog End|No movie yet from Sita|Finish the auction now/.test(e));assert.deepEqual(bad,[]);console.log('PASS');await br.close()})().catch(e=>{console.log('FAIL',e);console.log(errs);process.exit(1)})
