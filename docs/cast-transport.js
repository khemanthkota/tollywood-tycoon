(function(){
 let callback, active, current, latest;
 window.CinemaCastTransport={
 ready(fn){callback=fn;if(current)fn(current.mode,current.code);},
 connect(mode,code){
 const socket={readyState:0,send(){},close(){this.readyState=3;if(active===this)active=null;}};
 active=socket;
 setTimeout(()=>{if(active!==socket)return;socket.readyState=1;socket.onopen?.();if(latest)socket.onmessage?.({data:JSON.stringify(latest)});},0);
 return socket;
 }
 };
 window.addEventListener('message',event=>{
 if(event.origin!==location.origin||event.source!==parent)return;
 const data=event.data;
 if(!data||data.kind!=='cinema-state'||!['bid','code','trivia'].includes(data.mode)||!/^\d{6}$/.test(data.code)||!data.state)return;
 latest=data.state;
 if(!current||current.mode!==data.mode||current.code!==data.code){current={mode:data.mode,code:data.code};callback?.(data.mode,data.code);}
 else if(active?.readyState===1)active.onmessage?.({data:JSON.stringify(latest)});
 });
 parent.postMessage({kind:'cinema-ready'},location.origin);
})();
