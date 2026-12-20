(function(){
 'use strict';
 // Only the organizer's public display link is eligible. Never copy player links or tokens.
 function roomFrom(text){
  var match=String(text||'').match(/(http:\/\/(?:\d{1,3}\.){3}\d{1,3}:8080\/tv\.html\?mode=(bid|code|trivia)&code=(\d{6}))(?!\d)/);
  if(!match)return null;
  var address=match[1].split('/')[2].split(':')[0];
  if(address.split('.').some(function(part){return Number(part)>255;}))return null;
  return {url:match[1],mode:match[2],code:match[3]};
 }
 if(typeof module==='object'&&module.exports){module.exports={roomFrom:roomFrom};return;}
 var link=document.getElementById('tvLink'), bridge=window.CinemaLocalParty;
 if(!link||!bridge||!bridge.discoverTvs)return;
 var panel=document.createElement('section'), heading=document.createElement('h3'), actions=document.createElement('div'), status=document.createElement('p'), results=document.createElement('div');
 heading.textContent='Connect to TV';panel.style.cssText='margin:12px 0;padding:12px;border:1px solid #777;border-radius:12px';
 actions.style.cssText='display:flex;flex-wrap:wrap;gap:8px';status.setAttribute('role','status');
 function button(label,handler){var b=document.createElement('button');b.type='button';b.textContent=label;b.onclick=handler;return b;}
 function room(){return roomFrom(link.textContent);}
 var scan=button('Find nearby TVs',discover);
 var cast=button('Google Cast',function(){var r=room();if(r)bridge.openCastPicker(r.mode,r.code);});
 var copy=button('Copy TV link',function(){var r=room();if(r)bridge.copyTvLink(r.mode,r.code);});
 var mirror=button('Screen sharing',function(){bridge.openSystemCastSettings();});
 cast.hidden=!bridge.openCastPicker;copy.hidden=!bridge.copyTvLink;mirror.hidden=!bridge.openSystemCastSettings;
 actions.append(scan,cast,copy,mirror);
 var hint=document.createElement('p');hint.textContent='No TV found? Open the TV link in the TV browser. Discovery is optional; keep the organizer app open and use the same regular Wi-Fi (not guest Wi-Fi).';
 var help=document.createElement('details'), summary=document.createElement('summary');summary.textContent='Other ways to connect';help.appendChild(summary);
 var methods=[
 ['TV with a browser','Enter the TV link in the TV browser (Samsung, LG, Fire TV Silk and other compatible TVs).'],
 ['Android / Google TV','Open Google Cast or install our TV receiver and enter the organizer address and room code. Cast receiver availability may depend on registration.'],
 ['Roku','A compatible Cinema Roku receiver must be installed; otherwise use a laptop or other external HDMI receiver.'],
 ['AirPlay / Smart View / Miracast','Open the TV link on a separate phone or laptop and mirror that public display with its screen-sharing controls. Do not mirror private player cards or answers.'],
 ['Any HDMI TV','Connect a laptop by HDMI and open the TV link on the laptop. This does not require TV discovery.'],
 ['Connection troubleshooting','Confirm both devices use the same reachable Wi-Fi; disable guest network isolation or disconnect a VPN if you choose. If the TV link opens but Connect does not respond, check the TV browser software.']
 ];
 methods.forEach(function(method){var p=document.createElement('p'), b=document.createElement('strong');b.textContent=method[0]+': ';p.append(b,document.createTextNode(method[1]));help.appendChild(p);});
 panel.append(heading,actions,status,results,hint,help);link.after(panel);
 var currentRoom='';
 function refresh(){var r=room(), key=r?r.url:'';panel.hidden=!r;if(key!==currentRoom){currentRoom=key;results.textContent='';status.textContent='';}}
 new MutationObserver(refresh).observe(link,{childList:true,characterData:true,subtree:true});refresh();
 function discover(){
  var requested=room();if(!requested)return;
  scan.disabled=true;status.textContent='Searching for compatible TVs… This can take several seconds.';results.textContent='';
  setTimeout(function(){
   try{
    var response=JSON.parse(bridge.discoverTvs()),devices=response.devices||[],warnings=response.warnings||[];
    if(!room()||room().url!==requested.url)return;
    status.textContent=response.error||(devices.length?'Devices found. Choose an available connection method.':'No TVs advertised on Wi-Fi. You can still use the TV link or screen sharing.');
    if(warnings.length)status.textContent+=' '+warnings.join('. ')+'.';
    devices.forEach(function(device){
     var row=document.createElement('div'),title=document.createElement('strong'),detail=document.createElement('p');
     title.textContent=(device.description||'Potential TV')+(device.address?' — '+device.address:'');row.appendChild(title);
     switch(device.platform){
      case 'lg':
       detail.textContent='LG TV detected. Try pairing, or open the TV browser.';
       if(bridge.launchLgTv&&device.address){
        var launch=button('Try LG pairing',function(){
         var r=room();if(!r||r.url!==requested.url)return;
         launch.disabled=true;scan.disabled=true;status.textContent='Approve pairing on the TV if prompted…';
         setTimeout(function(){try{status.textContent=bridge.launchLgTv(device.address,r.code,r.mode);}catch(e){status.textContent='Pairing failed. Use the TV link.';}finally{launch.disabled=false;scan.disabled=false;}},50);
        });row.appendChild(launch);
       }break;
      case 'googlecast':
       detail.textContent='Google Cast advertised. The Cast picker will show receivers compatible with this game.';
       if(bridge.openCastPicker)row.appendChild(button('Open Cast picker',function(){cast.onclick();}));break;
      case 'airplay':detail.textContent='AirPlay advertised. Use an Apple device to mirror the public browser display.';break;
      case 'roku':detail.textContent='Roku detected. Use the installed Cinema receiver or HDMI fallback.';break;
      case 'firetv':detail.textContent='Fire TV detected. Open Silk or an installed receiver.';break;
      case 'samsung':detail.textContent='Samsung TV detected. Open the browser or use Smart View with the public display.';break;
      default:detail.textContent='Network display detected. Direct launch is not verified.';
     }
     row.appendChild(detail);results.appendChild(row);
    });
   }catch(e){status.textContent='Discovery failed. The TV link and screen-sharing options are still available.';}
   finally{scan.disabled=false;}
  },50);
 }
})();
