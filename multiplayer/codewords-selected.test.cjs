const {test}=require('node:test');
const assert=require('node:assert/strict');
const vm=require('node:vm');
const {readFileSync}=require('node:fs');
const file=name=>readFileSync(require.resolve('../app/src/main/assets/'+name),'utf8');
function fragment(text,start,end){return text.slice(text.indexOf(start),text.indexOf(end,text.indexOf(start)));}
function ui(){
 const elements=new Map();
 function element(){return {children:[],dataset:{},attrs:{},classList:{toggle(){},remove(){},add(){}},textContent:'',
  append(...items){this.children.push(...items);},appendChild(c){this.children.push(c);},replaceChildren(){this.children=[];},
  setAttribute(k,v){this.attrs[k]=v;},contains(){return false;},addEventListener(){},focus(){}};}
 const $=id=>{if(!elements.has(id))elements.set(id,element());return elements.get(id);};
 return {$,document:{body:element(),activeElement:null,createElement:element,createTextNode:v=>v}};
}
const cards=[{name:'Red chosen',color:'red',open:true},{name:'Blue chosen',color:'blue',open:true},{name:'Neutral chosen',color:'neutral',open:true},{name:'Red available',color:'red',open:false},{name:'Black hidden',color:'assassin',open:false}];
const masked=cards.map(c=>({...c,color:c.open?c.color:null}));
function marks(tile){return tile.children.flatMap(x=>typeof x==='object'?x.children||[]:[]).filter(x=>x.className==='picked-mark');}
function verify(board,privateKey){
 for(let i=0;i<3;i++){
  const tile=board.children[i];assert.match(tile.className,/\brevealed\b/);assert.equal(marks(tile).length,1);assert.equal(marks(tile)[0].textContent,'✓');
  assert.match(tile.attrs['aria-label'],/selected$/);
 }
 for(let i=3;i<5;i++){
  const tile=board.children[i];assert.doesNotMatch(tile.className,/\brevealed\b/);assert.equal(marks(tile).length,0);
 }
 assert.equal(board.children[4].className.includes('assassin'),privateKey);
}
test('both captains can distinguish selected cards from either team, neutral and available cards',()=>{
 const source=fragment(file('scripts/codewords/lan.js'),'function render(){',"$('host').onclick");
 for(const role of ['redCaptain','blueCaptain']){
  const page=ui(),state={code:'123456',cards,turn:'red',members:[],revealSeq:3};
  vm.runInNewContext(source+';render();',{...page,state,host:false,role,pictures:{},ws:{readyState:1},WebSocket:{OPEN:1}});
  verify(page.$('board'),true);assert.match(page.$('board').children[4].className,/secret/);
  assert.ok(page.$('board').children.every(c=>c.disabled));
 }
});
test('normal player sees only revealed colors and cannot select an already used card',()=>{
 const page=ui(),state={code:'123456',cards:masked,turn:'red',members:[],revealSeq:3};
 vm.runInNewContext(fragment(file('scripts/codewords/lan.js'),'function render(){',"$('host').onclick")+';render();',{...page,state,host:false,role:'red',pictures:{},ws:{readyState:1},WebSocket:{OPEN:1}});
 verify(page.$('board'),false);assert.equal(page.$('board').children[0].disabled,true);assert.equal(page.$('board').children[3].disabled,false);
});
test('single-device captain key and guesser view use the same selected marks',()=>{
 const source=fragment(file('scripts/codewords/standalone.js'),'function render(){','function guess(');
 const teamNames={red:'Red',blue:'Blue',neutral:'Neutral',assassin:'Black'};
 for(const key of [true,false]){
  const page=ui(),game={key,cards,turn:'red',winner:null};
  vm.runInNewContext(source+';render();',{...page,game,teamNames,updateClock(){}});
  verify(page.$('board'),key);
 }
});
test('public TV and shared screen mark chosen cards without revealing any unchosen colors',()=>{
 const page=ui(),s={cards,turn:'red'};
 vm.runInNewContext(fragment(file('scripts/tv/display.js'),'function renderCode(s){','let previousLot=')+';renderCode(s);',{...page,s,cinemaReveal(){},pict:{}});
 verify(page.$('board'),false);
});
