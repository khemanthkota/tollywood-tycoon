/* Cinema Mystery on the TV. Public information only. Plain ES5 for older Samsung, LG and Fire TV browsers. */
(function(){
 'use strict';
 var root=document.getElementById('mysteryView'),state=null,deadline=0,step=-1,shown='',ended=0,second=-1,sound=window.CinemaMysterySound||{play:function(){},isOn:function(){return false;},ready:function(){return true;},toggle:function(){}};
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
  var head=c.kind==='ghost'?'🌫️ The ghost of '+who(c.from).name+' whispers':c.kind==='shared'?'📌 '+who(c.from).name+' shares':'✨ '+state.words.card+(state.stage?'':' · night '+c.night);
  return el('div','my-clue my-'+c.kind+(big?' my-big':''),[el('small','',head),el('p','',c.text),c.people.length&&c.people.length<9?el('div','my-faces my-inline',c.people.map(function(id){return face(who(id));})):null]);
 }
 function progress(text){
  var dots=[];for(var i=0;i<state.of;i++)dots.push(el('i',i<state.done?'on':''));
  return el('div','my-progress',[el('div','my-dots',dots),el('p','',state.done+' of '+state.of+' '+text)]);
 }
 function message(icon,title,text,more){return el('div','my-center',[el('div','my-icon',icon),el('h1','',title),el('p','my-sub',text)].concat(more||[]));}
 function alive(){return state.players.filter(function(p){return p.alive;});}
 function latest(n){return state.board.slice(-n).reverse();}
 /** The time since this moment began. A TV that comes late sees the same as the others. */
 function since(){return !state.total||state.left===null?1e9:state.total-(state.paused?state.left:Math.max(0,deadline-performance.now()));}
 function speech(line){return line?el('div','my-speech',[el('p','','“'+line.say+'”'),el('small','',line.means)]):null;}
 /** The votes in the order they are shown: the one that decides comes last. Nobody learns who gave them. */
 function counting(){
  var tally=state.verdict.tally||[],most=0,out=[],k;tally.forEach(function(t){most=Math.max(most,t.n);});
  for(k=1;k<=most;k++)tally.slice().reverse().forEach(function(t){if(t.n>=k)out.push(t.id);});
  return out;
 }
 var COUNT=6000,TRUTH=9000,PAGES=[9000,10000,22000];
 /** Which picture of the current moment is on. The film titles, the vote count and the ending change with time. */
 function cut(){
  var t=since(),n;
  if(state.phase==='roles')return t<2600?'presents':t<6000?'title':t<10500?'cast':'story';
  if(state.phase==='verdict'){n=counting().length;if(t<COUNT&&n)return 'count:'+Math.min(n,Math.floor(t/(COUNT-800)*n)+1);return t<TRUTH&&state.verdict.id?'name':'truth';}
  if(state.phase==='reveal'){n=(performance.now()-ended)%(PAGES[0]+PAGES[1]+PAGES[2]);return n<PAGES[0]?'end':n<PAGES[0]+PAGES[1]&&(state.result.awards||[]).length?'awards':'clues';}
  return '';
 }
 function heading(count){var h=state.stage&&state.stage.head||{title:'',sub:''};return el('div','my-heading',[el('h1','',h.title),el('p','my-sub',h.sub),count&&state.of?progress(state.phase==='discussion'?'are ready':'have answered'):null]);}
 /** What a story shows beside its text: tiles, a table and a score. */
 function board(v,open){
  if(!v)return null;var parts=[],t=v.table,m=v.meter;
  if(m&&(m.good||m.bad||m.need)){parts.push(el('div','my-meter',[m.goodText?el('span','my-good',m.goodText+' '+m.good+' / '+m.need):null,m.badText?el('span','my-bad',m.badText+' '+m.bad+' / '+m.need):null]));}
  if(v.slots)parts.push(el('div','my-slots'+(v.slots.length>4?' my-five':''),v.slots.map(function(x){return el('span','my-slot'+(x.on?' on':''),[el('i','',x.icon),el('b','',x.text)]);})));
  if(t){
   var half=t.rows.length>12?Math.ceil(t.rows.length/2):t.rows.length,tables=[],i;
   for(i=0;i<t.rows.length;i+=half)tables.push(el('table','my-table'+(t.rows.length>8?' my-long':''),[el('tr','',[el('th')].concat(t.head.map(function(h){return el('th','',h);})))].concat(t.rows.slice(i,i+half).map(function(row){return el('tr','',[el('td','my-who',row.id?[badge(who(row.id)),el('b','',who(row.id).name)]:el('b','',row.label))].concat(row.cells.map(function(c){return el('td',String(c).length>4?'my-words':'',c);})));}))));
   parts.push(el('div','my-tables'+(tables.length>1?' my-two':''),tables));if(t.key)parts.push(el('p','my-key',t.key.map(function(k){return el('span','',k);})));
  }
  return parts.length?el('div','my-board',parts):null;
 }
 var screens={
  lobby:function(){return [message(state.words.icon,state.story?state.story.title:'Cinema Mystery',state.story?state.story.tagline:'',[state.join?el('div','my-join'+(state.players.length>12?' my-little':''),[picture(state.join.qr),el('p','',['Scan to join · room ',el('b','',state.join.code)])]):null,faces(state.players),el('p','my-sub',state.players.length+(state.players.length===1?' guest has':' guests have')+' arrived. The host starts the story.'),state.story&&state.story.how&&state.players.length<9?el('div','my-how',state.story.how.map(function(x){return el('p','',x);})):null,sound.ready()||!sound.isOn()?null:el('p','my-votes','🔊 Press any button on the TV remote for sound')])];},
  roles:function(){
   if(shown==='presents')return [el('div','my-film',[el('small','','Tonight, your friends are the stars'),el('h1','','Cinema Mystery')])];
   if(shown==='title')return [el('div','my-film',[el('h1','my-title',state.story?state.story.title:''),el('p','',state.scene.title)])];
   if(shown==='cast')return [el('div','my-film',[el('small','','Starring'),el('p','my-cast'+(state.players.length>10?' my-many':''),state.players.map(function(p){return el('span','',p.name);})),el('small','',state.stage||state.words.icon!=='🪞'?'…and somebody has a secret':'…and one of them is not alone')])];
   return [message('🎭',state.scene.title,state.scene.opening,[el('p','my-tell','Look at your phone. Keep your role secret. '+(state.villains===1?state.words.one:state.words.many.replace('{n}',state.villains))),progress('are ready')])];},
  night:function(){return [message('🌙','The palace sleeps…','Everybody: choose on your phone. Do not look at other phones.',[progress('have chosen')])];},
  morning:function(){var gone=who(state.morning.victim),clues=state.board.filter(function(c){return c.kind==='clue'&&c.night===state.night;});
   return [el('div','my-gone',[badge(gone),el('h1','',state.morning.line)]),el('div','my-clues',clues.map(function(c){return clue(c,clues.length===1);}))];},
  investigate:function(){return [el('div','my-split',[el('div','my-side',[el('div','my-icon','🔍'),el('h1','','Look for proof'),el('p','my-sub','Choose two people on your phone.'),progress('have looked')]),el('div','my-clues',latest(3).map(function(c){return clue(c);}))])];},
  task:function(){return [heading(true),board(state.stage,false)];},
  news:function(){var cards=latest(state.stage.table&&state.stage.table.rows.length>7?1:2);return [heading(false),board(state.stage,true),el('div','my-clues',cards.map(function(c){return clue(c);}))];},
  discussion:function(){
   if(state.stage){var wide=state.stage.table&&state.stage.table.rows[0].id;
    if(wide&&state.stage.table.rows.length>12)return [heading(true),board(state.stage,false),el('div','my-clues',latest(1).map(function(c){return clue(c);}))];
    return [heading(true),el('div','my-split'+(wide?' my-wide':''),[el('div','my-side',[board(state.stage,false)||faces(state.players),wide?null:faces(state.players,'my-extra')]),el('div','my-clues',latest(wide?3:3).map(function(c){return clue(c);}))])];}
   return [el('div','my-split',[el('div','my-side',[el('h1','',state.words.ask),faces(state.players),progress('are ready to vote')]),el('div','my-clues',latest(4).map(function(c){return clue(c);}))])];},
  vote:function(){return [message('🗳️','Secret vote','Vote on your phone. Nobody will see who you chose.',[progress('have voted'),faces(alive())])];},
  runoff:function(){return [message('⚖️','It is a tie!','Vote again. Only these can leave.',[el('div','my-faces my-huge',state.runoff.map(function(id){return face(who(id));})),progress('have voted')])];},
  verdict:function(){
   var v=state.verdict,p=v.id?who(v.id):null,parts=shown.split(':'),given={};
   if(parts[0]==='count'){
    counting().slice(0,Number(parts[1])).forEach(function(id){given[id]=(given[id]||0)+1;});
    return [el('div','my-center my-count',[el('h1','','The votes are in…'),el('div','my-faces my-huge'+(v.tally.length>5?' my-crowd':''),v.tally.map(function(t){return t.id;}).sort().map(function(id){return el('span','my-face'+(given[id]?'':' my-wait'),[badge(who(id)),el('b','',who(id).name),el('strong','',String(given[id]||0))]);}))])];
   }
   if(shown==='name')return [el('div','my-center my-verdict',[badge(p),el('h1','',p.name),el('p','my-sub','is…')])];
   if(!p)return [el('div','my-center my-verdict',[el('div','my-icon','🌫️'),el('h1','','Nobody leaves'),el('p','my-sub',v.tie?'The guests could not agree.':'Nobody was chosen.'),speech(v.line)])];
   return [el('div','my-center my-verdict'+(v.villain?' my-spirit my-caught':' my-wrong'),[el('div','my-shout',v.villain?state.words.caught:state.words.wrong),badge(p),el('p','my-sub',[el('b','',p.name),' '+(v.villain?state.words.was:state.words.innocent)]),speech(v.line)])];
  },
  reveal:function(){
   var r=state.result,names=state.words,spirits=r.villains.map(who),others=r.roles.filter(function(x){return x.role!=='villain';});
   var short=others.length>9,faces2=el('div','my-faces my-huge'+(spirits.length>2?' my-crowd':''),spirits.map(function(p){return el('span','my-face my-spirit',[badge(p),el('b','',p.name)]);}));
   if(shown==='end')return [el('div','my-truth my-finale',[el('h1','',(r.winner==='guests'?'🎉 ':state.words.face+' ')+r.title),faces2,speech(r.line),el('p','my-sub',r.ending)])];
   if(shown==='awards')return [el('div','my-center my-awards',[el('h1','','🏆 Tonight’s awards')].concat(r.awards.map(function(a){return el('div','my-award',[el('i','',a.icon),badge(who(a.id)),el('span','',[el('b','',who(a.id).name+' · '+a.title),el('small','',a.text)])]);})))];
   var votes=r.votes.slice(others.length>12?-1:-3).map(function(v){return (v.runoff?'Second vote: ':'Vote '+v.night+': ')+(v.totals.map(function(t){return who(t.id).name+' '+t.votes;}).join(' · ')||'nobody');});
   return [el('div','my-truth'+(others.length>9?' my-full':''),[el('h1','',(r.winner==='guests'?'🎉 ':state.words.face+' ')+r.title),faces2,short?null:el('p','my-sub',r.ending)]),
    el('div','my-split',[el('div','my-side',[el('h2','','Everybody else'),el('div','my-roles'+(others.length>9?' my-tiny':''),others.map(function(x){return el('span','my-face',[badge(who(x.id)),el('b','',who(x.id).name),el('em','',names[x.role])]);}))].concat(votes.map(function(v){return el('p','my-votes',v);}))),
     el('div','my-clues',[el('h2','','How the clues fit')].concat(r.why.slice(others.length>12?-1:others.length>9?-2:-3).map(function(w){return el('div','my-clue my-clue-why',[el('p','',w.text),el('small','','→ '+w.means)]);})))])];
  }
 };
 function draw(fresh){
  var inside=el('div','my-stage'+(fresh?' my-enter':''),screens[state.phase]());
  while(root.firstChild)root.removeChild(root.firstChild);
  root.appendChild(el('div','',null,null)).id='mysteryClock';root.appendChild(inside);return inside;
 }
 function time(){
  if(!state||root.className.indexOf('hidden')>=0)return;
  var next=cut();
  if(next!==shown){
   shown=next;draw(next.indexOf('count')!==0);
   if(next.indexOf('count')===0)sound.play('thud');else if(next==='name')sound.play('roll');else if(next==='truth')sound.play(state.verdict.villain?'caught':'wrong');else if(next==='title')sound.play('bell');
  }
  var clock=document.getElementById('mysteryClock');if(!clock)return;
  var left=state.left===null?null:state.paused?state.left:Math.max(0,deadline-performance.now()),seconds=Math.ceil(left/1000);
  var text=left===null?'':state.paused?'⏸️ Paused':Math.floor(seconds/60)+':'+(seconds%60<10?'0':'')+seconds%60;
  if(clock.textContent!==text)clock.textContent=text;
  if((state.phase==='vote'||state.phase==='runoff')&&!state.paused&&seconds<=10&&seconds>0&&seconds!==second){second=seconds;sound.play('beat');}
  if(state.phase==='verdict'||state.phase==='roles'&&shown!=='story')clock.textContent='';
  clock.className=left!==null&&!state.paused&&seconds<=10?'soon':'';
 }
 setInterval(time,250);
 window.CinemaMysteryTv={
  render:function(next){
   var before=state;state=next;deadline=next.left===null?0:performance.now()+next.left;
   var dawn=next.phase==='news'||next.phase==='morning'||next.phase==='verdict'||next.phase==='reveal'||next.phase==='investigate'||next.phase==='discussion';
   root.className='my-tv my-phase-'+next.phase+(dawn?' my-dawn':'');
   var own=next.story&&next.story.id!=='silent-mirror'?'url("images/mystery/'+next.story.id+'/scene.webp")':'';if(root.style.backgroundImage!==own)root.style.backgroundImage=own;
   if(step!==next.step&&next.phase==='reveal')ended=performance.now();
   shown=cut();var inside=draw(step!==next.step);
   if(step!==next.step&&(next.phase==='night'||next.phase==='morning'||next.phase==='news'))sound.play('bell');
   if(before&&step!==next.step&&window.CinemaFeedback&&(next.phase==='reveal'||next.phase==='morning'))window.CinemaFeedback.show(inside,next.phase==='reveal'?'victory':'reveal');
   step=next.step;time();
  },
  /** For the layout check: shows one picture of the ending. */
  page:function(n){ended=performance.now()-[0,PAGES[0],PAGES[0]+PAGES[1]][n]-50;time();},
  hide:function(){shown='';root.style.backgroundImage='';root.className='hidden';state=null;step=-1;while(root.firstChild)root.removeChild(root.firstChild);}
 };
})();
