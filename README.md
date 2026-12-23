# Phantom Patcher

TypeScript + React + Capacitor Android app for Quest headset administration and authorised app/mod workflows.

## Build

```sh
npm install
npm run typecheck
npm run build
npx cap add android
# Copy native/android/DeviceBridgePlugin.java and MainActivity.java into
# android/app/src/main/java/com/phantom/questpatcher/ and add QUERY_ALL_PACKAGES
# to AndroidManifest.xml, then:
npx cap sync android
cd android && ./gradlew assembleDebug
```

GitHub Actions performs these steps and uploads `app-debug.apk`.

## Implemented Android functions

- Installed-app discovery through Android PackageManager (requires package visibility permission).
- `su` root availability check.
- Restricted diagnostic terminal with an explicit command allowlist.
- Device filesystem listing, folder creation, file upload and delete operations; access depends on Android storage permissions or root availability.
- Persistent operation log with export and clear controls.
- Simulated HWID test identity stored only inside app preferences/local storage. It does not change hardware/device identifiers.

## Not implemented

The actual game-specific `.so` patch engine and Quest mod-loader integration are not included. The Patch action performs preflight checks and reports this honestly; it does not claim to patch an app. No real HWID spoofing or ban-evasion functionality is provided.
