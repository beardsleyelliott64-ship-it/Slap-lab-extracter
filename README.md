# Phantom APK Extractor

A sideloadable Android/Quest utility for searching installed applications and exporting APK files that Android makes readable.

## Features
- Search installed apps by display name or package ID.
- Filter system apps or show all apps.
- Sort by name or APK size.
- Display app icon, version, package ID, APK size and split-package status.
- Export single-package apps as `.apk` and split packages as `.apks` archives.
- Scan recent foreground-app usage to identify the last active non-system app/game.
- Export history with a clear-history option.
- Uses Android's document picker to choose the export destination.

## Active game scan
The scanner uses Android Usage Access to identify the most recently resumed installed non-system app in the last 30 minutes. On first use, enable Usage Access for Phantom in Android's Special App Access settings, return to the app, and tap **SCAN CURRENT GAME** again. It identifies the most recently active app; Android does not provide a universal, unrestricted API for identifying every currently running VR process.

## Build
The GitHub Actions workflow builds `app/build/outputs/apk/debug/app-debug.apk` and uploads it as the `Phantom-APK-Extractor` artifact.

## Limitations
Android may restrict access to some installed packages' APK files. The app reports export failures rather than bypassing Android permissions, game authentication, anti-cheat, or private app data protections. Split APK exports are ZIP archives with the `.apks` extension; they are not a single installable `.apk` file.
