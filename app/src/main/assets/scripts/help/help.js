/* The Help button on every web game page: quick start, searchable answers, and a short welcome for new players. */
(function(){
 'use strict';
 // Games inside a party run in frames. The party page shows one Help button for all of them.
 if(window.top!==window.self||!window.CinemaHelpTopics)return;
 const pages={'index.html':'auction','game.html':'auction','multiplayer.html':'party','trivia.html':'trivia','trivia-lan.html':'trivia','cinema-codewords.html':'codewords','codewords-lan.html':'codewords','party-modes.html':'party'};
 const page=location.pathname.split('/').pop()||'multiplayer.html',home=pages[page]||'party';
 const {guides,topics}=window.CinemaHelpTopics,order=['auction','trivia','codewords','party','empire'];
 const words=text=>String(text||'').toLowerCase().normalize('NFKD').replace(/[^\p{L}\p{N}%]+/gu,' ').trim().split(' ').filter(Boolean);
 const filler=new Set(['what','does','do','is','the','a','an','how','i','can','to','my','of','for','in','it','button','mean','use','are','we','and']);
 function search(text,game){
  const all=words(text),wanted=all.filter(word=>!filler.has(word)),keys=wanted.length?wanted:all;
  if(!keys.length)return [];
  return topics.map((topic,index)=>{
   const title=words(topic.q),rest=words(topic.a+' '+(topic.k||'')+' '+topic.group);
   let score=0;
   for(const key of keys){const inTitle=title.some(word=>word.startsWith(key)),inRest=rest.some(word=>word.startsWith(key));if(!inTitle&&!inRest)return null;score+=title.includes(key)?4:inTitle?3:1;}
   return {topic,index,score:score+(topic.game===game?2:0)};
  }).filter(Boolean).sort((a,b)=>b.score-a.score||a.index-b.index).map(item=>item.topic);
 }
 function el(tag,text,name){const node=document.createElement(tag);if(text)node.textContent=text;if(name)node.className=name;return node;}
 function answer(topic,label){const box=el('details','','help-answer'),line=el('summary',topic.q);if(label)line.append(el('small',' · '+guides[topic.game].title));box.append(line,el('p',topic.a));return box;}
 function answers(game){
  const box=document.createDocumentFragment();
  for(const group of [...new Set(topics.filter(topic=>topic.game===game).map(topic=>topic.group))]){
   box.append(el('h3',group));topics.filter(topic=>topic.game===game&&topic.group===group).forEach(topic=>box.append(answer(topic)));
  }
  return box;
 }
 function results(box,text,game){
  const found=search(text,game).slice(0,12);box.replaceChildren();
  if(found.length)found.forEach(topic=>box.append(answer(topic,topic.game!==game)));
  else box.append(el('p','No answer found. Try one word, such as “bid”, “captain” or “rent”.','help-empty'));
 }
 window.CinemaHelp={search,answers,results,close:()=>false};
 if(page==='how-to-play.html')return;

 const button=el('button','?','help-button');button.type='button';button.id='cinemaHelpButton';button.setAttribute('aria-label','Help');
 const sheet=el('dialog','','help-sheet');sheet.id='cinemaHelpSheet';sheet.setAttribute('aria-label','Help');
 let game=home;
 const head=el('div','','help-head'),title=el('h2'),close=el('button','Close');close.type='button';close.id='cinemaHelpClose';head.append(title,close);
 const input=el('input');input.type='search';input.id='cinemaHelpSearch';input.placeholder='Ask about a button, team, rule…';input.setAttribute('aria-label','Search help');input.autocomplete='off';
 const paused=el('p','The auction countdown is paused. Tap Resume when you are ready.','help-note'),body=el('div','','help-body'),picker=el('div','','help-games');
 sheet.append(head,paused,input,body);
 function show(next){
  game=next;const guide=guides[game];title.textContent=guide.title;input.value='';body.replaceChildren(el('p',guide.goal));
  const steps=el('ol');guide.steps.forEach(step=>steps.append(el('li',step)));body.append(el('h3','Quick start'),steps,answers(game),el('h3','Other games'),picker);
  picker.replaceChildren(...order.filter(name=>name!==game).map(name=>{const other=el('button',guides[name].title);other.type='button';other.onclick=()=>{show(name);sheet.scrollTop=0;};return other;}));
 }
 input.addEventListener('input',()=>{if(input.value.trim())results(body,input.value,game);else show(game);});
 function current(){
  // In a party, open the help for the game being played.
  const title=document.getElementById('gameTitle'),toolbar=document.getElementById('gameToolbar');
  if(page!=='party-modes.html'||!title||toolbar?.hidden)return home;
  const text=title.textContent.toLowerCase();return text.includes('auction')?'party':text.includes('trivia')?'trivia':text.includes('codeword')?'codewords':'party';
 }
 function open(next){
  const life=window.CinemaGameLifecycle,live=Boolean(life?.isAuctionActive?.());
  if(live)life.pauseAuction();
  const pause=document.getElementById('auctionTimerPanel');paused.hidden=!(live&&pause&&!pause.hidden);
  show(next||current());if(!sheet.open)sheet.showModal();sheet.scrollTop=0;
 }
 function shut(){if(!sheet.open)return false;sheet.close();return true;}
 button.onclick=()=>open();close.onclick=shut;sheet.addEventListener('click',event=>{if(event.target===sheet)shut();});
 document.body.append(button,sheet);
 // During a party game the toolbar fills the top of the screen, so the Help button moves into it.
 const toolbar=document.getElementById('gameToolbar');
 if(toolbar){const place=()=>{const inside=!toolbar.hidden;button.classList.toggle('help-inline',inside);(inside?toolbar:document.body).append(button);};
  place();new MutationObserver(place).observe(toolbar,{attributes:true,attributeFilter:['hidden']});}
 window.CinemaHelp.open=open;window.CinemaHelp.close=shut;

 // Welcome new players once per game, only inside the app. Guests who scan a code go straight to joining.
 const key='cinemaHelpWelcome:'+home;
 let seen=true;try{seen=location.protocol!=='file:'||localStorage.getItem(key)==='1';}catch(_){}
 const place={'index.html':'#welcomeStep','trivia.html':'#setup','cinema-codewords.html':'#setup','party-modes.html':'#start'}[page],target=place&&document.querySelector(place);
 if(!seen&&target){
  const card=el('section','','help-welcome');card.id='cinemaHelpWelcome';card.append(el('strong','New here?'),el('p',guides[home].goal));
  const yes=el('button','Show me how'),no=el('button','I know how to play');yes.type=no.type='button';yes.id='helpWelcomeYes';no.id='helpWelcomeNo';
  const done=()=>{try{localStorage.setItem(key,'1');}catch(_){}card.remove();};
  yes.onclick=()=>{done();open(home);};no.onclick=done;const row=el('div','','help-games');row.append(yes,no);card.append(row);target.before(card);
 }
})();
