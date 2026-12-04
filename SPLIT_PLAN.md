# Orihon split plan

Next subtask: D4. The initial D0–D2 checkpoint imports only dark artwork and locks the app and tooling to dark.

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