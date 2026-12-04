# CODEX_HANDOFF.md — Orihon

Version 1.4 · 2 Dec 2026 (paid-download decision; original reviews in REVIEW_LOG.md) · Canonical. If any other file disagrees with this one, this one wins.

**Key:** **[MUST]** = mandatory brand or commercial requirement. Do not change it without sign-off from the brand owner. **[REC]** = implementation recommendation. Codex may improve it if the MUST rules still hold. **[BLOCKER]** = unresolved; see §15.

---

## 0. One-paragraph brief

Orihon is a page-a-day origami almanac for Android. Each Edition contains 366 folded-paper creatures and flowers, one for each date, and everyone in the same hemisphere gets the same fold on the same day. The fold becomes the phone's wallpaper. Behind the paper sits a live clock: the paper overlaps the numerals and casts a shadow across them. There are no ads, no subscription and no account, and the app works fully offline. Line: **"A year, folded."**

The analog reference is the Workman *Origami Page-A-Day* calendar. That calendar teaches folding. Orihon is the finished art, living on your phone. Never claim "first".

---

## 1. Strategy decisions (and why)

| Decision | Choice | Evidence / reason |
|---|---|---|
| Spine | **Almanac.** Fixed date → fold mapping, shared per hemisphere. | Turns rotation into a ritual and a talking point ("today's fold"). Mobbin references with this daily-ritual structure: Co–Star, Open, How We Feel. |
| Retention layer | **Year Book.** The collection of folds you have lived with, plus a weekly 7-fold spread. | Reviewer finding: people share collections and outcomes, not wallpapers. |
| Private alternative | **Shuffle mode**: randomized, no repeat within the Edition. | Preserves the original brief for users who don't want the shared calendar. |
| Rejected territories | **Hush** (calm-phone): no search intent, generic. **Kawaii/gift**: conflicts with sophistication. **Maker** (folding diagrams): deferred to v2 because 366 verified crease patterns is unaffordable content and an IP risk. | §13 |
| Hero screen | **Hero = whichever screen the device can render honestly.** Lock screen depth on devices that allow hiding/minimizing the system clock; home screen otherwise. | A third-party wallpaper cannot hide the system lock clock. Android 14+ added lock-screen live wallpapers, but OEM behaviour varies. [BLOCKER B1] |
| Monetization | One upfront paid Google Play download. The install includes automatic page turns, archive, clock faces and Shuffle. | A single checkout in the store leaves the installed features available offline. |
| Art | Original or traditional public-domain bases only. One light rig, one paper library, one camera grammar. | IP: origami designers enforce copyright on designs and crease patterns (Lang et al. v. Morris, settled). |

---

## 2. Brand identity

### 2.1 Name **[MUST, pending B3/B4]**
- **Orihon** (OR-ee-hon). An orihon is a concertina-folded book: ori = fold, hon = book. A year of pages folded together.
- Always set the name in lowercase in the wordmark (`orihon`). Use sentence case in running text (Orihon).
- Fallback, if the trademark or recall test fails: **Paper Almanac**. The system below is name-agnostic.

### 2.2 Voice **[MUST]**
- Quiet, exact, warm. A museum label written by someone who loves the animal.
- Short sentences. No hype words (amazing, stunning, ultimate, unleash). No exclamation marks. No emoji in product UI.
- Every fold has a **field note**: one sentence, under 120 characters, factual, with a small surprise.
- Numbers are written like a catalogue: "No. 001".

### 2.3 Colour tokens **[MUST]**

| Token | Hex | Use |
|---|---|---|
| `kozo` | `#F2EDE4` | Light background, white paper |
| `washi` | `#D9D2C5` | Light surfaces, dividers |
| `sumi` | `#16130F` | Dark background |
| `ink` | `#2A2622` | Text on light |
| `bone` | `#E8E1D4` | Text on dark |
| `shu` | `#C8442F` | **UI accent only** (vermilion). Max one shu element per screen. Never a paper colour. |

