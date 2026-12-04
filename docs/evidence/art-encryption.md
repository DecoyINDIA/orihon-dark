# Art-encryption host verification, 3 December 2026

This record covers the reference decoding benchmark. The paired cutout route
adds backdrop plates alongside encrypted-or-plain subject files. The later
clean-checkout app suite includes the authenticated art checks.
[Current verification](cutout-independent-verification.md)

On Windows with an Intel Core Ultra 7 255H and JDK 17, the Robolectric API 35
native Android/Skia test decoded the 53,408-byte reference light WebP. It warmed
up ten times, then alternated 30 plain and 30 encrypted runs. Median elapsed time
from opening the in-memory bytes through `BitmapFactory.decodeStream` was
**17.775 ms plain** and **18.379 ms encrypted** (0.604 ms difference). This is
one host sample, not a device, startup, frame-time or battery measurement. It
does not establish the clock performance or battery budget on a phone.

Round-trip, authentication failure on tampering, missing-key rejection and
plain-image loading passed. A temporary reference fixture was staged with a
random external test key: JDK AES-GCM authenticated the staged bytes back to
the source, a second staging produced different ciphertext, and default staging
restored plaintext. The fixture was removed. With encryption enabled and no
key, Gradle rejected configuration. With a key, debug BuildConfig generation
succeeded without logging it; the release bundle remained blocked at the content
gate. No production AAB or device installation was tested.

The complete app unit suite passed 16 tests, including the 8,640-frame reference
clock sweep; 56 core tests passed from Gradle's cache. The sweep uses unapproved
reference images and does not constitute production clock proof.
