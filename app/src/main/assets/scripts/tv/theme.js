
(()=>{'use strict';
 const key='cinema.tv.visualTheme', root=document.documentElement;
 const fields=[document.getElementById('tvThemeSetup'),document.getElementById('tvThemeLive')];
 const allowed=['CINEMATIC','MIDNIGHT','GOLDEN'];
 function apply(value,save){
   const theme=allowed.includes(value)?value:'CINEMATIC';
   root.setAttribute('data-cinema-theme',theme);
   fields.forEach(field=>{field.value=theme});
   if(save){try{localStorage.setItem(key,theme)}catch(e){}}
 }
 let initial=root.getAttribute('data-cinema-theme');
 try{initial=localStorage.getItem(key)||initial}catch(e){}
 apply(initial,false);
 fields.forEach(field=>field.addEventListener('change',()=>apply(field.value,true)));
})();
