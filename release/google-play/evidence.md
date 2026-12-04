# Claim and evidence checklist

Checked **2 December 2026**. This package describes the product category and the minimum core experience for the first approved production build. Each launch claim is mapped to a check on that build. A listing with fewer claims still requires the existing product release gates.

## Evidence from the earlier listing review

| Status | Observed evidence |
| --- | --- |
| Shipped to the public | No public production build was evidenced in this review. The repository has no production APK/AAB, GitHub Releases returned no entries, and the release ledger records open production gates. |
| Verified in an engineering build only | `com.orihon.app.debug`, version `0.1.0-preview`. The repo records 15 instrumentation passes on its delivered local debug APK and a separate hosted CI pass. The listing review installed the debug APK from that CI run and inspected onboarding, Today, wallpaper setup and the applied home wallpaper. Build hashes and captures are in the [shot list](screenshots.md). |
| Implemented for preview or tested with fixtures | Live clock renderer, settings and themes, Year Book, share flow, local history, date/hemisphere rules, reminders, Shuffle and entitlement logic. Purchases are disabled in the preview. The 8,640-frame sweep covers three reference masks only. Physical-device placement, clock/battery performance and billing remain open. [Verification](../../docs/VERIFICATION.md) |
| Planned or awaiting production evidence | Approved Prelude and Edition art, source-checked notes across the shipping window, complete production render and language reviews, supported-device results and publisher configuration. [Release gates](../../docs/RELEASE_GATES.md) |

At the listing review snapshot (`d419d61`), the [wallpaper study manifest](../../assets/wallpapers/manifest.json) described a 365-subject plan omitting leap-day No. 060. It recorded 35 light/dark study pairs with both files marked `verified`. That is a study-file status. The [production content manifest](../../content/manifest.json) independently records 366 catalogue entries, zero approved Edition folds, zero approved Prelude folds and three reference IDs. The AI studies are outside the listing asset sources.

## Current engineering evidence

The cutout batch now covers 365 available Edition pairs and 31 separate Prelude
exports. No. 060 remains missing. A clean checkout independently passed
1,051,200 candidate clock checks and reproduced the content findings on 43
Edition folds. Artwork approval, production clock proof, physical-device
evidence and paid storefront verification remain open.
[Independent verification](../../docs/evidence/cutout-independent-verification.md)

## Launch copy and graphics

