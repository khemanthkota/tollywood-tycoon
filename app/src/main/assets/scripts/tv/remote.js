/*
 * The host menu on the TV: change games, settings and rounds with the TV remote. The TV shows a number, the host phone
 * allows it once, and from then on every button is passed to the host phone. Plain ES5 for older TV browsers.
 */
(function(){
 'use strict';
 var menu=document.getElementById('tvMenu'),root=document.getElementById('tvPanel'),send=null,reconnect=null;
 var live=false,allowed=false,panel=null,page='',number=0,note='',question=null,noteTimer,wanted=false;
 var games=[['bid','🎬 Cinema Auction'],['trivia','🧠 Trivia Break'],['codewords','🔤 Codewords'],['mystery','🪞 Cinema Mystery']];
 function name(id){for(var i=0;i<games.length;i++)if(games[i][0]===id)return games[i][1];return '🎉 Party lobby';}
 /** Lets this TV keep its permission after a reload. It is a secret of this browser, never shown on the screen. */
 function key(){
  var saved='';try{saved=localStorage.getItem('cinema-tv-key')||'';}catch(e){}
  if(/^[a-z0-9]{32}$/.test(saved))return saved;
  var box=new Uint8Array(32),out='',i;window.crypto.getRandomValues(box);
  for(i=0;i<32;i++)out+='abcdefghijklmnopqrstuvwxyz012345'.charAt(box[i]%32);
  try{localStorage.setItem('cinema-tv-key',out);}catch(e){}
  return out;
 }
 var own='';try{own=key();}catch(e){}
 function el(tag,cls,text){var node=document.createElement(tag);if(cls)node.className=cls;if(text)node.appendChild(document.createTextNode(text));return node;}
 function button(text,act,cls,id){
  var b=el('button',cls||'',text);b.type='button';b.setAttribute('data-key',id||text);b.onclick=act;return b;
 }
 function press(action){if(send)send({type:'party_remote',action:action});}
 function row(cls,items){var box=el('div','tvp-row '+(cls||''));items.forEach(function(item){box.appendChild(item);});return box;}
 function go(next){page=next;note='';draw(true);}
 function sure(text,act){question={text:text,act:act};go('sure');}
 function change(game,again){
  var act=function(){press({do:'switch',game:game,restart:!!again});go('main');};
  if(panel&&panel.inProgress)sure(again?'Start this game again from the beginning?':name(panel.game)+' is still going. End it and open '+name(game)+'?',act);else act();
 }
 function pages(){
  if(!allowed)return [el('h2','','📺 Host menu'),el('p','tvp-text',number?'On the host phone, tap Allow if you see this number:':'Asking the host phone…'),number?el('strong','tvp-number',String(number)):null,row('',[button('Ask again',function(){ask();}),button('Close',close)])];
  if(!panel)return [el('h2','','🎮 Host menu'),el('p','tvp-text','Waiting for the host phone…'),row('',[button('Close',close)])];
  if(page==='sure')return [el('h2','','Are you sure?'),el('p','tvp-text',question.text),row('',[button('✓ Yes',question.act,'tvp-main'),button('No',function(){go('main');})])];
  if(page==='settings'){
   var out=[el('h2','','⚙ '+name(panel.game)+' settings'),el('p','tvp-text',panel.note)];
   panel.settings.forEach(function(line){
    out.push(el('h3','',line.label));
    out.push(row('tvp-options',line.options.map(function(option){
     var on=String(option[0])===String(line.value),b=button(option[1],function(){press({do:'set',id:line.id,value:option[0]});},on?'on':'',line.id+':'+option[0]);
     b.setAttribute('aria-pressed',String(on));return b;
    })));
   });
   out.push(row('',[button('✓ Done',function(){press({do:'apply'});go('main');},'tvp-main')]));
   return out;
  }
  var parts=[el('h2','','🎮 '+(panel.game==='lobby'?'Choose a game':name(panel.game)))];
  if(panel.actions.length)parts.push(row('',panel.actions.map(function(a,i){
   var act=function(){press({do:'press',id:a.id});close();};
   return button(a.label,a.ask?function(){sure(a.ask,act);}:act,i===0?'tvp-main':'','do:'+a.id);
  })));
  else if(panel.game!=='lobby'&&!panel.finished)parts.push(el('p','tvp-text',panel.ready?'The players are busy on their phones.':'Opening the game…'));
  parts.push(el('h3','',panel.game==='lobby'?'Games':'Change game'));
  parts.push(row('tvp-games',games.map(function(g){var b=button(g[1],function(){if(g[0]===panel.game)close();else change(g[0]);},g[0]===panel.game?'on':'','game:'+g[0]);b.setAttribute('aria-pressed',String(g[0]===panel.game));return b;})));
  parts.push(row('',[panel.settings.length?button('⚙ Settings',function(){go('settings');}):null,panel.game!=='lobby'?button(panel.finished?'↻ Play again':'↻ Restart',function(){change(panel.game,true);}):null,panel.game==='mystery'&&window.CinemaMysterySound?button(window.CinemaMysterySound.isOn()?'🔊 Sound on':'🔇 Sound off',function(){window.CinemaMysterySound.toggle();draw();},'','sound'):null,panel.game!=='lobby'?button('🎉 Party lobby',function(){change('lobby');}):null,button('Close',close)].filter(Boolean)));
  return parts;
 }
 function buttons(){return Array.prototype.slice.call(root.querySelectorAll('button'));}
 function draw(fresh){
  menu.classList.toggle('hidden',!live&&!reconnect);
  root.classList.toggle('hidden',!page);if(!page)return;
  var active=document.activeElement,kept=!fresh&&active&&root.contains(active)?active.getAttribute('data-key'):'',box=el('div','tvp-box');
  pages().forEach(function(part){if(part)box.appendChild(part);});
  if(note)box.appendChild(el('p','tvp-note',note));
  while(root.firstChild)root.removeChild(root.firstChild);root.appendChild(box);
  var list=buttons(),target=list.filter(function(b){return b.getAttribute('data-key')===kept;})[0]||(page==='settings'?root.querySelector('.on'):null)||list[0];
  if(target)target.focus();
 }
 function ask(){number=0;if(send)send({type:'party_tv_ask'});draw(true);}
 function open(){
  if(!live){wanted=true;menu.textContent='Connecting…';if(reconnect)reconnect();setTimeout(function(){if(!live){wanted=false;menu.textContent='🎮 Host menu';}},7000);return;}
  if(!own){page='main';note='This TV browser cannot use the host menu. Use the host phone.';draw(true);return;}
  page='main';note='';if(allowed)draw(true);else ask();
 }
 function close(){if(page==='settings')press({do:'apply'});page='';question=null;draw(true);menu.focus();}
 function say(text){note=text;clearTimeout(noteTimer);noteTimer=setTimeout(function(){note='';if(page)draw();},6000);if(page)draw();}
 menu.onclick=open;
 /** Arrow keys go to the nearest button in that direction, so a TV remote without a pointer works too. */
 function move(dx,dy){
  var from=document.activeElement,list=buttons(),best=null,least=1e9;if(!list.length)return;
  if(!root.contains(from)){list[0].focus();return;}
  var a=from.getBoundingClientRect(),ax=(a.left+a.right)/2,ay=(a.top+a.bottom)/2;
  list.forEach(function(b){
   if(b===from||b.disabled)return;
   var r=b.getBoundingClientRect(),x=(r.left+r.right)/2-ax,y=(r.top+r.bottom)/2-ay,ahead=dx?x*dx:y*dy,aside=dx?Math.abs(y):Math.abs(x);
   if(ahead<4||dx&&aside>a.height*.6)return;
   var distance=dx?ahead+aside*3:ahead*3+aside;if(distance<least){least=distance;best=b;}
  });
  if(best){best.focus();if(best.scrollIntoView)best.scrollIntoView(false);}
 }
 document.addEventListener('keydown',function(e){
  var code=e.keyCode||e.which;
  if(!page){
   // OK opens the menu when nothing else on the screen is chosen.
   var idle=!document.activeElement||document.activeElement===document.body||document.activeElement.id==='stage';
   if(!menu.classList.contains('hidden')&&menu.offsetParent!==null&&idle){if(code===13){e.preventDefault();open();}else if(code>=37&&code<=40){e.preventDefault();menu.focus();}}
   return;
  }
  var way={37:[-1,0],38:[0,-1],39:[1,0],40:[0,1]}[code];
  if(way){e.preventDefault();move(way[0],way[1]);}
  else if(code===27||code===8||code===461||code===10009||code===10182||e.key==='GoBack'){e.preventDefault();if(page==='main'||!allowed)close();else{if(page==='settings')press({do:'apply'});go('main');}}
 });
 window.CinemaTvRemote={
  key:function(){return own;},
  /** The TV has a live connection. Without one, the menu button tries to get it back. */
  connected:function(sender){live=true;send=sender;menu.textContent='🎮 Host menu';draw();if(wanted){wanted=false;open();}},
  lost:function(again){live=false;send=null;allowed=false;number=0;reconnect=again||null;page='';menu.textContent='🎮 Host menu';draw();},
  /** Returns true when the message was for this menu. */
  message:function(m){
   if(m.type==='party_tv_number'){number=m.number;if(page)draw();return true;}
   if(m.type==='party_tv_control'){
    allowed=m.on===true;panel=m.panel||null;number=0;
    if(m.denied){page='';draw();menu.textContent='The host said no';setTimeout(function(){menu.textContent='🎮 Host menu';},4000);}
    else if(page){if(allowed)go('main');else close();}
    return true;
   }
   if(m.type==='party_panel'){var before=panel&&panel.game,had=panel&&panel.actions.length;panel=m.panel;if(page==='main'&&!had&&panel.actions.length){draw(true);return true;}if(page){if(page==='settings'&&(before!==panel.game||!panel.settings.length)||page==='sure'&&before!==panel.game)page='main';draw();}return true;}
   if(m.type==='error'&&page){say(m.message);return true;}
   return false;
  }
 };
})();
