# Art production brief: AI studies to cutout subjects

**Decision, 3 December 2026.** Final subject art may come from the AI wallpaper
studies in `assets/wallpapers/originals/`, cut out into transparent layers. This
amends the "no AI for final artwork" line in CODEX_HANDOFF.md §4.2. Everything
else in §4 still applies: the runtime contract, the art direction, the IP rule and
the approval gates. Nothing in this brief approves any image. Every fold still
needs a named reviewer, a review date and cleared rights before it can ship.

## Why the studies need work

The app composes each frame at runtime: paper background, then the clock, then a
shadow generated from the subject's alpha, then the subject on top. That layering
is what puts the clock *behind* the paper. The studies are flat RGB pictures, so
each one needs four things before the app can use it:

1. **A cutout.** The subject must sit on a transparent canvas.
2. **No baked shadow.** Each study has its own cast shadow on the backdrop. The app
   draws its own, so the baked one must go, or every fold shows two.
3. **Two separate studies per fold.** The light study (887 × 1774) and the dark
   study (841 × 1870) are two different renders, with their own subject shape and
   their own coloured backdrop, not one design recoloured. Each is cut out on its
   own. **Amended 3 December 2026:** the owner prefers the studies' own backdrops to
   flat white and black, so each variant also keeps its backdrop (see Backdrops).
4. **Metadata and approval.** Each fold needs a `meta.json` with anchors, occlusion
   bounds, provenance, rights and a recorded review.

## Inputs

| Input | Use |
|---|---|
| `assets/wallpapers/originals/light/NNN-*.png` | Art source for the light variant; 365 subjects |
| `assets/wallpapers/originals/dark/NNN-*.png` | Art source for the dark variant; 365 subjects |
| `assets/wallpapers/manifest.json` | Source hashes and dimensions |
| `catalogue/orihon_almanac_2028.csv` | Canonical names, papers, poses |
| Fold **060, Red-eyed Tree Frog** (29 Feb) | **No study exists.** It falls inside the January launch window, so the owner must generate one in the same style before launch |

Never modify the originals. All outputs are generated, reproducible and recorded
against the source hash.

## Output contract

Each candidate uses the runtime asset contract. The offline tool writes to the
ignored build tree. Approved assets are staged separately for release.

```
build/cutout-candidates/folds/2028/NNN/
  subject_light.webp   lossless, RGBA, 1440 px high, cut out of the light study
  subject_dark.webp    lossless, RGBA, 1440 px high, cut out of the dark study
  backdrop_light.webp  lossless, RGB, smooth reconstructed backdrop (see Backdrops)
  backdrop_dark.webp   lossless, RGB, smooth reconstructed backdrop
  meta.json            schema_version 1, same fields as the Gate 0 folds, plus
                       per-variant occlusion_mask_bbox and a `backdrop` record
```

The validator and clock sweep check each variant against its own mask. The
current contract uses one shared `anchor` per fold. All 365 staged pairs passed
the native sweep with shared anchors. [Content production](CONTENT.md)

- **Canvas.** Square 1440 × 1440. Crop to the alpha bounding box, then fit the
  subject within 94% of the canvas, centred, aspect preserved. This matches the
  Gate 0 packaging. The canvas must include fully transparent pixels.
- **Resampling.** Use Lanczos only. **Generative or AI upscaling is not allowed**
  because it invents detail that differs from the reviewed source. Record the scale
  factor in `canvas_normalization`. Flag any fold scaled by more than 2.0× for a
  close sharpness review.
