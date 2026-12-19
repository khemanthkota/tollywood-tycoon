(function(){
 const link=document.getElementById('tvLink');
 const bridge=window.CinemaLocalParty;
 if(!link||!bridge||!bridge.discoverTvs)return;
 const panel=document.createElement('div'), button=document.createElement('button'), status=document.createElement('p'), results=document.createElement('div');
 button.type='button';button.textContent='Find nearby TVs';status.setAttribute('role','status');
 const castButton=document.createElement('button');castButton.type='button';castButton.textContent='Connect Google Cast';castButton.onclick=function(){const match=room();if(match)bridge.openCastPicker(match[1],match[2]);};castButton.hidden=!bridge.openCastPicker;panel.append(button,castButton,status,results);link.after(panel);
 function room(){const match=link.textContent.match(/tv\.html\?mode=(bid|code|trivia)&code=(\d{6})/);return match;}
 function refresh(){panel.hidden=!room();}
 new MutationObserver(refresh).observe(link,{childList:true,characterData:true,subtree:true});refresh();
 button.onclick=function(){
 button.disabled=true;status.textContent='Searching Wi-Fi…';results.textContent='';
 setTimeout(function(){try{
 const response=JSON.parse(bridge.discoverTvs()), devices=response.devices||[];
 status.textContent=response.error||(devices.length?'Select a compatible TV.':'No devices found. Use the browser link.');
 devices.forEach(function(device){
 const row=document.createElement('p');row.textContent=(device.description||'Potential TV')+(device.address?' — '+device.address:'');results.appendChild(row);
 if(device.platform==='lg'){
 const launch=document.createElement('button');launch.type='button';launch.textContent='Connect LG TV (experimental)';
 launch.onclick=function(){const match=room();if(!match)return;launch.disabled=true;button.disabled=true;status.textContent='Approve pairing on the TV if prompted…';
 setTimeout(function(){try{status.textContent=bridge.launchLgTv(device.address,match[2],match[1]);}catch(e){status.textContent='Launch failed. Use the browser link.';}finally{launch.disabled=false;button.disabled=false;}},50);};results.appendChild(launch);
 }else{const hint=document.createElement('p');hint.textContent=device.platform==='googlecast'?'Google Cast detected. Dedicated receiver registration is pending.':'Use TV browser link for now; direct launch not supported.';results.appendChild(hint);}
 });
 }catch(e){status.textContent='Discovery failed. Use the browser link.';}finally{button.disabled=false;}},50);
 };
})();
