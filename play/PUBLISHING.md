# Publishing MY-JOURNAL Android on Google Play

Everything in this folder is ready to paste or upload. Steps marked **(you)** need your Google account, payment or identity, so only you can do them.

## 1. Developer account (you)
1. Go to https://play.google.com/console/signup and sign in with the Google account that should own the app.
2. Choose **Personal** (or Organization, which needs a D-U-N-S number), pay the one-time US$25 fee, and complete identity verification. Verification can take a few days.
3. **New personal accounts must run a closed test before going to production:** at least 12 testers opted in for 14 days in a row. Plan for this. Friends and family with Android phones are enough. Organization accounts skip this rule.

## 2. Upload key (you, once)
From the project folder:
```powershell
powershell -ExecutionPolicy Bypass -File play\make-upload-key.ps1
```
It asks for a password and creates `upload-key.jks` and `keystore.properties`. Both are gitignored. **Back up the .jks file and the password.** If you lose them, Google can reset the upload key, but that takes time.

## 3. Build the bundle
```powershell
.\gradlew.bat bundleRelease
```
Upload `app/build/outputs/bundle/release/app-release.aab`. Leave **Play App Signing** on (the default). Google keeps the final signing key, and your key is only the upload key.

Before every new upload, raise `versionCode` (and `versionName`) in `app/build.gradle.kts`.

## 4. Create the app in Play Console
- **App name:** My Journal: Private Diary · **Default language:** English (US) · **App** · **Free**
- Package name (permanent): `com.ipsubhi.myjournal.android`

## 5. App content (Policy → App content)
| Section | Answer |
|---|---|
| Privacy policy | `https://github.com/ipsubhi-bit/MY-JOURNAL-Android/blob/main/PRIVACY.md` |
| App access | All functionality is available without special access (the optional lock uses the phone's own screen lock) |
| Ads | No ads |
| Content rating | Questionnaire category: **Reference, News, or Educational** / "All other app types". Answer **No** to violence, sexuality, language, controlled substances, gambling and user interaction/sharing with others. Expected result: Everyone / PEGI 3 |
| Target audience | 18 and over (or 13+). Not designed for children |
| News app | No |
| Health apps declaration | Select **Mental and behavioral health** (journaling, mood tracking). Not a medical device |
| Government app / Financial features | No / None |
| Data safety | See below |

### Data safety
- **Does your app collect or share any of the required user data types?** → **No.**
  The app has no Internet permission and no SDKs that send data. Entries never leave the device unless the user shares them, and user-initiated sharing to an app the user picks is not "sharing" under Play's definition.
- **Is all user data encrypted in transit?** → Not applicable (nothing is transmitted).
- **Do you provide a way for users to request that their data is deleted?** → Yes: Privacy → Delete everything, or uninstall.
- Note: dictation uses the phone's system speech service. If that service is cloud-based (e.g., Google), the audio goes to that provider, not to this app. The privacy policy says this.

## 6. Store listing
Copy the text from `store-listing.md` and upload these graphics:
- `graphics/icon-512.png`, the app icon
- `graphics/feature-graphic.png`, the feature graphic
- `graphics/phone-1.png` … `phone-6.png`, the phone screenshots (you can also use them for 7" and 10" tablets)

## 7. Testing track → production
1. **Testing → Closed testing → Create track**, upload the AAB, add the testers' emails (or a Google Group), and roll out.
2. Send the testers the opt-in link. They must stay opted in for 14 days.
3. Then **Production → Apply for production access**, answer the short questionnaire about the test, create a production release with the same AAB (or a newer one), and **Send for review**. Review usually takes a few days.

## Requirements this build already meets
- targetSdk 36 (Android 16), which Play requires for new apps from August 31, 2026
- Android App Bundle (AAB), R8 minified, resource shrinking
- No native libraries, so the 16 KB page-size rule doesn't apply
- Edge-to-edge and predictive back, both enforced on Android 15/16
- Only RECORD_AUDIO and USE_BIOMETRIC permissions. No Internet permission
