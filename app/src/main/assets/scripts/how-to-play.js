(function(){
 'use strict';
 const $=id=>document.getElementById(id),guides=[...document.querySelectorAll('[data-guide]')];
 // One open guide at a time keeps the page short on a phone.
 guides.forEach(guide=>guide.addEventListener('toggle',()=>{if(guide.open)guides.forEach(other=>{if(other!==guide)other.open=false;});}));
 // Answers about buttons, buildings and teams come from the same list as the Help button in each game.
 document.querySelectorAll('[data-answers]').forEach(box=>box.append(window.CinemaHelp.answers(box.dataset.answers)));
 $('guideSearch').addEventListener('input',event=>{
  const text=event.target.value.trim(),results=$('guideResults');results.hidden=!text;document.querySelector('.guides').hidden=!!text;
  if(text)window.CinemaHelp.results(results,text,'');
 });
 const wanted=guides.find(guide=>guide.dataset.guide===new URLSearchParams(location.search).get('game'));
 if(wanted){wanted.open=true;wanted.scrollIntoView({block:'start'});}
 function practice(open){$('practice').hidden=!open;(open?$('practiceTitle'):$('openPractice')).focus();if(open)$('practice').scrollIntoView({block:'start'});}
 $('openPractice').addEventListener('click',()=>practice(true));
 $('closePractice').addEventListener('click',()=>practice(false));
 document.addEventListener('cinema-practice-finished',()=>practice(false));
 // Return to the game that opened this page. Opened from the home screen, the link closes the page.
 document.querySelector('[data-help-back]').addEventListener('click',event=>{if(history.length>1){event.preventDefault();history.back();}});
})();
