<p align="center"><img src="docs/icon.png" width="112" alt="OptNow icon"></p>
<h1 align="center">OptNow</h1>
<p align="center">See what fills your Android storage, and clean it safely.</p>

![OptNow infographic](docs/optnow-infographic.png)

OptNow scans your internal storage and SD card, shows what takes up the most space, and removes junk files after you review them. Everything runs on your device: the app doesn't even request internet permission.

## Features

### Home
- Used, free and total space for internal storage, SD cards and USB OTG drives.
- Full storage scan with live progress. You can cancel at any time.
- Breakdown by category: Documents, Images, Videos, Music, APKs & Archives, Other.
- Your five largest files at a glance.

### Files
- Every scanned file, largest first. Also sorts by smallest, name, newest or oldest.
- Search by name, and filter by category or storage volume.
- Tap to open a file. Long-press to select several and delete them after confirming.

### Cleaner

| Junk type | What it covers | Preselected |
|---|---|---|
| App cache | `Android/data/<app>/cache` and OptNow's own cache | Yes |
| Thumbnail cache | `.thumbnails`, `.thumbcache` | Yes |
| Temporary files & logs | `.tmp .temp .log .dmp .chk .part .crdownload`, unchanged for 24 hours | Yes |
| Empty folders | Except standard folders such as DCIM and Download | Yes |
| Leftovers from removed apps | `Android/data` and `Android/obb` folders of uninstalled apps | No |
| Old APKs | Installers for apps you already have in the same or a newer version | No |
| Trash & LOST.DIR | `.trashed-*`, `.Trash*`, `LOST.DIR` | No |

- Empty folders are checked again at the moment of deletion. If a file has arrived since the scan, the folder is kept.
- Symbolic links are never followed.
- Items that couldn't be deleted stay in the list and are reported.
- **App Cache** shows how much cache each app uses and links to its info page.

## Android limits
- **Android 11+** locks other apps' `Android/data` and `Android/obb` folders. Leftovers from removed apps are therefore mainly found on Android 10 and older. For cache in shared storage, OptNow uses Android's own dialog (**Clear shared cache**).
- No regular app can clear another app's private cache. OptNow shows its size and opens the app's info page, where you can clear it.

## Permissions

| Permission | Why |
|---|---|
| All files access (Android 11+) or storage access (Android 10 and older) | Scan and delete files |
| Usage access (optional) | Read the cache size of other apps |
| `QUERY_ALL_PACKAGES` | Detect old APKs and app leftovers |

## Build
Requirements: JDK 17+ and Android SDK 35. The app runs on Android 8.0 (API 26) and newer.

```bash
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # unit tests
./gradlew assembleRelease      # release APK
```

To sign release builds, create a git-ignored `keystore.properties` in the project root:

```
storeFile=your-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without it, the release APK is unsigned.

Built with Kotlin, Jetpack Compose and Material 3.

## Disclaimer
Deleted files can't be recovered. Review your selection before you clean.
