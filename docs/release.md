# Release builds

The upload key is outside the repo, in `~/.android-keys/`:

- `photoxpo-upload.jks`: the upload key (alias `upload`).
- `photoxpo-keystore.properties`: its path and passwords, read by `app/build.gradle.kts`.

Set `PHOTOXPO_KEYSTORE_PROPERTIES` to use a properties file somewhere else. Without one, the release build is left unsigned, which is what CI builds.

Losing the upload key means asking Google Play support to reset it, so keep a copy of both files somewhere other than this machine.

Build:

```bash
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk, to send to a tester
./gradlew bundleRelease     # app/build/outputs/bundle/release/app-release.aab, for Play
```

The release build is shrunk with R8. Run it once on the emulator before sharing (onboarding, a Backup run, Photos, Backup history): a class R8 removed only shows up at runtime. A release APK has a different signature from a debug one, so uninstall the debug build first, which clears the app's data.

Raise `versionCode` in `app/build.gradle.kts` for every build uploaded to Play.

## Stores

Photoxpo is GPL v3 and ships free in three places. Each signs the app with a different key, so an install from one can't be updated from another.

| Store | What to upload | Signed by |
|---|---|---|
| Google Play | `app-release.aab` | Google (Play App Signing); our key is only the upload key |
| GitHub Releases | `app-release.apk`, attached to a `v<versionName>` tag | our upload key |
| IzzyOnDroid | nothing: it picks up the APK from the latest GitHub release once the app is added | our upload key |
| F-Droid | nothing: F-Droid builds from the tag after a merge request to `fdroiddata` | F-Droid's key |

Store text, the 512 px icon, the 1024×500 feature graphic (`images/featureGraphic.png`) and the phone screenshots (`images/phoneScreenshots/1.png` to `6.png`) live in `fastlane/metadata/android/en-US/`, which F-Droid and IzzyOnDroid read directly. Copy the same text and images into Play Console. The screenshots are taken on the emulator with stock photos, never a real phone, and padded with the app background to 9:16 because Play rejects anything taller than 2:1. Add `changelogs/<versionCode>.txt` for every release. The privacy policy is `PRIVACY.md`; Play needs it at a public URL (the file on GitHub works once the repo is public).

The app has no Google libraries (no Play Services, Firebase or billing), which is what F-Droid requires. Keep it that way, or put any such library in a separate Play-only build flavor.

## Play Console answers

Answers for the App content forms. They describe what the app does today; re-check them when the manifest changes.

- **Data safety:** no data collected, no data shared. The app has no `INTERNET` permission.
- **Ads:** no ads. **Target audience:** 18 and over. **Content rating:** utility, no user-generated content, no sharing between users.
- **Photo and video permissions** (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`): the app's core purpose is backing up the whole camera folder to a USB drive the person owns, and browsing that library afterwards. The Photo Picker can't do this, because a backup has to see every photo, including ones taken after setup, without the person choosing each one.
- **Foreground service, `connectedDevice`** (the only type the app declares): copies photos and videos to a USB-C drive plugged into the phone, started by the person tapping Back up. The ongoing notification shows progress and has a Stop button. If interrupted, the run pauses and the person has to reconnect and tap again. In the declaration pick only *Connected device: continuous data transfer to an external device*. The video must be a real phone with a real drive, never the emulator: plug the drive in on camera, tap Back up, pull down the shade to show the notification and Stop, then the finished run.
- **No `dataSync`.** It was a fallback for when Android refuses `connectedDevice`, and Play rejected versionCode 2 for declaring it (see below). If Android refuses `connectedDevice`, the run shows Needs attention instead. Don't add it back.
- **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`:** a Backup run of a large library takes hours with the screen off, and some phones kill it under battery optimisation. The app asks before a run starts, explains why, and works if the person says no.

## First Play release

New personal developer accounts must run a closed test with at least 12 testers for 14 days in a row before production. Photoxpo skipped this: it is published under the older **Intensive Data** developer account (signed in as meetmrdb@gmail.com), which predates the rule, so open testing was available straight away.

Since 31 August 2026 new apps must target API 36.

What was submitted on 2026-11-28 (versionCode 2, 1.0.1):

- **Track:** open testing (public beta), all countries, full rollout. Release notes: "First public beta of Photoxpo. Back up your photos and videos to a USB-C drive you own, with every copy checked. Small previews stay on your phone. No cloud, no account, no internet permission."
- **Store settings:** category Photography; contact email meetmrdb@gmail.com; website the GitHub repo; privacy policy `https://github.com/meetmrdb/photoxpo/blob/master/PRIVACY.md`. AI asset declaration: don't label assets.
- **App content:** the answers above, plus no sign-in, IARC questionnaire as "All other app types" with every answer No (all-ages ratings), not a government, financial or health app, no advertising ID.
- **Foreground service video:** Play wants a video per task. Both tasks point to `https://github.com/meetmrdb/photoxpo/releases/download/v1.0.1/photoxpo-backup-run-demo.mp4` (a Backup run and its notification on the emulator). Keep that release asset; deleting it breaks the declaration.
- **Play App Signing** is on, so Google holds the app signing key.
- **Automatic protection** (Play's installer check, which Play injects into the app) is off.
- **Trader status:** the account owner must declare it by February 2027, or Google removes every app on the account.

### Rejection on 2026-12-10 (versionCode 2)

Play rejected versionCode 2 on the foreground service declaration: the video "does not match" the two declared tasks (*Connected device: continuous data transfer to an external device* and *Data sync: local processing, import/export*), and the service was "not perceptible to the user". The one video was a short emulator recording, so it couldn't show a USB-C drive, and `dataSync` had no feature of its own to show.

Fix, versionCode 3 (1.0.2): `dataSync` removed from the manifest and the service. Onboarding's **Start backup** also started the run without asking for the notification permission, so Android hid the notification and its Stop button; a likely cause of "not perceptible", though Play didn't say so. Home and onboarding now share `rememberBackupStartFlow` (`backup/BackupStartFlow.kt`), which asks first. Start every Backup run through it. In Play Console, update the declaration to *Connected device* only with a new real-phone video, then create a new open-testing release with versionCode 3 and leave versionCode 2 under "Not included".
