# Phantom Quest Installer 1.0

A fresh Android project using the Phantom Deep Cobalt / orange visual style.

## Workflow
1. Select Gorilla Tag as the target game.
2. Pick a `.qmod` package from Android's document picker.
3. Inspect the archive and parse `mod.json`.
4. Validate that the package targets `com.AnotherAxiom.GorillaTag`, contains a listed `.so`, has QMOD `_QPVersion` metadata, and that the library is a 64-bit little-endian ARM64/AArch64 ELF file.
5. Show an explicit installation status and keep Install disabled unless a supported loader bridge is implemented.
6. Show progress and per-stage status cards.

## Important limitations

- This app performs local QMOD inspection only. It does not patch Gorilla Tag, inject native code, bypass authentication/anti-cheat, or install mods into the game.
- `_QPVersion` and `modFiles` are checked as QuestPatcher/QMOD package metadata. Their presence does not prove that a compatible runtime loader is installed.
- No supported on-headset QuestLoader installation API/bridge is implemented in this project. Therefore the Install button is deliberately disabled. A user can still inspect and validate a package safely.
- A successful package validation is not proof that the `.so` will load or that its mod functions work in-game.

## Build
Open this folder in Android Studio (JDK 17, Android SDK 35) or run:

```bash
gradle assembleDebug
```

GitHub Actions builds a debug APK on pushes to `main` and on manual workflow dispatch.
