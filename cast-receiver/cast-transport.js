/* Gives the TV screen its game state from the Cast page around it instead of from the phone's Wi-Fi server. */
(function(){
 var active,current,latest,loaded=false;
 window.CinemaCastTransport={connect:function(){
  var socket={readyState:0,send:function(){},close:function(){this.readyState=3;if(active===this)active=null;}};
  active=socket;
  setTimeout(function(){if(active!==socket)return;socket.readyState=1;if(socket.onopen)socket.onopen();deliver();},0);
  return socket;
 }};
 function deliver(){if(latest&&active&&active.readyState===1&&active.onmessage)active.onmessage({data:JSON.stringify(latest)});}
 function join(){
  if(!loaded||!current)return;
  document.getElementById('mode').value=current.mode;document.getElementById('room').value=current.code;document.getElementById('join').click();
 }
 window.addEventListener('message',function(event){
  if(event.origin!==location.origin||event.source!==parent)return;
  var data=event.data;
  if(!data||data.kind!=='cinema-state'||['bid','code','trivia','party'].indexOf(data.mode)<0||!/^\d{6}$/.test(data.code)||!data.state)return;
  latest=data.state;
  if(!current||current.mode!==data.mode||current.code!==data.code||!active){current={mode:data.mode,code:data.code};join();}
  else deliver();
 });
 window.addEventListener('load',function(){loaded=true;parent.postMessage({kind:'cinema-ready'},location.origin);});
})();