| Copy or asset | Evidence now | Release check |
| --- | --- | --- |
| “Orihon” and “A year, folded.” | Canonical brand brief and actual preview text. | [ ] Publisher confirms the name for release, resolves the open naming/clearance gate and checks the displayed app identity. |
| “Origami Wallpapers”, “Set a folded-paper wallpaper” and “your Android home screen” | Preview has folded-paper composition studies and a wallpaper action. | [ ] On the signed Play build, inspect a packaged set of rights-cleared, approved origami wallpapers. Apply approved art through the normal app-to-launcher flow on supported phones using the [device workbook](../../docs/DEVICE_TESTS.md). |
| Creases, texture and soft shadows | The preview renderer displays paper facets and shadows. | [ ] Review these visual details on the signed build's actual artwork and home screen. This copy makes no claim about the physical fabrication or foldability of a design. |
| Icon and feature graphic | Icon re-exported from the canonical first-fold brand asset in [handoff §2.5](../../CODEX_HANDOFF.md#25-marks-must). It retains the folded sheet and sumi field. The feature graphic uses the app’s bundled Fraunces Light and Instrument Sans, repo palette and a decorative concertina based on the wordmark brief. | [ ] Confirm brand permission and visual consistency with the signed build. The graphic is a brand illustration of folded pages. It contains no wallpaper subjects or interface. |

## Future copy and its proof

The [original Edition copy](../../docs/STORE_LISTING.md#future-edition-copy) belongs here for later review. Import a line only if the feature is part of the approved release scope and its matching evidence is recorded against the final signed artifact and supported markets/devices.

| Claim or line to consider | Evidence required |
| --- | --- |
| “A new origami wallpaper every day” or “a page-a-day almanac” | Approved Prelude and Edition assets, calendar continuity and correct shared/hemisphere mapping over the advertised period plus supported-phone tests. Verify automatic rotation with installed content. The release content check requires the Prelude and a forward 90-day buffer covering both hemispheres. |
| “The page turns automatically at midnight” | Successful overnight, reboot, time-zone and DST tests on supported devices with the installed app. |
| “365 pairs,” “366 folds” or complete-year availability | An approved manifest and actual artifact/delivery audit for the exact count, both variants, the Leap Fold and availability at install versus later delivery. Resolve 365 study entries versus the 366-subject canon before counting. |
| “A live clock behind the paper” | Matching production clock report for the actual asset/font/source hashes and observed apply, visibility and legibility across supported devices. Any lock-screen claim also requires manufacturer-specific support and duplicate-clock checks. |
| “Light and dark,” Year Book, sharing, Shuffle and archive | Approved paired assets and both modes observed on the signed build. Exercise the applicable history, share and archive flows, populate genuine test history, verify Shuffle and access to available past pages. |
| “Works offline” | Airplane-mode acceptance from installation complete, including application, date changes, reboot and missing-content behavior. Scope the wording to installed content and verified operations. |
| Paid download, local prices and reinstall | Publisher paid-app setup with matching regional Play displays, real storefront purchase before install, same-account reinstall and refund evidence. [Paid-download acceptance](../../docs/PLAY_PAID_DOWNLOAD.md) |
| “No ads,” “no account,” “no subscription” or a privacy promise | Final package, dependency and permission audit, runtime flow and corresponding publisher product and Data safety declarations. |
| Battery or redraw claims | Run the repeated 24-hour comparison on identified physical devices. Retain the exact build, conditions, results, uncertainty and supporting traces. |

## Final review

- [x] All three English fields and both alternatives fit Google Play limits. Brand and tagline retained. No keyword lists, testimonials, rankings, promotion, prices, offline or cadence promises in launch copy. [Metadata and limits](https://support.google.com/googleplay/android-developer/answer/9898842)
- [x] Icon and feature graphic checked for dimensions, PNG modes, sRGB profiles, visual clarity and provenance. The icon is full-square for Play masking. The feature graphic is opaque with a centred composition. No platform badges or release artwork were used. [Icon specifications](https://developer.android.com/distribute/google-play/resources/icon-design-specifications) · [Preview asset requirements](https://support.google.com/googleplay/android-developer/answer/9866151)
- [ ] Final signed AAB, content, clock, localization and device gates pass. Confirm the production bundle offers adequate real content and usable wallpaper functionality. [Functionality policy](https://support.google.com/googleplay/android-developer/answer/9898783)
- [ ] Every public screenshot represents its evidence-backed release flow and shows approved content. Check at least the two core shots and add optional shots only when their features are confirmed.
- [ ] Publisher verifies support details, live privacy-policy URL, Data safety, content rating, target audience, account requirements and applicable policy. Obtain explicit approval before Play Console submission.

### Verified files

The brand export check decoded both PNGs, inspected their embedded sRGB profiles and compared the icon pixels with the canonical raster. The content regression suite passed 21 tests after the listing update. All three engineering captures were checked against their original ADB output and visually inspected. Retain the following hashes with the handoff.

| File | Bytes | SHA-256 |
| --- | ---: | --- |
| `en-IN/icon.png` | 98,583 | `108345a61443062b85d5ca10b5bb6632c1c27bd8b81ce5269fd88a2d7eb60771` |
| `en-IN/feature-graphic.png` | 61,201 | `d31f3c2d162277bc39009bfbf23b856653df6740e27e0087f613c5995571702b` |
| `preview-evidence/debug-today.png` | 321,083 | `16475710af697b38eb45a8d721ca60a8a79aeb2ac783709816ac99958c1b9fed` |
| `preview-evidence/debug-system-preview.png` | 312,194 | `bfb2b48fed70383eec8c54acd0a2727ed9b2d7eeb34a282928aa252068739740` |
| `preview-evidence/debug-home.png` | 357,505 | `4d3eafbcb3a097ce666c30b8d48f28a86de3644e1c532f876dd70df8fc817073` |
