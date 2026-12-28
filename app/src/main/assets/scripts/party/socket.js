/*
 * Opens the connection to a party. On Wi-Fi it is a plain WebSocket to the host phone. Online it also asks the server
 * "ping" twice a minute: the server answers without waking the room, silent connections are not cut off, and a
 * connection that died without a word is noticed. Kept in plain ES5 for older TV browsers.
 */
(function(){
 'use strict';
 var phonePage=/:8080$/.test(location.origin||''),web=/^https?:$/.test(location.protocol);
 function online(){return web&&!phonePage;}
 function address(origin,code){return origin.replace(/^http/,'ws')+'/ws?'+(code?'code='+encodeURIComponent(code):'create=1');}
 function open(url){
  var ws=new WebSocket(url);
  if(!/\/ws\?/.test(url)||!ws.addEventListener)return ws;
  var asked=0,timer=setInterval(function(){
   if(ws.readyState!==1)return;
   if(asked){clearInterval(timer);var lost=ws.onclose;ws.onclose=null;ws.close();if(lost)lost.call(ws,{code:1006});return;}
   asked=1;ws.send('ping');
  },30000);
  ws.addEventListener('message',function(){asked=0;});
  ws.addEventListener('close',function(){clearInterval(timer);});
  return ws;
 }
 window.CinemaPartySocket={open:open,online:online,address:address};
})();
