
(function(){
 const select=document.getElementById('industry'),tiles=document.getElementById('industryTiles');
 if(!select||!tiles)return;
 const options=Array.from(select.options);
 const sync=()=>Array.from(tiles.children).forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.industry===select.value)));
 for(const opt of options.sort((a,b)=>Number(a.value==='all')-Number(b.value==='all'))){
  const b=document.createElement('button');b.type='button';b.dataset.industry=opt.value;
  b.textContent=opt.value==='all'?'Mix & Match':opt.textContent.split(' · ')[0];
  b.setAttribute('aria-label',opt.textContent);
  b.onclick=()=>{select.value=opt.value;select.dispatchEvent(new Event('change',{bubbles:true}));sync()};
  tiles.append(b);
 }
 select.addEventListener('change',sync);sync();tiles.hidden=false;select.hidden=true;select.previousElementSibling.hidden=true;
})();
