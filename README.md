# Phantom QMOD Injector 2.0

A different installation method: **do not rewrite the game's APK**. Build a QuestPatcher `.qmod` archive from an already compiled ARM64 Quest mod library (`.so`).

## Why the old APK output failed
The previous tool copied arbitrary files into `assets/phantom-injected/` and re-signed the whole game with a different certificate. That is not a runtime mod installation method and can cause Android to reject an update over the official app.

## What this app does
- Selects a compiled `.so` plugin.
- Creates a `.qmod` ZIP with `mod.json` and the selected library.
- Uses the QuestPatcher QMOD 1.2.0 manifest format.
- Does not modify, repackage, or re-sign Gorilla Tag.
- Saves the `.qmod` through Android's document picker.

## Limitations
This is a **QMOD packager**, not a compiler or loader patcher. It cannot turn `.cs` source into a working Quest plugin. It only packages a compatible compiled Quest mod library. The supplied GorillaTagInfoMenu ZIP contains C# source, not a compiled `.so`, so it cannot be loaded as a mod by this tool yet.

The package manifest targets `com.AnotherAxiom.GorillaTag`. The game version is optional and can be entered by the user. The mod must be built for the target QuestLoader/Scotland2 version and game.

## Build
Push to GitHub and run Actions → Build Phantom QMOD Injector. Download the `Phantom-QMOD-Injector` artifact.

## Install workflow
1. Keep the official Gorilla Tag APK unchanged.
2. Patch/install the game with a compatible QuestPatcher release and its supported loader.
3. Use QuestPatcher's mod manager to import the generated `.qmod`.

QMOD specification: https://github.com/Lauriethefish/QuestPatcher.QMod/blob/main/SPECIFICATION.md
QuestPatcher: https://github.com/Lauriethefish/QuestPatcher