Paper tokens (artwork only; the catalogue's `paper_primary` / `paper_accent` columns use exactly these names):

| Paper | Hex | Typical subjects |
|---|---|---|
| `kozo` | `#F2EDE4` | white birds, white flowers, snow animals |
| `washi` | `#D9D2C5` | grey/neutral animals, most birds |
| `kuro` | `#2B2724` | black birds, beetles, panda, gorilla |
| `ai` | `#26415E` | blue subjects, cetaceans |
| `jade` | `#4E7C6B` | green subjects, frogs, mantises |
| `kraft` | `#B98A55` | brown mammals |
| `gold` | `#C9A55A` | yellow/orange subjects, big cats |
| `sakura` | `#E7B8B2` | pink blossoms, flamingo |
| `beni` | `#A8432F` | red subjects (deeper than UI shu) |

Catalogue assignments are defaults from a documented rule set (`source/build_catalogue.py`). The art director may override them, but must use these tokens.

- UI chrome uses only kozo/washi/sumi/ink/bone/shu. Paper colours appear only inside artwork.
- Contrast: text tokens on their backgrounds must meet WCAG AA (ink on kozo and bone on sumi pass at well above 7:1).

### 2.4 Typography **[MUST]**
- **Fraunces** (SIL OFL): clock numerals, display, fold names (italic, light). Clock default weight 300, opsz max, tracking −3%.
- **Instrument Sans** (SIL OFL): UI, labels. Labels use caps with +20% tracking at 11–13sp.
- Bundle both fonts in the APK (offline-first). Variable versions preferred **[REC]**.
- User-selectable clock faces: Fraunces Light, Fraunces Soft (SOFT axis 100), Instrument Sans Medium, Fraunces Italic. Fewer, better.

### 2.5 Marks **[MUST]**
- **App icon**: a sheet of kami set as a diamond (origami's starting position) on sumi, its bottom corner folded up to show the coloured beni side. It reads as "paper, folded once": the first page turned. Files: `assets/icon_512.png` and `.svg`. Build the adaptive icon from the SVG (foreground = folded square, background = sumi). Provide a monochrome layer for themed icons.
- **Wordmark**: `assets/wordmark_light|dark.svg`.
- **Signature detail**: a 36×3 shu rule under the fold label. It is the brand's "page marker".

---

## 3. Experience principles **[MUST]**
1. **The paper is the interface.** UI recedes. At most one accent per screen.
2. **One fold, one day.** Never show tomorrow's fold in Almanac mode. Anticipation is the product.
3. **Honest depth.** Never fake a system feature the device doesn't allow. If a double clock would appear, say so and offer the fix.
4. **No dark patterns.** No ads, no countdown timers, no pre-checked purchases, no guilt copy, no notification spam (max one per day, opt-in).
5. **Offline is the default.** Every installed fold is on-device. No account. No network calls are needed for the core loop.

---

## 4. Artwork system

### 4.1 Art direction **[MUST]**
- Subject reads as **real folded paper**. Flat facets, visible creases, slight paper grain, soft cast shadow. Not low-poly 3D, not gradient glass.
- **One key light**, top-left (azimuth 315°, elevation ~45°). Facets facing the light: 0.95–1.08 value. Facets away: 0.55–0.75. Same for all 366.
- **Shadow**: soft cast shadow offset down-right (~3% of subject height), plus a tight contact shadow. Opacity 0.26 light / 0.50 dark. The shadow **must fall across the clock** wherever they overlap. This is the depth signature.
- **Paper**: each fold uses one `paper_primary` and at most one `paper_accent`, both from the paper tokens in §2.3 and as given in the CSV. `shu` is never a paper.
- **Background**: a smooth fitted paper plate from each variant's study on the cutout route. Reference and Blender assets fall back to flat kozo or sumi. The renderer uses one shared grain texture for plates. No scenery. Ever.
- **Composition**: subject centred horizontally and fills 55–90% of the width; flowers with a leaf or pad may reach the full width. `meta.anchor` gives two placements:
  - **clock anchor**: the subject overlaps the Inline clock or lower Stacked line within the occlusion budget (§5.3).
  - **quiet anchor**: the subject is shifted down so the top 30% of the screen is empty. Used for "Lock: paper only" (§5.2), so the system clock sits over clean paper.
  - The runtime picks the anchor; no re-render is needed.
- **Every fold ships in light AND dark variants.** The Blender route shares geometry and lowers dark facet values by 14%. The cutout route uses each variant's own study, mask and paper plate.

### 4.2 Production **[REC]**, with an IP rule **[MUST]**
- Pipeline: 3D folded-paper modelling (e.g. Blender) with a locked scene file (light, camera, paper shader, shadow catcher), exported as a layered asset: `subject.png` (alpha) + `shadow.png` (alpha) + `meta.json`.
- **Rolling production**: launch with ≥90 approved folds ahead of the calendar, and keep a buffer of ≥90 days at all times. Track a weekly approval rate.
- **Gate 0**: 10 test folds signed off for consistency before volume production. The engineering batch in the ignored build tree is candidate material for review.
- **IP [MUST]**: each fold is (a) an original design, (b) a traditional public-domain base, or (c) licensed and credited. Keep a provenance log per fold (`provenance` field). Do not depict recognisable designs by named origami artists without a licence.
- ~~AI image generation is **not** used for final artwork. It may be used for internal thumbnails only.~~
  **Amended 3 December 2026:** final subject art may come from the AI wallpaper studies through the cutout route in [docs/ART_CUTOUT_BRIEF.md](docs/ART_CUTOUT_BRIEF.md). Approval, rights and the IP rule above still apply to every fold.

### 4.3 Asset spec per fold **[MUST]**
```
folds/<edition>/<NNN>/
  subject_light.webp   1440px tall, alpha
  subject_dark.webp
  backdrop_light.webp  study cutout route only, lossless RGB plate
  backdrop_dark.webp   study cutout route only, lossless RGB plate
  meta.json            shared anchors, variant mask bounds and plate records for study cutouts
```
- Compose at runtime: paper backdrop → clock → shadow → subject.
  - The shadow is **generated at runtime** from the subject alpha (blur + offset per §4.1), so no shadow files ship.
  - This allows the depth clock at any position without re-rendering art.
- The original ≤150 KB target per subject predates the lossless cutout contract. Rebudget from the measured subjects and plates, then measure the approved bundle and Play delivery. [Asset contract and batch evidence](docs/CONTENT.md#study-cutout-contract) · [Payload measurements](docs/VERIFICATION.md#edition-candidate-batch)
- Delivery:
  - The launch build contains the Prelude plus ≥90 days ahead.
  - Later folds ship in **monthly app updates**, each adding a Play Asset Delivery pack that keeps the buffer at ≥90 days.
  - Every pack is on-device before its dates arrive, so the app stays fully offline after each update installs.
  - If an update is missed, the app shows the last downloaded fold plus "A new page is waiting in an update". It never fails silently.

### 4.4 Catalogue **[MUST]**
- `catalogue/orihon_almanac_2028.csv` / `.json`: 366 unique subjects, at species level where a species exists. Named domestic or cultivated forms are kept where that is the common subject (koi, goldfish, domestic cat, Arabian horse, Shiba Inu, pansy, amaryllis, carnation).
- Columns: `fold_no, fold_id, north_date, south_date, name, family, native_region, peak_bloom_month_north, paper_primary, paper_accent, pose, anchor, field_note_draft, provenance`.
- **The fold number is the date index in a leap-year calendar.** No. 001 = 1 Jan, No. 060 = 29 Feb, No. 061 = 1 Mar. All copy and assets must reference the CSV, never hand-typed numbers (CI check, §14).
- Family split: 100 birds, 110 animals (mammals, marine life, reptiles, amphibians), 66 insects, 90 flowers.
- Anchors:
  - No. 001 (1 Jan): Red-crowned Crane, "the first fold".
  - No. 060 (29 Feb): **Red-eyed Tree Frog, "The Leap Fold"**. Appears only on leap days.
  - No. 366 (31 Dec): Arctic Tern, the longest migration.
- Flowers are placed in their Northern-Hemisphere peak-bloom month (column `peak_bloom_month_north`; verified by script: 0 off-month).
  - Southern-Hemisphere natives (protea, waratah, banksia, jacaranda, kangaroo paw, freesia, calla, bird of paradise, gerbera) are placed 6 months from their native peak. The Southern almanac then shows them in their true season.
- No family runs more than 2 days in a row, in either hemisphere.
- Poses respect the animal: marine animals swim, flightless birds stand, stick/leaf insects rest.
- Global spread: 37 of 366 subjects have a `native_region` that includes South Asia, the Himalaya or the Andaman Islands (computed by `build_catalogue.py`). Every continent is represented.
- **Southern almanac**:
  - Same Edition and calendar year (1 Jan – 31 Dec). The Year Book spans the calendar year in both hemispheres.
  - The three anchors are pinned to the same dates in both: No. 001 on 1 Jan, the Leap Fold on 29 Feb, Arctic Tern on 31 Dec.
  - The other 363 folds are the Northern sequence rotated by half a year (`south_date` column).
  - Hemisphere is chosen at onboarding and suggested from the timezone. No location permission.
- `field_note_draft` has 5 drafts (No. 001, 035, 060, 189, 366); 361 remain. `provenance` is empty [BLOCKER B5].
  - No note enters a build without a recorded primary source.
  - The CI check fails on an empty note or provenance for any fold inside the shipped window.

### 4.5 Non-leap years **[MUST]**
- In a 365-day year the Leap Fold is skipped in Almanac mode. It remains in the Year Book as "Awaiting 29 February". That is a deliberate collectible.
- Shuffle mode uses all 366.

---

## 5. The depth clock

### 5.1 Architecture **[REC]**
- Build as a `WallpaperService` live wallpaper.
- Render the background + subject + shadow **once per day** (and on theme or config change) into a cached bitmap layer.
- Redraw only the clock layer **once per minute**, aligned to `ACTION_TIME_TICK` or equivalent, plus on visibility change. No continuous animation loop.
- Optional parallax: tilt-based offset of the subject vs clock, max 12px, off by default, disabled in battery saver.
- Battery budget [MUST]: no measurable battery attribution beyond a static wallpaper in a 24h test on a mid-range device (§14). Publish the battery behaviour in the listing.

### 5.2 Placement and lock-screen honesty **[MUST]**
- Run a capability check at setup:
  1. Can the live wallpaper be applied to the lock screen on this device?
  2. Can the user hide or minimize the system lock clock (OEM setting)?
- **Lock screen depth mode** is offered only if both are true. Show guided steps per OEM [BLOCKER B1].
- Otherwise the app offers:
  - **Home depth mode**: clock in the upper zone, above the first icon row.
  - **Lock: paper only**: artwork without an app clock, so the system clock sits over clean paper. Composition reserves the top 30% as calm space.
- Never render the app clock on a lock screen where the system clock will also be visible, unless the user explicitly overrides in Advanced.

### 5.3 Controls
The live depth clock includes the default face, Auto layout and light and dark variants. These controls are available after installation:

| Control | Range | Default |
|---|---|---|
| Layout | Stacked (HH over MM) / Inline (HH:MM) / Date only / None | **Inline** (amended 3 Dec 2026; was Stacked) |
| Face | 4 faces (§2.4) | Fraunces Light |
| Size | 60–140% | 100% |
| Vertical position | Top band 8–45% of height, snapping to the safe zone | 18% |
| Horizontal | Left / Centre / Right | Centre |
| Depth | Behind subject / In front / Auto | Auto: behind, with occlusion budget |
| Occlusion budget | 0–35% of any glyph's area hidden | 25% |
| Date | On/off; formats: `TUESDAY 2 DECEMBER`, `2 DEC`, `Tue 2`, ISO | On |
| 24h / 12h | Follows system, can override | System |
| Fold label | Bottom (lock) / Hidden (home, to clear the dock) | Auto |
| Colour | Auto (ink/bone) / shu accent numerals | Auto |

- **Auto depth** [MUST]: if the subject's mask would hide more than the occlusion budget of any digit, nudge the clock up (in 8dp steps), then reduce size, then switch to "in front". The time must always remain readable at a glance. Test this with all 1440 minute values × 366 folds in a headless render (§14).
- Localization: numerals follow locale digits when the locale uses non-Latin digits, with a toggle for Latin **[REC]**. Date uses `java.time` localized formats.

---

## 6. App structure and flows

### 6.1 Screens **[MUST]**
1. **Today**: full-bleed fold with clock preview. Name, No., date, field note. Actions: Set as wallpaper · Share card · Year Book.
2. **Year Book**: grid of folds lived so far (this Edition). Past days that were missed are shown as "creased" placeholders (available art can be opened). Future dates are blank pages with dates only.
3. **Clock**: live preview on a device frame, with the §5.3 controls.
4. **Settings**: Almanac / Shuffle, hemisphere, light/dark/auto (follow system / sunset by timezone), notification (one daily "Today's fold" at a chosen time, off by default), about/credits (designer credits per fold).

### 6.2 Welcome and optional setup **[MUST]**

1. First run opens a welcome sheet with **“A year, folded.”**, an introduction
   to the home-screen depth wallpaper and **Get started**. A bundled fold can
   animate its final crease. **Skip setup** goes directly to Today.
2. Suggest the hemisphere from the device timezone and allow the user to change
   it. **Continue** opens the wallpaper setup. The user can skip either step.
3. Describe the wallpaper destinations supported by the device. The user can
   open the system picker or continue exploring. Save onboarding completion
   locally so normal relaunches open Today.

---

## 7. Monetization **[MUST]**

- **One paid Google Play download.** Google handles payment before installation
  and eligible reinstalls for the purchase account. All shipped features work
  after installation, including automatic rotation, clock customization, the
  available archive and Shuffle. There is no Orihon account or online activation.
- Later pages arrive in normal app updates as editorial production allows.
  The 31 global Prelude pages are part of the paid download when available.
  Edition 2028 starts on 1 January 2028. The installed Edition remains usable
  in Shuffle after its calendar year.
- **Price** [BLOCKER B6]. The proposals are ₹49 in India, US$0.99 in the US,
  €0.99 in euro markets and £0.39 in the UK. Use the
  [buyer-price worksheet and publisher checklist](docs/PLAY_PAID_DOWNLOAD.md).
  Confirm regional prices, taxes and availability in a future publisher session.
  Keep prices out of the app and screenshots.
- **Prohibited:** ads, subscriptions, second checkouts, consumables, loot
  mechanics, fake discounts and countdowns.

---

## 8. Copy deck **[MUST]** (en-GB/en-IN base; localize in §11)

**Notifications** (opt-in, max 1/day):
- "No. 346 · Common Kingfisher. Today's page is turned." (11 Dec)
- "Today's fold is a Snow Leopard." (No. 067, 7 Mar)
- "Today's page is ready. Open Orihon to see it."

**Share card** (1080×1350): fold + name + No. + date + field note + `orihon` wordmark. No time, no download link in the image; the link goes in the share text.
- Share text: "Today's fold: Red Fox (No. 309). Orihon, a year folded. {play_link}" (template; fill fold name and No. from the CSV)

**Weekly spread** (Sundays): seven folds as a contact sheet. Title "Week 44 · 30 Oct – 5 Nov".

**Year Book end-of-year card**: "2028, folded. 366 pages. You opened 214." This is the shareable outcome.

**Empty / edge states**:
- Missed day: "This page turned while you were away."
- Leap Fold in a non-leap year: "Awaiting 29 February."
- Asset still downloading: "Folding… (works offline once done)."

**Errors**: plain and blameless. "Couldn't set the wallpaper. Your phone may need permission in Settings → Wallpaper." Never "Oops".

**About**: "Orihon is a page-a-day almanac of folded paper. 366 creatures and flowers, one for each date. Made to be lived with, not scrolled."

---

## 9. Google Play listing and ASO **[MUST]**

No keyword-volume tool was available. Keywords below are chosen by intent and need validating in Play Console search terms after launch [B7].

- **Title (≤30)**: `Orihon: Origami Wallpapers` (26)
- **Short description (≤80)**: `A new origami wallpaper every day, with a live clock behind the paper.` (70)
- **Full description**, opening lines (above the fold):
  > One folded-paper creature for every day of the year. Orihon turns your phone into a page-a-day almanac: a crane on New Year's Day, a fox in November, a lotus in July. Each morning there's a new page.
  >
  > Behind the paper sits a live clock. The fold overlaps the numbers and casts a soft shadow across them.
  >
  > Buy once on Google Play. Your wallpaper works offline. No ads, subscription or Orihon account.
- Then sections: The almanac · The depth clock · Light and dark · Year Book · Battery ("Redraws once a minute, never animates in the background") · Privacy (no data collected; matches the Data safety form).
- **Keyword themes** (natural use only, no stuffing): origami wallpaper, daily wallpaper, auto wallpaper changer, depth clock, live clock wallpaper, minimal wallpaper, paper art, animal wallpaper, flower wallpaper.
- **Category**: Personalization. **Content rating**: Everyone. **Data safety**: no data collected or shared (keep it true: no analytics SDK that collects identifiers; see §12).
- **Graphics** (in `assets/`):
  - `play_feature_graphic_1024x500.png`
  - `play_screenshot_1..4.png` (1080×1920). Headlines: "366 folds." · "The time, behind the paper." (crane wing visibly overlapping and shadowing the minute digits) · "Birds, beasts, insects, blooms." · "Light by day. Ink by night."
  - Add a 5th screenshot of the Year Book once built.
- **Screenshot rule**: screenshots must show real in-app renders. Don't show a lock-screen depth effect that the listing's devices can't produce (Play policy on misleading claims + brand honesty).
- **Pre-registration**: open ~90 days before launch.
  - Sources: the landing page, weekly-spread posts, origami-community partners, and a press preview of the Leap Fold story.
  - Confirm pricing and account eligibility before selecting a pre-registration schedule.

---

## 10. Launch and growth plan **[REC]**

| When | What | Success signal |
|---|---|---|
| Now → Gate 0 | 10 test folds, device matrix test (B1), name test (B3), trademark (B4) | All three pass |
| T−90d | Play pre-registration; landing page with today's fold; social account posting the weekly spread | Hypothesis: 5,000 pre-regs. Founder sets the final target after 2 weeks of baseline data |
| T−30d | Closed testing (Play requires testers for new personal developer accounts; check current rule) | Crash-free ≥ 99.5% |
| 1 Dec 2027 | Launch with the December Prelude included | D1 set-as-wallpaper ≥ 60% |
| 1 Jan 2028 | Edition 2028 starts. Press angle: "a page-a-day calendar for your phone" | Measure listing-to-purchase conversion once the paid listing is available |
| 29 Feb 2028 | **Leap Fold tentpole**: the frog appears for one day. Share card + PR | Spike in shares/installs on the day |
| Oct 2028 – Jan 2029 | Year Book "2028, folded" share cards | Measure sharing after the first Edition |

**Channels**:
- Origami community collaborations: credited guest designers per Edition; a "designer's fold" each month.
- Design/press: Android Police, 9to5Google, Android Authority, wallpaper and design newsletters, Indian tech press.
- Creator posts of the weekly spread.
- Play editorial pitch via the Play Console.

**Growth experiments** (one variable each; 2-week windows; Play store listing experiments where possible):
1. Icon: first-fold square vs crane silhouette.
2. Screenshot 1: almanac headline vs depth-clock headline.
3. Short description: "every day" vs "366 folds".
4. Notification opt-in copy.

**North-star**: days per month on which today's fold was the active wallpaper.
**Guardrails**: rating ≥ 4.5, refund rate < 3%, battery complaints < 2% of reviews.

---

## 11. Internationalization **[MUST]**
- Launch locales: en, hi, es, pt-BR, de, fr, ja, id. Use native speakers for fold names and field notes. Machine translation only as a draft.
- Japanese is a priority: origami's home audience is discerning. Check names (e.g. 丹頂 for the red-crowned crane) with a native editor.
- RTL support from day one. Clock numerals follow the locale (§5.3).

---

## 12. Engineering requirements **[MUST unless marked]**
- Native Android, Kotlin, Jetpack Compose for app UI. Min SDK 26 [REC]; target the latest API required by Play.
- Live wallpaper via `WallpaperService` with the canvas or OpenGL path chosen by Codex for battery [REC]. Static "set today's fold" via `WallpaperManager.setBitmap` with `FLAG_SYSTEM`/`FLAG_LOCK` as the user picks.
- Daily page turn: compute "today" from the local date, the hemisphere and the Edition. No server. Handle timezone changes, manual date changes (don't unlock future folds by clock tampering in Almanac mode beyond what's stored; acceptable leakage) and DST.
- Use Google Play's paid-app listing for the one-time purchase. Shipped features require no billing SDK, receipt checks or license activation.
- No account, no ads SDK. Crash reporting is allowed only if declared in Data safety. A privacy-first option is preferred [REC].
- Accessibility: TalkBack labels for every fold (name + field note), dynamic type in UI, reduce-motion respected, contrast AA.
- Performance: cold start ≤ 1.5s on a mid-range device; Today screen at 60fps.

---

## 13. Territory evaluation record

| Territory | Philosophy | Verdict | Why |
|---|---|---|---|
| **Almanac** | Time made tangible: one shared page a day | **Selected (spine)** | Ritual, anticipation, leap-day story, yearly Editions structure the archive |
| Menagerie / Field guide | A collection, natural history | **Merged** as the Year Book | Strong retention and share object, weak as a standalone hook |
| Hush | The phone as a quiet object | Rejected | Generic positioning, no search intent, hard to monetize |
| Maker | Phone → real paper | Deferred to v2 (52 weekly diagrams, licensed designers) | Content cost and IP risk |
| Kawaii / gift | Cute paper pets | Rejected | Undercuts sophistication; crowded |

---

## 14. Acceptance criteria (release gate) **[MUST]**
1. **Content (rolling)**: the launch build holds the Prelude plus ≥90 future days, × 2 variants, with meta, a fact-checked field note and provenance for every fold in the window. Each monthly update keeps the buffer at ≥90 days.
   - Leap Fold logic passes for 2027, 2028, 2029, 2100 (not a leap year) and 2400.
   - **CI check**: every fold number, date and name in assets, strings and listing text resolves against the CSV.
2. Almanac: for every date in 2027–2030 in both hemispheres, the fold matches `north_date` / `south_date`, and the anchors are pinned. Shuffle never repeats within an Edition.
3. Clock legibility: headless render of every fold × 1440 minutes × default settings. No digit is occluded beyond budget. Auto-depth fallback is verified.
4. Device matrix (Pixel stock, Samsung One UI, OnePlus/OPPO, vivo, Xiaomi; Android 12–latest): wallpaper sets, survives reboot, the visible wallpaper turns at local midnight (±1 min), reminders fire at the chosen time subject to Android scheduling, and the default flows avoid a double clock.
5. Battery: 24h screen-on/off mixed test shows no more drain than a static wallpaper within measurement noise. CPU wake ≤ 1/min.
6. Offline: airplane mode from install-complete onward, with the full core loop working.
7. A future Play release verifies regional price display, checkout before installation, same-account reinstall and the storefront refund flow.
8. First run shows the welcome sheet. Complete or skip optional setup and verify a normal relaunch opens Today.
9. Data safety form matches the actual SDKs.
10. Screenshots and listing contain no claims a supported device can't reproduce.

---

## 15. Open blockers (do not hide these)

| ID | Blocker | Owner | How to close |
|---|---|---|---|
| B1 | Real-device behaviour of third-party live wallpapers on lock screens, and whether the system clock can be hidden/minimized (Samsung One UI, Pixel, OnePlus, vivo, Xiaomi) | Codex + founder | Device matrix test. Write OEM-specific guided steps or disable lock depth on that OEM |
| B2 | Art production capacity (weekly approval rate) and artist hiring | Founder | Gate 0: 10 folds; then measure throughput |
| B3 | Name recall/pronunciation test (IN, US, EU) | Founder | 5-second test with ~30 people per market; switch to "Paper Almanac" if recall is weak |
| B4 | Trademark clearance for "Orihon" (IN, US, EU, JP; classes 9/42) | Founder + counsel | Search + filing |
| B5 | 366 field notes + provenance, fact-checked | Content editor | Primary-source check per note |
| B6 | Regional buyer prices and availability | Publisher | Future app price preview and storefront acceptance described in the paid-download checklist |
| B7 | Keyword volumes | Founder | Play Console search-term data after launch; third-party ASO tool if budget allows |

---

## 16. File index
- `assets/play_feature_graphic_1024x500.png` includes the clock behind the crane.
- `assets/wall_{001_crane,035_morpho,189_lotus}_{light,dark}.png|svg`: representative compositions (1080×2400), with labels generated from the CSV.
  - These are **layout and type targets** (clock, occlusion, shadow, labels, palette).
  - They are NOT the final art standard: the subjects are 2D vector stand-ins. Gate 0 3D renders replace them as the fidelity reference.
- `assets/*_home.png` and `assets/proof_home_*.png`: home-screen proof with icon grid and dock. The fold label is hidden on home per §5.3.
- `assets/icon_512.png|svg`, `assets/wordmark_{light,dark}.png|svg`
- `assets/play_feature_graphic_1024x500.png`, `assets/play_screenshot_1..4.png`
- `catalogue/orihon_almanac_2028.csv|json`. `source/build_catalogue.py` regenerates it and runs the CI checks: counts, uniqueness, flower months, family runs, poses, anchors.
- `source/render.py`, `source/brand_assets.py`, `source/build_catalogue.py`: reproducible generators (fonts: Fraunces, Instrument Sans, both OFL).
- `REVIEW_LOG.md`: three adversarial review rounds, scores, changes made, and the final scorecard.

## 17. Sources
- Wallpaper-app negative review analysis: https://unstar.app/blog/zedge-walli-backdrops-vellum-wlppr-wallpaper-apps-ranked-2026
- Play subscription policy: https://support.google.com/googleplay/android-developer/answer/9900533
- Lock-screen live wallpaper API (Android 14): https://www.xda-developers.com/android-14-independent-lock-screen-live-wallpaper/
- Samsung users requesting a depth clock: https://us.community.samsung.com/t5/Suggestions/One-UI-community-needs-a-Depth-effect-on-the-Lock-Screen/td-p/3443291/page/2
- ColorOS/OxygenOS depth: https://www.smartprix.com/bytes/coloros-16-vs-ios-26-who-did-lock-screen-customization-better
- vivo Funtouch 15 depth: https://community.iqoo.com/in/thread/75985
- Pixel Android 16 clock customization: https://www.androidauthority.com/android-16-qpr-1-lock-screen-clock-resizing-3557785
- Origami IP precedent: https://langorigami.com/sarah-morris-copyright-infringement/
- Analog reference: https://www.stillnorthbooks.com/book/9780761162964
- Mobbin references: Co–Star, Open, How We Feel, AllTrails "Today", bless. paywall flow
