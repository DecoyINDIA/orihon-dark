# Orihon Yoru

**A year, folded.**

Orihon Yoru is the standalone dark-paper Android almanac, with a live clock behind the paper. The app uses Sumi and Bone.
Kotlin · Jetpack Compose · offline core · no account · no advertising.

## Current build

The Android engineering preview is implemented and installable. It includes Today,
Year Book, Clock and Settings; three-step skippable onboarding; live and static
wallpaper flows; local history; deterministic Shuffle;
optional reminders; and offline fold, week and year share cards.

The debug APK contains three labelled references: Crane, Morpho and Lotus.
This repository holds 365 dark originals, three reference compositions and ten Blender candidates. Fold 060 still needs its dark original. The Edition and Prelude production packs are awaiting approval. Eleven English field notes have recorded primary sources. Each of
seven additional language ledgers has 179 drafts, six missing translations
and zero native approvals. The preview packages English only.

- [Verification and evidence](docs/VERIFICATION.md)
- [Preview screen renders](docs/SCREENSHOTS.md)
- [Pre-split candidate contact sheet](content/cutout-review/paired-sample.jpg) and [fold-by-fold triage](docs/evidence/cutout-triage.md)
- [Implementation decisions](docs/IMPLEMENTATION.md)
- [Production release gates](docs/RELEASE_GATES.md)
- [Canonical product handoff](CODEX_HANDOFF.md) and [original review](REVIEW_LOG.md)

Completed tasks are committed and pushed directly to `main`.

## Build and try it

Requirements: JDK 17, Android SDK platform 37.1 and Build Tools 36.0.0. The included
Gradle wrapper pins the build toolchain. The app supports Android 8.0 / API 26 and
later, targeting API 36.

```sh
python -m pip install -r tools/content/requirements.txt
python tools/content/validate_content.py
python -m unittest discover -s tools/content -p 'test_*.py'
python tools/i18n/validate.py
python -m unittest discover -s tools/i18n -p 'test_*.py'
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Install `app/build/outputs/apk/debug/app-debug.apk`. Its application ID is
`com.orihon.dark.debug`. Successful GitHub Actions verification runs upload the
preview APK and reports as workflow artifacts.

The preview starts with Crane. Under **Settings → Composition studies**, choose
**Crane**, **Morpho** or **Lotus**. Clock controls are available while viewing a
study. **Use today's real date** switches the app view back to the actual calendar.
Study views use their catalogue dates and do not add opened days to the Year Book.
All three subjects remain unapproved composition studies.

Edition 2028 starts on 1 January 2028. The Prelude is scheduled for
1–31 December 2027, with the same 31 pages in both hemispheres. Its local
candidate exports still need separate approval. The real-date
view shows the corresponding upcoming-content or update state while pages are
unavailable.

The home-screen live wallpaper defaults to a one-line Inline clock with Night Sans at 22% of the screen height and pauses when hidden. Static wallpaper is paper only. Lock-screen controls and
support vary by phone; real OEM acceptance remains open.

## Calendar and the paid download

Edition 2028 has 366 canonical identities, with separate hemisphere calendars.
Crane stays on 1 January and Arctic Tern on 31 December; Leap Fold is reserved for
29 February. Buy Orihon Yoru once through Google Play and use automatic rotation,
clock customization, the available past-date archive and Shuffle after install.
The first run offers optional setup. Installed wallpaper features work offline.

Shuffle persists an order per Edition and calendar year and excludes previously
lived subjects. An explicit archive revisit or return to the shared Almanac can
intentionally revisit a subject. See the
[paid-download checklist and regional prices](docs/PLAY_PAID_DOWNLOAD.md).

[Split verification](SPLIT_PLAN.md) records clean-clone checks for both apps.

## Repository map

| Path | Purpose |
|---|---|
| `core/` | Deterministic calendar, Shuffle and clock rules |
| `app/` | Compose UI, wallpaper renderer/service, local state, reminders and sharing |
| `catalogue/` | Original 366-entry canonical catalogue |
| `content/` | Runtime catalogue, sourced notes, art studies, provenance and review records |
| `assetpacks/` | Install-time production content pack |
| `tools/` | Content, identity, localization and native clock verification |
| `design/reference/` | Original supplied compositions and generators |
| `docs/` | Verification, production gates, localization, privacy, support and device handoff |

## Production requirements

A release build deliberately fails until approved content, current production clock
proof and reviewed, packaged launch languages are present. The remaining work
includes Gate 0 art approval; the Prelude and a 90-day buffer for **both** hemisphere
calendars; sourced and reviewed field notes; native language review; real Play
purchase/refund tests; physical-device wallpaper, accessibility, performance and
battery evidence; and the publisher's naming, commercial and store decisions.

The archived pre-split host sweep passed 1,051,200 clock checks across the original paired Edition candidates. The content validator flagged 43 folds, and visual
triage recorded findings on 247 folds. Packaging requires approval and a
fresh sweep of the actual production assets. [Release gates](docs/RELEASE_GATES.md)

powered by solver · [Project maintainer](https://github.com/DecoyINDIA)
