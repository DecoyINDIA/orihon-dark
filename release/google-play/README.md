# Orihon Yoru on Google Play

Use the [Yoru listing draft](../../store/listing.md) for current copy and capture requirements. The text files under en-IN mirror the title, short description and full description. The inherited preview images and graphics document the earlier paired build. Store graphics and physical-phone screenshots still require approval and capture.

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
