# Issue #41 manual test checklist

Use the debug APK named with its source commit. Enter device, Android or TV version, app version, commit, connection type, input device, and whether the install is fresh or an upgrade. Use a spare device or emulator and synthetic careers. A normally debug-signed APK cannot upgrade a Play-signed app in place. Retain the Play installation and its saves. A Play-signed upgrade is a separate release gate.

Mark each case **Pass**, **Fail**, or **Blocked**. For a failure record case ID, exact steps, expected and actual behavior, device and build fingerprints, and a screenshot or short recording when useful. Redact room credentials, private captain keys and unrelated personal information.

## Shared Android and TV

| ID | Steps | Pass criteria |
| --- | --- | --- |
| S01 | Cold-launch on Android and Android TV. Open each game from the selector. Use system Back, each game's return action, and re-enter. | Correct destination, existing progress intact, usable focus after returning. |
| S02 | Repeat on the smallest phone, in landscape, at large text size, and with TalkBack. On TV use only D-pad, Select and Back. | Critical text and amounts remain legible. Focus has a visible outline and reaches every enabled control. Disabled actions explain recovery where applicable. |
| S03 | Enable and disable the app's sound, voice and vibration where offered. Test system reduced motion and each game’s motion control; leave and reopen. | Preferences persist. Motion changes retain visible status and never block controls. No repeated or rapid flashes. Silent play is possible. |
| S04 | Run a complete first loop without coaching, then replay with experienced players. Record confusing terms, waiting, decisions players could explain, and reasons to replay. | First core action is discoverable and completion can be explained. Experienced players still make meaningful choices. Use voluntary, appropriately supervised sessions. |
| S05 | Deny optional microphone or voice access and play with internet disconnected. | Optional features degrade safely. Local mechanics and bundled assets remain available. |

## Cinema Empire

| ID | Steps | Pass criteria |
| --- | --- | --- |
| E01 | Create and name Easy, Normal and Expert careers. Review setup, help, clock, deadline controls, production portfolio, profile, marketplace, assets, Career and finance views. Pause, resume, switch tabs, and change careers. | Saved career isolation, calendar and speed are correct. Easy explains next actions; Normal uses estimates; Expert avoids hidden scores. |
| E02 | Pick an original premise and then a marketplace script in a separate career. Buy rights, browse/filter/search, compare lead/support/director quotes, and check bookings. | Story price appears once, filtered lists are legible, unavailable talent explains why, and profiles and awards remain reachable. |
| E03 | Compare in-house, freelance and outsourced crew. Replace a quoted assignment. Set a budget below minimum, attempt a conflicting booking, then approve a valid project. | Clear recovery for blocked approval; no clap or charge on invalid taps. Valid approval gives one cue and one production. Included crew and talent are not charged again as vendor rentals. |
| E04 | Run shooting, incidents, post, marketing and release at different speeds. Change date, park a film, start a second, reload both. | Recording, reel and premiere cue are appropriate; clock pauses once for decisions. Dates, choices, queued events and available-vs-committed cash survive reload. |
| E05 | Snapshot balance, movie commitments and journal. Cross a monthly close with lease, crew payroll, debt and two productions; repeat at year-end with tax. | Each bill is posted once. Film cash stays reserved. Opening balance plus receipts minus payments equals closing balance; amounts remain correct after resume. |
| E06 | Load an older disposable pending save with a funded premiere and little free cash. Try another shortfall scenario and inspect bridge eligibility, decline, reschedule and asset sale. | Funded premiere remains actionable. Eligible borrowing creates one equal cash credit and principal. Ineligible cases describe recovery. Bankruptcy requires explicit confirmation in a disposable slot. |
| E07 | Premiere with theatrical and signed OTT options. Capture film invoice, collected cash and pending receivable. Reload, pass payout date twice across restarts, and check bonus threshold. | Invoice lines sum to actual production cost. Gross, studio receipts, profit and cash are distinct. The signed payment and any earned bonus credit once on schedule. Parked film remains funded. |
| E08 | Check blockbuster, award, casting, contract and loan cues. View title, genre and original-story posters offline. Open multiple age variants and an older movie. | Cues reflect committed actions; no cue blocks a tap; portraits and saved posters remain accessible. |

## Cinema Auction

| ID | Steps | Pass criteria |
| --- | --- | --- |
| A01 | Run onboarding and practice, switch industry, set player names, timer/rules and optional voice, then cancel and resume. | Steps and practice spending are understandable. Draft settings persist and malformed names or unavailable voices recover. |
| A02 | Reveal lots, bid with two players, double tap, try a leading bidder, timeout, pass, close and correct a lot. Replay a passed lot. | One charge for the winning bid. Stale and leading bids do not advance price. Visual and voice feedback follow confirmed state and never intercept another action. |
| A03 | Build two movies, try an incomplete or repeated cast, vary spending, review profit and winner, then replay. | Eligibility and spending rules are clear. The reduced-motion result opens without a forced countdown. Save/reopen retains the last valid stage. |
| A04 | In LAN mode, have two clients bid concurrently and submit films while another edits cast. Disconnect/rejoin the host and a player. | Only the authoritative bid wins. Draft selections stay intact; reconnect resumes roles, time and balances. TV controls require permission and revoke correctly. |

## Trivia Break

| ID | Steps | Pass criteria |
| --- | --- | --- |
| T01 | Play scored offline rounds across industries and difficulties. Rapid-tap an answer and Next, rotate and replay. | One answer per question, one point per correct answer, no skips; correct answer uses both text and color. Best score and replay work. |
| T02 | Compare Easy, Medium, Hard/Expert where offered, including an industry with few Medium prompts. Report any ambiguous fact with exact prompt and answer choices. | Difficulty and fallback are clearly labeled when applicable. No answer is exposed in the prompt. Score and question source remain distinguishable. |
| T03 | Host LAN, join with two phones and TV, disconnect an answering player and rejoin before reveal. Try stale input after advance. | TV clocks agree within ordinary network latency. Reveal and scoreboard match the host. Late/duplicate answers do not change points. |