- **Dark variant.** Cut it out of the dark study with the same tool and settings.
  **Do not derive it from the light cutout** (that was the earlier plan; it would
  discard the dark studies' look). The 14% value rule in §4.1 does not apply to
  studies.
- **Encoding.** Lossless WebP. Optional encryption follows `assetpacks/README.md`.

## Pipeline

`tools/content/cutout_studies.py` is deterministic, resumable and runs fully
offline. **Art must never be uploaded to a third-party service.**

1. **Matte.** Use a local segmentation or matting model, for example a BiRefNet-class
   background-removal model. Record the model name, version, weights SHA-256 and
   licence in the run log and in each `meta.json`. The model licence must permit
   commercial use of outputs.
2. **Remove the shadow.** The alpha may contain paper only. Cast and contact shadow
   pixels on the backdrop must become fully transparent. Soft alpha is allowed only
   at real paper edges, for anti-aliasing.
3. **Decontaminate edges.** Remove that variant's own backdrop colour from
   semi-transparent edge pixels, so there is no halo when the subject sits on its
   backdrop, and none on the opposite theme's backdrop.
4. **Keep fine parts.** Legs, antennae, beaks, stems and wing tips must survive. If
   the model drops them, use a recorded manual mask correction (a stored mask file,
   applied by the tool), never an ad-hoc edit.
5. **Normalise** each variant to the canvas and **encode**, as above.
6. **Reconstruct the backdrop** for each variant, as described under Backdrops.
7. **Write metadata.**
   - `anchor.clock` defaults to `{x: 0.5, y: 0.36, scale: 0.88}` and `anchor.quiet`
     to `{x: 0.5, y: 0.42, scale: 0.88}`. Scale must be 0.55–1.0 and quiet y ≥ 0.30.
     Adjust per fold only to satisfy the clock sweep.
   - Compute `occlusion_mask_bbox` from the alpha.
   - Fill `paper`, `pose` and `family` from the catalogue.
   - Set `art_status: "candidate"`, `release_approved: false` and an empty
     `approval`. **The tool never writes an approval.**
8. **Produce review sheets.** For each batch, render contact sheets of every fold
   in both variants on its own backdrop, with the runtime shadow and a sample inline
   clock (`09:11`), plus 200% edge crops.

## Backdrops

The cutout route uses each study's own backdrop. The light studies sit on pale
tinted paper and the dark studies on deep coloured paper. Folds without a plate
use the flat kozo or sumi fallback.

- **Clean plate.** The study's backdrop has the subject and its shadow in it, and
  the runtime anchors can move the subject, so the backdrop must be rebuilt without
  them. Mask out the subject and shadow, fit a smooth low-order 2-D gradient per
  colour channel to the remaining backdrop pixels (this keeps the colour and the
  light falloff), and render it with no subject. This must be deterministic. **No
  generative inpainting.**
- **Size.** The current contract uses 270 × 600 lossless WebP plates with
  bilinear filtering at runtime. The renderer applies **one shared grain texture**.
  Edition plates have a measured median of 7,390 bytes. Record any proposed
  resolution change for review against the asset contract.
- **Cover fit.** The plate fills the screen. Crop the sides, never stretch.
- **Fallback.** When a fold has no plate (reference and Gate 0 folds), keep flat
  kozo or sumi.
- **Clock colour.** The renderer's Auto colour chooses ink or bone from the plate
  luminance under the clock. The validator checks that each variant's plate and the
  default clock colour reach at least 4.5:1 across the clock zone. Record the colour
  pair in `meta.json`.
- **`meta.json` record.** Add `backdrop` with the plate hashes, the fit method, the
  mean and edge colours, and the contrast ratio.

## Automated checks (fail the batch)

- Output passes `validate_content.py` structure checks: 1440 px high, alpha present,
  transparent pixels present, hashes match. Each variant is checked against its own
  alpha.
- Backdrop plates contain no trace of the subject or its shadow (compare the plate
  against the study outside the mask) and meet the clock contrast check above.
- No opaque pixel touches the canvas edge (a sign of a clipped subject).
- Halo check: semi-transparent edge pixels have no strong backdrop tint.
- Shadow check: no large low-saturation, low-contrast region attached below the
  subject's base, which indicates a leftover cast shadow.
- Fill check: the subject's alpha width is 55–90% of the canvas width (§4.1).
  Flowers with a leaf or pad may reach full width.
- The production clock sweep passes for all 1,440 minutes in both themes.
- Re-running the tool on the same inputs produces byte-identical outputs.

## Human review (per fold)

The reviewer checks each fold in both variants on their own backdrops, and records
**accept** or
**reject with a reason**:

- Reads as folded paper, matching §4.1, not glossy, plastic or low-poly 3D.
- Recognisable species with plausible anatomy: right number of legs, wings and
  petals, and no fused or melted parts.
- Clean edge, with no halo, leftover shadow, missing thin parts or backdrop chunks.
- Lighting looks consistent with the set: key light from the top left.
- Papers match the catalogue's `paper_primary` and `paper_accent`. `shu` is never
  a paper.
- Not a recognisable design by a named origami artist (§4.2 IP rule).

Only after acceptance does a human set `art_status: "approved"`,
`release_approved: true`, `approval.reviewer`, `approval.reviewed_on` and
`provenance.rights_status: "cleared"`. A rejected fold goes back to the owner for
regeneration. Codex does not regenerate images.

## Gate 0 pilot

The ten pilot studies stress the pipeline. Gate 0 sign-off is required before
promotion to production. The Blender manifest remains the existing Gate 0 record.

| No. | Subject | Stress |
|---|---|---|
| 001 | Red-crowned Crane | White paper on beige, thin legs and beak |
| 003 | Jaguar | Patterned surface, grounded pose |
| 004 | Golden Jewel Beetle | Antennae and legs |
| 005 | Cyclamen | Pale flower, thin stem, leaf |
| 016 | Common Swallowtail | Wing tails and edges |
| 019 | Bottlenose Dolphin | Smooth grey with little texture |
| 029 | Arctic Fox | White subject, fur-like folds |
| 061 | Ocellaris Clownfish | Fins, saturated colour |
| 076 | Common Raven | Black subject; grey-blue light backdrop, rust-red dark backdrop |
| 090 | Waratah | Full-width flower |

All ten fall inside the January 2028 window, so pilot work counts toward launch.

## Launch scope and order

1. Gate 0 pilot (10 folds), then review and approval.
2. The remaining folds for the January 2028 window in both hemispheres: **178**
   distinct subjects, including fold 060 once its study exists.
3. The December 2027 Prelude: 31 pages using Northern December IDs 336–366
   (see owner decision 3).
4. The rest of Edition 2028, delivered in monthly packs while keeping a ≥90-day
   buffer.

## Rights, provenance and wording

- **Provenance in `meta.json`:**
  - `kind`: `"ai_study_cutout"`.
  - `sources.light` and `sources.dark`: each study path and its SHA-256.
  - `generator`: tool, model and version.
  - `generator_terms`: the URL and the date the terms were checked.
  - `cutout_model`: name, version and weights hash.
  - `designer`: the person who directed the generation.
  - `description`: a plain statement that this is an AI-generated image of a paper
    sculpture, cut out, and not a verified foldable model.
- **Rights.** `rights_status` becomes `"cleared"` only after the owner records that
  the generator's terms permit commercial use and that the IP check passed.
  AI-generated images may have limited copyright protection, which makes copies
  harder to stop. That is an accepted business risk, not something to claim away.
- **Wording.** Store and app copy must not claim the art is physically folded or
  foldable. "Origami-style paper art" and "folded-paper look" are fine. Add one
  line to About: "Fold images are digitally generated paper-sculpture art, not
  folding instructions." Check Google Play's current policy on AI-generated content
  at submission time and record the result in the release gates.

## Decisions for the owner

1. **Generator record.** Name the tool and model used for the studies and confirm
   that its terms allow commercial use. Without this, no fold can be cleared.
2. **Fold 060.** Generate the Red-eyed Tree Frog study in the same style.
3. **Prelude.** Reuse the approved cutouts for 336–366 as separately recorded
   Prelude assets (recommended), or commission distinct Prelude art.
4. **Reviewer.** Name who signs off each fold. It may be you.

## Not in this brief

Field notes (355 missing), translations, device and battery tests, Play Console
setup and trademark. These remain open in [Release gates](RELEASE_GATES.md).

## Candidate delivery

The paired pipeline, cover-fit renderer and Inline default are implemented.
The prior light-derived pilot was moved out of production. The engineering run
generated 365 Edition pairs and 31 separate Prelude exports. Content validation
flagged 43 Edition folds, including three dark plates below 4.5:1. The native
clock sweep passed 1,051,200 candidate checks, and visual triage recorded
findings on 247 folds. Fold 060 and production approvals remain open.
[Verification](VERIFICATION.md#edition-candidate-batch) · [Visual triage](evidence/cutout-triage.md)
