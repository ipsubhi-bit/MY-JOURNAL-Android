# MY-JOURNAL Android

A private daily journal for Android. It's built with Kotlin, Jetpack Compose and Material 3, styled after Pixel's Material You look, and tuned for Samsung Galaxy phones.

<p>
  <img src="screenshots/01-journal-empty.png" width="240" alt="Journal on a Pixel">
  <img src="screenshots/02-write.png" width="240" alt="Writing an entry">
</p>
<p>
  <img src="screenshots/a11/11-fixed-journal.png" width="490" alt="Journal on a Galaxy A11 in landscape">
</p>

## Download
Get `app-release.apk` from the [Releases](../../releases) page and open it on your phone. Allow "Install unknown apps" for your browser or file manager if Android asks. It needs Android 8.0 or later.

## Features
- **Journal**: today card with a mood picker, Write / Speak buttons, a day streak and a 7-day mood strip, prompt questions, and entries grouped by day.
- **Write**: mood, optional title, and free text. Themes and reflection questions are generated on the phone.
- **Speak**: continuous dictation. It uses the on-device recognizer when the phone has one, and falls back to the system voice-typing dialog.
- **Entry**: answer reflection questions, add things to the "To talk about" list, edit, and delete.
- **Share**: therapist report for "since last share", 7, 14 or 30 days. Share it as a PDF or as text, or print it.
- **Privacy**: app lock (fingerprint, face or PIN), Hide in Recents (FLAG_SECURE), theme options, wallpaper colors, JSON export, and Delete everything.
- **No INTERNET permission.** The app is excluded from cloud backups and device transfer (Smart Switch).

## Pixel / Samsung details
- Material You dynamic color on Android 12+, which covers both Pixel and One UI 4+. There is a lavender fallback for older phones.
- A themed monochrome icon (Pixel themed icons, One UI themed icons) and the Android 12 splash screen.
- The lock uses `BIOMETRIC_WEAK | DEVICE_CREDENTIAL`, so Samsung face recognition works too.
- Adaptive layout: a bottom bar on phones, Z Flip and the Fold cover screen. At 600dp and up it switches to a navigation rail, and at 840dp and up the Journal shows a list next to the open entry (Fold inner screen, tablets, DeX).
- `configChanges` keeps your typing when you fold or unfold. The app supports multi-window and DeX window sizes.
- Edge-to-edge layout works with both gesture and 3-button navigation, and with the Samsung keyboard (`imePadding`).
- The system font is used, so the Samsung font choice and large text sizes are respected.

## Build
You need JDK 17 and the Android SDK (API 36). Android Studio has both.
```powershell
.\gradlew.bat assembleRelease
```
On macOS or Linux, run `./gradlew assembleRelease`.

The APK is written to `app/build/outputs/apk/release/app-release.apk`. Without an upload key it is signed with the debug key, which is fine for sideloading.

## Google Play
See [play/PUBLISHING.md](play/PUBLISHING.md) for the upload key, the `bundleRelease` AAB, store listing text and graphics, and Data safety answers. Privacy policy: [PRIVACY.md](PRIVACY.md).
