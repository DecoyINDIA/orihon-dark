# Orihon split plan

Split complete. See the final verification below.

Baseline: `pre-split` at `7a0b62ee29c8a02d18aeab9317eb5aa13440d3bf`.

## Tracked variant files at pre-split

| Folder | Light | Dark |
| --- | ---: | ---: |
| assets/wallpapers/originals (PNG) | 365 | 365 |
| content/gate0/folds/2028 (WebP) | 10 | 10 |
| content/reference/folds/2028 (WebP) | 3 | 3 |
| content/cutout-review/legacy/folds/2028 (WebP) | 10 | 10 |
| design/reference/assets (SVG) | 5 | 5 |
| app/src/main/res/font (TTF) | 1 | 0 |

The Fraunces Light filename refers to font weight. Preserve the font bytes and
face in Yoru under a filename that passes the opposite-variant inventory check.
Design references include variant-specific wallpaper, home proofs, and wordmarks.
Additional variant consumers include the Gradle production clock gate,
tools/platform/verify_clock_report.py, Prelude and candidate tooling, localization
drafts, and the canonical handoff. Archived reference and clock reports record
the paired baseline and must retain their historical meaning.

## Work items

DESIGN DECISION (apply in both repos)
- Replace the runtime theme with a single build constant: buildConfigField("String", "PAPER_VARIANT", "\"light\"") in orihon, "\"dark\"" in orihon-dark.
- dark() returns PAPER_VARIANT == "dark". Remove PaperTheme, the theme row in Settings, its strings, its saved setting (migrate old saved values safely, never crash on them), and the Evening note.
- The app UI theme (OrihonTheme) follows the same constant. Light app uses the Kozo/Ink scheme, dark app uses the Sumi/Bone scheme.
- Asset check, scene building, thumbnails and share cards require only the app's own variant.
- Content tools (build_content, package_gate0, convert_studies, cutout_studies, validate_content) take a --variant light|dark argument and only produce/validate that variant. Default to the repo's own variant.

SUBTASKS: ORIHON (LIGHT)
L0  Tag current main as pre-split and push the tag. Write SPLIT_PLAN.md: this plan, counts of light/dark files per folder, any extra place where variants appear that is not listed above.
L1  Code: add PAPER_VARIANT="light", remove runtime theme selection as above. Update tests to single-variant (light). Commit.
L2  Tools: add --variant to content tools, default light. Update their python tests. Commit.
L3  Assets: delete assets/wallpapers/originals/dark and every *_dark.webp. Update manifests/meta.json/catalogue entries that list "dark" variants. Keep every light file byte-identical. Commit.
L4  Keep applicationId com.orihon.app, name, icon unchanged. Update README, docs/IMPLEMENTATION.md, docs/RELEASE_GATES.md and screenshots docs to describe a light-only app. Commit.
L5  Full verification from a clean clone. Record results in SPLIT_PLAN.md. Commit.

SUBTASKS: ORIHON-DARK
D0–D2  One verified, dark-only initial commit, as approved by the owner. Export the pre-split tree without Git history, light originals, light WebPs, or build output.
D1  Apply the same code change with PAPER_VARIANT="dark". Tests use the dark variant. Commit.
D2  Tools: --variant default dark. Remove "light" from manifests/meta.json/catalogue variant lists. Commit.
D3  Identity:
    - applicationId = "com.orihon.dark" (debug suffix .debug). Keep namespace com.orihon.app so packages do not need renaming.
    - App name: "Orihon Yoru" in strings and README.
    - Separate signing env var names (ORIHON_DARK_KEYSTORE, ORIHON_DARK_KEYSTORE_PASSWORD, ORIHON_DARK_KEY_ALIAS, ORIHON_DARK_KEY_PASSWORD) and art key env var ORIHON_DARK_ART_KEY.
    - New launcher icon: a single folded form with a lit edge on an ink-dark base. Do not invert the light icon. Adaptive + monochrome layers.
    Commit.
