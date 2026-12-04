# Orihon Yoru production release gates

Validate the dark subject and plate for each approved fold and Prelude page. The paired totals below are archived engineering evidence from before the split.

**Production release is not approved.** The native Android preview is implemented;
shipping the complete almanac requires the evidence below. The canonical basis is
CODEX_HANDOFF.md §14–15 and the original REVIEW_LOG.md. Current test results,
artifact hashes and their limits are recorded in [Verification](VERIFICATION.md).

| Gate | Evidence now | Required to close |
|---|---|---|
| Native engineering | Installable debug APK; calendar, repository, sharing, renderer and UI checks; CI on `main` | Retain a passing final build and configure publisher-owned signing for the production AAB |
| Gate 0 art | Ten original Blender candidates and ten paired study cutouts in the ignored build tree. The reviewed engineering samples and per-fold findings are recorded with the run | Artist review and recorded approval of all ten: paper construction, recognizable anatomy, consistent light/paper/camera, rights and foldability claims |
| Launch content | Canonical 366-subject Edition; explicit shared 31-day Prelude schedule; production validator and install-time pack | Approved Prelude artwork plus the next 90 days for both hemispheres. The January 2028 window requires **178** distinct Edition subjects, not just Northern 001–090 |
| Editorial | Eleven source-checked English notes; source ledger and identity checks | Complete and review every shipped note under 120 Unicode code points. The full Edition still has **355** missing notes |
| Clock | Inline passed all 8,640 reference and 1,051,200 Edition candidate checks. Stacked reference depth and Inline fit at 09:11 and 23:59 are tested separately | Repeat with every actual production Edition and Prelude mask and retain a current asset/font/source-hashed production report; finish configuration and device checks |
| Localization | Each of seven app-copy ledgers has **179 drafts and six entries awaiting translation**. Reviewed-only catalogue loader, 397-row source templates per language and actual-package release checks | Complete and review English and seven required translations, including the shipped catalogue. Package the reviewed resources and test their screens and RTL behavior |
| Android devices | Automated Android runtime tests; Compose/Layoutlib screen inspection; real Canvas output | Pixel, Samsung, OnePlus/OPPO, vivo and Xiaomi acceptance for home/lock destinations, reboot, time/zone changes, accessibility and manufacturer restrictions |
| Battery and performance | Visible-only minute rendering, no continuous hidden loop; no physical measurement claimed | Identified mid-range device: repeated 24-hour static-wallpaper comparison, startup and frame measurements against the brief |
| Paid Play download | [Publisher checklist and regional pricing](PLAY_PAID_DOWNLOAD.md). The app opens all installed features offline and has no in-app checkout | Future paid listing and merchant setup. Check regional buyer price and tax previews, Play payment before install, same-account reinstall, updates and refund handling on a chargeable release |
| Name and commercial | [Preliminary primary-source research](COMMERCIAL_RESEARCH.md) records an Indian comparator price and a software-name collision lead | Founder and counsel naming and trademark decisions, name recall, keyword baseline and measurement of actual buyer response |
| Store and publisher | [Google Play launch package](../release/google-play/README.md) is the first launch priority. English (India) copy and brand exports are prepared, and debug captures are retained as evidence | Approved artwork in the signed build and production phone captures, verified support contact/public policy, final Data safety/SDK review, developer-account requirements and approval before Console submission |

## Content production starts with review

AI-generated wallpaper studies and their 365-subject manifest live in
`assets/wallpapers/`. The user has authorized continuing the study library;
these images are not approved production art. On 3 December 2026 the brief was
amended to allow them as a source for final art through the
[cutout route](ART_CUTOUT_BRIEF.md). The pipeline reconstructs a separate subject
and paper plate from each theme study. Rights, foldability and production
suitability remain unverified.
The 365-pair study library omits catalogue No. 060, the leap-day fold. The full Edition
still requires all 366 subjects. The source generator, generator terms and designer
remain unrecorded; no rights or art approval has been granted. Verify the current
Google Play AI-generated-content policy at submission time.

The prior light-derived pilot was moved out of the production asset tree.
The paired pilot left fold 005 light flagged at 44.0% fill width. Native proof
passed with the recorded anchor overrides. The engineering visual inspection
found issues across all ten pilot folds, including thin edges, retained scenery or
shadow and material appearance. The [triage report](evidence/cutout-triage.md)
records the fold-by-fold findings and links the Android contact sheet and edge
crops. The [original Blender sheet](../content/gate0/contact-sheet.jpg) is retained.

