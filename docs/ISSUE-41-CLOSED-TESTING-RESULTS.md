# Issue #41 Closed Testing validation

## Finance and usability changes

- Production accounting keeps film commitments and studio operating bills separate. Active productions can now combine multiple cheaper crew changes to close a shortfall. Bridge underwriting includes the outstanding balance on player-owned facility mortgages.
- Empire respects reduced motion in navigation, button feedback, the walkthrough, studio details and the premiere total. Bottom tabs show D-pad focus. The casting, clapperboard, recording, reel, red carpet, release and celebration cues remain tied to gameplay state.
- LAN games use a working return hub. Trivia and Codewords players and TVs return to setup when the host leaves. Old connection packets cannot restore a closed room. Countdown timing uses a monotonic clock. Auction TV narration mute persists, and the Codewords TV reveal uses text as well as color.
- The live loopback check reproduced a host shutdown deadlock involving a WebSocket disconnect. The fix keeps server shutdown separate from the room-state lock.
- Lint cleanup covers localized native labels, redundant manifest metadata, Compose primitive state and preference writes. The backed-up career formats, profile photos, story-poster backgrounds and release payload identity remain compatible at the source level.

## Finance simulation evidence

The 10,000-film seeded matrix completed with zero simulation failures. Each cell shows profitable films and median profit or loss in lakh rupees. The separate five-genre comparison keeps projected streaming receipts, collected receipts, and theatrical-only profit distinct.

| Difficulty | Lean | Guided | Targeted | Premium |
| --- | --- | --- | --- | --- |
| Easy | 135/833, −₹69L | 766/834, ₹202L | 739/833, ₹199L | 286/833, −₹144L |
| Normal | 102/833, −₹78L | 743/833, ₹160L | 695/834, ₹153L | 247/833, −₹202L |
| Expert | 72/834, −₹87L | 697/833, ₹120L | 636/833, ₹107L | 197/834, −₹262L |

The career checkpoints exercised the game calendar, monthly bills and film settlements. Across three modeled 25-year careers, 252 premieres completed over 27,375 simulated days. Each cell shows profitable films out of releases by that checkpoint.

| Difficulty | Year 1 | Year 5 | Year 10 | Year 25 |
| --- | --- | --- | --- | --- |
| Easy | 3/3 | 16/16 | 33/33 | 83/84 |
| Normal | 3/3 | 15/16 | 32/33 | 82/84 |
| Expert | 2/3 | 12/16 | 29/33 | 78/84 |

The guided career model reported zero funding waits. Independent tests cover shortfalls, concurrent reserve accounting, bridge eligibility, repeat settlement, cash conservation and separate theatrical and OTT credit. These outcomes apply to the modeled strategies. The original LoveStory save requires a Play-signed device upgrade to verify.

## Packaging and release checks

- Application ID `com.cinematycoonbid.game`. Proposed version 1.2.1 (code 13) for Closed Testing Alpha. The app owner reported published version 1.2.0 (code 12). The owner can confirm the highest upload in App Bundle Explorer before signing.
- The release bundle records commit `dc75174de9813bfb02db5101f2fa6abe597e779e` on `issue-41-empire-finances`. It is 7,692,679 bytes with SHA-256 `9d7e4d7383ce20ff879a23e83297d4f20e6e6f966220b6c3a9b674615244d709`. It passed bundletool 1.18.3 validation and ZIP integrity checks. Jarsigner confirmed it is unsigned.
- The optional APK is debug-signed with package `com.cinematycoonbid.game.qa`. It uses separate application data and can be installed alongside the Play copy on a supported device. The previous APK used the Play package ID and an Android debug certificate. A Play-distributed update uses the app signing certificate and the existing package and storage.
- Minimum Android API 24, target 36, compile 37. Phone and Leanback launchers remain declared. Bundletool generated a universal verification APK, which passed 16 KB ZIP alignment. All native library load segments are 16 KB aligned across arm64-v8a, armeabi-v7a, x86 and x86_64. The TV banner is a 320 × 180 image.
- The two edge-to-edge fixes are in the shipped payload. Compose uses the safe drawing insets and the legacy game shell applies the safe bounds for system bars, cutouts and the on-screen keyboard. Android 15 or newer uses enforced edge-to-edge, while older Android versions opt in with WindowCompat. The minified bundle contains no window status/navigation color or contrast setters. AndroidX still contains compatibility decor-fit calls and Compose's dialog cutout implementation. Play Console can rescan the candidate after approval.
- The release manifest declares internet, optional microphone use, and the AndroidX internal dynamic-receiver permission. It requires neither a touchscreen nor a microphone. WebView storage origin and Cinema Empire preference filenames match the 1.2.0 repository checkpoint. The supplied in-app privacy disclosure covers saved careers, local party data and optional audio. Account-side Play declarations and device catalog eligibility are outside the local build check.
- All 69 packaged Cinema Empire WebP images decoded. They total 1,911,206 bytes against the enforced 5,000,000-byte budget. The existing portraits and reusable poster backgrounds remain packaged.

## Automated checks

- Gradle built the minified release bundle and side-by-side APK. All 229 JVM tests passed with zero skips or failures. The 10,000-film matrix and four career-length checkpoints are included in that run.
- All 31 Node tests passed. Browser checks passed for 10 pages at each of two viewport sizes, all 21 solo Trivia configurations, Auction practice and reduced-motion results, Codewords clue and replay flows, and scripted multiplayer interaction.
- The live embedded-server loopback check passed HTTP route resolution, decoded the Auction QR destination, joined and attached a spectator, and verified Trivia and Codewords credentialed reconnect and room-close delivery. This exercised the same server implementation with sockets bound to temporary loopback ports.
- Release lint completed with 0 errors and 39 warnings. Debug lint completed with 0 errors and 48 warnings, down from the previous 67. Remaining findings concern launcher icons, unused starter resources, dependency and catalog advice, the intentionally retained API 36 target for LAN compatibility, and synchronous career writes. Transactional and rollback writes continue to use confirmed persistence.

## Device checks and remaining gates

- All 35 Android checks have a passing result on hosted Android 15 emulators across two runs of the same app source. The bundle checkpoint passed 34 of 35 checks, including window insets, D-pad, legacy saves, transaction persistence and a complete first-film premiere. The original casting locator could not scroll its nested carousel into view, and two picker reruns timed out on unbounded scroll assertions. The bounded picker test compiled locally and passed in isolation with both actor and director profiles and their expected values. [Bundle checkpoint device run](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/47650731305) · [Passing casting rerun](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/47655513295)
- The Play-signed upgrade on the original Samsung and the LoveStory save remain unverified. Verify the highest uploaded code, then sign locally using the registered certificate. The signing guide checks the certificate before writing a signed artifact and verifies the signed artifact again. A simulated fingerprint mismatch was rejected before jarsigner ran.
- Physical Android and Fire TV layout, gestures and three-button navigation, keyboard and cutout behavior, QR scanning over Wi-Fi, device narration, TalkBack and voluntary beginner testing remain in the 31-case checklist. Play Console must rescan the edge-to-edge warnings after an approved upload.
