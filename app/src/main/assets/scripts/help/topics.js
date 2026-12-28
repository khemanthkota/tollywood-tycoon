/* Help for every game, in one place. Web pages, party guests and Cinema Empire all read this file. Keep it valid JSON between the braces. */
window.CinemaHelpTopics = {
 "guides": {
  "auction": {
   "title": "Cinema Auction",
   "goal": "Win stars at auction, make movies with them and finish with the highest total profit.",
   "steps": [
    "Enter the player names and pick a film industry.",
    "Tap Start Auction, then Reveal next surprise, then Start Bidding.",
    "Tap your own name to bid. After three calls the highest bidder wins.",
    "Win at least one director, one actor and one actress each.",
    "Tap Finish auction, build your movies and reveal the winner."
   ]
  },
  "empire": {
   "title": "Cinema Empire",
   "goal": "Run a film studio. Make movies, earn a profit and build your own film city.",
   "steps": [
    "Open Produce. Write your own story or buy a script.",
    "Choose a genre, a director, a lead actor and a lead actress.",
    "Open Plan film crew, check the total and keep some cash spare.",
    "Tap Greenlight and let the clock run through shooting and editing.",
    "Release the movie, then use the profit to build your studio."
   ]
  },
  "trivia": {
   "title": "Trivia Break",
   "goal": "Answer 10 film questions and beat your best score.",
   "steps": [
    "Choose a difficulty and a film industry.",
    "Tap Start, then pick one of the four answers.",
    "You see the correct answer straight away. Each one you get right is a point."
   ]
  },
  "codewords": {
   "title": "Cinema Codewords",
   "goal": "Two teams race to find their own words on a board of 25.",
   "steps": [
    "Split into Red and Blue. Each team picks one captain.",
    "Only the captains look at the secret colors.",
    "The captain says one word and a number, such as “Epic, 2”.",
    "Teammates tap the cards they think match.",
    "Find all your cards first to win. Never tap the black card."
   ]
  },
  "party": {
   "title": "Party play",
   "goal": "Play Cinema Auction, Trivia and Codewords together, each on your own phone.",
   "steps": [
    "Connect every phone to the same Wi-Fi or hotspot.",
    "One person opens Party in the app and taps Host party.",
    "Friends scan the QR code and type their names.",
    "The host picks a game and everyone moves into it.",
    "Use Play for your turn and Menu to switch games."
   ]
  }
 },
 "topics": [
  {
   "game": "auction",
   "group": "Bidding",
   "q": "How do I bid?",
   "a": "Tap your own name. Each tap offers one step more than the last bid, usually 100K CC. You cannot bid more than you have left.",
   "k": "raise offer name chip"
  },
  {
   "game": "auction",
   "group": "Bidding",
   "q": "What does Start Bidding do?",
   "a": "It starts the countdown when nobody has bid yet. After three calls with no bid, the star goes unsold.",
   "k": "timer begin",
   "control": "timerStartNoBid"
  },
  {
   "game": "auction",
   "group": "Bidding",
   "q": "What does Pass do?",
   "a": "It skips this star with no sale. You can only pass before someone bids.",
   "k": "skip no sale",
   "control": "passLot"
  },
  {
   "game": "auction",
   "group": "Bidding",
   "q": "What is the second-chance auction?",
   "a": "When every star has been shown, unsold stars can come back once. The organizer can set a new starting price for each.",
   "k": "unsold return again",
   "control": "returnPassed"
  },
  {
   "game": "auction",
   "group": "Bidding",
   "q": "Someone tapped the wrong name. Can I fix it?",
   "a": "Yes. Award the star first, then tap Correct winner / price and choose the right player or amount.",
   "k": "mistake undo correct",
   "control": "correctAuction"
  },
  {
   "game": "auction",
   "group": "Bidding",
   "q": "How do I change the bid step?",
   "a": "Open Auction tools & purchases, then Change bid amount. Pick a step from 10K to 500K CC or type your own amount.",
   "k": "increment custom amount",
   "control": "auctionIncrement"
  },
  {
   "game": "auction",
   "group": "Buttons",
   "q": "What do Pause and Next call do?",
   "a": "Pause stops the countdown until you tap it again. Next call appears when the organizer controls the calls and moves to the next one.",
   "k": "timer stop resume",
   "control": "timerPause"
  },
  {
   "game": "auction",
   "group": "Buttons",
   "q": "What is History?",
   "a": "It lists every bid made on this star.",
   "k": "bids list",
   "control": "historyShortcut"
  },
  {
   "game": "auction",
   "group": "Buttons",
   "q": "What is Battle?",
   "a": "It switches to a view that puts the bidding players front and center. The rules stay the same.",
   "k": "view versus",
   "control": "battleViewToggle"
  },
  {
   "game": "auction",
   "group": "Buttons",
   "q": "What is Audience display?",
   "a": "A large view with the star, the top bid and the clock. Mirror your phone to a TV so everyone can watch.",
   "k": "tv screen",
   "control": "audienceOpen"
  },
  {
   "game": "auction",
   "group": "Buttons",
   "q": "Where can I see who bought whom?",
   "a": "Open Auction tools & purchases. Pick a player to see their stars and the money they have left.",
   "k": "purchases budget inventory",
   "control": "purchasePlayer"
  },
  {
   "game": "auction",
   "group": "Buttons",
   "q": "What does Practice tutorial do?",
   "a": "It runs a short pretend auction. Your real game does not change.",
   "k": "learn",
   "control": "practiceOpen"
  },
  {
   "game": "auction",
   "group": "Money and movies",
   "q": "Why can I only bid 9,000K CC?",
   "a": "You start with 10,000K CC, and 1,000K CC is kept aside to make your first movie.",
   "k": "budget reserve"
  },
  {
   "game": "auction",
   "group": "Money and movies",
   "q": "What do I need for a movie?",
   "a": "One director, at least one actor and at least one actress that you won. Production must be at least 30% of what the cast cost.",
   "k": "cast rules minimum"
  },
  {
   "game": "auction",
   "group": "Money and movies",
   "q": "How much should I spend on production?",
   "a": "At least 30% of the cast cost. Spending more than 2,500K CC adds cost but earns nothing extra.",
   "k": "budget production"
  },
  {
   "game": "auction",
   "group": "Money and movies",
   "q": "Who wins?",
   "a": "The player with the highest total profit. Stars you bought but did not use still count as a cost.",
   "k": "winner profit score"
  },
  {
   "game": "auction",
   "group": "Money and movies",
   "q": "Can two players win the same star?",
   "a": "Yes, if the star has more than one contract. Each contract is sold separately and works in one movie.",
   "k": "contract duplicate"
  },
  {
   "game": "auction",
   "group": "Money and movies",
   "q": "What is CC?",
   "a": "Cine Credits, the pretend money in this app. 1K CC is 1,000 credits. No real money is used.",
   "k": "currency credits"
  },
  {
   "game": "auction",
   "group": "Saving",
   "q": "Is my auction saved?",
   "a": "Yes, on this phone, after every change. Each film industry keeps its own game. Tap Resume Game to continue.",
   "k": "continue resume close",
   "control": "resumeGame"
  },
  {
   "game": "empire",
   "group": "Screens",
   "q": "What are the five tabs?",
   "a": "Studio is your film city and buildings. Produce is where you make movies. Market shows audiences, rivals and talent. Assets has equipment and theaters. Career has your films, money history and awards.",
   "k": "navigation bottom menu"
  },
  {
   "game": "empire",
   "group": "Screens",
   "q": "How does the clock work?",
   "a": "Tap the pause sign or speed at the top. 1× is slow and higher speeds pass days faster. Nothing happens while it is paused, or while the game is closed.",
   "k": "time speed days pause"
  },
  {
   "game": "empire",
   "group": "Screens",
   "q": "Why did the clock stop?",
   "a": "Something needs your decision, such as a problem on set. Open Produce, choose an answer and start the clock again. Urgent deadlines can also pause it.",
   "k": "paused stuck deadline incident"
  },
  {
   "game": "empire",
   "group": "Screens",
   "q": "What is the number at the top?",
   "a": "Cash you can spend now. Money kept for films, wages and bills is already taken out. Tap it to see your finances.",
   "k": "cash balance header"
  },
  {
   "game": "empire",
   "group": "Screens",
   "q": "What is in the ⋮ menu?",
   "a": "Studio finances, the Learning center, theme and sound, and Deadline alerts.",
   "k": "more settings audio"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "What does Greenlight do?",
   "a": "It approves the film, books the cast and starts the clock. From then on the agreed prices stay fixed.",
   "k": "start approve film"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "Do I need a second lead or a villain?",
   "a": "No. Only the lead actor and lead actress are required. An unnamed actor plays any role you leave empty.",
   "k": "antagonist supporting optional"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "What is Plan film crew?",
   "a": "The list of jobs your film needs. For each job you use your own staff, hire a freelancer or pay another studio.",
   "k": "crafts outsource freelance in-house"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "What does Auto-plan open roles do?",
   "a": "It fills the empty jobs for you within your budget. Look at the total before you accept. Optimize can also replace bookings you already chose.",
   "k": "automatic crew optimize"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "What does Park movie do?",
   "a": "It puts a film on hold so you can work on another. Its cast and budget stay booked.",
   "k": "two films hold resume"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "How do streaming (OTT) offers work?",
   "a": "A service pays for your movie. Check the amount, the payment date and when the offer ends. A streaming-only deal means no cinema release.",
   "k": "rights counter sell netflix"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "What does Counter +20% do?",
   "a": "It asks the buyer for 20% more. They may accept or refuse, and a more trusted studio gets further.",
   "k": "negotiate offer"
  },
  {
   "game": "empire",
   "group": "Making a movie",
   "q": "When should I release?",
   "a": "Holidays fill more seats, but rivals like them too. Compare the dates shown before the premiere.",
   "k": "date festival premiere"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "Why should I own buildings?",
   "a": "They make every film cheaper, other studios rent them, and they earn bonus coins. Each room and its equipment has five levels.",
   "k": "rooms facility benefits",
   "id": "buildings"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What is the Soundstage building for?",
   "a": "For sets, acting, stunts, dance, props and special effects made on set. Choose it first if you make action or big-set films.",
   "k": "studio room craft",
   "id": "building-SOUNDSTAGE"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What is the Camera building for?",
   "a": "For cameras, camera movement and lighting. Every film needs these, so it is a good first building.",
   "k": "studio room craft",
   "id": "building-CAMERA"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What is the Sound building for?",
   "a": "For recording on set, music, singing, sound design and dubbing. Useful for musicals and romance.",
   "k": "studio room craft",
   "id": "building-SOUND"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What is the Office building for?",
   "a": "For writing, directing, casting, locations, transport and planning. It helps before shooting starts.",
   "k": "studio room craft",
   "id": "building-OFFICE"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What is the Costume building for?",
   "a": "For costumes, makeup and hair. It is small and among the cheaper ones to fill.",
   "k": "studio room craft",
   "id": "building-COSTUME"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What is the Editing building for?",
   "a": "For editing, visual effects and color. Every film passes through it after shooting.",
   "k": "studio room craft",
   "id": "building-EDITING"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What is the Release building for?",
   "a": "For publicity and distribution. It helps when your film goes to cinemas.",
   "k": "studio room craft",
   "id": "building-RELEASE"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What does the Research Center do?",
   "a": "It unlocks 21 pieces of advanced equipment, three for each building. Research one, wait for it to finish, then install it. Each piece makes films cheaper.",
   "k": "technology lab advanced",
   "id": "building-RESEARCH"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "How do I make films 70% cheaper?",
   "a": "Bring every room and all equipment to the top level, then research and install all advanced equipment. It usually takes many years of play.",
   "k": "discount cost production"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What are the coins over my buildings?",
   "a": "A bonus from everything you own. It grows each game day and never stops. Tap any coin to collect from every building.",
   "k": "bonus rent collect all"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What does Auto-rent do?",
   "a": "Other studios book that item in its spare hours and pay you right away. Your own films can still use it. Turn it off for any item you like.",
   "k": "rental lease switch"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What does Rent to another studio do?",
   "a": "You are paid at once, but that gear gives your own films no discount until the booking ends.",
   "k": "book out rental"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "What does the condition % mean?",
   "a": "How worn a building is. Under 80% it saves and earns less. Under 30% it closes until you repair it.",
   "k": "wear repair closed maintenance"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "Which care plan should I choose?",
   "a": "Full care costs the least over time. Half care and no care save a little now, but the building wears out faster. Unpaid bills count as no care.",
   "k": "upkeep maintenance half none"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "When is a good time to buy?",
   "a": "In a slow year, when building prices are below normal. The shop and the Theaters screen tell you how prices stand.",
   "k": "price inflation market boom"
  },
  {
   "game": "empire",
   "group": "Buildings",
   "q": "Are theaters worth it?",
   "a": "They are a slow, steady income. A theater needs at least four years to earn back its price. Bigger cities cost more and earn more.",
   "k": "cinema hall city lease build"
  },
  {
   "game": "empire",
   "group": "Staff and teams",
   "q": "What do specialists do?",
   "a": "A specialist is your own expert for one job, such as editing. They work on your films for no extra fee and do better work with your own equipment. You pay a monthly wage.",
   "k": "staff employee hire recruit"
  },
  {
   "game": "empire",
   "group": "Staff and teams",
   "q": "What is a temporary contract?",
   "a": "You pay once and the specialist works for you until the end date, with no monthly wage.",
   "k": "contract days"
  },
  {
   "game": "empire",
   "group": "Staff and teams",
   "q": "What do managers do?",
   "a": "A manager looks after one department, suggests crew choices and sends birthday gifts to stars. You can hire them after five films.",
   "k": "department delegate"
  },
  {
   "game": "empire",
   "group": "Staff and teams",
   "q": "Should I hire everyone at once?",
   "a": "No. Wages are due every month even when no film is running. Hire for the jobs you use most and grow slowly.",
   "k": "salary broke wages"
  },
  {
   "game": "empire",
   "group": "Staff and teams",
   "q": "How do I improve my team?",
   "a": "Train your specialists and give them films to work on. Better equipment for their job helps too.",
   "k": "train skill quality"
  },
  {
   "game": "empire",
   "group": "Money",
   "q": "What is credibility?",
   "a": "How much people trust your studio. Profitable films raise it and losses lower it. It makes loans cheaper and deals better.",
   "k": "trust reputation"
  },
  {
   "game": "empire",
   "group": "Money",
   "q": "I ran out of money. What now?",
   "a": "Collect your coins first. Then use the recovery options: a loan, selling or mortgaging equipment, or dismissing staff. Closing the studio is the last resort.",
   "k": "broke bankrupt recovery debt"
  },
  {
   "game": "empire",
   "group": "Money",
   "q": "Why did my hit film earn so little?",
   "a": "Ticket sales are shared with cinemas. Only your share and the rights money count as your income.",
   "k": "gross share box office"
  },
  {
   "game": "empire",
   "group": "Money",
   "q": "Why do prices keep rising?",
   "a": "Prices go up about 4% each game year. Your rents and earnings rise too. Careers started under the older rules keep fixed prices.",
   "k": "inflation yearly cost"
  },
  {
   "game": "empire",
   "group": "Money",
   "q": "Which difficulty should I choose?",
   "a": "Accessible gives more starting cash and cheaper loans. Expert gives less of both. You can change it only before your first day.",
   "k": "easy hard start"
  },
  {
   "game": "empire",
   "group": "Photos and posters",
   "q": "Can I use my own pictures?",
   "a": "Yes. Open a person, pick a look in their photo album and add a photo. In Assets, open Relationships and tap a name. The pictures stay on this phone.",
   "k": "photo image actor upload"
  },
  {
   "game": "empire",
   "group": "Photos and posters",
   "q": "What are the looks in a photo album?",
   "a": "Photos of the same person in different clothes, such as Traditional, Action or Romantic. Everyday is the picture shown on their profile.",
   "k": "attire dress costume outfit album"
  },
  {
   "game": "empire",
   "group": "Photos and posters",
   "q": "How does the poster choose a photo?",
   "a": "It matches the story: Traditional for a family drama, Action for an adventure. If that look is missing, it uses the Everyday photo.",
   "k": "poster picture automatic"
  },
  {
   "game": "empire",
   "group": "Photos and posters",
   "q": "How do I save or share a poster?",
   "a": "Tap Styles · Save · Share under any movie poster. Save puts the picture on your phone. Share sends it with an app you pick, such as WhatsApp.",
   "k": "send download picture gallery whatsapp"
  },
  {
   "game": "empire",
   "group": "Photos and posters",
   "q": "What poster styles are there?",
   "a": "Side by side, Big hero, Big heroine, Face to face and Painted. The game suggests one that suits the story.",
   "k": "layout design look lettering"
  },
  {
   "game": "empire",
   "group": "Photos and posters",
   "q": "Can I change a poster?",
   "a": "Yes. Tap Choose poster photos under the poster, while planning the movie or after release.",
   "k": "poster picture edit"
  },
  {
   "game": "empire",
   "group": "Saving",
   "q": "Is my studio saved?",
   "a": "Yes, on this phone, after every change. Uninstalling the app removes it unless you made a backup.",
   "k": "save backup lost"
  },
  {
   "game": "trivia",
   "group": "Playing",
   "q": "How are points counted?",
   "a": "Each correct answer is 1 point, up to 10. In a party each correct answer is 100 points, and answering faster earns nothing extra.",
   "k": "score"
  },
  {
   "game": "trivia",
   "group": "Playing",
   "q": "Which topics come up?",
   "a": "Ten different categories, one question from each.",
   "k": "category"
  },
  {
   "game": "trivia",
   "group": "Playing",
   "q": "What does Balanced mean?",
   "a": "Three easy, four medium and three hard questions.",
   "k": "difficulty level",
   "control": "difficulty"
  },
  {
   "game": "trivia",
   "group": "Playing",
   "q": "Will questions repeat?",
   "a": "The game tries to show ones you have not seen lately. A small film industry can repeat sooner.",
   "k": "again same"
  },
  {
   "game": "trivia",
   "group": "Buttons",
   "q": "What is the flag button?",
   "a": "It lets you report a wrong or confusing question. The report is saved on this phone.",
   "k": "report mistake",
   "control": "report"
  },
  {
   "game": "trivia",
   "group": "Buttons",
   "q": "What does End round do?",
   "a": "It stops this round and goes back to the start.",
   "k": "quit leave",
   "control": "quit"
  },
  {
   "game": "trivia",
   "group": "Buttons",
   "q": "What are the film industry tiles?",
   "a": "They choose which films the questions are about. All six industries mixes everything.",
   "k": "tollywood bollywood hollywood",
   "control": "industry"
  },
  {
   "game": "trivia",
   "group": "Party",
   "q": "How do I play with friends?",
   "a": "Tap Play together on Wi-Fi. Everyone answers on their own phone before the timer ends.",
   "k": "multiplayer wifi"
  },
  {
   "game": "trivia",
   "group": "Party",
   "q": "When does the next question start?",
   "a": "8 seconds after the answer is shown, or sooner if the host taps Next question.",
   "k": "wait timer"
  },
  {
   "game": "codewords",
   "group": "Teams",
   "q": "What does the captain do?",
   "a": "The captain sees the secret colors and gives clues. The captain does not tap cards.",
   "k": "spymaster leader role"
  },
  {
   "game": "codewords",
   "group": "Teams",
   "q": "What do teammates do?",
   "a": "They listen to the clue, talk it over and tap the cards they think match.",
   "k": "guesser player"
  },
  {
   "game": "codewords",
   "group": "Teams",
   "q": "How many people do we need?",
   "a": "At least four for two full teams: a captain and a guesser on each side. With fewer in a party, the host can tap the cards a team calls out.",
   "k": "players minimum"
  },
  {
   "game": "codewords",
   "group": "Teams",
   "q": "Which team goes first?",
   "a": "Red. It has 9 cards to find, and Blue has 8.",
   "k": "start red blue"
  },
  {
   "game": "codewords",
   "group": "Clues",
   "q": "What makes a good clue?",
   "a": "One word and a number, such as “Epic, 2”. The number says how many cards match. Do not use a word that is on the board.",
   "k": "hint example"
  },
  {
   "game": "codewords",
   "group": "Clues",
   "q": "What do the card colors mean?",
   "a": "Red and blue belong to the teams. Neutral cards belong to nobody. The black card loses the game at once.",
   "k": "assassin neutral color"
  },
  {
   "game": "codewords",
   "group": "Clues",
   "q": "When does our turn end?",
   "a": "When you tap a neutral card or the other team’s card, when the timer ends, or when you tap End turn.",
   "k": "over pass"
  },
  {
   "game": "codewords",
   "group": "Buttons",
   "q": "What does Captain: reveal secret key do?",
   "a": "It shows every color for the captain. Make sure nobody else can see the screen, then hide it before passing the phone.",
   "k": "secret show hide",
   "control": "captain"
  },
  {
   "game": "codewords",
   "group": "Buttons",
   "q": "What does End turn do?",
   "a": "Your team stops guessing and the other team plays.",
   "k": "pass finish",
   "control": "end"
  },
  {
   "game": "codewords",
   "group": "Buttons",
   "q": "What does New board do?",
   "a": "It deals 25 new words and starts again.",
   "k": "restart again",
   "control": "restart"
  },
  {
   "game": "codewords",
   "group": "Buttons",
   "q": "What is the turn timer?",
   "a": "An optional limit for each turn. Choose 30, 60 or 90 seconds, or no timer.",
   "k": "time limit",
   "control": "timer"
  },
  {
   "game": "party",
   "group": "Joining",
   "q": "How do friends join?",
   "a": "They connect to the same Wi-Fi or hotspot, scan the QR code and type a name. Only the host needs the app.",
   "k": "qr scan guest",
   "control": "qr"
  },
  {
   "game": "party",
   "group": "Joining",
   "q": "What is the room code?",
   "a": "Six digits that identify your party. Friends type it if they cannot scan the QR code.",
   "k": "number digits",
   "control": "code"
  },
  {
   "game": "party",
   "group": "Joining",
   "q": "I dropped out. How do I get back?",
   "a": "Scan the QR code again in the same browser and use the same name. Your place and score come back.",
   "k": "rejoin disconnected"
  },
  {
   "game": "party",
   "group": "Joining",
   "q": "The QR code does not open.",
   "a": "Check that both phones are on the same Wi-Fi or hotspot and turn off any VPN. Then the host taps Refresh network and you scan again.",
   "k": "network error wifi link",
   "control": "refreshAddress"
  },
  {
   "game": "party",
   "group": "Joining",
   "q": "Wi-Fi says “No internet”. Is that a problem?",
   "a": "No. Stay connected. The games run between your phones and do not need the internet.",
   "k": "hotspot offline"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "What do Play and Host do?",
   "a": "Play shows your own private player screen. Host shows the controls for the game.",
   "k": "view switch",
   "control": "playView"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "How do I change games?",
   "a": "Tap Menu, then Choose / switch game. Everyone moves with you.",
   "k": "switch menu",
   "control": "partyMenu"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "How do I change a game's settings?",
   "a": "Open the game and tap ⚙ Settings. You see only that game's choices, as buttons. A round that is running keeps its settings.",
   "k": "round industry tollywood bollywood hollywood movies timer difficulty seconds",
   "control": "settingsBar"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "How do I choose another mystery?",
   "a": "Open Cinema Mystery and tap 📖 Choose another story. There are ten, each with different rules. You see how many players each one needs. The rules are on the start screen of every phone.",
   "k": "stories missing hour three faces witness shrine case oath broadcast forgotten studio mirror",
   "control": "switchGame"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "Can I run the party from the TV?",
   "a": "Yes. Choose 🎮 Host menu on the TV. Your phone asks if you allow it. Then the TV remote can change games, settings and rounds. Keep the host phone on and the game open.",
   "k": "television remote control host menu"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "What happens if the host loses the connection?",
   "a": "Online, everyone waits a moment, and then any player can tap Become the host. Scores stay. On Wi-Fi the host phone runs the party, so open the game there again and tap Resume party.",
   "k": "disconnect lost battery takeover new host"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "What does Restart selected game do?",
   "a": "It starts the current game again for everyone. The party stays open.",
   "k": "again reset",
   "control": "restart"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "What does End party do?",
   "a": "It closes the party for everyone.",
   "k": "stop close",
   "control": "end"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "What does Resume party do?",
   "a": "It brings back a party after the app closed, with its scores, budgets and board.",
   "k": "continue crash saved",
   "control": "resumeParty"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "Who picks the Codewords teams?",
   "a": "The game splits players evenly. For your own teams, open Round settings and set Codewords teams to Manual.",
   "k": "team assignment captain",
   "control": "codeAssignment"
  },
  {
   "game": "party",
   "group": "Host buttons",
   "q": "Can the host play too?",
   "a": "Yes. Keep “I want to play too” ticked before you host.",
   "k": "player organizer",
   "control": "hostPlayerEnabled"
  },
  {
   "game": "party",
   "group": "Players",
   "q": "How do I see who is still playing?",
   "a": "Look at the names under the toolbar. Green is here, away means the phone is showing something else, and disconnected means the connection is lost. The TV shows the same.",
   "k": "online offline connected disconnected away left presence"
  },
  {
   "game": "party",
   "group": "Players",
   "q": "How do we change to another game?",
   "a": "The host taps Games at the top and picks one. Everyone and the TV move together. You are asked first only if a round is still going.",
   "k": "switch next restart lobby",
   "control": "switchGame"
  },
  {
   "game": "party",
   "group": "Auction in a party",
   "q": "How do I bid on my own phone?",
   "a": "Tap the orange Bid button. Choose +200K or +500K first for a bigger raise. After three calls with no new bid, the highest bidder wins and pays.",
   "k": "auction offer"
  },
  {
   "game": "party",
   "group": "Auction in a party",
   "q": "How does the host run the auction?",
   "a": "Tap Next surprise to reveal a star. The three calls start by themselves. The host can pause, pass a star before any bid, or award the highest bid early. A host who also plays has the same button on the Play view.",
   "k": "organizer reveal next pause pass calls",
   "control": "auctionMode"
  },
  {
   "game": "party",
   "group": "Auction in a party",
   "q": "What happens to unsold stars?",
   "a": "They come back once. After every star has been shown, the host’s button changes to Second chance.",
   "k": "passed unsold second chance"
  },
  {
   "game": "party",
   "group": "Auction in a party",
   "q": "I cannot afford a movie. What happens?",
   "a": "You rank last with the money you lost. Keep enough for production, at least 30% of your cast cost.",
   "k": "broke lose"
  },
  {
   "game": "party",
   "group": "TV",
   "q": "Do we need a TV?",
   "a": "No. A TV only shows the shared board. Private answers and captain colors never appear on it.",
   "k": "screen optional"
  },
  {
   "game": "party",
   "group": "TV",
   "q": "How do I show it on a TV?",
   "a": "Open Optional TV / shared screen on the host phone and type the TV link into the TV’s web browser.",
   "k": "cast smart view hdmi",
   "control": "tvOptions"
  },
  {
   "game": "party",
   "group": "Road trip",
   "q": "How do we play in a car?",
   "a": "Turn on a passenger’s hotspot, choose Phone hotspot / Road trip and host. Friends scan the Wi-Fi QR first and then the game QR. The driver should not play.",
   "k": "hotspot travel",
   "control": "networkMode"
  },
  {
   "game": "party",
   "group": "Play online",
   "q": "How do we play with friends in another place?",
   "a": "Tap Play Online, then Start online party. Share the link or QR code. Friends open it in any browser and type a name.",
   "k": "internet far away country remote mobile data world",
   "control": "create"
  },
  {
   "game": "party",
   "group": "Play online",
   "q": "Does everyone need internet to play online?",
   "a": "Yes. Any connection works: home Wi-Fi or mobile data. Without internet, use Wi-Fi / Hotspot / TV Party.",
   "k": "offline network mobile data"
  },
  {
   "game": "party",
   "group": "Play online",
   "q": "Can strangers join my online party?",
   "a": "Only people with the code or link. When everyone is here, open Menu, then Players, and tap to lock the party. You can also remove a player there.",
   "k": "lock remove kick safe private stranger",
   "control": "lockParty"
  },
  {
   "game": "party",
   "group": "Play online",
   "q": "How do we show an online party on a TV?",
   "a": "Open Optional TV / shared screen on the host phone. Use Google Cast, or open the short address in the TV’s web browser and type the code.",
   "k": "tv cast chromecast television browser",
   "control": "tvOptions"
  },
  {
   "game": "party",
   "group": "Play online",
   "q": "When does an online party end?",
   "a": "When the host ends it, or 30 minutes after everyone leaves. Until then the host can tap Resume party.",
   "k": "close expire resume host left",
   "control": "resumeParty"
  },
  {
   "game": "party",
   "group": "Cinema Mystery",
   "q": "How do we play Cinema Mystery?",
   "a": "Everybody gets a secret role on their phone. At night the spirit takes a guest. In the morning the TV shows a clue. Talk, then vote secretly for the spirit.",
   "k": "silent mirror ghost spirit murder detective"
  },
  {
   "game": "party",
   "group": "Cinema Mystery",
   "q": "How many players does Cinema Mystery need?",
   "a": "5 to 20. It is best with 8 to 12. Everybody needs a phone, and a TV makes it nicer.",
   "k": "minimum people"
  },
  {
   "game": "party",
   "group": "Cinema Mystery",
   "q": "What are Quick and Classic?",
   "a": "Quick has one night and one vote. In Classic, a wrong vote removes that guest and another night begins, until one side wins.",
   "k": "mode long short"
  },
  {
   "game": "party",
   "group": "Cinema Mystery",
   "q": "I was taken in Cinema Mystery. What now?",
   "a": "You are a ghost. You cannot vote, but you can send the living one hint. It appears on the TV.",
   "k": "dead eliminated ghost hint"
  },
  {
   "game": "party",
   "group": "Cinema Mystery",
   "q": "Can clues in Cinema Mystery be false?",
   "a": "Palace clues and ghost hints are always true. On Hard, the spirit can show a fake card. Tap “Is it real?” to check one card.",
   "k": "lie fake forged seal hard"
  }
 ]
};