## Cinema Codewords

| ID | Steps | Pass criteria |
| --- | --- | --- |
| C01 | Set up a local board with a timer, reveal a correct, opposing, neutral and black card, and finish with the opponent’s last card in a separate board. Background and resume mid-turn. | Correct stage, clear non-color feedback, timer continuity, correct victory and no active guesses after game over. |
| C02 | Host LAN, assign teams and captains, inspect captain view, and disconnect/rejoin captain and guesser. Exercise D-pad TV display. | Keys remain private to authorized captains. TV displays public state only. Reconnect restores role without exposing credentials. |
| C03 | Play multiple fresh boards, compare word clarity and clue pacing, and exercise no-timer play. | Current team and remaining cards are clear; restart yields a new playable round without residual timers. |

## QR, network and release gate

| ID | Steps | Pass criteria |
| --- | --- | --- |
| N01 | Host each LAN game on a real Android phone. With internet off and Wi-Fi active, scan its QR using a second phone. Enter the room manually and open the host’s TV address on a physical TV. | QR and typed routes join the intended room locally; no internet dependency. No private captain data on television. |
| N02 | Try an invalid room, wrong game, disconnected Wi-Fi and a room on an isolated guest network. Restore connectivity and rejoin. | Clear error and exit or retry. No old socket accepts commands in the new room. |
| N04 | On the Samsung organizer phone, create a single Party room on home Wi-Fi. Join once on a second Android (Chrome) and an iPhone (Safari). Open the displayed TV URL on Fire TV. Start Auction, switch to Trivia, then Codewords from the organizer, without scanning another QR. | Both players and TV follow the same room; the players cannot switch games. Public TV never shows captain keys. Turn off Wi-Fi on one player, reconnect, and confirm the same identity and no duplicate member. |
| N05 | Repeat N04 on the organizer's phone hotspot, with internet unavailable. Join the hotspot first, then scan the separate game QR. If scanning fails, enter the displayed address and room code manually. Use a safe stationary setup. | The join URL uses a reachable hotspot address; both phone platforms connect and follow game changes. No Wi-Fi password appears in a game URL, public TV display or screenshot. Record whether the TV can join the hotspot separately. |
| N03 | Review all failures and repeat the fixed cases. Compare the exact Play 1.2.0 artifact and LoveStory save if supplied. | Source/build identity and ledger evidence can be reconciled. Release approval is a separate step. |

## Closed Testing upgrade and Fire TV

| ID | Steps | Pass condition |
| --- | --- | --- |
| P01 | On the Samsung with Play 1.2.0, write down the LoveStory career slot, cash, production stage and invoice totals. Once approved and available, update from the same Play Closed Testing listing. Open the existing career and check the same values before advancing time. | The update installs in place. The slot, progress and balances are preserved, and loading creates no duplicate charge or settlement. |
| P02 | On the same Samsung, install the optional `.qa` APK beside the existing Play app. Create a disposable QA career and re-open the Play app. | Both apps open independently. The QA build starts with a clean store and the Play app still shows LoveStory. |
| F01 | On an API 24 or newer Fire TV, sideload the isolated QA APK, record the Fire OS release, and open all four games using the remote. Run S01–S05 and the game-specific TV checks above. | The app is discoverable, the focused control is visible, and D-pad, Select and Back work through gameplay and menus without touch. Voice availability can vary with Fire TV system services. |
| F02 | Host a game on Fire TV. Join with a phone using the QR code, then repeat through the displayed address. Disconnect and reconnect the phone during a round. Repeat for each supported LAN game. | The phone reaches the selected game. Its reconnect behavior preserves server-authoritative scores, turns and remaining time. Switching games from the host screen reaches the intended game. |
| P03 | On Android 14 and Android 15 or newer, open the selector and four games in portrait and landscape. Use gesture navigation and three-button navigation where supported. On a cutout phone, rotate so the cutout moves to the left or right. Open the keyboard in career naming and a LAN room join, then dismiss it. | The selector, Games control, studio tabs and form actions remain inside the usable screen area. The keyboard leaves the focused control or submit action visible or scrollable, and no empty inset remains after dismissal. |

## Physical QA follow-up · Budget and sourcing

| ID | Steps | Pass condition |
| --- | --- | --- |
| Q01 | Open the reported ₹220L project or a synthetic equivalent. Inspect the estimate before changing quotes and compare the career journal. | With ₹467L remaining and ₹18L paid, the estimate shows ₹485L total and ₹265L over target. Paid rights are not charged at premiere again. |
| Q02 | Set a low movie target with ample studio cash. Open crew planning and run Auto-plan. Try a manual quote and compare its projected crew total. Raise the target and repeat. | Auto-plan respects both limits and explains open jobs. A manual quote that fits cash but exceeds the target is identified before purchase. |
| Q03 | Book a department, then select a different source. Compare quote delta, supplier name, and booked totals before applying. Try Optimize and cancel once, then confirm. Repeat with a parked production using the same in-house resource. | Replacement fees and suppliers replace the old entries. Review and cancellation do not change the saved plan. Work already completed stays locked. Conflicting in-house bookings are identified and must be resolved before advancing. |
| Q04 | Open the budget and crew screens in portrait, landscape, and at large text size. Expand a full preview. Try stage selection, Back, Confirm and Close. Repeat on Android TV with D-pad only. | The graphic and text convey the same amounts. Open jobs and disabled-action reasons remain readable. Confirmation stays reachable without scrolling past the quote list. |
