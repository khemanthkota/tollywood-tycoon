
/* Runs before everything else and must stay plain ES5: older LG, Samsung and Fire TV browsers lack these methods. */
(function(){
 var proto=Element.prototype;
 function nodes(args){
  var out=document.createDocumentFragment();
  Array.prototype.slice.call(args).forEach(function(item){
   out.appendChild(item instanceof Node?item:document.createTextNode(String(item)));
  });
  return out;
 }
 if(!proto.append)proto.append=function(){this.appendChild(nodes(arguments));};
 if(!proto.replaceChildren)proto.replaceChildren=function(){
  var next=nodes(arguments);
  while(this.firstChild)this.removeChild(this.firstChild);
  this.appendChild(next);
 };
 if(!proto.toggleAttribute)proto.toggleAttribute=function(name,force){
  var on=arguments.length>1?!!force:!this.hasAttribute(name);
  if(on)this.setAttribute(name,'');else this.removeAttribute(name);
  return on;
 };
 /* Say so on screen if this browser still cannot run the display, instead of leaving a dead Connect button. */
 window.addEventListener('load',function(){
  if(window.CinemaTvReady)return;
  var status=document.getElementById('status');
  if(status)status.textContent='This TV browser is too old to show the game. Update the TV software, or open this page on a laptop connected by HDMI.';
 });
})();
