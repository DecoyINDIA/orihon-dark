# Orihon on Google Play

**First launch priority.** Start with English for India. This is the conservative launch package for the first approved production build. The listing files are prepared for handoff. The [release gates](../../docs/RELEASE_GATES.md) still govern submission.

The art pipeline has generated 365 Edition pairs and 31 Prelude exports for
review. The signed build, art approvals, and physical-phone captures are still
pending. [Current evidence](evidence.md#current-engineering-evidence)

| Play field | File | Character count |
| --- | --- | --- |
| App name | [title.txt](en-IN/title.txt) | 26 / 30 |
| Short description | [short-description.txt](en-IN/short-description.txt) | 54 / 80 |
| Full description | [full-description.txt](en-IN/full-description.txt) | 276 / 4,000 |
| App icon | [icon.png](en-IN/icon.png) | 512 × 512, 32-bit sRGB PNG |
| Feature graphic | [feature-graphic.png](en-IN/feature-graphic.png) | 1,024 × 500, 24-bit sRGB PNG |
| Phone screenshots | [Shot list and exact captions](screenshots.md) | Production captures pending |

Copy counts include spaces, punctuation and paragraph breaks, excluding the final newline. The tagline is **A year, folded.** The lowercase wordmark is used in the graphic. Suggested feature graphic alt text is “Orihon wordmark with the line ‘A year, folded.’ beside a cream concertina of paper.”

Choose **App → Personalization**. In **Manage tags**, look for **Wallpaper** first. Add **Live wallpaper** if offered and the supported home live-wallpaper flow is confirmed in the signed build. Use the exact available labels and leave unused slots empty. The public guidance confirms the category fit and a five-tag limit. Console availability for the proposed tags has yet to be checked. [Google Play categories and tags](https://support.google.com/googleplay/android-developer/answer/9859673)

## Use this package

1. Check the [claim and release checklist](evidence.md) on the final signed build. Confirm the artwork and home application flow, then use the English text and brand graphics.
2. Capture and review the production screenshot sequence. Keep the production version and evidence for each capture.
3. Confirm the publisher’s verified support email, public privacy policy, Data safety, rating questionnaire and target audience. Recheck the Play target API and account testing requirements at submission. Use the [paid-download checklist and pricing worksheet](../../docs/PLAY_PAID_DOWNLOAD.md) for storefront configuration and purchase testing.
4. Obtain approval before any Console upload or publishing action. The [two wording alternatives](alternatives.md) and [first experiment](research.md#first-experiment) are available for review.

The [research and measurement plan](research.md) records search results, the intent decision and the localization order. The [earlier Edition copy](../../docs/STORE_LISTING.md) remains future copy with evidence requirements in this package.

powered by solver

## Publisher-owned upload signing

The release build accepts `ORIHON_DARK_KEYSTORE` (absolute or repository-relative
path), `ORIHON_DARK_KEYSTORE_PASSWORD`, `ORIHON_DARK_KEY_ALIAS`, and
`ORIHON_DARK_KEY_PASSWORD` from the build environment. Set all four together; a
partial configuration fails. When unset, Gradle does not configure a release
signing key. Keep the publisher's keystore and credentials outside Git, logs,
and CI artifacts. The content, clock and locale gates still apply. Configure
Play App Signing and verify the upload certificate with the publisher before an
internal-track upload; this project has not verified a publisher key or signed
production bundle.

## Data safety preparation

The current application stores settings and history locally, disables Android
backup, and declares no internet, advertising ID or billing permission. Sharing
is initiated by the user through Android's share flow. The source manifest
requests wallpaper setting, boot completion and optional notifications; inspect
the final merged release manifest and every included SDK before making the
publisher's Play Data safety declaration. Google Play's purchase and delivery
handling and any user-selected sharing destination are outside this local code
review. The Console declaration and public privacy-policy URL remain unverified.
