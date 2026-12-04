# Implementation ledger

Repository: https://github.com/DecoyINDIA/orihon-dark · branch: `main`.
Each completed task is validated, committed, and pushed separately. All work is
traceable to [the canonical handoff](../CODEX_HANDOFF.md). Unverified external
requirements remain open.

## Standalone dark app

The Android package is `com.orihon.dark`. The Compose palette uses Sumi and Bone.
`BuildConfig.PAPER_VARIANT` selects the wallpaper, thumbnail and share artwork.
The obsolete theme field is ignored on load and omitted from subsequent saves.
The Inline clock defaults to Night Sans at 22% of the screen height. Content commands
default to `--variant dark`. [Split checks](../SPLIT_PLAN.md) record the current
verification. The stock debug APK packages only the three dark references.

## Pre-split paired cutout and Inline clock update

| Scope | Current status |
|---|---|
| Candidate content | 365 Edition pairs and 31 separate Prelude exports. Fold 060 still needs both studies. |
| Renderer | Cover-fit study plates with shared grain, flat kozo/sumi fallback, separate theme masks and Inline default. |
| Verification | 1,051,200 candidate clock checks passed twice, including from a clean checkout. Content validation flagged 43 Edition folds and visual triage recorded findings on 247. |
| Release | Approved packs, production clock proof, native locale review and external acceptance remain pending. |

[Content workflow](CONTENT.md) · [Independent verification](evidence/cutout-independent-verification.md) ·
[Release gates](RELEASE_GATES.md)

## Paid-download update

The upfront Google Play purchase replaces the Edition purchase and restore flow
from tasks 03, 06 and 08. The first-run welcome reuses the old bottom sheet and
leads to optional hemisphere and wallpaper setup. The existing local onboarding
flag survives an app update and normal relaunch. All installed content and
features open offline. The [pricing worksheet and publisher checklist](PLAY_PAID_DOWNLOAD.md)
cover the future store configuration.

## Original preview ledger

| Task | Scope | Status |
|---|---|---|
| 01 | Import canonical brief, catalogue, reference art, and task/release ledger | Complete |
| 02 | Reproducible Android/Gradle project and CI | Implemented; debug build verified and CI workflow included |
| 03 | Calendar, leap years, hemispheres, entitlement, shuffle domain rules | Complete; 63 core tests including Prelude and rollover regressions |
| 04 | Content extraction, provenance, factual sources, validation, Gate 0 candidates | Implemented; 11 sourced notes, 10 candidates and 0 approved production folds |
| 05 | Local app state and offline repository | Implemented; automated integration coverage recorded in Verification |
| 06 | Today, onboarding, Year Book, Clock, Settings and purchase UI | Implemented; automated integration coverage recorded in Verification |
| 07 | Live depth-clock wallpaper, static apply and device capability handling | Implemented; automated integration coverage recorded in Verification |
| 08 | Purchase/restore, reminders, date/time/reboot handling | Implemented; automated integration coverage recorded in Verification |
| 09 | Fold, weekly, and yearly share cards | Implemented; automated integration coverage recorded in Verification |
| 10 | Accessibility, localization infrastructure, privacy and release materials | Implemented; automated integration coverage recorded in Verification |
| 11 | Build, automated checks, independent code review and fixes | Complete for the engineering preview: 128 tests and 8,640 reference-clock frames pass |
| 12 | Release readiness report and device-test handoff | Complete; external production gates remain open |

## Original preview verification snapshot

| Check | Result |
|---|---|
| Core JVM tests | 63 passed |
| App JVM tests | 21 passed |
| Content Python tests | 21 passed |
| Localization Python tests | 8 passed |
| Native reference-clock sweep | 8,640 frames passed: 3 subjects × 2 themes × 1,440 minutes |
| Final Android instrumentation run | 15 passed on the exact delivered APK; API 36 software ATD, 182.885 seconds |

The clock proof covers the three reference compositions. It does not approve
production art or establish coverage for the rest of the calendar. Detailed
artifacts and test scope are recorded in [Verification](VERIFICATION.md).

## Decisions

- Preserve the brand and commercial MUST requirements. No reference or generated
  candidate is labelled final art without recorded approval.
- Shuffle is a persistent permutation per Edition and calendar year. A fold cannot
  repeat in the same year; the next year may start a fresh permutation. This follows
  the user's no-repeat requirement and keeps purchased Editions useful permanently.
- Debug builds can preview the supplied art. Release validation requires approved
  content, fact sources, rights records, and the forward offline window.
- Default to home-screen clock depth. Lock depth is unavailable until the OEM
  behavior and system-clock configuration are verified on a real device.

The preview's Settings section is **Composition studies**, with **Crane**,
**Morpho** and **Lotus** choices. **Use today's real date** returns the app view
to the calendar. Reference selections use the selected subject's catalogue date
and leave genuine opened Year Book history untouched.

## Prelude runtime decision

The underspecified December launch gift is implemented as 31 global Prelude
pages, shared by both hemispheres on each local date in December 2027. The
seasonal hemisphere split begins with Edition 2028 on 1 January. The proposed
mapping resolves canonical Northern December IDs 336–366. All Prelude assets,
notes, provenance, and manifest approvals are separate release gates; the mapping
is not content approval. The paid-download build rotates the shared Prelude
automatically and transitions to Edition 2028 when its artwork is available.

## Integration decisions and corrections

- Prelude is a 31-page **global** introduction on 1–31 December 2027. It uses
  the Northern December catalogue mapping as its editorial proposal, with separately
  approved assets. Seasonal hemisphere mappings begin with Edition 2028 on 1 January.
- A staged picker preview leaves the Shuffle draw unconsumed.
- A wallpaper change commits active page, Shuffle state, and lived history together
  after successful application/presentation. Setting lock-only static paper preserves
  an existing home live wallpaper.
- Today, live wallpaper, and share cards use the same proposed/confirmed selection.
  History records the actual subject seen; Shuffle views do not claim unrelated
  Almanac dates. New Shuffle choices exclude previous lived subjects. Explicit archive
  revisits and switching back to the fixed shared Almanac are intentional exceptions.
- The current preview is English. Hindi, Spanish, Brazilian Portuguese, German, French,
  Japanese and Indonesian translation files remain review drafts, excluded from the APK.
  Release preflight requires reviewed locale material before the specified global launch.

## Final audit corrections

- Welcome and skip actions stay outside the welcome sheet's scrolling body.
- Onboarding has a one-second closing-paper animation and respects disabled system
  animations. Final art and crease fidelity remain part of art-direction review.
- Fold names and sourced notes have one merged accessibility announcement. The
  reviewed catalogue loader preserves canonical identity and the source URL.
- App text, platform and reminder messages, and share captions use resources.
  The release validator checks packaged translations and review/source parity.
- Malformed JSON identity types, stale source text, missing native review and notes
  of 120 or more Unicode code points cannot become accepted catalogue translations.
- Rendered-screen inspection and final font-instance corrections are recorded in
  [Verification](VERIFICATION.md). Physical-device measurements and real Play
  transactions are not inferred from code or emulator results.
