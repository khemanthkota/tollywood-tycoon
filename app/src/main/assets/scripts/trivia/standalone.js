
(()=>{'use strict';
const $=id=>document.getElementById(id);
let selected=[],position=0,points=0,current=null,finished=false;
const selector=window.CinemaTriviaSelector;
let bank=null;
try{const bundle=window.CinemaTriviaBank?window.CinemaTriviaBank.load():'';if(bundle)bank=selector.createBank(JSON.parse(bundle));}catch(_){}
$('bankStatus').textContent=bank?'Plays offline. Every round has one question from each of 10 categories.':'The question bank could not be loaded. Please restart the app.';
$('start').disabled=!bank;
function safeRead(k){try{return localStorage.getItem(k)}catch{return null}}
function safeSave(k,v){try{localStorage.setItem(k,v)}catch{}}
function showSetup(){
 current=null;finished=false;
 for(const id of ['play','finish'])$(id).classList.add('hidden');
 $('setup').classList.remove('hidden');
 $('best').textContent='Best round: '+(safeRead('cinema-mini-trivia-best')||'—')+'/10';
 $('start').focus({preventScroll:true});
}
function showQuestion(){
 current=selected[position];finished=false;
 $('activeDifficulty').textContent=current.categoryName+' · '+current.difficulty[0].toUpperCase()+current.difficulty.slice(1);
 $('number').textContent=`Question ${position+1} of ${selected.length}`;
 $('score').textContent=`Score ${points}`;
 $('meter').style.width=(100*position/selected.length)+'%';
 $('question').textContent=current.prompt;
 $('answers').replaceChildren();
 for(const opt of current.opts){
  const b=document.createElement('button');
  b.type='button';b.className='answer';b.textContent=opt;b.dataset.answer=opt;
  const shown=current;
  b.onclick=()=>{if(current===shown)answer(opt)};
  $('answers').append(b);
 }
 $('feedback').replaceChildren();$('feedback').classList.add('hidden');
 $('next').classList.add('hidden');$('next').disabled=true;
 $('next').textContent=position+1===selected.length?'See results →':'Next question →';
 $('play').classList.remove('hidden');
 $('answers').firstElementChild?.focus({preventScroll:true});
}
function answer(opt){
 if(finished||!current?.opts.includes(opt))return;
 finished=true;
 const ok=opt===current.correct;
 if(ok)points++;
 for(const b of $('answers').children){
  b.disabled=true;
  if(b.dataset.answer===current.correct){
   b.classList.add('good');b.setAttribute('aria-label',b.dataset.answer+', correct answer');
  }else if(b.dataset.answer===opt){
   b.classList.add('bad');b.setAttribute('aria-label',b.dataset.answer+', incorrect answer');
  }
 }
 $('score').textContent=`Score ${points}`;
 const fb=$('feedback'),p=document.createElement('p');
 p.textContent=(ok?'✓ Correct! ':'✗ Not quite. ')+current.explain;
 fb.append(p);
 if(current.url&&current.url.startsWith('https://')){
  const a=document.createElement('a');a.href=current.url;a.target='_blank';a.rel='noopener noreferrer';
  a.textContent='View source ↗';fb.append(a);
 }
 fb.classList.remove('hidden');
 $('next').classList.remove('hidden');$('next').disabled=false;
 $('next').focus({preventScroll:true});
 $('next').scrollIntoView({block:'nearest',behavior:'auto'});
 window.CinemaFeedback?.show(fb,ok?'correct':'incorrect');
}
function finish(){
 current=null;
 const recordKey='cinema-trivia-best-v2-'+$('industry').value+'-'+$('difficulty').value;
 const best=Math.max(points,Number(safeRead(recordKey)||0));
 safeSave(recordKey,String(best));
 safeSave('cinema-mini-trivia-best',String(Math.max(best,Number(safeRead('cinema-mini-trivia-best')||0))));
 $('play').classList.add('hidden');$('finish').classList.remove('hidden');
 $('result').textContent=`You scored ${points} / ${selected.length}`;
 $('resultDesc').textContent=`Best for this industry and difficulty: ${best}/10.`;
 $('result').focus({preventScroll:true});
 if(points>=Math.ceil(selected.length*.8))window.CinemaFeedback?.show($('finish'),'victory');
}
const HISTORY_KEY='cinema-trivia-history-v3';
function loadHistory(){try{const h=JSON.parse(safeRead(HISTORY_KEY)||'{}');return{seen:Array.isArray(h.seen)?h.seen:[],recent:Array.isArray(h.recent)?h.recent:[]}}catch(_){return{seen:[],recent:[]}}}
function newSeed(){try{return crypto.getRandomValues(new Int32Array(1))[0]}catch(_){return Math.floor(Math.random()*4294967296)|0}}
$('start').onclick=()=>{
 if(!bank)return;
 const round=selector.selectRound(bank,{industry:$('industry').value,difficulty:$('difficulty').value,seed:newSeed(),history:loadHistory()});
 if(!round.ok){alert('This selection has no questions yet for: '+round.missing.join(', ')+'. Try All six industries.');return}
 safeSave(HISTORY_KEY,JSON.stringify(round.history));
 const names={};bank.categories.forEach(c=>{names[c.id]=c.name});
 selected=round.questions.map(q=>({id:q.id,prompt:q.question,correct:q.answer,opts:q.options,explain:q.explanation,
  url:q.sources.find(s=>s.startsWith('https://')),difficulty:q.difficulty,categoryName:names[q.category]}));
 position=0;points=0;
 $('setup').classList.add('hidden');showQuestion();
};
$('report').onclick=()=>{if(!current)return;$('reportNotes').value='';$('reportDialog').showModal()};
$('cancelReport').onclick=()=>$('reportDialog').close();
$('reportForm').onsubmit=e=>{e.preventDefault();const record={id:current.id||'legacy-'+position,question:current.prompt,options:current.opts,expected:current.correct,reason:$('reportReason').value,notes:$('reportNotes').value,date:new Date().toISOString()};let reports=[];try{reports=JSON.parse(safeRead('cinema-trivia-reports')||'[]')}catch{}reports.push(record);safeSave('cinema-trivia-reports',JSON.stringify(reports));$('reportDialog').close();$('reportToast').textContent='Report saved on this device ('+reports.length+' total).';$('reportToast').classList.remove('hidden');setTimeout(()=>$('reportToast').classList.add('hidden'),3500)};

$('next').onclick=()=>{
 if(!current||!finished||$('play').classList.contains('hidden'))return;
 $('next').disabled=true;
 position++;if(position>=selected.length)finish();else showQuestion();
};
$('quit').onclick=()=>{if(confirm('End this round? Your current score will not be saved.'))showSetup()};
$('again').onclick=showSetup;
$('back').onclick=()=>{if(window.parent!==window)window.parent.location.href='?';else location.href='index.html'};
function goTriviaBack(){if(!$('play').classList.contains('hidden')){if(!confirm('Leave this trivia round? Your current score will not be saved.'))return;}if(!$('setup').classList.contains('hidden')||!$('finish').classList.contains('hidden')){if(window.parent!==window)window.parent.location.href='?';else location.href='index.html';}else showSetup()}
$('triviaBack').onclick=goTriviaBack;
$('backHome').onclick=e=>{e.preventDefault();goTriviaBack()};
showSetup();
})();
