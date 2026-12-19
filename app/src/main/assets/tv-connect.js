(function(){
 const link=document.getElementById('tvLink');
 const bridge=window.CinemaLocalParty;
 if(!link||!bridge||!bridge.discoverTvs)return;
 const panel=document.createElement('div'), button=document.createElement('button'), status=document.createElement('p'), results=document.createElement('div');
 button.type='button';button.textContent='Find nearby TVs';status.setAttribute('role','status');
 const castButton=document.createElement('button');castButton.type='button';castButton.textContent='Connect Google Cast';castButton.onclick=function(){const match=room();if(match)bridge.openCastPicker(match[1],match[2]);};castButton.hidden=!bridge.openCastPicker;const guide=document.createElement('details'), summary=document.createElement('summary');summary.textContent='Other TV connection options';guide.appendChild(summary);
 const methods=[['Samsung / LG','Open the TV internet browser and enter the TV link.'],['Fire TV','Open Amazon Silk and enter the TV link, or use the Android TV receiver if installed.'],['Roku','Most Roku devices lack a general browser. Use an external HDMI-connected Cast receiver or a supported computer.'],['Apple TV','Use a Mac or iPhone with AirPlay screen mirroring of the separate browser display, or an HDMI-connected computer.'],['Any HDMI TV','Connect a laptop via HDMI and open the TV link on the laptop.']];
 methods.forEach(([name,help])=>{const p=document.createElement('p'),b=document.createElement('strong');b.textContent=name+': ';p.append(b,document.createTextNode(help));guide.appendChild(p);});
 panel.append(button,castButton,status,results,guide);link.after(panel);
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
 }else{const hint=document.createElement('p');hint.textContent=device.platform==='googlecast'?'Google Cast detected. Use Connect Google Cast; developer test-device registration may be required.':device.platform==='roku'?'Roku detected. See Other TV connection options.':device.platform==='firetv'?'Fire TV detected. Open Silk or an installed receiver.':device.platform==='samsung'?'Samsung TV detected. Open its internet browser.':'Direct launch unavailable. See Other TV connection options.';results.appendChild(hint);}
 });
 }catch(e){status.textContent='Discovery failed. Use the browser link.';}finally{button.disabled=false;}},50);
 };
})();
