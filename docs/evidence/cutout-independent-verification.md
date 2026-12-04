# Independent cutout verification

Verifier F used a clean, detached checkout of integration commit
`0a679ec91c4225f268e92c6097bcd59f57f3930c`. The candidate assets were read
from the ignored local staging tree. The verifier used JDK 17 and the pinned
local Python packages.

## Test results

| Check | Independent result |
| --- | --- |
| Python content and locale suites | 31 content tests and 8 locale tests passed. |
| Reference and candidate content | References passed. All 365 candidates were checked. 322 passed and 43 had 63 findings. The candidate report matched the integration evidence. |
| Core and app JVM tests | All 57 core and 18 app tests passed. The reference native sweep covered 8,640 checks. |
| Edition native candidate sweep | All 1,051,200 per-minute checks passed across 365 folds at 1080 × 2400. All 365 ordered paths and all 1,825 asset and metadata hashes matched the integrated proof. |
| Android lint and assembly | Debug APK and instrumentation APK assembled. Lint reported 0 errors and 42 warnings. |
| Android instrumentation | All 16 tests passed on the available API 36 emulator in 66.295 seconds. A separate debug ID preserved the installed preview. |
| Release checks | All three returned exit 1. The content gate requires 178 forward Edition subjects plus approved Prelude content. Clock proof for a production pack and native locale reviews are missing. |

Twelve of the 13 source digests in the earlier clock proof match the detached
checkout byte-for-byte. Git normalized `Clock.kt` to LF for the commit and
the detached Windows checkout uses CRLF. Its digest matches after normalizing
the checkout line endings.

The fresh candidate clock proof is in
`build/cutout-f-verifier/build/reports/clock/candidate-clock.json` with SHA-256
`bc79021e00f21cafd1aff52b33785b45db789f83db185e69634cdaab14f2c5f0`.
The verifier's checkout remained clean after the checks.

## Visual sample

The verifier selected 20 folds using random seed `67991` before consulting
the batch triage. They opened both studies and the matching native 09:11
compositions, then examined the 200% source and cutout edge sheets.
All 40 sampled source PNGs matched their recorded variant SHA-256s.

| Fold | Independent observation |
| --- | --- |
| 022 | No material cutout loss in the sampled edges. |
| 032 | Faint rim around the light tail tip. |
| 037 | Modest ragging around the dark foot and tail. |
| 038 | Lower dark leaf tip becomes ragged. |
| 103 | Faint fringe under the light subject and a narrow silhouette. |
| 114 | Broken antennae in both variants, especially dark. Blue-grey tint remains around a light foot. |
| 118 | Faint residue around the light root edge. |
| 125 | Slight wing-tip softening. Main silhouette retained. |
| 132 | Both variants lose fine whiskers. Several dark whiskers break into dashes. |
| 163 | Forked feet soften slightly. Main legs and antennae remain visible. |
| 180 | Both cutouts retain a eucalyptus branch and leaves. |
| 196 | Fine tentacles thin or break. The source has a translucent, glass-like finish. |
| 203 | The dark cutout retains foliage. The light hoof has a faint contact rim. |
| 260 | The dark cutout retains the log. The light study's carapace appears glossy. |
| 275 | Slight stepping at crest and toe edges at 200%. Fine shapes largely retained. |
| 323 | The light cutout removes the branch, leaving toes curled. Dark wing shape retained. |
| 327 | The light cutout retains a rock with a partially erased facet. Dark wing tips soften slightly. |
| 339 | Narrow black rim under light toes. The light study has a leather-like surface. |
| 348 | The light cheetah loses whiskers. Some dark paw and tail tips soften. |
| 363 | Slight roughness under the dark subject and a fringe around light toes. |

Art and rights approvals remain open.
