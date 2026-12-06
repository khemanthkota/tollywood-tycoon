# Cinema Empire gameplay QA and release gate

Closed Testing remains on hold. The test build is a side-by-side debug app. Keep the existing Play package and saves installed.

## Accounting audit

| Reported or reviewed item | Reconciliation and treatment |
| --- | --- |
| The Last Receipt estimate | ₹159L cast and director + ₹231L crew + ₹9L release crew + ₹60L base operations = ₹459L still to fund. ₹18L previously paid story rights brings the estimate to ₹477L. |
| Final results | ₹519L production cost was ₹299L above the ₹220L target and ₹60L above the comparable ₹459L estimate. ₹532L recognized revenue gave ₹13L operating profit, about 3% ROI. Attributing known prepaid rights produces ₹537L all-in cost and a ₹5L loss, about −1% ROI. This does not identify the tester's specific additional ₹60L without the saved ledger. |
| Core versus individual crafts | The base ₹60L is a fixed operations input. Production management and separately selected location, set, equipment and craft suppliers have booked role lines. The aggregate report cannot establish duplicated services within the fixed package. No blanket deduction was applied. |
| Rights versus writing | Rights are a license purchase, paid and recorded at acquisition. Writing is script development work. Newly tracked acquisitions are allocated once to the first completed adaptation for the all-in report. Legacy saves without allocation records retain their entries. |
| Cinematography versus camera operations | Visual direction and camera operation are separate jobs and have separate selected quotes. |
| Music versus singing | Musical work and vocal performance are separate assignments. Singing can be exempt when the story does not need it. |
| Publicity and distribution | The release subtotal is a split of crew expenses. It is not a second fee. Later approved promotions post separately. |
| Replacements and employees | Supplier replacement overwrites that role's quote. In-house jobs add no individual vendor fee. Payroll and upkeep remain studio expenses. Stale Acting and Direction vendor charges from older itemized plans are excluded when remuneration already covers those jobs. Equivalent quote rules now cover commitments and invoices. |

## Implementation audit

| Priority | Shipped or existing coverage | Still open |
| --- | --- | --- |
| Finance and budget | Existing ledger and settlement with corrected stale role charges, paid-rights allocation, preserved original targets, full-cost comparison, studio cash, contingency, and simulation-based theater revenue and profit range. | Reproduce the original physical save. Department-level disaggregation of the fixed core package requires an explicit model. |
| Economy and assets | Department-based acquisition prices, paid basis retained for old assets, optional equipment and facilities alongside separate staff hiring, existing upgrade/ownership/training, three rental durations and an active booking desk. | Full rental-in, lease and negotiation markets, payment schedules, utilization trends, useful lives, and modeled payback forecasts. Human balance of the new economy. |
| Stories and talent | 500 existing stories, 100 per primary genre, and stable IDs retained. 30 live offers, six per genre, with fortnightly rotation and a searchable catalogue. Profiles show booking, career, credits, approved portraits, and skill and remuneration context. | Approved portraits cover 53 of 115 opening identities. Remaining identities need approved art. An editorial review of narrative variety remains open. |
| Guidance and dialogue | Saved guided/quick choice, six-step draft plan with actionable buttons, crew counts and reasons, reduced motion and optional offline reading. Character dialogue reads selected story, crew choices and recorded incidents. Existing active-play help and deadline prompts retained. | Independent beginner usability across all 15 actions, full recurring relationships and personality, and distinct art for each department. |
| Release experience | Opening report and theatrical closeout, live timing retained, daily collected gross chart for newly recorded days, cost comparison, cash/revenue separation and expandable invoices. Existing promotions, distribution choices and OTT actions remain available. | Additional critic/social events, negotiating individual theater screenings, and expanded invoice groupings. Physical visual and TV validation. |
| Release protection | No release bundle or Play upload. Production application ID and the separate QA package are preserved. | Physical Samsung and Fire TV regression, real Play save migration, and producer approval. |

## QA checkpoint results

- App source `732d1da5f36e518b0866a73a9506687cd8494839` on `issue-41-empire-finances`. The side-by-side debug APK uses `com.cinematycoonbid.game.qa`, version 1.2.1, code 13. Its SHA-256 is `86526b5bcf2595a56c2aa1cdedfe35cc569f19732ed0ec7f9eb545114b23fcf3`. The archive and debug signature verified. Use a new QA career for the walkthrough. The Play installation retains its separate save storage.
- Local Android build, unit tests, instrumentation compilation, and debug lint ran successfully. All 247 JVM tests passed, including 10,000 films and 1-, 5-, 10-, and 25-year careers. Lint reported 0 errors and 49 warnings. Bundled Empire images total 1,911,206 bytes against the 5,000,000-byte cap.
- All 31 Node tests passed for Auction, Trivia and Codewords. The hosted Android 15 emulator passed 36 of 36 cases, including the complete first film and save restoration. Three 320 × 640 screenshots document film preparation, crew sourcing and premiere from that simulated career. [Hosted Android run](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/47666248898)
- Physical Samsung and Fire TV checks, a beginner-led walkthrough, and the original Play career's migration and ledger remain unverified. The automation does not establish independent beginner usability, hardware QR or TV behavior, or that the original career's ₹60L increase came from a particular transaction. This checkpoint is ready for side-by-side QA. Closed Testing remains on hold.
