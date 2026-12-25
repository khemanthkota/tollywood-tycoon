// Shows a real party on the hosted Cast page, with Google's Cast library replaced by a small stand-in.
// Start the server as described in party-browser-e2e.cjs, then:
// python3 tools/build_cast_receiver.py /tmp/cast && node scripts/cast-receiver-e2e.cjs /tmp/cast [picture-folder]
const assert=require('node:assert/strict'),path=require('node:path'),fs=require('node:fs'),http=require('node:http');
const p=require('puppeteer-core');
const pages=path.resolve(process.argv[2]),pictures=process.argv[3],assets=path.resolve(__dirname,'../app/src/main/assets');
const sleep=ms=>new Promise(r=>setTimeout(r,ms)),errors=[];
const wait=async(f,fn,label,...a)=>{for(let i=0;i<60;i++){try{if(await f.evaluate(fn,...a))return;}catch(e){}await sleep(150);}throw Error('Timed out waiting for: '+label);};
const types={'.html':'text/html','.js':'text/javascript','.css':'text/css','.webp':'image/webp'};
(async()=>{
 const site=http.createServer((q,r)=>{const f=path.join(pages,decodeURIComponent(q.url.split('?')[0]).replace(/\/$/,'/index.html'));
  if(!f.startsWith(pages)||!fs.existsSync(f)){r.writeHead(404);r.end();if(!q.url.includes('favicon'))errors.push('missing '+q.url);return;}
  r.writeHead(200,{'content-type':types[path.extname(f)]||'text/plain'});r.end(fs.readFileSync(f));}).listen(8099);
 const browser=await p.launch({executablePath:process.env.CHROME_PATH||'/usr/bin/google-chrome',args:['--no-sandbox','--allow-file-access-from-files']});
 const host=await (await browser.createBrowserContext()).newPage();
 host.on('dialog',d=>d.accept());
 await host.evaluateOnNewDocument(()=>{window.CinemaLocalParty={start:()=>'127.0.0.1',address:()=>'127.0.0.1',networkDiagnostics:()=>JSON.stringify({addresses:['127.0.0.1'],hotspotAddresses:['127.0.0.1'],running:true}),qr:()=>'',setPartyActive(){}};});
 await host.goto('file://'+assets+'/party-modes.html');await host.select('#networkMode','hotspot');
 await host.evaluate(()=>{hostPlayerName.value='Hemanth';document.querySelector('#create').click();});
 await wait(host,()=>/^\d{6}$/.test(partyCode.textContent),'party');
 const code=await host.$eval('#partyCode',e=>e.textContent);
 const tv=await (await browser.createBrowserContext()).newPage();
 await tv.setViewport({width:1280,height:720});
 tv.on('pageerror',e=>errors.push('tv: '+e.message));
 await tv.setRequestInterception(true);
 tv.on('request',q=>q.url().includes('gstatic.com/cast')?q.respond({contentType:'text/javascript',body:'window.cast={framework:{system:{EventType:{SENDER_DISCONNECTED:"d"}},CastReceiverContext:{getInstance:()=>({addCustomMessageListener:(n,f)=>window.castMessage=f,addEventListener(){},start(o){window.castOptions=o}})}}};'}):q.continue());
 await tv.goto('http://127.0.0.1:8099/');
 await wait(tv,()=>/Waiting for organizer/.test(document.body.innerText)&&castOptions.disableIdleTimeout,'waiting screen');
 // The same job as CastStateRelay in the app: watch the public state and pass each message on.
 const relay=new WebSocket('ws://127.0.0.1:3000/ws');let largest=0;
 relay.onopen=()=>relay.send(JSON.stringify({type:'party_watch',code}));
 relay.onmessage=e=>{const state=JSON.parse(e.data);largest=Math.max(largest,e.data.length);tv.evaluate((c,s)=>castMessage({senderId:'phone',data:{mode:'party',code:c,state:s}}),code,state).catch(x=>errors.push(String(x)));};
 let frame;for(let i=0;i<40&&!frame;i++){frame=tv.frames().find(f=>f.url().endsWith('/tv.html'));await sleep(150);}
 const shown=()=>frame.evaluate(()=>document.querySelector('#display').innerText);
 const picture=async n=>{if(pictures)await tv.screenshot({path:path.join(pictures,'cast-'+n+'.png')});};
 await wait(frame,()=>!document.querySelector('#display').classList.contains('hidden')&&/Hemanth/.test(document.querySelector('#display').innerText),'party lobby on the TV');await picture('lobby');
 assert.doesNotMatch(await shown(),/127\.0\.0\.1:8099|localhost/);
 for(const [game,text] of [['trivia',/TRIVIA/i],['codewords',/RED|CODEWORDS/i],['bid',/AUCTION|BID|LOBBY/i]]){
  await host.evaluate(g=>document.querySelector('[data-game='+g+']').click(),game);await sleep(1500);
  assert.match(await shown(),text,game);await picture(game);
 }
 await host.evaluate(()=>document.querySelector('[data-game=lobby]').click());await sleep(800);
 await host.evaluate(()=>document.querySelector('#end').click());
 await wait(frame,()=>document.querySelector('#display').classList.contains('hidden'),'party end on the TV');
 assert.ok(largest<60000,'Cast messages must stay under 64 KB, largest was '+largest);
 assert.deepEqual(errors,[]);console.log('PASS, largest message',largest);
 await browser.close();site.close();relay.close();process.exit(0);
})().catch(e=>{console.log('FAIL',e,errors);process.exit(1);});
