// Online party in real browsers: the app's page as host, two guests in a browser and a TV, against the local Worker.
//   cd online-party && npm ci && npm run dev        (leave running)
//   npm install --no-save puppeteer-core && CHROME_PATH=/usr/bin/google-chrome node scripts/online-party-e2e.cjs [folder for screenshots]
const assert=require('node:assert/strict'),path=require('node:path'),p=require('puppeteer-core');
const ORIGIN=process.env.PARTY_ORIGIN||'http://127.0.0.1:8795',ASSETS='file://'+path.resolve(__dirname,'../app/src/main/assets')+'/',SHOTS=process.argv[2];
const sleep=ms=>new Promise(r=>setTimeout(r,ms)),problems=[];
const wait=async(f,fn,what,...a)=>{for(let i=0;i<100;i++){try{if(await f.evaluate(fn,...a))return;}catch(e){}await sleep(150);}throw Error('Timed out waiting for: '+what);};
const frame=async(page,id)=>{for(let i=0;i<60;i++){const h=await page.$('#'+id),f=h&&await h.contentFrame();if(f&&f.url().includes('party=1'))return f;await sleep(150);}throw Error('No game view '+id);};
(async()=>{
 const browser=await p.launch({executablePath:process.env.CHROME_PATH||'/usr/bin/google-chrome',args:['--no-sandbox','--allow-file-access-from-files']});
 const phone=async(name,width=360,height=740)=>{const c=await browser.createBrowserContext(),g=await c.newPage();await g.setViewport({width,height,deviceScaleFactor:2});g.on('pageerror',e=>problems.push(name+': '+e.message));g.on('dialog',d=>d.accept());return g;};
 const shot=async(g,name)=>{if(SHOTS)await g.screenshot({path:path.join(SHOTS,name+'.png')});};
 const fits=async(g,name)=>assert.ok(await g.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),name+' is wider than the phone');
 const bridge=(origin,test)=>`window.CinemaLocalParty={start:()=>{throw Error('Wi-Fi server must stay off')},address:()=>'',savedParty:()=>'',networkDiagnostics:()=>'{"addresses":[]}',qr:()=>'data:image/gif;base64,R0lGODlhAQABAAAAACw=',discoverTvs:()=>'{"devices":[]}',setPartyActive(){},openHotspotSettings(){},copyPartyLink(){},copyInvite(l){window.copied=l},shareInvite(l){window.shared=l},onlineOrigin:()=>${JSON.stringify(origin)},isTestBuild:()=>${test}}`;
 const app=async(origin,test)=>{const g=await phone('host');await g.evaluateOnNewDocument(bridge(origin,test));await g.goto(ASSETS+'party-modes.html?online=1');return g;};
 // A build without a server says so in plain words. Players never see an address field; test builds have one.
 const off=await app('',false);assert.equal(await off.evaluate(()=>!onlineOff.hidden&&hostSetup.hidden&&testServer.hidden&&join.hidden),true);await shot(off,'not-ready');
 const qa=await app('',true);await qa.evaluate(()=>{testServer.open=true;testOrigin.value='https://example.com';saveOrigin.click();});assert.match(await qa.$eval('#status',e=>e.textContent),/not a test server/);
 await qa.evaluate(o=>{testOrigin.value=o+'/party-modes.html ';saveOrigin.click();},ORIGIN);await wait(qa,()=>!document.querySelector('#hostSetup').hidden,'test server remembered');await off.close();await qa.close();
 // Host in the app
 const host=await app(ORIGIN,false);assert.equal(await host.evaluate(()=>testServer.hidden&&networkRow.hidden&&addressLabel.hidden&&standalone.hidden&&tvPage.hidden),true);await fits(host,'start');await shot(host,'start');
 await host.evaluate(()=>{hostPlayerName.value='Hemanth';create.click();});await wait(host,()=>/^\d{6}$/.test(partyCode.textContent),'party');const code=await host.$eval('#partyCode',e=>e.textContent),link=ORIGIN+'/'+code;
 assert.equal(await host.$eval('#joinLink',e=>e.textContent),link);await host.evaluate(()=>{shareJoin.click();copyJoin.click();});assert.deepEqual(await host.evaluate(()=>[shared,copied]),[link,link]);await fits(host,'party');await shot(host,'invite');
 // Guests open the short link and only type a name.
 const guests=[];for(const name of ['Ravi','Sita']){const g=await phone(name);await g.setViewport({width:360,height:588,deviceScaleFactor:2,isMobile:true,hasTouch:true});await g.goto(link);assert.equal(await g.evaluate(()=>codeRow.hidden&&!join.hidden&&hostSetup.hidden),true);await fits(g,'join');if(name==='Ravi')await shot(g,'guest-join');await g.evaluate(n=>{document.querySelector('#name').value=n;join.click();},name);await wait(g,()=>/Party connected/.test(document.querySelector('#status').textContent),name+' joins');guests.push(g);}
 const tv=await phone('tv',1280,720);await tv.goto(ORIGIN+'/tv');await shot(tv,'tv-code');assert.equal(await tv.evaluate(()=>document.querySelector('#mode').parentNode.classList.contains('hidden')),true);
 await tv.goto(ORIGIN+'/tv?code='+code);await wait(host,()=>/TV display connected/.test(tvStatus.textContent),'tv');await wait(tv,()=>/Ravi/.test(document.body.innerText)&&/Sita/.test(document.body.innerText),'names on TV');assert.ok(!/same Wi-Fi/i.test(await tv.evaluate(()=>document.body.innerText)));await shot(tv,'tv-lobby');
 const choose=game=>host.evaluate(g=>document.querySelector('[data-game='+g+']').click(),game),players=async()=>[await frame(host,'playerFrame'),await frame(guests[0],'frame'),await frame(guests[1],'frame')];
 // Trivia
 await choose('trivia');let desk=await frame(host,'frame'),all=await players();for(const f of all)await wait(f,()=>/Connected/.test(document.querySelector('#status').textContent),'trivia');
 // The industry is chosen on the game screen, before the round.
 assert.equal(await guests[0].evaluate(()=>settingsBar.hidden),true);const askedFor=await host.evaluate(()=>partyCode.textContent);await wait(host,()=>!settingsBar.hidden,'settings line');await host.evaluate(()=>settingsBar.click());assert.equal(await host.evaluate(()=>settingsSheet.querySelectorAll('h3').length),3,'only the settings of this game');await host.evaluate(()=>document.querySelector('[data-option="triviaIndustry:bollywood"]').click());await fits(host,'settings');await shot(host,'settings');await host.evaluate(()=>settingsDone.click());await sleep(500);
 await wait(host,()=>!settingsBar.hidden&&/Bollywood/.test(settingsBar.textContent)&&triviaIndustry.value==='bollywood','industry kept');desk=await frame(host,'frame');all=await players();await wait(desk,()=>document.querySelector('#industry').value==='bollywood'&&/Waiting to start/.test(document.querySelector('#progress').textContent),'new round with that industry');for(const f of all)await wait(f,()=>/Connected/.test(document.querySelector('#status').textContent)&&/Waiting to start/.test(document.querySelector('#progress').textContent),'everyone is back');await fits(host,'industry');await shot(host,'trivia-industry');assert.equal(askedFor,code);
 for(let q=0;q<10;q++){
  // The host never leaves the Play view: the next button is there, on top of the game.
  await wait(host,q=>!hostQuick.hidden&&hostQuick.offsetParent&&/Start round|Next question/.test(hostQuick.textContent),'start button for the playing host');if(!q){assert.match(await all[0].$eval('#question',e=>e.textContent),/Start round/);assert.match(await all[1].$eval('#question',e=>e.textContent),/Waiting for the host/);await shot(host,'trivia-host-start');}
  await host.evaluate(()=>hostQuick.click());for(const f of all)await wait(f,q=>document.querySelector('#progress').textContent.startsWith('Question '+(q+1)),'question '+(q+1),q);
  if(!q)await wait(host,()=>settingsBar.hidden,'industry is fixed during the round');
  if(q===1){
   // A phone browser with its bars: the page must not move, and all four answers must be visible.
   assert.equal(await guests[0].evaluate(()=>{scrollTo(0,9999);const moved=scrollY,rest=document.scrollingElement.scrollHeight-innerHeight;return moved+Math.max(0,rest);}),0,'the page around the game moves');
   assert.ok(await all[1].evaluate(()=>{const b=document.querySelectorAll('#answers button');return b.length===4&&b[3].getBoundingClientRect().bottom<=innerHeight;}),'four answers fit on a phone');
   await shot(guests[0],'trivia-guest');await shot(tv,'trivia-tv');}
  if(q===3){await guests[0].reload();all[1]=await frame(guests[0],'frame');await wait(all[1],()=>/Question 4/.test(document.querySelector('#progress').textContent),'back in the same question');}
  if(q===5){const [cdp]=[await guests[1].createCDPSession()];await cdp.send('Network.enable');await cdp.send('Network.emulateNetworkConditions',{offline:false,latency:900,downloadThroughput:15000,uploadThroughput:8000});}
  for(const f of all)await f.evaluate(()=>{const b=document.querySelectorAll('#answers button')[0];b.click();b.click();});await wait(desk,()=>/3 answered/.test(document.querySelector('#progress').textContent),'answers');
  await wait(host,()=>!hostQuick.hidden&&/Reveal/.test(hostQuick.textContent),'reveal button');await host.evaluate(()=>hostQuick.click());await wait(desk,()=>!document.querySelector('#next').disabled,'reveal');
 }
 await desk.evaluate(()=>document.querySelector('#next').click());await wait(desk,()=>/complete/.test(document.querySelector('#progress').textContent),'final scores');const scores=await desk.$eval('#scores',e=>e.innerText.replace(/\n/g,' | '));console.log('Trivia:',scores);
 assert.equal(await host.evaluate(()=>JSON.parse(localStorage.getItem('cinema-online-played')).length),10,'played questions are remembered');
 // Scanning the QR code twice: the second tab takes over, and the first one says so.
 const again=await guests[1].browserContext().newPage();await again.setViewport({width:360,height:588});await again.goto(link);await wait(again,()=>/Welcome back/.test(document.querySelector('#status').textContent),'seat offered in the second tab');await again.evaluate(()=>join.click());await wait(again,()=>/Party connected/.test(document.querySelector('#status').textContent),'second tab');await wait(guests[1],()=>/another tab/.test(document.querySelector('#status').textContent)&&!document.querySelector('#start').hidden,'first tab explains');
 assert.equal(await host.evaluate(()=>/3\/3 here/.test(document.querySelector('#people').textContent)),true);guests[1]=again;
 // Codewords
 await choose('codewords');desk=await frame(host,'frame');all=await players();for(const f of all)await wait(f,()=>/YOUR ROLE/.test(document.querySelector('#myRole').textContent),'role');
 const roles=[];for(const f of all)roles.push(await f.evaluate(()=>[document.querySelector('#myRole').textContent,document.querySelectorAll('.tile.secret').length]));assert.ok(roles.every(([r,n])=>/CAPTAIN/.test(r)===(n>0)),JSON.stringify(roles));assert.equal(await desk.evaluate(()=>document.querySelectorAll('.tile.secret').length),0);{const c=all.slice(1)[roles.slice(1).findIndex(r=>/CAPTAIN/.test(r[0]))],g=c&&guests[all.slice(1).indexOf(c)];if(c)assert.ok(await c.evaluate(()=>document.querySelector('#board').getBoundingClientRect().bottom<=innerHeight&&document.querySelector('#clueBox').getBoundingClientRect().top>=document.querySelector('#board').getBoundingClientRect().bottom),'a captain sees the whole board first');if(g)await shot(g,'codewords-captain');}await shot(guests[0],'codewords-guest');await shot(tv,'codewords-tv');
 await all[roles.findIndex(r=>/RED CAPTAIN/.test(r[0]))].evaluate(()=>{clueWord.value='Epic';clueCount.value='2';sendClue.click();});await wait(desk,()=>/Epic/.test(clueDisplay.textContent),'clue');
 let won='';for(let i=0;i<60&&!won;i++){won=await desk.evaluate(()=>{if(/Winner/.test(turn.textContent))return turn.textContent;const b=[...document.querySelectorAll('.tile')].find(b=>!b.disabled);if(b)b.click();return '';});await sleep(150);}assert.match(won,/Winner/);console.log('Codewords:',won);
 // Auction
 await choose('bid');desk=await frame(host,'frame');all=await players();for(const f of all)await wait(f,()=>!document.querySelector('#room').classList.contains('hide'),'auction');await wait(desk,()=>!document.querySelector('#startGame').disabled,'start');await sleep(500);await desk.evaluate(()=>startGame.click());await wait(desk,()=>document.querySelector('#room').dataset.lot==='waiting','auction started');
 await desk.evaluate(()=>nextStar.click());await wait(desk,()=>document.querySelector('#room').dataset.lot==='live','star');for(const f of all.slice(1))await wait(f,()=>{const b=document.querySelector('#bid');return !b.disabled&&!b.classList.contains('hide');},'bidding opens');
 await Promise.all(all.slice(1).map(f=>f.evaluate(()=>document.querySelector('#bid').click())));await wait(desk,()=>/Highest/.test(high.textContent),'bid');await sleep(600);await shot(guests[0],'auction-guest');await shot(tv,'auction-tv');
 await host.evaluate(()=>hostView.click());await sleep(300);await shot(host,'auction-host');await desk.evaluate(()=>document.querySelector('#close').click());await wait(desk,()=>document.querySelector('#room').dataset.lot==='sold','sold');await wait(tv,()=>/00K CC/.test(document.body.innerText),'sale on TV');console.log('Auction: sale shown everywhere');
 // The host's app closes and opens again.
 await host.evaluate(()=>sessionStorage.clear());await host.goto('about:blank');await host.goto(ASSETS+'party-modes.html?online=1');await wait(host,c=>!savedParty.hidden&&savedPartyInfo.textContent.includes(c),'party offered again',code);await shot(host,'resume');await host.evaluate(()=>resumeParty.click());await wait(host,()=>/Party connected/.test(document.querySelector('#status').textContent),'host returns');
 desk=await frame(host,'frame');await wait(desk,()=>/00K CC/.test(document.querySelector('#history').textContent+document.querySelector('#room').textContent),'auction kept');
 // Lock and remove
 await host.evaluate(()=>{partyMenu.click();safety.open=true;lockParty.click();});await wait(host,()=>/Locked/.test(lockParty.textContent),'locked');await host.evaluate(()=>safety.scrollIntoView());await shot(host,'safety');
 const late=await phone('late');await late.goto(link);await late.evaluate(()=>{document.querySelector('#name').value='Stranger';join.click();});await wait(late,()=>/locked this party/.test(document.querySelector('#status').textContent),'stranger refused');
 await host.evaluate(()=>[...document.querySelectorAll('#memberList button')].find(b=>/Sita/.test(b.textContent)).click());await wait(guests[1],()=>/removed you/.test(document.querySelector('#status').textContent)&&!document.querySelector('#start').hidden,'removed');
 // End
 await host.evaluate(()=>document.querySelector('#end').click());await wait(guests[0],()=>/Party ended/.test(document.querySelector('#status').textContent),'ended');await wait(host,()=>savedParty.hidden,'nothing to resume');
 // A browser can host too.
 const web=await phone('web host');await web.goto(ORIGIN+'/party-modes.html?host=1');await web.evaluate(()=>{hostPlayerName.value='Laptop';create.click();});await wait(web,()=>/^\d{6}$/.test(partyCode.textContent)&&qr.complete&&qr.naturalWidth>0,'browser host with QR');await shot(web,'browser-host');await web.evaluate(()=>document.querySelector('#end').click());
 assert.deepEqual(problems,[]);console.log('PASS');await browser.close();
})().catch(e=>{console.log('FAIL',e);console.log(problems);process.exit(1);});
