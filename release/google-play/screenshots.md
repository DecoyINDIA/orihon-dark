# Phone screenshot sequence

Capture the first two frames from the signed production build before submission. Add up to four more when the matching release evidence exists. Keep the order below, omitting any optional frame whose evidence is still open.

| Order and file | Exact caption | Capture and acceptance | Alt text |
| --- | --- | --- | --- |
| 01-home.png | Folded paper on your home screen | Apply an approved launch fold through Orihon. Capture the actual launcher immediately after application on a supported physical phone. Use an uncluttered stock launcher page. Choose paper-only or the release-verified home default. | An origami wallpaper applied to an Android home screen. |
| 02-preview.png | See the fold before you set it | Open the same fold in Today. Capture its preview and the Set as wallpaper action at a scroll position that shows both. If they remain separate on the reference phone, use the real system preview with its apply control and record that context. | The wallpaper preview with the control to set it on the phone. |
| 03-depth-clock.png | The time, behind the paper | Optional. Select the live home mode normally and capture the actual home screen. Pick a naturally occurring minute with visible overlap and legible digits. Follow the production clock and device gates. | A folded shape overlaps part of Orihon’s clock on the Android home screen. |
| 04-light.png | Light paper | Optional. Capture the approved fold in Light in Today or the live picker. Keep the same fold, framing and screen as the next shot. Verify both variants are delivered before using this pair. | An origami wallpaper against a light background. |
| 05-dark.png | Dark paper | Optional. Switch to Dark using the real theme control and repeat the previous capture. | The same origami wallpaper against a dark background. |
| 06-year-book.png | The folds you’ve opened | Optional. Capture genuine opened-page history accumulated through normal use on the test install. Use a release-confirmed Year Book state with approved art and future pages hidden as intended. | The Year Book shows opened folds and leaves future pages blank. |

## Capture and export

1. On the physical device, record model, Android version, launcher, locale, build version, source commit, signed artifact SHA-256, capture date and the fold/manifest approval record. Set English (India) if available, use a clean test profile with notifications cleared, and record the wallpaper destination. Keep the launcher and system clock real. Review clock readout and lock-screen behavior through the [device worksheet](../../docs/DEVICE_TESTS.md).
2. Confirm the installed package is `com.orihon.app`. On PowerShell 7.4+ or a shell with binary-safe redirection, save native captures with `adb -s <serial> exec-out screencap -p > <file>.png`. On older PowerShell use device-side `adb shell screencap -p /sdcard/<file>.png` and then `adb pull`. Keep unmodified source PNGs and the capture log. Label debug and emulator output separately from the exports.
3. Export each shot as 1,080 × 1,920, 24-bit RGB PNG, sRGB, no alpha, at most 8 MB. Keep the actual captured frame proportional and prominent. On a 1,080 × 1,920 canvas, use a single kozo background and a caption area at the top (up to 200 px tall) with ink text in Instrument Sans Medium at 48 px, centred and at most two lines. Fit the screen inside the remaining canvas without stretching, a phone frame or alteration of the app content. Inspect scaled-down readability, verify at least two valid phone shots, and aim for four representative portrait assets for recommendation eligibility if the evidence supports them. Add localized alt text where offered and keep it under 140 characters. [Google Play preview assets](https://support.google.com/googleplay/android-developer/answer/9866151)
4. Place final exports in `en-IN/phone-screenshots/`. Add the capture log and recalculate file hashes in the release record. Select the correct device type in Play Console. Capture additional form factors only for supported targets and with their own required dimensions.

## Engineering captures

The paired candidate gallery shows the current Inline composition in both
themes. Use it for art triage. The production shot list still calls for a signed
build, approved folds and a physical phone.
[Candidate contact sheet](../../content/cutout-review/paired-sample.jpg)

On 2 December 2026, the listing review installed the debug APK from [CI run 46857274224](https://github.com/DecoyINDIA/orihon/actions/runs/46857274224), revision `7dd355d2206f03e28579aa9577505ae13372724e`. The downloaded APK is 15,652,751 bytes, SHA-256 `f54819b759c294d38ca582415c712d3e55314c8744094536484dabcab517949f`. It is distinct from the locally tested APK hashed in the engineering verification ledger.

The API 36 `sdk_gphone64_x86_64` emulator (`emulator-5556`, build `BE2A.250530.026.F3`) ran at 1,080 × 2,400 portrait with English app UI. The session selected the Crane composition study in Settings, opened [Today](preview-evidence/debug-today.png), used the [system live preview](preview-evidence/debug-system-preview.png) and applied it to the [actual launcher](preview-evidence/debug-home.png). Android reported the Orihon service bound for the home destination and the stock image service for lock. The original debug PNGs are for internal review. Production screenshots require approved art in a signed build and supported-device checks.

An attempted offline local rebuild stopped at Gradle plugin resolution for Android Gradle Plugin 9.4.1. The retained captures use the downloaded CI binary, with no verification claim for subsequent working-tree changes.
