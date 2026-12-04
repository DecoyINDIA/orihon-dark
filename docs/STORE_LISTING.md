# Store listing and launch handoff

The [Google Play launch package](../release/google-play/README.md) is the source
for the first approved release. The Edition wording below is preserved for
later review against the [claim evidence](../release/google-play/evidence.md).

Prepared 2 December 2026. **Draft for a future approved production build.**
Do not submit the composition-study preview or its design mockups as a finished
Edition. The build's content, translation, device and paid-download gates remain the
source of release readiness.

The current candidate gallery and native clock results are available for
engineering review. Production copy and screenshots still require the signed
build and approved art. [Current verification](VERIFICATION.md#edition-candidate-batch)

## Future Edition copy

**Name:** Orihon: Origami Wallpapers

**Short description:** A new origami wallpaper every day, with a live clock behind the paper.

**Full description draft:**

One folded-paper creature for every day of the year. Orihon turns your phone into
a page-a-day almanac: a crane on New Year's Day, a fox in November, a lotus in
July. Each morning there's a new page.

Behind the paper sits a live clock. The fold overlaps the numbers and casts a
soft shadow across them.

Buy Orihon once through Google Play. Your wallpaper works offline. No ads,
subscription or Orihon account.

THE ALMANAC

An Edition brings together 366 creatures and flowers. Everyone in the same
hemisphere meets the same fold on the same date. The flowers follow your season.
In a non-leap year, the Leap Fold waits for 29 February.

THE DEPTH CLOCK

On the home screen, the time sits behind folded paper. On the lock screen,
paper-only mode leaves room for your phone's own clock. Available wallpaper
placements depend on your device and its system picker.

LIGHT AND DARK

Soft paper by day, ink-dark surroundings by night. Keep the appearance you prefer
or follow your system theme.

YOUR YEAR BOOK

Keep the pages you opened. Share one fold, a week of pages or the year you lived
with. Future Almanac pages stay folded.

DAILY ROTATION AND SHUFFLE

The live wallpaper turns with the date. Choose the clock face, adjust its
position, revisit available past pages or switch to Shuffle. Shuffle remembers
the pages shown on this phone so they do not repeat in the same calendar year.
Each new year starts a fresh order.

Downloaded pages work offline. Later pages arrive through app updates, so keep
Orihon up to date. Google Play manages the purchase and eligible reinstalls.

BATTERY AND PRIVACY

The wallpaper draws when visible, updates the clock once per minute and pauses
drawing while hidden. It has no continuous animation loop. Battery measurements
for supported devices will be published after testing.

Your settings and page history stay on your phone. No advertising or analytics
SDK is included. Read the privacy policy for Google Play purchase handling and
sharing.

Orihon. A year, folded.

---

The text above must be reconciled with the actual signed release artifact. It
does not claim all 366 assets are already installed, that a third-party wallpaper
can hide an OEM lock clock, or that battery equivalence has been measured.

## Store assets to capture from the real app

| Slot | Capture | Claim to verify |
| --- | --- | --- |
| Feature graphic | Approved fold and wordmark, 1024×500 | Use an approved design; no fake system clock |
| Screenshot 1 | Today with an approved fold | The available daily experience |
| Screenshot 2 | Home-screen live wallpaper | Visible, readable clock depth on that tested device |
| Screenshot 3 | Year Book | Real history, honest missed pages, no future previews |
| Screenshot 4 | Light/dark views of the same approved geometry | Both variants ship |
| Screenshot 5 | Clock controls | The shown controls work on the tested device |

The supplied artwork compositions and Gate 0 contact sheet are not real app
screenshots. Capture the release build on tested devices. Record device, Android
version, build SHA and selected fold alongside every source capture. Google's
[preview-asset guidance](https://support.google.com/googleplay/android-developer/answer/9866151)
governs the final uploads. The current listing limits are 30 characters for the
name, 80 for the short description and 4,000 for the full description; see
[app setup guidance](https://support.google.com/googleplay/android-developer/answer/9859152).

## Play Console tasks

Use the [paid-download checklist](PLAY_PAID_DOWNLOAD.md) for future publisher
setup, regional prices and storefront acceptance. Keep prices out of store
screenshots and app copy.

- Run the required testing track for this developer account. For personal
   accounts created after 13 November 2023, Google's current production-access
   process requires at least 12 testers continuously opted in for 14 days, then
   an application for access. Confirm the account's actual status in Console.
   [Official testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465).
- Recheck the target API policy shortly before submission. The project targets
  API 36. [Target API policy](https://support.google.com/googleplay/android-developer/answer/11926878)

## Positioning and measurable experiments

The primary promise is a shared daily paper ritual. The live clock makes that
ritual visible; the Year Book makes it worth keeping. Use the original line
"A year, folded." Avoid "first", "best", ranking promises and invented reviews.

Start with the brief's experiments after baseline data exists: almanac versus
depth-clock first screenshot, daily-paper versus 366-fold short copy, and regional
one-time price tests. Change one variable per experiment. Use actual Console
conversion and search-term reports before asserting keyword volume or predicting
store placement. No keyword-research volume or ranking outcome has been measured.

Public marketing waits for approved art and supported-device proof. The product
should show the publisher credit in About, help and installer/release material
without intruding on daily wallpaper use.
