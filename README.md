# Phantom Injector 2.0

QMOD library manager with a native ARM64 test loader.

**It does not load anything into Gorilla Tag.** "Test load" opens a plugin in Phantom's own `:host` process.
A plugin that relies on game code or other mod libraries will fail there.

Build: push to `main` (or run the workflow manually), then download the APK from the Actions artifacts.
