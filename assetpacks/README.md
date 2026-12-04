# Offline content delivery

`edition2028` is a real Google Play Asset Delivery module. Its delivery mode is
`install-time`. Gradle stages only `content/production` into the pack; design
references stay in the debug APK. The generated staging directory is ignored.

The Play build is `./gradlew :app:bundleRelease`. Its content gate requires the
Prelude and at least 90 future days in both hemispheres, including approval,
fact sources and rights metadata. That gate currently fails deliberately: the
supplied references and Gate 0 candidates are not approved production art.

Before packaging approved art, run the native font/alpha preflight:

```sh
./gradlew :app:testDebugUnitTest -Porihon.validateProductionArt=true
./gradlew :app:bundleRelease
```

The property replaces preview art in the test APK with production art. The test
discovers every packaged Edition and Prelude fold and renders all 1,440 minute values in
both themes at 1080 × 2400. It writes a production coverage report with asset,
font and renderer hashes. Release packaging rejects missing, incomplete or stale
proof. A normal debug test writes reference-only proof for three supplied folds;
that proof can never unlock production packaging. These host renders do not
replace the physical-device, lock-screen or battery gates. Native-review and
packaging checks for the required launch locales also block a release build.

The engineering sweep covered all 365 available paired Edition candidates.
The ignored Edition and Prelude trees are review inputs. In the study cutout
contract, each variant brings its own subject and plate, and a single grain
texture ships with the app. The available launch images and grain total
358,833,075 raw bytes. Pack overhead and Play download size need an approved
bundle measurement. [Content contract](../docs/CONTENT.md#study-cutout-contract) ·
[Payload measurements](../docs/VERIFICATION.md#edition-candidate-batch)

Install-time packs are ready when installation completes. The existing renderer
and catalogue reader access `folds/2028/NNN/...` through `Context.assets`; no
asset-download SDK, account or runtime network request is needed. Test the final
bundle using Play internal testing or `bundletool` installed APK sets. A release
base APK on its own is not a complete installation when it uses asset packs.
The debug APK is self-contained and holds the three labelled design references.

## Monthly updates

Keep installed packs and their file paths stable. For a monthly addition, create
another `com.android.asset-pack` module with a unique name, configure install-time
delivery, and stage only newly approved fold paths. Add that module to
`settings.gradle.kts` and `app.android.assetPacks`. Never duplicate a relative asset
path across packs. Move the release-window start using
`-Porihon.releaseWindowStart=YYYY-MM-DD`; the 90-day requirement stays fixed.

All packs installed with the update remain available offline. Users who skip
updates retain their last available page and receive the in-app update message.

AGP declares asset-pack modules at application scope, so bundle variants also see
the modules. Normal preview development uses `assembleDebug`, with its reference
content in the base APK. Public publishing uses only the gated release AAB.

Source: [Android install-time asset-delivery integration](https://developer.android.com/guide/playcore/asset-delivery/integrate-java).

## Study conversion (not production artwork)

`python tools/content/convert_studies.py --workers 8` converts the untouched
`assets/wallpapers/originals/{light,dark}` PNGs to lossless WebP in
`build/wallpaper-studies/`. Pillow with WebP support is required. The manifest
at `build/wallpaper-studies-manifest.json` records source and output hashes,
byte counts, dimensions and encoder versions. Each file is decoded and compared
pixel-for-pixel, including on resume. `complete` is true only after the entire
run succeeds. Method 6 is used; no lossy fallback, metadata, resizing, alpha
fabrication, or production staging is performed. Keep the output out of Git.

The flattened lossless conversions are kept as size evidence. The separate
[study cutout workflow](../docs/CONTENT.md#ai-study-cutout-workflow) produces
subjects, plates and metadata for review. Approved production assets must pass
the validators and production clock sweep before staging.


## Optional encryption

Supply `ORIHON_DARK_ART_KEY` through a protected environment as 64 hex characters
for a random 256-bit key, then run `./gradlew :app:bundleRelease
-Porihon.encryptArt=true`. PowerShell users should quote the `-P` argument.
Without the property, files remain plain. Encryption is casual-extraction
deterrence, not DRM: the key ships in the app. See the
[release gates](../docs/RELEASE_GATES.md#optional-art-encryption) for key
handling, measurement and remaining device verification.
