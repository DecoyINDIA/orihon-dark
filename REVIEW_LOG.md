# REVIEW_LOG — Orihon

Creation and evaluation were kept separate. Three independent reviewer agents worked one after another. Each had authority to reject, and each was given the work cold. Reviewers 2 and 3 had not seen the drafts that came before theirs.

## Scoring framework (defined before any evaluation)
- 10 dimensions × 10 points = 100.
- Pass target: ≥ 90 overall, with **no dimension below 7**.
- Four dimensions are **critical**: commercial viability, implementation readiness, research credibility, artistic sophistication. A critical dimension below 7 blocks approval, whatever the total. This is because a launch fails on money, buildability, truth or craft, not on polish elsewhere.
- Scores come from the reviewers, with one line of evidence each. The creator does not score its own work.

## Round 1: strategy draft v1 → APPROVE WITH CHANGES (close to rejection)
Scores: differentiation 6, memorability 5, artistry 7, emotion 5, commercial 4, international 6, research 4, consistency 7, Play 4, implementation 3 = **51/100**.

| Objection | Change made |
|---|---|
| "First wallpaper calendar" claim is false (Workman Origami Page-A-Day; daily-art apps exist) | Claim removed. Workman is cited as the analog reference |
| No device test; hero moved to the home screen, the weakest screen | Capability check with lock depth where the OEM allows it and honest fallbacks; device matrix made blocker B1 |
| Free tier paywalled 6 of 7 days, which killed the shared daily fold | Today's fold free daily |
| 366 artworks infeasible; IP risk (Lang et al. v. Morris) | Rolling production with a ≥90-day buffer, Gate 0 of 10 folds, provenance log, original or traditional designs only |
| No voice or text layer | Field-note layer added (drafts; fact-check is blocker B5) |
| Nobody shares a wallpaper | Sharing moved to the weekly spread and the year-end Year Book |
| Mid-year buyer penalty | Entitlement rule added (revised again in round 2) |
| Name unproven | Pronunciation/recall test (B3) and trademark search (B4); fallback name "Paper Almanac" |
| Battery | Daily composite, clock redraw once a minute, battery gate §14.5 |
| Price untested | Fake-door test (B6) |

## Round 2: package v1.1 → REJECT
Scores: differentiation 7, memorability 6, artistry 5, emotion 7, commercial 4, international 7, research 4, consistency 6, Play 6, implementation 4 = **56/100**.

| Objection | Change made |
|---|---|
| Asset and copy fold numbers didn't match the CSV | All labels are generated from the CSV; fold No. = leap-year day index; CI rule added |
| 12-month entitlement gave the next Edition away | Replaced by the late-year rule: buying on or after 1 Oct includes N+1 |
| Southern leap/anchors broken | Anchors pinned to 1 Jan / 29 Feb / 31 Dec in both hemispheres; others rotated half a year |
| Free users never saw the depth clock | Free tier gets the live depth clock; paid buys the automatic page turn |
| Catalogue errors (duplicate hellebore, flying cassowary, standing fish, wrong bloom months, generic names, random paper colours) | Flower peak months + native regions; 0 off-month; pose rules; species names; paper tokens with a rule set |
| Release gate contradicted rolling production; size unrealistic | Rolling gate; runtime shadows; 1440px lossy; monthly asset packs |
| "No subscription, ever" | Removed |
| Lock reserve vs clock zone | Two anchors (clock / quiet) |
| Hero screenshot showed no occlusion; fox read as clip-art; icon weak | Screenshot 2 rebuilt on the crane overlap; fox removed; icon redrawn as a folded kami diamond |

## Round 3: package v1.2 → REJECT (narrowly; "about an hour of edits")
Scores: differentiation 7, memorability 6*, artistry 4*, emotion 6, commercial 5*, international 7, research 5*, consistency 6, Play 5*, implementation 6* = **57/100**. (* = capped by a real-world blocker.)

The reviewer confirmed these as fixed, checked in Python against the CSV:
- fold numbers
- southern logic
- free-tier depth clock
- flower months, regions and paper tokens
- the release gate
- the light/dark split
- "ever" copy
- the lock reserve
- the hero screenshot

Fixed after round 3 (v1.3, not re-reviewed):
- REVIEW_LOG created (this file).
- §14.7 now uses the late-year rule; the buffer is settled at 90 days.
- The accent-paper rule matches §2.3 and the CSV.
- Poses fixed: hammerhead, sea otter, elephants, leafcutter ant. Pose assertions run in the build script.
- Morpho re-rendered: no gold, body in `kuro` paper, wings now crossing the minute digits within budget.
- Width rule set to 55–90% with a flower exception, matching the assets.
- The South Asia count is now computed (37) rather than typed.
- 26 flowers renamed to species; the species claim is narrowed to name the cultivated forms that are kept.
- The proof status bar matches the clock.
- The feature graphic shows the clock behind the crane.
- The midnight test applies to the paid tier.

## Final position (honest)
- **The package does not meet the 90/100 target.** The last independent score was 57/100. The post-round-3 fixes address document contradictions. My unverified estimate is a gain of 2–4 points (consistency, implementation). The creator is not allowed to award those, so the standing score stays 57.
- **The gap is mostly not about the documents.** Four critical dimensions are capped by work that only happens in the real world:

| Cap | What lifts it |
|---|---|
| Artistic sophistication (4) | Gate 0: ten real 3D folded-paper renders by a hired artist. The vector compositions are layout and type targets, not the art standard |
| Implementation readiness (6) | Device matrix test B1 on Samsung, Pixel, OnePlus, vivo and Xiaomi |
| Research credibility (5) | Fact-checked field notes and provenance (B5); keyword data (B7); a second independent source for review sentiment |
| Commercial viability (5) | Price fake-door results (B6); pre-registration baseline |

- **Recommendation**: approve the strategy, identity system, catalogue and handoff as the build spec. Do **not** start store-asset production or public marketing until Gate 0 art and B1 pass. Re-run an independent review at that point against the same framework.
