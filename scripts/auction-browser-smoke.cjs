// Browser smoke and layout tests against the actual bundled auction HTML.
// Network requests outside the local test server are blocked; portraits use the honest offline fallback.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const http = require('node:http');
const { chromium } = require('playwright');

const root = path.resolve(__dirname, '../app/src/main/assets');
const output = path.resolve(process.env.AUCTION_QA_OUTPUT || 'auction-browser-results');
fs.mkdirSync(output, { recursive: true });
const mime = { '.html':'text/html; charset=utf-8', '.js':'text/javascript; charset=utf-8',
  '.css':'text/css; charset=utf-8', '.png':'image/png', '.webp':'image/webp', '.svg':'image/svg+xml' };
const server = http.createServer((req,res) => {
  const file = path.resolve(root, '.' + new URL(req.url,'http://localhost').pathname);
  if (!file.startsWith(root + path.sep) || !fs.existsSync(file) || !fs.statSync(file).isFile()) {
    res.writeHead(404); res.end(); return;
  }
  res.setHeader('Content-Type',mime[path.extname(file)]||'application/octet-stream');
  fs.createReadStream(file).pipe(res);
});
const snap = async (page, name) => {
  await page.evaluate(() => window.scrollTo({top:0,behavior:'instant'}));
  await page.screenshot({path:path.join(output,name+'.png'),animations:'disabled'});
};
const textOf = (page, selector) => page.locator(selector).innerText();
const money = (s) => Number(s.replace(/[^0-9.]/g,'')) / 100;
async function contextFor(browser, origin, size, count) {
  const context = await browser.newContext({viewport:size,deviceScaleFactor:1,isMobile:true,hasTouch:true,reducedMotion:'reduce'});
  await context.route('**/*', route => route.request().url().startsWith(origin+'/') ? route.continue() : route.abort());
  await context.addInitScript(n => {
    if (!sessionStorage.getItem('cinemaOnboarding')) {
      sessionStorage.setItem('cinemaOnboarding',JSON.stringify({
        count:n,names:Array.from({length:n},(_,i)=>'Player '+(i+1))
      }));
    }
  }, count);
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', e=>errors.push(e.message));
  page.on('dialog', async dialog=>{errors.push('Unexpected dialog: '+dialog.message());await dialog.dismiss();});
  return {context,page,errors};
}
async function start(page, origin, captureStart=false) {
  await page.goto(origin+'/game.html?industry=tollywood');
  await page.locator('#nextSetup').click();
  await page.locator('#auctionPage').waitFor({state:'visible'});
  await page.locator('#revealNext').click();
  await page.locator('#profileFeature').waitFor({state:'visible'});
  await page.locator('#celebrityReveal').waitFor({state:'hidden'});
  const startButton=page.locator('#timerStartNoBid');
  await startButton.waitFor({state:'visible'});
  const overlay=await startButton.evaluate(button=>{
    const b=button.getBoundingClientRect();
    const card=document.querySelector('#profileFeature .profile.featured').getBoundingClientRect();
    const name=document.querySelector('#profileFeature .profile-copy>b').getBoundingClientRect();
    return {inside:b.left>=card.left&&b.right<=card.right&&b.top>=card.top&&b.bottom<=card.bottom,ratio:b.width/card.width,height:b.height,label:button.textContent,nameVisible:name.bottom<=b.top};
  });
  assert.ok(overlay.inside,'Start button overlays the actor card');
  assert.ok(overlay.ratio>=.6&&overlay.height>=44,'Start overlay is prominent and easy to tap');
  assert.ok(overlay.nameVisible,'Celebrity name is unobstructed');
  assert.match(overlay.label,/Start Bidding/);
  if(captureStart) await snap(page,page.viewportSize().width+'x'+page.viewportSize().height+'-start-bidding');
  await startButton.click();
  await startButton.waitFor({state:'hidden'});
}
async function checkLayout(page, size, expected) {
  const result = await page.evaluate(() => {
    const rect = id => document.getElementById(id).getBoundingClientRect();
    const tiles = [...document.querySelectorAll('#quickBidders button')];
    const first = tiles[0].getBoundingClientRect(), second = tiles[1].getBoundingClientRect();
    return {
      width: document.documentElement.clientWidth,
      scrollWidth: document.documentElement.scrollWidth,
      portraitHeight: document.querySelector('#profileFeature .portrait').getBoundingClientRect().height,
      count: tiles.length, twoColumns: Math.abs(first.top-second.top)<2 && second.left>first.left,
      timerTop:rect('auctionTimerPanel').top, profileTop:rect('profileFeature').top,
      bidTop:rect('highestBidder').top, gridTop:rect('quickBidders').top,
      gridBottom:rect('quickBidders').bottom, toolboxTop:rect('auctionToolbox').top, actionsBottom:rect('auctionActions').bottom, awardBottom:rect('closeAuction').bottom
    };
  });
  console.log('layout',size,expected,result);
  assert.equal(result.count,expected);
  assert.equal(result.twoColumns,true,'Two side-by-side bidder columns');
  assert.ok(result.scrollWidth<=result.width+1,'No horizontal page overflow');
  assert.ok(result.portraitHeight>=120,'Hero portrait has substantial height');
  assert.ok(result.timerTop<result.profileTop && result.profileTop<result.bidTop && result.bidTop<result.gridTop && result.gridTop<result.toolboxTop,'Timer, celebrity, prices, bidders, then tools');
  if(expected===4) { assert.ok(result.gridBottom<=size.height,'Four bidder tiles should fit'); assert.ok(result.actionsBottom<=size.height,'All live action buttons should fit'); assert.ok(result.awardBottom<=size.height,'Award action should fit'); }
  return result;
}
async function playFour(browser, origin, size) {
  const {context,page,errors}=await contextFor(browser,origin,size,4);
  const prefix=size.width+'x'+size.height;
  try {
    await start(page,origin,true);
    assert.equal(await page.locator('#quickBidders button').count(),4);
    const initialBudget=money(await textOf(page,'#quickBidders [data-bid="1"] small'));
    await page.locator('#quickBidders button[data-bid="0"]').click();
    await page.locator('#quickBidders button[data-bid="1"]').click();
    await page.locator('#pauseShortcut').click();
    assert.match(await textOf(page,'#pauseShortcut'),/Resume/);
    assert.match(await textOf(page,'#highestBidder'),/Player 2/);
    assert.equal(money(await textOf(page,'#highestBidder .bid-summary-cell:first-child strong')),2);
    assert.equal(await page.locator('#quickBidders [data-bid="1"]').isDisabled(),true);
    await page.evaluate(()=>window.scrollTo({top:0,behavior:'instant'}));
    await snap(page,prefix+'-bidding');
    await checkLayout(page,size,4);
    await page.locator('#historyShortcut').click();
    assert.equal(await page.locator('#auctionDetail .bid-history').evaluate(el=>el.open),true);
    await page.locator('#historyShortcut').click();
    await page.locator('#pauseShortcut').click();
    await page.locator('#closeAuction').click();
    await page.locator('#auctionPage[data-lot-state="sold"]').waitFor();
    assert.match(await textOf(page,'#highestBidder'),/Player 2/);
    assert.equal(money(await textOf(page,'#highestBidder .bid-summary-cell:last-child strong')),initialBudget-2);
    await page.locator('#auctionCelebration').waitFor({state:'visible'});
    await page.locator('#auctionCelebration').screenshot({path:path.join(output,prefix+'-sold-celebration.png'),animations:'disabled'});
    await page.locator('#auctionCelebration').waitFor({state:'hidden'});
    assert.equal(await page.locator('#timerStartNoBid').isVisible(),false,'No start overlay after sale');
    await snap(page,prefix+'-sold');
    const soldLayout=await page.locator('#profileFeature .profile.featured').evaluate(card=>{
      const copy=card.querySelector('.profile-copy');
      return {card:card.clientWidth,copy:copy.getBoundingClientRect().width,role:copy.querySelector('small').textContent};
    });
    assert.ok(Math.abs(soldLayout.card-soldLayout.copy)<=2,'Sold details must fill the card width');
    assert.doesNotMatch(soldLayout.role,/Sold to/,'Role remains visible on sold screen');
    await page.locator('#revealNextBottom').click();
    await page.locator('#auctionPage[data-lot-state="live"]').waitFor();
    await page.locator('#celebrityReveal').waitFor({state:'hidden'});
    await page.locator('#timerStartNoBid').waitFor({state:'visible'});
    await page.locator('#passShortcut').click();
    await page.locator('#auctionPage[data-lot-state="waiting"]').waitFor();
    await page.reload();
    await page.locator('#resumeGame').click();
    await page.locator('#auctionPage').waitFor({state:'visible'});
    const saved = await page.evaluate(()=>JSON.parse(localStorage.getItem('tollywood-v3')));
    const sales=Object.values(saved.auctions).filter(a=>a.owner!==null);
    assert.equal(sales.length,1);
    assert.equal(sales[0].owner,1);
    assert.equal(sales[0].price,2);
    assert.deepEqual(errors,[]);
  } catch(e) {
    await page.screenshot({path:path.join(output,prefix+'-failure.png'),fullPage:true}).catch(()=>{});
    console.error(prefix,errors,e);
    throw e;
  } finally {await context.close();}
}
async function playMany(browser,origin) {
  const size={width:412,height:820};
  const {context,page,errors}=await contextFor(browser,origin,size,20);
  try {
    await start(page,origin);
    await checkLayout(page,size,20);
    const box=await page.locator('#quickBidders').evaluate(el=>({scroll:el.scrollHeight,client:el.clientHeight}));
    assert.ok(box.scroll>box.client,'20-player tiles scroll inside the grid');
    await page.locator('#quickBidders [data-bid="19"]').click();
    assert.match(await textOf(page,'#highestBidder'),/Player 20/);
    assert.deepEqual(errors,[]);
    await snap(page,'412x820-twenty-players');
  } finally {await context.close();}
}
// Test successful and failed portrait loads using an explicitly synthetic fixture.
// This checks rendering and fallback, not real celebrity identity or Wikimedia availability.
async function playPhotoStates(browser,origin) {
  const {context,page,errors}=await contextFor(browser,origin,{width:412,height:820},4);
  try {
    await context.route('https://en.wikipedia.org/w/api.php?**',route=>route.fulfill({headers:{'access-control-allow-origin':'*'},json:{query:{pages:[{pageimage:'QA-fixture.png',thumbnail:{source:'https://upload.wikimedia.org/qa-fixture.png'}}]}}}));
    await context.route('https://upload.wikimedia.org/qa-fixture.png',route=>route.fulfill({contentType:'image/png',body:Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+X3eUAAAAASUVORK5CYII=','base64')}));
    await start(page,origin);
    const photo=page.locator('#profileFeature img[data-photo]');
    await photo.waitFor({state:'visible'});
    assert.ok(await photo.evaluate(img=>img.complete&&img.naturalWidth>0),'Successful portrait load renders image');
    assert.equal(await page.locator('#profileFeature a[data-source]').isVisible(),true,'Photo credit is visible');
    await photo.evaluate(img=>{img.src='https://upload.wikimedia.org/qa-missing.png'});
    await photo.waitFor({state:'hidden'});
    assert.equal(await page.locator('#profileFeature .portrait span').isVisible(),true,'Failed photo displays fallback');
    assert.deepEqual(errors,[]);
  } finally {await context.close();}
}
// Exercise the real app launch flow (previous tests entered game.html directly).
async function playOnboarding(browser,origin,size) {
  const {context,page,errors}=await contextFor(browser,origin,size,2);
  const prefix=size.width+'x'+size.height;
  try {
    await page.goto(origin+'/index.html');
    await page.locator('#welcomeStep').waitFor({state:'visible'});
    const header=await page.locator('body>header').evaluate(el=>({height:el.getBoundingClientRect().height,art:getComputedStyle(el).backgroundImage}));
    assert.ok(header.height<120,'Compact cinematic header, not the old oversized banner');
    assert.match(header.art,/\/images\/auction\/city\.webp/,'Film City artwork is visible');
    assert.ok(await page.evaluate(async () => {
      const image = new Image();
      image.src = '/images/auction/city.webp';
      try { await image.decode(); return image.naturalWidth > 0; } catch (_) { return false; }
    }), 'Separated Film City WebP decodes in the browser');
    const fits=async (selector)=>{const rect=await page.locator(selector).boundingBox();assert.ok(rect&&rect.y>=0&&rect.y+rect.height<=size.height+2,selector+' fits initial screen');};
    const width=async()=>{assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=document.documentElement.clientWidth+1),'No horizontal overflow');};
    await fits('#welcomeNext');await width();await snap(page,prefix+'-welcome');
    await page.locator('.welcome-settings>summary').click();
    await page.locator('#audioSettingsSlot .cinema-audio').waitFor({state:'visible'});
    await page.locator('.welcome-settings>summary').click();
    await page.locator('#welcomeNext').click();
    await page.locator('#onboardCount').selectOption('20');
    assert.equal(await page.locator('#onboardNames input').count(),20);
    assert.ok(await page.locator('#onboardNames').evaluate(el=>el.scrollHeight>el.clientHeight),'20 players scroll inside list');
    await page.locator('#onboardCount').selectOption('2');
    await page.locator('#onboardNames input').nth(0).fill('Studio One');
    await page.locator('#onboardNames input').nth(1).fill('Studio Two');
    await fits('#playersNext');await width();await snap(page,prefix+'-players');
    await page.locator('#playersNext').click();
    assert.equal(await page.locator('.industry-card').count(),7);
    await fits('.industry-mix');await fits('#industryBack');await width();await snap(page,prefix+'-industry');
    await page.locator('#industryBack').click();
    assert.equal(await page.locator('#onboardNames input').nth(0).inputValue(),'Studio One');
    await page.locator('#playersNext').click();
    await page.locator('.industry-tollywood').click();
    await page.waitForURL(/game\.html\?industry=tollywood/);
    assert.equal(await page.evaluate(()=>JSON.parse(sessionStorage.getItem('cinemaOnboarding')).names[1]),'Studio Two');
    assert.deepEqual(errors,[]);
  } finally {await context.close();}
}
// Movie studio and award sequence using a deterministic pair of purchased casts.
async function playStudioAndAwards(browser,origin,size) {
  const {context,page,errors}=await contextFor(browser,origin,size,2);
  const prefix=size.width+'x'+size.height;
  try {
    await start(page,origin);
    // Seed purchases only; the actual movie selection and economy are exercised through UI.
    await page.evaluate(()=>{
      timerStop();
      state.auctions={};
      for(let pi=0;pi<2;pi++)for(const k of ['d','h','f']){
        const name=active(k)[pi][0],price=pi===0?3:4;
        state.auctions[key(k,name)]={owner:pi,price,bids:[{player:pi,amount:price}]};
      }
      save();render();
    });
    await page.locator('#toMovies').click();
    await page.locator('#moviesPage').waitFor({state:'visible'});
    const header=await page.locator('body>header').boundingBox();
    assert.ok(header.height<110,'Studio uses compact Film City marquee');
    assert.match(await page.locator('.live-marquee-title').innerText(),/MOVIE\s+STUDIO/);
    assert.equal(await page.locator('#studioPlayer').locator('option').count(),2);
    await snap(page,prefix+'-movie-studio');
    for(let pi=0;pi<2;pi++){
      await page.locator('[data-movietitle]').fill('QA Movie '+(pi+1));
      await page.locator('[data-movietitle]').press('Tab');
      await page.locator('[data-director]').selectOption({index:1});
      await page.locator('[data-cast$=":h"]').first().check();
      await page.locator('[data-cast$=":f"]').first().check();
      await page.locator('[data-production]').fill('1000');
      await page.locator('[data-production]').press('Tab');
      assert.match(await page.locator('.studio-result-title').innerText(),/Movie results/);
      const expected=await page.evaluate(()=>money(evaluate(state.players[state.activeProducer].movies[0],state.activeProducer).gross));
      assert.equal(await page.locator('.studio-metrics>div').nth(1).locator('strong').innerText(),expected);
      if(pi===0){await page.locator('.studio-movie-results').scrollIntoViewIfNeeded();await page.screenshot({path:path.join(output,prefix+'-movie-results.png'),animations:'disabled'});}
      await page.locator('#nextPlayer').click();
    }
    await page.locator('#resultsPage').waitFor({state:'visible'});
    assert.match(await page.locator('.live-marquee-title').innerText(),/FINAL\s+RESULTS/);
    assert.equal(await page.locator('#board').isVisible(),false,'Rankings remain private until revealed');
    await snap(page,prefix+'-winner-gate');
    await page.locator('#startWinnerReveal').click();
    await page.locator('#board').waitFor({state:'visible'});
    const result=await page.evaluate(()=>{
      const ts=state.players.map((p,i)=>({name:p.name,...totals(i,duplicateKeys())})).sort((a,b)=>b.profit-a.profit);
      return {name:ts[0].name,profit:money(ts[0].profit),ready:ts.every(t=>t.ready)};
    });
    assert.equal(result.ready,true);
    assert.match(await page.locator('.winner-card h2').innerText(),/Winner/i);
    assert.match(await page.locator('.winner-card .banner').innerText(),new RegExp(result.name));
    assert.equal(await page.locator('.winner-prize strong').innerText(),result.profit);
    assert.equal(await page.locator('.results-table tbody tr').count(),2);
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=document.documentElement.clientWidth+1));
    await snap(page,prefix+'-final-winner');
    await page.locator('#liveBack').click();
    await page.locator('#moviesPage').waitFor({state:'visible'});
    assert.deepEqual(errors,[]);
  } finally {await context.close();}
}
(async()=>{
 await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));
 const origin='http://127.0.0.1:'+server.address().port;
 let browser;
 const failures=[];
 try {
   browser=await chromium.launch({headless:true});
   for(const size of [{width:360,height:640},{width:412,height:820}]) {
     try{await playOnboarding(browser,origin,size)}catch(error){failures.push(error);}
     try{await playFour(browser,origin,size)}catch(error){failures.push(error);}
     try{await playStudioAndAwards(browser,origin,size)}catch(error){failures.push(error);}
   }
   try{await playMany(browser,origin)}catch(error){failures.push(error);}
   try{await playPhotoStates(browser,origin)}catch(error){failures.push(error);}
   if(failures.length)throw new AggregateError(failures,'Auction browser checks failed');
   console.log('All auction browser checks passed');
 } finally {await browser?.close();server.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
