# Sharing

`ShareCards(context)` generates a 1080 × 1350 PNG entirely on-device. It returns
an `ACTION_SEND` intent and does not send anything itself. Generate on a worker
dispatcher, then launch Android's chooser on the main thread:

```kotlin
val intent = withContext(Dispatchers.Default) {
    ShareCards(context).fold(repository, entry, date)
}
context.startActivity(Intent.createChooser(intent, "Share this fold"))
```

For a selected debug composition, pass `repository.referenceDate()` as `date`.
The class verifies that the selected study, number and catalogue date agree. A
normal daily/archive share rejects future dates, unavailable art and pages the
user cannot open. Shuffle can share its selected artwork independent
of the Almanac's date mapping.

Share cards use the selected theme's subject over the card palette. The study
backdrop and live depth clock belong to the wallpaper composition.

## Card types

| Method | Image |
| --- | --- |
| `fold(repository, entry, date)` | Subject, catalogue number, date, name, source-checked note, wordmark |
| `weekly(repository, today)` | Seven dates ending on the effective current date, with visible folds or honest placeholders |
| `year(repository, year)` | Correct 365/366-day Edition total, actual opened-date count, and a month-by-day print; the Prelude has 31 pages and December only |

The fold and weekly cards use the same paper/shadow renderer as the wallpaper.
Clock layout is `NONE`, the wallpaper label is hidden, and card typography is
laid out separately. No time or download URL is drawn into the image. Unreviewed
draft notes never appear. A displayed fact's primary-source URL is included in
the share caption so it remains traceable without crowding the card.

Weekly shares use the actual per-date lived history first, so a Shuffle day shows
the paper actually presented on that day. Eligible Almanac pages are used only
in Almanac mode. They do not fetch hidden
fold names for free missed days or future dates. Missing downloaded artwork is
labelled as awaiting an update. Dates in an unloaded adjacent Edition remain
placeholders. The yearly image contains calendar marks rather than revealing
future artwork; its count excludes dates after the effective current date.

Prelude assets have their own explicit `prelude-2027/NNN` paths. The share code
uses each entry's path and preserves the history's Edition namespace when a week
crosses New Year, including a free Prelude wallpaper retained into January.
It never substitutes an Edition 2028 subject for a Prelude entry with the same
catalogue number. Prelude annual cards say **Prelude 2027**, count only its 31
December dates and render no invented January–November pages.

All reference-build exports have visible composition-study text. Their share
captions identify them as preview material and contain **no Play Store link**.
Production captions use `com.orihon.app` only; they never use the debug package
suffix. The gated release build is the only path to production sharing.

## Android transport

Files live in `cacheDir/shares/`, under the manifest's narrow FileProvider path.
Every export receives a random filename so an existing shared URI is not
overwritten by the next card. Files older than seven days are removed when a new
card is generated. Android may also reclaim cache storage.

The intent uses:

- MIME type `image/png`.
- A `content://` URI from `${context.packageName}.files`.
- `EXTRA_STREAM` and matching `ClipData`.
- `FLAG_GRANT_READ_URI_PERMISSION`, without a write grant.

No broad filesystem provider path, account, upload, analytics SDK or remote image
service is involved. The chooser is the user's final choice of destination.

## Layout and verification

Both bundled type families are used. `StaticLayout` shapes and wraps full strings,
then reduces text size within a defined range if needed. A localized label that
still cannot fit produces an actionable export error rather than a clipped or
ellipsized image. The caller should display the returned failure plainly and
keep the user on the current screen.

Required device checks: open the PNG through the granted URI, confirm 1080×1350
dimensions, inspect the longest species and note, verify the clock is absent,
share each card to a receiving app, and confirm that the receiving app can read
the URI after Orihon returns to the background. For yearly counts verify 2027,
2028, 2100 and 2400. Check a week that crosses 1 January and a free missed day.
Five instrumented tests cover readable content URIs, image dimensions, grants,
immutable export filenames, reference/date identity, unavailable/future guards,
and weekly/year exports. They require an Android device or emulator; they were
not run in the initial content/sharing environment because the Gradle distribution
could not be downloaded there. These device checks are not claimed complete
merely because compilation passes.

Implementation references: Android's [FileProvider contract](https://developer.android.com/reference/androidx/core/content/FileProvider)
and [Sharesheet guidance](https://developer.android.com/training/sharing/send).
