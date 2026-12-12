# Phantom QMOD Injector 3.0

Deep-cobalt UI refresh with a first-launch walkthrough and a safer QMOD packaging flow.

## First launch
The app shows a quick-start guide once. It can be reopened using **HOW TO USE PHANTOM**.

## Actual functionality
- Selects a compiled `.so` library using Android's document picker.
- Validates ELF magic, 64-bit class, little-endian format and ARM64/AArch64 machine type before accepting the file.
- Validates mod metadata fields and SemVer format.
- Creates a QMOD ZIP with a UTF-8 `mod.json` and the selected native library.
- Reopens and verifies the archive and manifest before saving.
- Leaves the original Gorilla Tag APK unchanged; it never re-signs the game.

## Important limits
This is a QMOD packager, not a mod compiler or QuestPatcher replacement. It cannot compile `.cs` source, generate game hooks, patch a loader into the game, or guarantee that an arbitrary `.so` is compatible with the target game/loader. A compiled plugin must already be built for the correct Quest loader and Gorilla Tag version.

## Build APK
Push this project to GitHub and run **Actions → Build Phantom QMOD Injector**. Download the `Phantom-QMOD-Injector-3.0` artifact.

## Import
Patch Gorilla Tag with a compatible QuestPatcher loader first. Then import the resulting `.qmod` in QuestPatcher's Mods section.
