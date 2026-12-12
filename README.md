# Phantom APK Extractor

A small Android/Meta Quest utility that lists installed applications and exports APK files that Android exposes as readable. Split APKs are collected into a ZIP.

## Build without a PC
1. Upload this project to your GitHub repository.
2. Open the **Actions** tab.
3. Select **Build Phantom APK Extractor** and press **Run workflow** (or push to `main`).
4. Open the completed workflow run.
5. Download the `Phantom-APK-Extractor` artifact.
6. Extract the artifact ZIP to obtain `app-debug.apk`.

## Install on Quest
Use a compatible Quest sideloading/installer workflow. The APK is unsigned for release distribution but Android debug-signed by Gradle for testing.

## Limits
Android may restrict access to some installed APK paths depending on OS and package installation method. This exports only readable base/split APK files; it does not copy private app data, credentials, tokens, or server-side data. Use only for apps you own or are authorised to inspect.
