# Wallpaper study conversion, 3 December 2026

This measurement covers flattened studies and retains the original sizing
experiment. The later paired cutout and Prelude payload measurements are the
current inputs to pack budgeting. [Candidate payloads](../VERIFICATION.md#edition-candidate-batch)

The local conversion of 730 RGB PNGs used Pillow 13.0.0 and libwebp 1.6.0,
lossless method 6. Every output was decoded and compared byte-for-byte with its
source pixels, at the source dimensions. The [manifest](wallpaper-studies-lossless-manifest.json)
records the hashes, dimensions and sizes. Output is ignored under `build/`; the
originals remain unchanged. These AI studies are flattened, lack subject alpha,
metadata, approval and provenance, and are not production art.

| Measured raw files | Count | PNG bytes | WebP bytes |
|---|---:|---:|---:|
| Available full-year studies | 730 | 1,750,433,665 | 1,151,891,602 |
| January 90-day, both hemispheres | 354 | — | 556,728,146 |
| 31 proposed Prelude subjects, using Edition studies as proxies | 62 | — | 97,597,024 |
| Available January window plus those duplicated Prelude proxies | 416 | — | 654,325,170 |

The 178-subject Edition window lacks No. 060, so only 177 subjects are in the
354-file measurement. Prelude requires separately approved artwork; reusing
those 31 studies is a hypothetical size proxy only. The full-year total also
lacks No. 060, and excludes Prelude and app overhead. These numbers are neither
AAB sizes nor compressed Play download estimates and cannot establish compliance.

Google's [Play size limits](https://support.google.com/googleplay/android-developer/answer/9859372?hl=en),
accessed 3 December 2026: 500 MB base module, 1.5 GB per asset pack and 4 GB
cumulative for modules plus install-time packs, all compressed download size.
Google says bundletool is a similar but not identical estimate to Play Console.
The release content validator rejected the build before an AAB existed; therefore
no `get-size` or representative-device `build-apks` measurement is available.
Approved assets must be measured in an actual gated bundle and Play Console.

For monthly delivery, preserve earlier installed files and add only newly approved
paths in unique install-time packs; remeasure each individual pack and the
cumulative app on each update, including Prelude and app overhead. If actual
sizes exceed a limit, options requiring a publisher decision include splitting
assets across install-time packs where the per-pack limit is the constraint,
reducing the number shipped per update while retaining the 90-day requirement,
or replacing production artwork with smaller independently approved lossless
assets at their original resolution. Lossy encoding is not an option under the
current decision. No option is selected here.
