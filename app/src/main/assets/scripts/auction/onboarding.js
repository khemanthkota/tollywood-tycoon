
(function(){
const $=id=>document.getElementById(id),steps=['welcomeStep','playersStep','industryStep'];
function show(id){steps.forEach(x=>$(x).hidden=x!==id);window.scrollTo(0,0)}
const count=$('onboardCount');for(let i=2;i<=20;i++){const o=document.createElement('option');o.value=i;o.textContent=i+' players';count.appendChild(o)}
let draft;try{draft=JSON.parse(sessionStorage.getItem('cinemaOnboarding')||'null')}catch(e){}
if(!draft||!Array.isArray(draft.names))draft={names:['Player 1','Player 2','Player 3','Player 4'],count:4};
count.value=draft.count>=2&&draft.count<=20?draft.count:4;
function renderNames(){const n=Number(count.value);$('onboardNames').innerHTML='';for(let i=0;i<n;i++){const l=document.createElement('label');l.textContent='Player '+(i+1);const input=document.createElement('input');input.maxLength=40;input.value=draft.names[i]||'Player '+(i+1);input.placeholder='Player '+(i+1);input.addEventListener('input',()=>{draft.names[i]=input.value;save()});l.appendChild(input);$('onboardNames').appendChild(l)}draft.count=n;save()}
function save(){sessionStorage.setItem('cinemaOnboarding',JSON.stringify(draft))}
count.addEventListener('change',renderNames);renderNames();
$('welcomeNext').addEventListener('click',()=>show('playersStep'));$('playersBack').addEventListener('click',()=>show('welcomeStep'));$('playersNext').addEventListener('click',()=>{save();show('industryStep')});$('industryBack').addEventListener('click',()=>show('playersStep'));
document.querySelectorAll('.industry-card').forEach(a=>a.addEventListener('click',()=>save()));
})();
