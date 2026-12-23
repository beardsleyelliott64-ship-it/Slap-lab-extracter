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

Open the Vite URL shown in the terminal. Build with:

```bash
npm run typecheck
npm run build
```

## Current implementation status
The interface and local browser workspace are interactive. File selection and folder creation are local UI operations; they do not modify the headset. Quest ADB connection, installed-app enumeration, real filesystem access, APK repacking/signing and the patch engine are not implemented yet. The patch button is intentionally inactive until a compatible, authorised patch backend is connected.