All 365 available study pairs have now been converted in the ignored build
tree, and both variants of every pair have had an engineering visual
inspection. The [batch manifest](evidence/cutout-edition-manifest.json) and
[verification results](VERIFICATION.md#edition-candidate-batch) record measured
payload sizes and outstanding art issues. Fold 060 still needs both studies.

The Prelude mapping is an explicit implementation decision: 31 shared pages from
1–31 December 2027, using canonical Northern December IDs 336–366 as the proposal.
Seasonal hemisphere mapping begins with Edition 2028. All 31 paired cutouts have
separate unapproved 2027 copies in the ignored build tree. They need Prelude art,
notes and rights approval. The [candidate manifest](evidence/prelude-cutout-candidates.json)
records the individual payloads and source hashes.

## Enforced build gates

`preReleaseBuild` depends on all three checks:

1. `verifyReleaseContent`: every shipped asset plus the required forward window,
   canonical identity, notes/sources, variant checksums, rights and recorded approval.
2. `verifyReleaseClock`: a production-scope render report covering every packaged
   subject, dark paper and all 1,440 minute values, with current source/font hashes.
   A reference-scope report cannot unlock production.
3. `verifyReleaseLocales`: native review records, exact reviewed packaged text,
   locale configuration, English source-review hashes, and reviewed catalogue
   translations for the actual shipped Edition/Prelude window.

These checks currently reject production packaging. The rejection is intentional,
and is recorded in the verification evidence. Editing a single top-level approval
flag cannot satisfy the asset, provenance, source, review and coverage checks.

## External evidence

Use [Device acceptance](DEVICE_TESTS.md) to record observed results. OEM
lock-screen support and battery equivalence require physical devices. Checkout,
redownload and refunds require a future Play release. Draft translations require
native language review. The current preview is suitable for engineering and
design review.

## Pack size and delivery evidence

The candidate measurements cover 730 Edition subject WebPs, 730 Edition plate
WebPs, 31 separate Prelude pairs and the shared grain tile. The available launch
images and grain total 358,833,075 bytes. Fold 060 is missing from the January
window. The release build stopped at `verifyReleaseContent` with 178 required
Edition subjects. A signed AAB and Play-delivered sizes still need verification.
[Measured candidate payloads](VERIFICATION.md#edition-candidate-batch)

Google's [current size limits](https://support.google.com/googleplay/android-developer/answer/9859372?hl=en)
(accessed 3 December 2026) are compressed download limits: 500 MB base,
1.5 GB per asset pack, and 4 GB cumulative for modules and install-time packs.
Bundletool estimates are similar to, not identical to, Play Console results.
A measured launch and full-year bundle, representative-device APK set, monthly
cumulative plan and device performance comparison remain open. The existing
content, clock and locale gates must not be bypassed to claim a release. Battery acceptance needs physical measurement.

External work still includes artwork approval, generator terms and provenance, sourced
notes, reviewed translations, real-device and 24-hour battery acceptance,
publisher signing and Play Console setup, tax and buyer pricing decisions, and
trademark clearance. No external approval or measurement is implied here.

The 3 December study conversion completed: 730 files, 1,151,891,602 WebP
bytes from 1,750,433,665 PNG bytes, with pixel equality checked. See the
[raw study-size evidence and limitations](evidence/wallpaper-study-sizes.md).
This does not close the bundle-size gate: no production AAB, bundletool device
estimate or Play Console measurement exists.

## Optional art encryption

`-Porihon.encryptArt=true` enables AES-256-GCM for each staged subject file;
the default is plain WebP. Set `ORIHON_DARK_ART_KEY` outside Git to exactly 64 hex
characters representing a randomly generated 32-byte key before the build.
A missing or invalid key fails the build. Keep it out of shell history, logs,
Git and shared build artifacts. The key is embedded in the application when
encryption is enabled, so this is **casual-extraction deterrence only, not DRM**.
Generated BuildConfig, APKs, bundles and local build caches can contain the key;
protect them accordingly. Avoid publishing build scans or verbose logs containing
build environment details. Keep the key stable for a release and its asset packs.

Each staged subject has a fresh random 12-byte nonce and an authenticated tag;
metadata and source production files remain unchanged. The loader accepts plain
and encrypted files and authenticates before decoding. The content, clock and
locale gates still apply to release builds. Encryption changes compressed size
and each file adds 36 bytes before packaging; bundletool and Play measurements
are still required. Test the final Play-delivered build on physical devices.
Host decoding results are in [art encryption evidence](evidence/art-encryption.md);
they are not device or battery results and do not close those gates.
