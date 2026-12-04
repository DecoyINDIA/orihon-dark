# Strategy draft v1 (for adversarial review)

## Product given
Premium native Android app. 366 origami artworks (animals, birds, insects, flowers). Daily auto-rotation, no repeat in a calendar year. Light/dark compositions with paper texture, folds, lighting, shadow. Customizable real-time "depth clock" rendered behind the origami foreground. Control over clock/date position, type, format, depth. Offline-first.

## Research facts gathered (with sources)
- Wallpaper app 1-3 star review analysis (Unstar, Jun 2026, Zedge/Walli/Backdrops/Vellum/WLPPR; sample size not disclosed, publisher sells sponsored placements): too many ads 31%, quality not matching preview 22%, subscriptions/paywalls 18%, fit/crop 16%, live wallpaper battery drain 8%. Reviewers resent recurring fees for static images; one suggests one-time purchase would be fairer.
- Category pricing norms seen on stores: weekly subs $2.99-7.99, yearly up to $69.99-99.99 on generic HD wallpaper apps.
- Origami competitors on Play are thin and dated: "Origami Live Wallpaper" (2013/2015, abstract triangles), "FoldPaper: 3D Live Wallpaper" (Sisorop). Origami *instruction* apps (Origami - Fold & Learn, Apple App of the Day; Foldstep on Play, one-time packs, "no subscription") show a paying craft audience.
- Depth clock: native on iOS since 16, OnePlus/OPPO ColorOS/OxygenOS 16, vivo Funtouch 15. NOT native on Pixel or Samsung One UI; Samsung community threads repeatedly request it, one user says they bought a Depth Effect app from Play as a workaround. Pixel Android 16 has lock clock style/size customisation but no subject-occlusion.
- Platform constraint: a third-party live wallpaper cannot hide or move the system lock-screen clock. Android 14+ supports live wallpapers on lock screen (setWallpaperComponentWithFlags), OEM behaviour varies. So an in-wallpaper clock on the lock screen will coexist with the system clock = double clock risk.
- Google Play subscription policy: subscriptions must give sustained recurring value; one-time benefits must be in-app products; trials must state duration, price, conversion.
- Mobbin references: Co-Star (editorial serif daily ritual), How We Feel (date as typographic hero), Open (almanac-like Today with date + moon phase), AllTrails "Today".
- No keyword volume tool available. Keyword volumes are NOT claimed.

## Territories explored
1. ALMANAC "A year, folded." The 366 folds are a calendar. Default: everyone on Earth (per hemisphere) gets the same fold on the same date, so "today's fold" is shareable/talkable (Wordle-style shared daily). Feb 29 holds a fold that only appears on leap days. Yearly Editions: a new 366 every year.
2. MENAGERIE / FIELD GUIDE. Natural-history museum: specimen labels, a collection of creatures you've "lived with". Collection + streak psychology.
3. HUSH. Calm phone, digital-wellbeing art object. Lowest visual noise, positions against attention economy.
4. MAKER. Every daily fold has a real folding diagram; phone -> paper. Bridge to the craft audience and UGC.
5. KAWAII / GIFTABLE. Cute paper pets, Gen Z, gifting.

## Selection (proposed)
Winner: ALMANAC as the spine, with MENAGERIE as the retention layer (your "Year Book" of folds lived). MAKER deferred to v2 (52 weekly printable models) because producing 366 verified crease patterns is a content cost the launch cannot carry. HUSH rejected: generic positioning, no search intent. KAWAII rejected: conflicts with "sophisticated" mandate, crowded.

## Brand
Name: ORIHON. An orihon is a concertina-folded book: a year of pages folded together. Store title: "Orihon: Origami Wallpapers" (keyword in title). Line: "A year, folded." Shuffle mode kept for users who want private random no-repeat rotation.

## Depth clock honesty
Lead the clock on the HOME screen (no OEM does depth there; no system clock collides). Lock screen: artwork-only by default; optional depth date line. Copy never promises a lock-screen depth clock on devices where the system clock will overlap.

## Monetization
No ads ever. No subscription. Free: full app, every Sunday's fold (52/yr) + 7-day full welcome. "The Year" one-time unlock (~US$7.99 tier; India ₹349 via Play regional pricing). Each January a new Edition (366 new folds) as a new one-time purchase; owners get loyalty price. Previous editions stay owned forever.

## Art production
Physically based 3D folded-paper pipeline (Blender) with ONE fixed light rig, one paper material library, one camera grammar, so 366 subjects stay consistent. Human art direction; AI not used for final art (Zedge reviewers explicitly ask for original, non-AI art).

## Growth
Shared daily fold enables: daily share card, "Today's fold" social account, almanac cards, origami-community collabs, press angle "the first wallpaper app that's a calendar". Leap Day 2028 as a tentpole.
