# Orihon content production

## Current state

The canonical Edition 2028 contains 366 catalogue subjects. The input package's
three SVG subjects are reference compositions. They are not approved production
art. The build extracts their subject polygons into transparent runtime layers;
it does not extract or bake in the clock, background, labels or cast shadow.

Eleven English field notes have a recorded primary institutional or research
source in `content/editorial_notes.json`. The remaining notes are empty and
excluded from user-facing factual copy. The original input catalogue is kept
unchanged in `catalogue/`. `content/catalogue.json` is the generated runtime
catalogue and records editorial and art status separately.

Ten original Blender paper-sculpture study exports are included for Gate 0 review.
Their generator creates real mesh facets, paper thickness, a locked light rig and
transparent renders. They are **candidates**, not approvals. Their construction has not been
verified as a physically foldable single-sheet model. An artist must assess that
claim, recognizability, anatomy, visual consistency and rights before they can
replace the design references or enter a production pack. No image-generation
model was used for these studies.

**Release readiness remains false.** A developer cannot make it true by changing
the top-level manifest: the release validator inspects each required asset,
metadata record, source, provenance and approval.

## AI study cutout workflow

The first ten cutout experiments used only the light study and derived a dark
variant. Those historical candidates live under
`content/cutout-review/legacy/folds/2028/`. The original studies are unchanged.
`tools/content/cutout_studies.py` runs the pinned BiRefNet ONNX model
locally and checks its weight hash before inference. Install the pinned Python
packages from `tools/content/requirements-cutout.txt`; place the exact weights in
`build/birefnet/model.onnx` (the ignored build directory). The model revision,
SHA-256 and model-card licence declaration are recorded in every candidate and in
the run log. The first pilot's measurements remain in
`content/cutout-review/run-log.json`.

