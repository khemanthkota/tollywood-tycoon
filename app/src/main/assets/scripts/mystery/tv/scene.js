/* Cinema Mystery on the TV. Public information only. Plain ES5 for older Samsung, LG and Fire TV browsers. */
(function(){
 'use strict';
 var root=document.getElementById('mysteryView'),state=null,deadline=0,step=-1;
 function el(name,cls,parts,data){
  var node=document.createElement(name),list=parts===undefined||parts===null?[]:Object.prototype.toString.call(parts)==='[object Array]'?parts:[parts];
  if(cls)node.className=cls;
  list.forEach(function(part){if(part===null||part===undefined||part===false||part==='')return;node.appendChild(typeof part==='object'?part:document.createTextNode(String(part)));});
  if(data)Object.keys(data).forEach(function(key){node.setAttribute('data-'+key,data[key]);});
  return node;
 }
 function who(id){return state.players.filter(function(p){return p.id===id;})[0]||{name:'',badge:{symbol:'',shape:'round',color:0}};}
 function badge(p){var b=p.badge||{symbol:String(p.name||'?').charAt(0).toUpperCase(),shape:'round',color:state.players.indexOf(p)%5};return el('span','my-badge',el('i','',b.symbol),{shape:b.shape,color:b.color});}
 function picture(src){var img=document.createElement('img');img.alt='';img.onerror=function(){img.style.display='none';};img.src=src;return img;}
 function face(p,extra){return el('span','my-face'+(p.alive===false?' my-out':'')+(extra?' '+extra:''),[badge(p),el('b','',p.name)]);}
 function faces(list,cls){return el('div','my-faces '+(cls||'')+(list.length>14?' my-tiny':list.length>8?' my-small':''),list.map(function(p){return face(p);}));}
 function clue(c,big){
  var head=c.kind==='ghost'?'🌫️ The ghost of '+who(c.from).name+' whispers':c.kind==='shared'?'📌 '+who(c.from).name+' shares':'✨ Palace clue · night '+c.night;
  return el('div','my-clue my-'+c.kind+(big?' my-big':''),[el('small','',head),el('p','',c.text),c.people.length&&c.people.length<9?el('div','my-faces my-inline',c.people.map(function(id){return face(who(id));})):null]);
 }
 function progress(text){
  var dots=[];for(var i=0;i<state.of;i++)dots.push(el('i',i<state.done?'on':''));
  return el('div','my-progress',[el('div','my-dots',dots),el('p','',state.done+' of '+state.of+' '+text)]);
 }
 function message(icon,title,text,more){return el('div','my-center',[el('div','my-icon',icon),el('h1','',title),el('p','my-sub',text)].concat(more||[]));}
 function alive(){return state.players.filter(function(p){return p.alive;});}
 function latest(n){return state.board.slice(-n).reverse();}
 var screens={
  lobby:function(){return [message('🪞',state.story?state.story.title:'Cinema Mystery',state.story?state.story.tagline:'',[state.join?el('div','my-join',[picture(state.join.qr),el('p','',['Scan to join · room ',el('b','',state.join.code)])]):null,faces(state.players),el('p','my-sub',state.players.length+(state.players.length===1?' guest has':' guests have')+' arrived. The host starts the story.')])];},
  roles:function(){return [message('🎭',state.scene.title,state.scene.opening,[el('p','my-tell','Look at your phone. Keep your role secret. '+(state.villains===1?'One guest is':state.villains+' guests are')+' hiding a spirit.'),progress('are ready')])];},
  night:function(){return [message('🌙','The palace sleeps…','Everybody: choose on your phone. Do not look at other phones.',[progress('have chosen')])];},
  morning:function(){var gone=who(state.morning.victim),clues=state.board.filter(function(c){return c.kind==='clue'&&c.night===state.night;});
   return [el('div','my-gone',[badge(gone),el('h1','',state.morning.line)]),el('div','my-clues',clues.map(function(c){return clue(c,clues.length===1);}))];},
  investigate:function(){return [el('div','my-split',[el('div','my-side',[el('div','my-icon','🔍'),el('h1','','Look for proof'),el('p','my-sub','Choose two people on your phone.'),progress('have looked')]),el('div','my-clues',latest(3).map(function(c){return clue(c);}))])];},
  discussion:function(){return [el('div','my-split',[el('div','my-side',[el('h1','','Who is the spirit?'),faces(state.players),progress('are ready to vote')]),el('div','my-clues',latest(4).map(function(c){return clue(c);}))])];},
  vote:function(){return [message('🗳️','Secret vote','Vote on your phone. Nobody will see who you chose.',[progress('have voted'),faces(alive())])];},
  runoff:function(){return [message('⚖️','It is a tie!','Vote again. Only these can leave.',[el('div','my-faces my-huge',state.runoff.map(function(id){return face(who(id));})),progress('have voted')])];},
  verdict:function(){var v=state.verdict,p=v.id?who(v.id):null;
   return p?[el('div','my-center my-verdict'+(v.villain?' my-spirit':''),[badge(p),el('h1','',p.name),el('p','my-sub',v.villain?'was the spirit! 👻':'was innocent. 💔')])]:[message('🌫️','Nobody leaves','The guests could not agree.')];},
  reveal:function(){
   var r=state.result,names={villain:'👻 Spirit',investigator:'🔍 Investigator',guest:'🕯️ Guest'},spirits=r.villains.map(who),others=r.roles.filter(function(x){return x.role!=='villain';});
   var votes=r.votes.slice(-3).map(function(v){return (v.runoff?'Second vote: ':'Vote '+v.night+': ')+(v.totals.map(function(t){return who(t.id).name+' '+t.votes;}).join(' · ')||'nobody');});
   return [el('div','my-truth'+(others.length>9?' my-full':''),[el('h1','',(r.winner==='guests'?'🎉 ':'👻 ')+r.title),el('div','my-faces my-huge',spirits.map(function(p){return el('span','my-face my-spirit',[badge(p),el('b','',p.name)]);})),el('p','my-sub',r.ending)]),
    el('div','my-split',[el('div','my-side',[el('h2','','Everybody else'),el('div','my-roles'+(others.length>9?' my-tiny':''),others.map(function(x){return el('span','my-face',[badge(who(x.id)),el('b','',who(x.id).name),el('em','',names[x.role])]);}))].concat(votes.map(function(v){return el('p','my-votes',v);}))),
     el('div','my-clues',[el('h2','','How the clues fit')].concat(r.why.slice(others.length>9?-3:-4).map(function(w){return el('div','my-clue my-clue-why',[el('p','',w.text),el('small','','→ '+w.means)]);})))])];
  }
 };
 function time(){
  if(!state||root.className.indexOf('hidden')>=0)return;
  var clock=document.getElementById('mysteryClock');if(!clock)return;
  var left=state.left===null?null:state.paused?state.left:Math.max(0,deadline-performance.now()),seconds=Math.ceil(left/1000);
  var text=left===null?'':state.paused?'⏸️ Paused':Math.floor(seconds/60)+':'+(seconds%60<10?'0':'')+seconds%60;
  if(clock.textContent!==text)clock.textContent=text;
  clock.className=left!==null&&!state.paused&&seconds<=10?'soon':'';
 }
 setInterval(time,250);
 window.CinemaMysteryTv={
  render:function(next){
   var before=state;state=next;deadline=next.left===null?0:performance.now()+next.left;
   var dawn=next.phase==='morning'||next.phase==='verdict'||next.phase==='reveal'||next.phase==='investigate'||next.phase==='discussion';
   root.className='my-tv my-phase-'+next.phase+(dawn?' my-dawn':'');
   var inside=el('div','my-stage'+(step!==next.step?' my-enter':''),screens[next.phase]());
   while(root.firstChild)root.removeChild(root.firstChild);
   root.appendChild(el('div','',null,null)).id='mysteryClock';root.appendChild(inside);
   if(before&&step!==next.step&&window.CinemaFeedback&&(next.phase==='reveal'||next.phase==='morning'))window.CinemaFeedback.show(inside,next.phase==='reveal'?'victory':'reveal');
   step=next.step;time();
  },
  hide:function(){root.className='hidden';state=null;step=-1;while(root.firstChild)root.removeChild(root.firstChild);}
 };
})();