D4  Make the experience distinct from the light app:
    - Different default clock style and default clock position for new installs.
    - Two or three dark-only clock faces: thin, high-contrast, legible on dark backdrops. Keep all existing faces.
    - Do not recolor, rename or regenerate any artwork.
    Commit.
D5  Docs: rewrite README, IMPLEMENTATION.md, RELEASE_GATES.md for the dark app. Add store/listing.md: title (max 30 chars), short description (max 80 chars), full description leading with night and dark backdrops, screenshot shot list. Use real counts only (365 dark originals, fold 060 still missing). Do not reuse the light app's store text. Commit.
D6  CI: update .github/workflows/android.yml for the dark app. Commit.
D7  Full verification from a clean clone. Record results in SPLIT_PLAN.md. Commit.

FINAL CHECKS (record in both SPLIT_PLAN.md files)
- Zero *_dark files in orihon; zero *_light files and no light originals in orihon-dark.
- Different applicationIds, names, icons, default clocks, store text.
- Both debug APKs build and install side by side.
- List anything not done and why. Never claim a result you did not run.

## Final verification · 4 December 2026

### Clean clone builds

Fresh local clones of the pushed app revisions used JDK 17 and Android SDK 37.1.
Gradle ran with its build cache disabled. Core tests, Android unit tests, debug
lint, and APK assembly passed. In each repo the Python content and locale
validators passed, along with 31 content tests and 8 locale tests. The content
suite also passed in an isolated Python 3.12 environment after NumPy was added to
the test requirements to fix the hosted runner failure.

| App | Verified app revision | Core tests | App JVM tests | Reference clock frames |
| --- | --- | ---: | ---: | ---: |
| Orihon | `f8c82a50cc01` | 57 | 18 | 4,320 |
| Orihon Yoru | `d53ae5a9610a` | 57 | 19 | 4,320 |

### Asset isolation

| Checkout | Originals | Files named for the opposite variant | Artwork files matching pre-split blobs |
| --- | ---: | ---: | ---: |
| orihon | 365 light | 0 | 393 |
| orihon-dark | 365 dark | 0 | 393 |

The opposite originals directories are absent. Each debug APK contains three
reference subjects named for its own variant and zero WebPs named for the other.
Fold 060 remains missing from both original-study libraries.

### App identity

| App | Production ID | Debug ID | New-install clock |
| --- | --- | --- | --- |
| Orihon | `com.orihon.app` | `com.orihon.app.debug` | Fraunces Light at 18% |
| Orihon Yoru | `com.orihon.dark` | `com.orihon.dark.debug` | Night Sans at 22% |

APK badging reported different package IDs and labels. The original launcher
foreground and monochrome layers match `pre-split`. Yoru's adaptive and
monochrome layers use the new lit fold. The full store descriptions differ.

### Side-by-side installation

Both clean-clone debug APKs installed in the same fresh Android 16 / API 36
emulator. Both launcher activities started successfully and the package manager
listed both app IDs together.

| App | APK SHA-256 |
| --- | --- |
| Orihon | `3bee3164c758c476052d2161e4a974c8dc8902c7f35c93af267e3fb3f73df67f` |
| Orihon Yoru | `5b18d7bea7ae84bac0a5b4b9d349e944e2bec3a721f431edd57014a927d8baa7` |

### Open release work

The artwork, reviewed locales, publisher signing, Play submission, and physical
device acceptance remain open under each repository's release gates. The saved
pre-split paired evidence is historical. The verification above covers the
debug reference artwork shipped in these APKs.

### Yoru clock reset follow-up

D8 makes the reset action use the same defaults as a new Yoru install. On the
API 36 emulator, selecting Night Condensed saved that face and resetting
restored Night Sans at 22%. The verification clone rebuilt the updated app from
clean Gradle outputs with the build cache disabled. All Gradle and Python checks
passed. The replacement Yoru APK installed and launched alongside Orihon.

Updated Yoru debug APK SHA-256:
`7a4538860c360e377b26464950dea993829e5b857963e889530da074539d66cf`.