If the cache is missing, download only the pinned
[BiRefNet ONNX weights](https://huggingface.co/onnx-community/BiRefNet-ONNX/resolve/534d3c82d3bb8b2f0867db6dfbc3a525b8e42f67/onnx/model.onnx)
before starting. The tool verifies the hash on every invocation. No study is sent
to the model publisher or any inference service.

```sh
python tools/content/cutout_studies.py pilot --threads 3 --clock-anchor-overrides docs/evidence/paired-pilot-anchors.json
python -m unittest discover -s tools/content -p 'test_cutout_studies.py'
```

The CLI also accepts explicit IDs, inclusive ranges such as `336-366`, and
`all` for the 365 available pairs. Use disjoint ranges and a unique `--run-log`
for each worker. Reruns verify source and output hashes and reuse verified work
with matching inputs, settings and code. A flagged fold makes the command return
nonzero after writing the other results. A stored replacement matte can be
supplied as `--corrections <directory>` with a grayscale
`NNN_light.png` or `NNN_dark.png` at source resolution.

On a host with limited memory, `--low-memory` releases ONNX CPU buffers between
operators. Retain the same provider, thread count and memory option when resuming
a range. The run log records these settings and each variant's output bytes.

After inference, `tools/content/fit_cutout_anchors.py` proposes shared clock
anchors from samples of both mattes. Its `--stage` option copies the verified
WebPs byte-for-byte into a separate ignored build directory and records the
input metadata hash for each changed anchor. Run the native sweep against the
staged tree to check all minutes. Use the `--keep` map to retain proven anchors.
The proof stays scoped to candidates.

```sh
python tools/content/fit_cutout_anchors.py build/cutout-candidates/folds/2028 --output build/cutout-anchors.json --stage build/cutout-verified/folds/2028 --keep docs/evidence/paired-pilot-anchors.json
./gradlew :app:testDebugUnitTest --tests 'com.orihon.app.platform.WallpaperRendererTest.everyMinuteAcrossAllPackagedFoldsAndBothThemesPreservesDigitBudget' -Porihon.candidateArtDir=build/cutout-verified
```

The tool refuses to overwrite reviewed content. Its threshold and background
unmixing are heuristics. Review full-resolution assets and 200%
edge crops on both backgrounds. Record any manual mask correction separately;
none was made in this pilot. The cutout model's licence does not clear the
unknown source generator, design IP or artwork for release. No pilot candidate
has been approved, and the original Blender Gate 0 manifest remains unchanged.

The measured Edition batch has 365 study pairs and one missing study (060).
The local proof and review inputs are in `build/cutout-verified/folds/2028/`.
See the [payload manifest](evidence/cutout-edition-manifest.json) and
[visual triage](evidence/cutout-triage.md) for per-fold hashes and issues.

In the first pilot, the structure check passed for all ten. The fill-width check failed for 004,
005, 016 and 061; these candidates have not been adjusted. The native clock
sweep reached its final depth assertion after all 28,800 frames, then failed
because 061 never overlapped the clock in either theme. Every candidate lacks a
recorded designer, and nine also lack a sourced field note. The run record lists
the failures and checks not performed; no image is ready for release.

## Files and runtime contract

| Path | Purpose |
| --- | --- |
| `catalogue/orihon_almanac_2028.*` | Original canonical date and subject mapping |
| `content/catalogue.json` | Generated catalogue, normalized `MM-DD` keys and vetted notes |
| `content/editorial_notes.json` | Source title, URL, publisher, review date and note per checked subject |
| `content/reference/folds/2028/NNN/` | Three debug reference layers and metadata |
| `content/gate0/folds/2028/NNN/` | Ten unapproved Blender candidate layers and metadata |
| `content/gate0/renders/NNN/` | Regenerated local PNG, inspectable Blender scene and construction record; omitted from Git |
| `content/gate0/contact-sheet.jpg` | Labelled candidate review sheet; never a store screenshot |
| `build/cutout-candidates/folds/2028/NNN/` | Ignored AI study cutout output for engineering review |
| `content/production/folds/2028/NNN/` | Release inputs, subject to validation for each shipped fold |
| `content/cutout-review/` | Candidate review sheets, edge crops and run record |
| `content/production/prelude-2027/` | Unapproved global December schedule |
| `build/prelude-candidates/prelude-2027/` | 31 separately exported, unapproved December candidate pairs |

### Study cutout contract

Every schema-version 1 study cutout has the following files.

| File | Encoding and content |
| --- | --- |
| `subject_light.webp`, `subject_dark.webp` | Lossless RGBA WebP on a 1440 × 1440 canvas. Each cutout uses its own study. Crop to alpha, fit inside 94% of the canvas with Lanczos, centre it and retain transparent padding. The two alphas may differ. |
| `backdrop_light.webp`, `backdrop_dark.webp` | Lossless RGB WebP, 270 × 600, fitted in normalized study coordinates. Fit a smooth quadratic RGB surface to background samples after excluding the subject and cast shadow. No generative inpainting. |
| `meta.json` | Existing catalogue identity, editorial, anchor and release fields plus the variant records below. |

- `variants.light` and `variants.dark` retain `sha256`, `bytes` and `size`.
  `occlusion_mask_bbox` maps `light` and `dark` to normalized
  `[left, top, right, bottom]` arrays from the corresponding nonzero alpha
  bounding box, with exclusive right and bottom and six decimal places.
- `canvas_normalization.light` and `canvas_normalization.dark` record `scale`,
  `fit` and `source_bbox` (exclusive right and bottom in original study pixels).
  Flag any variant enlarged by more than 2.0×.
- `backdrop.light` and `backdrop.dark` each contain `sha256`, `bytes`, `size`,
  `fit_method` (`quadratic_rgb`), `mean_rgb` and `edge_rgb` (rounded RGB
  means over the full plate and its one-pixel perimeter), `clock_rgb` (ink
  `[42,38,34]` or bone `[232,225,212]`), and `clock_contrast_ratio`.
  Use WCAG relative luminance. Across all columns and rows in the upper 55%
  of the plate, take the minimum contrast for each clock colour and choose
  the larger minimum (ink on a tie). The measured ratio must reach 4.5:1.
- `provenance.sources.light` and `provenance.sources.dark` each contain
  `path` (repository-relative) and `sha256`. Record the pinned BiRefNet ONNX
  revision `534d3c82d3bb8b2f0867db6dfbc3a525b8e42f67`, weights SHA-256
  `58f621f00f5d756097615970a88a791584600dcf7c45b18a0a6267535a1ebd3c`,
  and the model-card licence declaration in `provenance.cutout_model` and
  the run log. Inference and processing are offline.
- Generated art is recorded as `art_status: "candidate"` and
  `release_approved: false`. Leave approval empty and generator terms,
  designer and rights pending wherever evidence is missing.

The renderer cover-fits the selected plate and adds one shared grain texture.
Without a plate it uses flat kozo or sumi. The selected subject's alpha drives
the runtime shadow and clock depth. Existing reference and Blender folds retain
their shared bounding box and have no plate. The wallpaper caches the background
and grain with its artwork layers across clock ticks.

`anchor.clock` and `anchor.quiet` each contain `{x, y, scale}`. `x` is the
horizontal centre divided by screen width. `y` is the **top of the subject
canvas**, divided by screen height. `scale` is subject canvas width divided by
screen width. Preserve the image aspect ratio. The normalized
`occlusion_mask_bbox` is a coarse bounding box. Clock legibility uses the
actual alpha mask of the selected variant.

The Morpho's generated paper list includes `kuro` for its black body, matching the
supplied artwork. The original catalogue omits that accent; the generated record
documents this permitted art-direction override. UI vermilion `shu` is never an
art material.

## Rebuild and verify

Python requires Pillow. Tests use the standard library.

```sh
python -m pip install -r tools/content/requirements.txt
python tools/content/build_content.py
python tools/content/validate_content.py
python -m unittest discover -s tools/content -p 'test_*.py'
```

Rebuild the Blender studies with Blender 4.3 or newer and CPU Cycles:

```sh
blender --background --python tools/content/render_gate0.py -- --output content/gate0
python tools/content/package_gate0.py
```

The large intermediate PNG and `.blend` files are reproducible and excluded from
Git. A clean checkout contains the 20 runtime WebPs, metadata, manifest and review
contact sheet; the tests do not require Blender or those intermediate files.
The render command above recreates the inspectable scenes locally.

The scene uses a fixed orthographic camera, one area key above/left, diffuse paper,
subtle procedural grain, flat-shaded facets and physical paper thickness. Blender
exports only the transparent subject. `package_gate0.py` preserves alpha while
lowering the dark variant's RGB values by 14%, as specified in the brief. It
writes hashes, byte sizes and construction provenance. It never writes an art
approval. Hardware/Blender-version differences can produce minor render noise;
the checked-in exports are the preview baseline.

## Approval workflow

1. Review the ten Gate 0 candidates individually and together. Reject weak
   silhouettes or pieces that read as generic low-poly solids rather than paper.
2. Verify the origami/foldability claim and rights. If the model is a multi-sheet
   paper sculpture, either revise it to meet the brand brief or obtain an explicit
   product decision before release. A recognizable animal silhouette alone is
   insufficient evidence.
3. For accepted art, record a real reviewer and ISO review date in `approval`, set
   `art_status` to `approved`, `release_approved` to `true` and
   `provenance.rights_status` to `cleared`. Include the rights basis and the model
   source/licence or original-design declaration. These fields record an actual
   review, not an instruction to self-approve.
4. Add the fold number to `content/gate0/manifest.json`'s `approved` list only after
   the corresponding assets and metadata pass. Ten distinct approved folders are
   required.
5. Copy approved runtime folders to `content/production/folds/2028/`. Do not copy
   reference or candidate folders merely to fill a date slot.
6. Add and source-check the field note; keep it under 120 characters. Use a native
   editor for launch translations. Store each translation's source language,
   translator and review status; untranslated strings fall back to English.
7. Run the rolling release gate and the Android depth tests. Both must pass.

## Rolling buffer and the two hemispheres

```sh
python tools/content/validate_content.py --release \
  --from-date 2028-01-01 --days 90 --report content/release-report.json
```

That command **currently fails, intentionally**. It gives each missing content
item and gate in the JSON report.

A 90-day buffer must cover both hemisphere schedules. At 1 January 2028 that
requires **178 distinct subject folders**, because most Southern dates use folds
from the opposite part of the Northern calendar. It is not enough to approve
only Northern folds 001–090. The Prelude adds another 31 dated entries. Production
planning and the app size budget must account for that union.

Every folder shipped in `content/production/folds/` is validated, including folds
outside the 90-day window. Extra unapproved subjects, unregistered Editions and
noncanonical directory names fail the release gate; they cannot be included in
the asset pack merely because the minimum future window is complete.

An Edition's buffer cannot silently cross into a later Edition. Validate and
package the next Edition independently at rollover. The validator rejects use of
Edition 2028 metadata to satisfy 2029 dates.

The Prelude is a **global 31-page gift**: both hemispheres use the same dated
pages from 1–31 December 2027. Seasonal hemisphere mapping begins with Edition
2028 on 1 January. This is an explicit exception to the Edition calendar, not a
fallback to its 2028 runtime assets. The chosen Prelude sequence uses canonical
northern December IDs 336–366; it preserves their names and labels.

`content/production/prelude-2027/manifest.json` has `id: prelude-2027`, `year: 2027`,
`hemisphere_policy: shared`, and a `folds` array with exactly one row per date.
Each row contains `date`, `fold_no`, `fold_id`, `name`, `family`, `field_note` and
`field_note_source`. Its schedule currently has `release_approved: false`.
Missing field notes remain empty. The 31 local Prelude candidate exports have
their own metadata and hashes. Approval is pending for the schedule and artwork.

Actual runtime assets belong in `prelude-2027/NNN/`, with the same subject,
plate and metadata requirements as Edition assets. Their metadata uses `edition:
2027`; all other catalogue identity and editorial fields match the canonical
ledger. Every mapped folder must pass approval, rights, provenance, source,
variant and checksum validation, and every extra shipped folder is rejected.
The release runtime must not enable a Prelude whose manifest is unapproved.

Run `python tools/content/build_prelude.py` to refresh an unapproved schedule after
editorial changes. The generator refuses to overwrite an approved manifest.

Run `python tools/content/build_prelude.py --cutout-candidates build/cutout-verified/folds/2028`
to export the available December cutouts as separate unapproved 2027 candidates.
The ignored `build/prelude-candidates/prelude-2027/` export includes the 2028
metadata hashes and its own file manifest. Its schedule remains outside the
asset pack.

## Field-note corrections and sources

The evidence is stored alongside each note rather than embedded into product UI.

- Crane: the [City of Hiroshima](https://www.city.hiroshima.lg.jp/english/peace/1033408/1009685.html)
  documents paper cranes as wishes for peace. This is identified as a cultural
  tradition, not a biological property of the red-crowned crane.
- Morpho: the [Smithsonian](https://www.si.edu/collections/snapshot/beautiful-blue-morpho)
  distinguishes structural blue from the brown pigment present in the wings.
- Frog: [San Francisco Zoo](https://www.sfzoo.org/animals-exhibits/a-to-z/red-eyed-tree-frog/)
  describes uncertainty over the red eyes' proposed startle function. The note
  uses the well-supported climbing role of its sticky toes instead.
- Lotus: the [1995 primary study](https://bsapubs.onlinelibrary.wiley.com/doi/abs/10.1002/j.1537-2197.1995.tb12673.x)
  reports a germinated seed aged 1,288 ± 271 years. The note says one seed and
  about 1,300 years.
- Tern: [Egevang et al.](https://pubmed.ncbi.nlm.nih.gov/20080662/)
  tracked 11 Arctic terns, with some travelling more than 80,000 km annually.
  This replaces the draft's unsupported animal-wide daylight superlative.

The six additional Gate 0 subjects use Cornell Lab of Ornithology, the U.S.
National Park Service, Smithsonian National Zoo, British Dragonfly Society and
NOAA Fisheries. Full primary-source URLs and the exact short notes are in the
editorial ledger. Source checking is distinct from artwork approval and native
translation review.
