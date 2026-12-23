# Phantom Patcher — TypeScript UI recreation

A TypeScript/React recreation of the Android-style interface in the supplied `app-debug.apk`, using its visible layout labels and controls as the reference. It is an independent implementation, not a repackaged copy of the original APK or its proprietary code/assets.

## UI reproduced
- QUEST PATCHER header and PATCH / FILES tabs
- TARGET GAME selector
- MOD MENU `.so` file picker
- PATCH SELECTED APP action
- `/sdcard/`-style file browser
- Filter this folder, + FOLDER, UPLOAD, PASTE and DELETE controls

## Run
Requires Node.js 20+.

```bash
npm install
npm run dev
```

Open the Vite URL shown in the terminal. Build the browser interface with:

```bash
npm run build:web
```

The Vite output is `dist/client`; Capacitor is configured to package that directory.

## Current implementation status

The current React interface is packaged into the Android shell by the GitHub Actions workflow. The game list and file list are currently demonstration data; uploads, folder creation, and deletion only update the in-memory UI. The APK analysis API in `src/server.ts` is a separate Express server and is not automatically running inside the Android app. Installed-app discovery, headset filesystem access, privileged/root operations, APK repacking/signing, and a real patch engine still need an authorised Android-native implementation.
