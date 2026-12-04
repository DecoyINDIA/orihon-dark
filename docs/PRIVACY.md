# Orihon Privacy Policy

Implementation draft · reviewed against the code on 2 December 2026.

This policy describes Orihon (`com.orihon.app`) and its labelled development
preview. Orihon is maintained in the [DecoyINDIA Orihon project](https://github.com/DecoyINDIA/orihon).
The publisher must confirm its final Play Console identity and public contact
details before submitting the production listing.

## Your pages stay on your phone

Orihon does not create an Orihon account. Its own application code has no cloud
profile, advertising SDK, analytics SDK or remote crash-reporting service. It does
not request your location, contacts, microphone, camera or photo library.

The following information is stored in the app's private Android storage:

| Information | Why it is used |
| --- | --- |
| Hemisphere, theme, clock choices and onboarding state | Display the selected almanac and appearance |
| Opened dates, presented folds and Shuffle order | Build your Year Book and avoid repeats |
| Last selected wallpaper and date | Preserve your page between sessions and restarts |
| Reminder choice, time and last reminder date | Deliver an optional reminder without duplicates |
| Temporary share-card images | Let you share a card through the app you choose |

The hemisphere suggestion comes from the phone's timezone. You can change it.
There is no GPS-based season calculation. Dates use the device clock and timezone.

## Google Play purchases

Google Play handles the upfront payment, purchase history and eligible
reinstalls under its own [privacy policy](https://policies.google.com/privacy).
Orihon receives no payment details or receipts. Installed features open offline
without creating an account or connecting to Google Play.

Before production release, the publisher must inspect the exact packaged SDKs and
merged manifest and complete the Play Data safety form accordingly. Do not infer
the final form solely from the absence of an Orihon server. Google's
[Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)
also covers relevant third-party SDK behaviour.

## Notifications, wallpaper and sharing

Daily reminders are off by default. Enabling them may ask for Android notification
permission. You can turn them off in Orihon or Android settings. Wallpaper access
is used only to set the paper you choose or to render the live wallpaper.

Sharing creates a PNG and text on your phone. Android's chooser lets you pick the
receiving app. Orihon grants that app temporary read access to the chosen image;
it does not upload the card to an Orihon service. The receiving app's own policy
applies after you share. Opening help or a field-note source opens the selected
external website in your browser.

## Retention and deletion

Settings, history and Shuffle progress remain on the device until you clear
Orihon's Android app data or uninstall the app. Android app backup is disabled.
A later install through the Google account used to buy Orihon starts with fresh
local state.

Share images are cache files. Orihon removes files older than seven days when a
new card is created; Android may clear cache sooner. You can also clear the app's
cache yourself. Files already saved by a receiving app are controlled by that app.

Orihon has no account to delete and no publisher-side database of these local
records. A request to the project maintainer cannot recover deleted local history.

## Questions and changes

General privacy questions can be raised through the
[project's support tracker](https://github.com/DecoyINDIA/orihon/issues).
That tracker is public. Do not post payment receipts, purchase tokens, personal
identifiers or other sensitive information. The production listing must supply
the publisher's verified support email before launch; no email address is
invented in this draft.

This policy must be updated if a future version changes data handling. The final
policy needs a stable public webpage and an in-app link or text. Google requires
a privacy policy even for apps with no personal-data collection; see its
[User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311).
The policy draft and Data safety answers are release-review materials, not a
claim that a Play Console submission has already been completed.

powered by solver · [Project maintainer](https://github.com/DecoyINDIA)
