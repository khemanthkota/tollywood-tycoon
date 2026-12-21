
(()=>{'use strict';const $=id=>document.getElementById(id);
const banks={
tollywood:['Prabhas','Baahubali','RRR','Rajamouli','Allu Arjun','Pushpa','NTR','Ram Charan','Mahesh Babu','Pokiri','Chiranjeevi','Samantha','Anushka','Eega','Nani','Jersey','Rangasthalam','Sukumar','Trivikram','Kalki','Salaar','Magadheera','Devara','Pawan Kalyan','Arjun Reddy','Sai Pallavi','Sankranthiki Vasthunam','Ala Vaikunthapurramuloo','Kushi','Gabbar Singh'],
bollywood:['Sholay','Dangal','Aamir Khan','Shah Rukh Khan','Kajol','Lagaan','Dilwale Dulhania Le Jayenge','3 Idiots','Karan Johar','Hrithik Roshan','Krrish','Deepika Padukone','Pathaan','Jawan','Ranveer Singh','Gully Boy','Bajirao Mastani','Sanjay Leela Bhansali','Kareena Kapoor','Andhadhun','Ayushmann Khurrana','Queen','Kangana Ranaut','Zindagi Na Milegi Dobara','Farhan Akhtar','Don','Piku','Barfi','Rockstar','Tamasha'],
hollywood:['Titanic','Avatar','James Cameron','Inception','Christopher Nolan','Batman','Joker','Iron Man','Avengers','Spider-Man','Tom Cruise','Mission Impossible','Jurassic Park','Steven Spielberg','Harry Potter','Hogwarts','Star Wars','Darth Vader','Frozen','Elsa','Toy Story','Woody','The Matrix','Keanu Reeves','John Wick','Oppenheimer','Barbie','Interstellar','The Lion King','Gladiator'],
kollywood:['Rajinikanth','Vijay','Ajith','Kamal Haasan','Vikram','Leo','Jailer','Enthiran','Sivaji','Master','Kaithi','Lokesh Kanagaraj','Vikram Vedha','Dhanush','Asuran','Vada Chennai','Suriya','Soorarai Pottru','Jai Bhim','Nayanthara','Trisha','Ponniyin Selvan','Mani Ratnam','Anirudh','AR Rahman','Mersal','Kaththi','Ghilli','96','Indian'],
mollywood:['Mohanlal','Mammootty','Fahadh Faasil','Dulquer Salmaan','Premam','Drishyam','Manjummel Boys','Aavesham','Bangalore Days','Kumbalangi Nights','Minnal Murali','Tovino Thomas','Prithviraj','Lucifer','Empuraan','Nivin Pauly','Sai Pallavi','Nazriya','Parvathy','The Great Indian Kitchen','Jallikattu','Aadujeevitham','Basil Joseph','Ustad Hotel','Charlie','Bheeshma Parvam','2018','Anjaam Pathiraa','Hridayam','Home'],
sandalwood:['Yash','KGF','Rocky Bhai','Rishab Shetty','Kantara','Rakshit Shetty','777 Charlie','Kirik Party','Sudeep','Darshan','Puneeth Rajkumar','Appu','Shiva Rajkumar','Upendra','Ugramm','Prashanth Neel','Salaar','Vikrant Rona','RangiTaranga','Garuda Gamana Vrishabha Vahana','Ulidavaru Kandanthe','Lucia','Dia','Mungaru Male','Ganesh','Kiccha','Bell Bottom','Avane Srimannarayana','Sapta Sagaradaache Ello','Hombale Films']};
const {codewordOutcome}=window.CinemaRules;
const teamNames={red:'Red',blue:'Blue',neutral:'Neutral',assassin:'Black card'};
let game=null,clockInterval=null;

function shuffle(a){
 a=[...a];
 for(let i=a.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[a[i],a[j]]=[a[j],a[i]]}
 return a;
}
function stopClock(){clearInterval(clockInterval);clockInterval=null}
function resumeClock(){
 if(clockInterval!==null||document.hidden||!game?.seconds||game.winner)return;
 clockInterval=setInterval(()=>{
  game.remaining--;
  if(game.remaining<=0){nextTurn('Time is up.');return}
  updateClock();
 },1000);
}
function resetClock(){
 stopClock();game.remaining=game.seconds;resumeClock();
}
function nextTurn(note='Turn ended.'){
 if(!game||game.winner)return;
 game.key=false;game.turn=game.turn==='red'?'blue':'red';
 game.note=note;resetClock();render();
}
function updateClock(){$('clock').textContent=game.seconds?game.remaining+'s':'Off'}
function render(){
 if(!game)return;
 $('redLeft').textContent=game.cards.filter(c=>c.color==='red'&&!c.open).length;
 $('blueLeft').textContent=game.cards.filter(c=>c.color==='blue'&&!c.open).length;
 $('turn').textContent=game.winner?teamNames[game.winner]+' wins':game.turn.toUpperCase();
 updateClock();$('message').textContent=game.note;
 $('captain').textContent=game.key?'🔐 Hide captain key':'🔒 Captain: reveal secret key';
 $('captain').disabled=!!game.winner;
 $('end').disabled=!!game.winner;
 $('keyNotice').classList.toggle('hide',!game.key);

 const board=$('board');
 const previousFocus=board.contains(document.activeElement)?Number(document.activeElement.dataset.card):-1;
 board.replaceChildren();
 game.cards.forEach((card,i)=>{
  const shown=card.open||game.key;
  const button=document.createElement('button');
  button.className='tile'+(shown?' '+card.color:'')+(game.key&&!card.open?' preview':'')+(card.open?' revealed':'');
  button.textContent=card.name;
  if(shown){
   const team=document.createElement('span');
   team.className='codewords-team';
   if(card.open){const mark=document.createElement('span');mark.className='picked-mark';mark.textContent='✓';mark.setAttribute('aria-hidden','true');team.append(mark,document.createTextNode(teamNames[card.color]));}else team.textContent=teamNames[card.color];
   button.append(team);
  }
  button.type='button';button.title=card.name;button.dataset.card=i;
  button.disabled=card.open||!!game.winner||game.key;
  button.setAttribute('aria-label',card.name+(shown?', '+teamNames[card.color]:'')+(card.open?', selected':', not selected'));
  button.addEventListener('click',()=>guess(i));
  board.appendChild(button);
 });
 if(previousFocus>=0){
  const buttons=[...board.children];
  const next=buttons.slice(previousFocus).concat(buttons.slice(0,previousFocus)).find(button=>!button.disabled);
  (next||$('restart')).focus({preventScroll:true});
 }
}
function guess(i){
 const card=game?.cards[i];
 if(!card||card.open||game.key||game.winner)return;
 const outcome=codewordOutcome(game.cards,card,game.turn);
 card.open=true;
 if(outcome.winner){
  game.winner=outcome.winner;
  game.note=(card.color==='assassin'?'Black card! ':'All '+teamNames[outcome.winner]+' cards found. ')+teamNames[outcome.winner]+' wins!';
  stopClock();
 }else if(outcome.turn!==game.turn){
  game.turn=outcome.turn;
  game.note=(card.color==='neutral'?'Neutral card. ':'Opponent card. ')+teamNames[game.turn]+' team takes over.';
  resetClock();
 }else{
  game.note='Correct! Continue guessing or end turn.';
 }
 render();
 window.CinemaFeedback?.show($('message'),outcome.winner?'victory':outcome.kind);
}
function create(){
 const selected=$('industry').value;
 const pool=selected==='mix'?Object.values(banks).flat():banks[selected];
 const names=shuffle([...new Set(pool)]).slice(0,25);
 if(names.length!==25){alert('Not enough unique cards');return}
 const colors=shuffle([...Array(9).fill('red'),...Array(8).fill('blue'),...Array(7).fill('neutral'),'assassin']);
 game={cards:names.map((name,i)=>({name,color:colors[i],open:false})),turn:'red',winner:null,key:false,
  seconds:Number($('timer').value),remaining:0,note:'Red starts. Your captain gives a clue, then teammates guess.'};
 $('setup').classList.add('hide');
 $('play').classList.remove('hide');
 resetClock();render();$('captain').focus({preventScroll:true});
}
function mayClear(){return !game||!!game.winner||confirm('End this board and clear the current guesses?')}
$('new').addEventListener('click',create);
$('restart').addEventListener('click',()=>{if(mayClear())create()});
$('changeSetup').addEventListener('click',()=>{
 if(!mayClear())return;
 stopClock();game=null;
 $('play').classList.add('hide');$('setup').classList.remove('hide');$('new').focus();
});
$('captain').addEventListener('click',()=>{
 if(!game||game.winner)return;
 if(!game.key&&!confirm('Is the screen hidden from guessers and the TV?'))return;
 game.key=!game.key;render();
});
$('end').addEventListener('click',()=>nextTurn());
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopClock();else resumeClock()});

})();
