# Verification and delivery

Production release remains blocked by the
[content, review and external acceptance requirements](RELEASE_GATES.md).

The latest results are in [Paired cutout and Inline clock verification](#paired-cutout-and-inline-clock-verification)
and the [independent clean-checkout report](evidence/cutout-independent-verification.md).
The dated preview sections below preserve the results for their listed artifacts.

## Paid-download preview

Checked **2 December 2026** on the debug reference build from
[`348a30a`](https://github.com/DecoyINDIA/orihon/commit/348a30a).
The app APK SHA-256 is
`dc9d37ad6bc8cd5699531510269b3bd40e0fe14ed310443d2468261af4115b9f`.
The instrumentation APK SHA-256 is
`8ecc611c86c9c4057c6ee6636151c945c693de6dc1abb9d73e68f3f879aef12c`.

| Check | Observed result |
| --- | --- |
| Build and lint | The debug APK and instrumentation APK assembled with JDK 17. Lint reported 0 errors and 44 warnings. |
| Automated tests | 56 core JVM, 12 app JVM, 21 content Python and 8 localization Python tests passed. The renderer passed 8,640 frames across the three reference subjects and two themes. |
| Android instrumentation | 15 passed on a fresh API 36 Google APIs emulator in airplane mode with Wi-Fi disabled. Coverage includes the welcome, Get started, Continue, ending optional setup, activity recreation, large-text skip, local preferences, sharing, date-based wallpaper selection and Shuffle. |
| Offline process relaunch | A fresh launch showed the welcome. Skip setup opened Today. A force-stop and cold relaunch with radios still disabled opened Today directly. |
| System wallpaper selection and rotation | Selected Home screen in Android's live wallpaper picker. With the launcher visible and the emulator offline, moving its local date from 1 January to 4 February 2028 changed the active fold from Crane to Morpho. Advancing to 5 February retained Morpho because that date's art was absent. |
| Checkout audit | The APK manifest declares neither the Play Billing permission nor internet access. The DEX and app source audits found no Billing Client, in-app checkout or restore flow. |

These results cover a locally installed reference APK. A signed production AAB,
physical-device acceptance, buyer checkout, Play-delivered install and updates,
same-account reinstall, refunds and live regional price previews remain release
work. [Paid-download verification checklist](PLAY_PAID_DOWNLOAD.md)

## Original engineering preview archive

The sections below record the earlier debug build and its verification.

### Delivered build

| Item | Value |
|---|---|
| Application | `com.orihon.app.debug` |
| Version | `0.1.0-preview` · version code 1 |
| Variant | Debug, reference composition studies, purchases disabled |
| Supported API declaration | Minimum 26, target 36, compile platform 37.1 |
| Source commit | `02e43384d6ff7c6f08489e4f97bdd9b8e451f4ad` |
| APK | `app/build/outputs/apk/debug/app-debug.apk` |
| APK bytes | 16,175,413 |
| APK SHA-256 | `52686a760329507fc1ebaa3d79a153796f1ee10e4ed687340f5ea23c24ee57fd` |
| Test APK SHA-256 | `21530efec1ef2fa93f070f712990fbf905a9a985e7ff00405f8299a2dcfb7a92` |

The source commit contains the final code, resources and packaged content; later
documentation commits do not change this APK. This is a debug-signed install for
review. Publisher signing, Play distribution and a production AAB are separate
release work. The manifest's supported API range is not a claim that every version
or manufacturer has been tested.

### Observed checks

| Check | Result | Scope |
|---|---|---|
| Core JVM tests | **63 passed**, zero failures/errors/skips | Calendar, leap dates, hemispheres, Prelude, ownership boundaries, page turns, schedules, persisted Shuffle and history |
| App JVM tests | **21 passed**, zero failures/errors/skips | Six signed-receipt tests, six catalogue-localization tests, three strict asset-parser tests, three day-eight prompt tests and three native renderer tests |
| Content Python tests | **21 passed** | Canonical identity, content validation, provenance/approval rules, required calendar window and identity references |
| Localization Python tests | **8 passed** | Source/review parity, malformed review and catalogue values, placeholders and actual packaged locale checks |
| Native reference-clock sweep | **8,640 frames passed** | Three reference masks × light/dark × every minute of a 24-hour day |
| Android instrumentation | **15 passed**, zero failed/skipped statuses | Exact final APK on API 36 ATD; 182.885 seconds |
| Android lint | **0 errors, 51 warnings** | Debug variant; warning categories are recorded in the evidence |
| APK assembly | **Passed** | App and instrumentation APKs from the final source |

The suites total **128 passing tests**. The 8,640 frames are iterations inside one renderer test, not 8,640 additional
independent tests. Lint warnings include KTX suggestions, unused resources,
plural candidates, configuration reads and intentional synchronous preference
commits used to protect local state transitions. A clean error count is not a
claim of zero warnings or complete device acceptance.

The machine-readable result, suite totals, hashes and environment details are in
[verification.json](evidence/verification.json). The [final Android runner output](evidence/android-instrumentation.txt)
contains 15 starts, 15 successful statuses and `OK (15 tests)`. An earlier
14-test pass used an older APK and is not counted as a final-binary pass.

## Clock evidence

[reference-clock.json](evidence/reference-clock.json) records the masks, renderer,
clock rules and font hashes used by the proof. It runs the actual Android Canvas
renderer through Robolectric's native Android/Skia graphics at 1080 × 2400, API 35,
English and 24-hour time. The sweep checks viewport fit and the maximum permitted
alpha coverage of each clock glyph. It also requires genuine subject/clock
overlap for each reference composition, so a wholly front-layer clock cannot
masquerade as successful depth rendering. Separate tests exercise landscape and
the paper-only lock composition.

This proof covers **Crane 001, Morpho 035 and Lotus 189**, with the default sweep
configuration. It does not establish every setting combination, 12-hour period
label, locale, physical display or unproduced artwork. Production requires its
own complete sweep against all packaged Edition and Prelude masks. The verifier
rejects a reference-scope report as production evidence.

## Screen inspection and typography

The four [screen renders](SCREENSHOTS.md) use the actual Compose Today, Year Book,
Clock and Settings functions in Layoutlib. Both implementation review and root
review inspected the final PNGs. These are individual screen-content viewports,
without the activity navigation shell or system UI; they are not phone captures.

Inspection identified two concrete defects and the final build corrects both:

- The variable Fraunces font selected its heavy default for UI headings. Pinned
  static Light, Soft, Light Italic and Instrument Medium instances now preserve
  the intended weights on API 26 and in the preview renderer. The generator,
  source hashes, axes and OFL licenses are retained in the repository and app.
- Unspecified Material 3 roles introduced lavender outlines and switches. All
  theme roles now use the paper/ink palette, with transparent surface tint.

The four static font payloads inside the delivered APK were compared byte for
byte with their committed source files. The native clock sweep was regenerated
after the font correction. Manual image inspection does not approve final art or
replace full accessibility testing.

## Android runtime environment

The final instrumentation run passed on an API 36 AOSP Automated Test Device (ATD),
running with software acceleration on this host. The 15 tests cover
eight repository transactions, five share-card cases, navigation/theme persistence
and an always-reachable paywall dismissal at 200% font scale on a small viewport.

An earlier attempt was killed by Android's startup watchdog before JUnit discovery.
The [preserved ANR stack](evidence/runtime-startup-anr.txt) is in DEX extraction and
class loading, with approximately 6.18 seconds running and 23.27 seconds runnable
delay; the stock phone process was also timing out. No Orihon application frame or
Java exception was present in that startup trace. Both unchanged installed APKs
then completed standard ART `speed` precompilation, and the complete rerun passed.
Watchdogs and test assertions were retained. The emulator was stopped cleanly
after evidence capture. These events do not measure physical-phone startup speed.

ATD deliberately disables normal hardware rendering and removes SystemUI,
the wallpaper picker and other components. Its black screen captures therefore
cannot be used as app screenshots. These limitations are documented in the
[Android Developers ATD guide](https://developer.android.com/studio/test/managed-devices#atd).
The separate Layoutlib images and [actual Canvas share-card output](SCREENSHOTS.md#android-share-card-exports) provide bounded
visual evidence. No emulator result establishes Play Store transactions, OEM lock
behavior, the battery target, cold-start performance or the full device matrix.

## Production checks reject incomplete inputs

All three release preflight commands returned a nonzero exit status, as required
for the present incomplete production material:

| Gate | Observed rejection |
|---|---|
| Content | No approved production set; the January launch window requires 178 distinct Edition subjects across both hemisphere calendars, plus 31 separate Prelude pages |
| Clock | No current production-scope clock report; a passing reference sweep does not satisfy this gate |
| Localization | Seven 238-entry translation drafts have zero native approvals and are not packaged; English and production-catalogue review records are also incomplete |

See [preflight summary](evidence/release-preflight.json),
[content report](evidence/release-content.json),
[content output](evidence/release-content.txt),
[clock output](evidence/release-clock.txt) and
[localization output](evidence/release-localization.txt).
No approval flag, production score or real-world result was invented to turn
these checks green. Eleven English notes have sources; the full 366-entry Edition
still has 355 notes to complete and review. The ten Blender art candidates and
all three supplied reference compositions remain unapproved.

## Reproduce the checks

Use JDK 17 and the SDK versions declared in the build. The Gradle wrapper pins its
distribution. Content-tool requirements are in `tools/content/requirements.txt`.

```sh
python tools/content/validate_content.py
python -m unittest discover -s tools/content -p 'test_*.py'
python tools/i18n/validate.py
python -m unittest discover -s tools/i18n -p 'test_*.py'
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
./gradlew :app:connectedDebugAndroidTest
```

The last command requires a connected supported Android device/emulator. Runtime
instrumentation is separate from the hosted GitHub workflow. GitHub Actions runs
the Python checks, JVM suites, lint and debug assembly, and uploads the APK and
reports for successful runs. See the [workflow history](https://github.com/DecoyINDIA/orihon/actions/workflows/android.yml).

Hosted verification also **passed** for
[`7dd355d2206f03e28579aa9577505ae13372724e`](https://github.com/DecoyINDIA/orihon/actions/runs/46857274224),
which contains the same final application source plus documentation. Its result
was checked on 2 December 2026. Subsequent documentation commits have their own
workflow runs; this linked result remains the retained evidence for that revision.

To inspect intentional production rejection, run the commands wired into
`preReleaseBuild`:

```sh
python tools/content/validate_content.py --release --from-date 2028-01-01 --days 90 --report build/reports/content-release.json
python tools/platform/verify_clock_report.py
python tools/i18n/validate.py --release
```

## Review and remaining acceptance

Calendar/data/billing implementation and content/share/platform/UI work were
split across agents. Cross-review identified transaction, accessibility,
localization-boundary and validation defects that were corrected and tested.
That is engineering peer review within this work, not independent artist, native
language, counsel or customer approval. The original review scorecard is preserved
and has not been overwritten with a new invented score.

The [release gate ledger](RELEASE_GATES.md) and [device workbook](DEVICE_TESTS.md)
identify the evidence still required. The preview is ready for engineering and
design evaluation; the complete commercial release has not been approved.

## 3 December 2026 local release preflight

On JDK 17, Gradle configured the release task with no publisher key and rejects
a partially supplied signing configuration. No actual signing credential or
signed bundle was tested. `:app:bundleRelease` failed as designed at the content
gate with 178 required Edition subjects and missing metadata; it did not produce
an AAB. Existing core and app debug unit-test tasks passed from Gradle cache.
The content suite passed 23 tests and localization passed 8 tests with Python
UTF-8 mode enabled. The first localization run under Windows' default codepage
failed reading UTF-8 drafts; set `PYTHONUTF8=1` for these checks.

The subsequent uncached `:core:test :app:testDebugUnitTest --rerun-tasks`
completed successfully: 56 core and 12 app tests, with no failures. Separate
release checks rejected missing production clock proof and incomplete reviewed
locales. They do not establish physical-device or battery performance.

## Paired cutout and Inline clock verification

- The two host JVM suites, Android lint, debug APK and instrumentation APK
  assembly passed on JDK 17. The 31 Python content tests and eight localization
  tests passed. The content, clock and locale release checks each returned exit 1.
- The Android/Skia renderer verified 8,640 reference and 28,800 paired pilot
  Inline frames across both themes. The reference assets retain a separate
  Stacked depth regression. 09:11 and 23:59 fit at the default size in both
  variants. See the [reference proof](evidence/reference-clock.json) and
  [candidate pilot proof](evidence/paired-pilot-clock.json).
- All 16 instrumentation tests passed on the available API 36 emulator. The
  test build used a separate debug application ID because the installed preview
  had a different signing certificate. This preserved the existing installation
  and its data. Physical-device, battery and Play behavior remain unmeasured.
- Nine pilot folds passed candidate validation. No. 005 light reported 44.0%
  fill width against the 55% minimum. The twenty plates measured a minimum
  clock-zone contrast of 5.27:1. Two runs from the same local mattes produced
  identical hashes for all 50 output files. See the [first run](evidence/paired-pilot-run-log.json),
  [repeat](evidence/paired-pilot-repeat-log.json) and [visual triage](evidence/cutout-triage.md).

| Pilot payload | Files | Total bytes | Min / median / max bytes |
| --- | ---: | ---: | ---: |
| Transparent subjects | 20 | 17,335,580 | 473,308 / 913,607 / 1,182,296 |
| Reconstructed plates | 20 | 167,346 | 2,554 / 9,235 / 11,380 |
| Shared grain | 1 | 4,159 | 4,159 |

The subjects use lossless WebP and exceed the original 150 KB per-subject
budget. These are source payload measurements. The approved pack, compressed
download and on-device storage sizes remain unmeasured.

### Prelude candidate export

All 31 Northern December Edition folds passed candidate content validation and
89,280 native Inline frames. After an initial lack of overlap in the light
variants for 357 and 359, the shared anchors were adjusted and every minute
was rerun. The separately exported Prelude copies matched all 124 WebP
checksums. A test of the production check rejected the unapproved candidate.
See the [Edition clock proof](evidence/prelude-edition-clock.json)
and [Prelude manifest](evidence/prelude-cutout-candidates.json).

| Prelude payload | Files | Total bytes | Min / median / max bytes |
| --- | ---: | ---: | ---: |
| Transparent subjects | 62 | 54,727,242 | 427,916 / 898,733 / 1,456,068 |
| Reconstructed plates | 62 | 463,138 | 2,842 / 7,728 / 12,090 |

### Edition candidate batch

The local run generated all 365 available study pairs. Fold 060 is the only
missing study. DirectML ran out of memory on the host, and OpenVINO failed
during Intel Arc inference. Three resumable CPU ranges completed the batch
after the December range and pilot. Every staged WebP was checked against
its recorded SHA-256. See the [batch run](evidence/cutout-edition-run.json)
and [payload manifest](evidence/cutout-edition-manifest.json).

| Edition payload | Files | Total bytes | Min / median / max bytes |
| --- | ---: | ---: | ---: |
| Transparent subjects | 730 | 619,641,328 | 257,304 / 850,308 / 1,600,824 |
| Reconstructed plates | 730 | 5,266,238 | 1,502 / 7,390 / 14,444 |
| Shared grain | 1 | 4,159 | 4,159 |

The 177 available Edition pairs in the 90-day launch window account for
303,638,536 bytes of images. Adding the 31 Prelude pairs and shared grain
brings that subtotal to 358,833,075 bytes. Metadata, application code, pack
overhead and Play compression are outside this subtotal.

The engineering visual inspection covered both variants of all 365 folds,
including source comparison, all 730 native previews and 200% edge samples.
It recorded findings on 247 folds. The automated validator passed 322 folds and
flagged 43. It found 56 variant fill-width issues, four possible halos and three
plates below 4.5:1 clock-zone contrast (065 dark, 169 dark and 190 dark). The
[fold-by-fold visual triage](evidence/cutout-triage.md) records the observed
issues separately from the [automated findings](evidence/cutout-edition-validation.json).

The native candidate sweep passed all 1,051,200 checks, covering 1,440 minute
values for each variant of every Edition fold. The first 306 and last 59 fold
runs share the same source and font hashes. Their combined proof matches all
1,825 staged asset and metadata hashes in the payload manifest. Shared anchors
include a separately tested adjustment for fold 252. See the
[Edition clock proof](evidence/cutout-edition-clock.json) and
[anchor map](evidence/cutout-edition-anchors.json).

A clean detached checkout independently passed the full sweep and matched all
1,825 asset hashes. It also reran the JVM, Python and API 36 emulator suites,
lint, assembly and release checks. The
[independent report](evidence/cutout-independent-verification.md) includes the
fresh proof hash and observations for the random sample of 20 folds.
