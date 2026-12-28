/* Suspense sounds for Cinema Mystery on the TV: made by the browser, no recordings. Plain ES5. A TV browser plays them only after a button was pressed. */
(function(){
 'use strict';
 var audio=null,on=true,key='cinema-mystery-sound';
 try{on=localStorage.getItem(key)!=='off';}catch(e){}
 function ready(){return !!audio&&audio.state==='running';}
 function unlock(){
  var Context=window.AudioContext||window.webkitAudioContext;if(!Context||!on)return;
  try{if(!audio)audio=new Context();if(audio.resume)audio.resume();}catch(e){audio=null;}
 }
 function tone(from,to,at,length,loud,type){
  var start=audio.currentTime+at,wave=audio.createOscillator(),gain=audio.createGain();
  wave.type=type||'sine';wave.frequency.setValueAtTime(from,start);wave.frequency.exponentialRampToValueAtTime(to,start+length);
  gain.gain.setValueAtTime(.0001,start);gain.gain.exponentialRampToValueAtTime(loud,start+.015);gain.gain.exponentialRampToValueAtTime(.0001,start+length);
  wave.connect(gain);gain.connect(audio.destination);wave.start(start);wave.stop(start+length+.02);
 }
 var sounds={
  beat:function(){tone(70,38,0,.16,.5);tone(62,34,.22,.2,.4);},
  thud:function(){tone(130,45,0,.22,.5);},
  roll:function(){for(var i=0;i<34;i++)tone(105,80,i*.085,.09,.08+i*.008,'triangle');},
  caught:function(){tone(65,33,0,1.6,.6);tone(196,196,0,1.4,.16,'sawtooth');tone(233,233,.02,1.4,.14,'sawtooth');tone(294,294,.5,1.3,.16,'triangle');tone(392,392,.75,1.4,.16,'triangle');},
  wrong:function(){tone(220,110,0,1.2,.25,'sawtooth');tone(208,98,.05,1.3,.2,'sawtooth');},
  bell:function(){[0,1.1].forEach(function(at){tone(392,390,at,1.6,.2);tone(784,780,at,1,.08);tone(1175,1170,at,.5,.05);});}
 };
 function play(name){if(!on||document.hidden||!ready()||!sounds[name])return;try{sounds[name]();}catch(e){}}
 document.addEventListener('click',unlock,true);document.addEventListener('keydown',unlock,true);
 window.CinemaMysterySound={play:play,isOn:function(){return on;},toggle:function(){on=!on;try{localStorage.setItem(key,on?'on':'off');}catch(e){}if(on)unlock();return on;},ready:function(){return on&&ready();}};
})();
