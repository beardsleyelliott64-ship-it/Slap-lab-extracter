# Phantom QMOD Studio 4.0

Redesigned Android QMOD packager with a guided four-step walkthrough.

## UI
- Dark cobalt cards, orange call-to-action buttons, clear status states.
- First-launch visual stepper with numbered path, arrows, and next buttons.
- Reopenable GUIDE link.

## Android app
- Selects a compiled `.so`.
- Validates ELF magic, 64-bit, little-endian and ARM64/AArch64 architecture.
- Validates mod metadata and SemVer.
- Creates and verifies a QMOD archive.
- Does not modify or re-sign Gorilla Tag APK.

## Native QuestLoader starter
`native/` builds an ARM64 `.so` with QuestLoader's `setup(ModInfo&)`, `init()` and `load()` lifecycle exports.

**Honest status:** this `.so` is a native loader starter that logs initialization. It is NOT the finished in-game Gorilla Tag info menu. It does not hook Gorilla Tag's IL2CPP classes, draw a VR menu, or read live player/game state. Game-specific UI integration still needs to be implemented and tested against the current game and supported hook libraries.

## GitHub Actions artifacts
- `Phantom-QMOD-Studio-4.0-APK`
- `Phantom-GTag-QuestLoader-ARM64-Starter`

The second artifact is a real ARM64 loader starter, not a fake compiled menu.
