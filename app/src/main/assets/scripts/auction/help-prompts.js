
(function(){
const explanations={
 choosePhoto:'Select an alternative celebrity portrait. Online photos may include photographer and license credits.',
 timerStartNoBid:'Start the countdown when no one has bid. After three unanswered calls, the lot becomes unsold.',
 timerNext:'Advance to the next auction call.',
 nextSetup:'Start the auction with these players and settings.',startGame:'Begin the game with the selected players and auction rules.',
 revealNext:'Reveal the next celebrity for auction.',revealNextBottom:'Reveal the next celebrity.',
 passLot:'Skip this celebrity without selling a contract.',passLotBottom:'Skip this celebrity without a sale.',
 returnPassed:'Give previously unsold celebrities another chance.',
 introSpeak:'Play the celebrity voice introduction.',introStart:'Start the timed auction so players can bid.',
 closeAuction:'Finish bidding and award the celebrity to the highest bidder.',
 correctAuction:'Fix the recorded winner or price of an auction.',
 saveCorrection:'Save the corrected auction result.',
 timerPause:'Pause or resume the auction countdown.',
 openLiveSettings:'Adjust optional auction settings.',
 editPlayers:'Change player details.',
 backSetup:'Return to the previous setup screen.',
 practiceOpen:'Open a practice tutorial without changing your game.',
 hintsToggle:'Turn on or off gameplay hints.',
 audienceOpen:'Display the audience-friendly view.',
 tvHelp:'Learn how to display the game on a TV.',
 startWinnerReveal:'Reveal the final game winner.',
 auctionIncrement:'Change how much each new bid increases.'
};
for (const [id, description] of Object.entries(explanations)) {
 const control=document.getElementById(id);
 if (!control) continue;
 const hint=document.createElement('span');
 hint.id=id+'-description';
 hint.hidden=true;
 hint.textContent=description;
 document.body.appendChild(hint);
 control.setAttribute('aria-describedby',hint.id);
 control.title=description;
}
document.getElementById('choosePhoto')?.classList.add('photo-icon-button');
})();
