# Phantom Patcher

TypeScript + React + Vite + Capacitor Android app for Quest/Android diagnostics and file management.

## Current features
- Phantom custom SVG brand mark, dark Quest-friendly UI and responsive layout.
- Native installed-app picker with search across app label, package ID and APK source path. Displays app icon, package name, source path, and system/user classification.
- Installed-app visibility declared in the generated Android manifest (`QUERY_ALL_PACKAGES`). This is a sideloaded utility; Play Store distribution would require policy review.
- Root is **not** requested on startup. Press **Check root / Request SU access** to invoke the device's Superuser manager. Root-only fallback is attempted only when a normal file operation cannot access its target.
- File browser with empty states, filtering, folder creation, upload and guarded delete.
- Allowlisted diagnostic terminal and persistent operation logs with export.
- Simulated HWID test identity only; it does not change real device identifiers.

## Permissions model
- App discovery: `QUERY_ALL_PACKAGES` is inserted inside the generated `<manifest>` element and the workflow parses the manifest as XML to catch malformed output. Android does not show a standard runtime permission dialog for this declaration.
- User-selected upload files: Android system document picker via the WebView file input; no broad storage permission is requested.
- Folder browsing: uses Android shell access; Android scoped storage can block paths. This version does not yet implement a persisted Storage Access Framework folder grant.
- Root: user-triggered `su -c id` request through KernelSU/Magisk. The process output is drained asynchronously and has a timeout so the authorization prompt does not make the app hang. Root is never requested automatically at launch.

## Build
GitHub Actions workflow: `.github/workflows/build.yml`.

It installs Node 24 and Java 21, installs Android SDK 35, installs npm dependencies, runs the TypeScript check and Vite build, creates the Capacitor Android project, copies the native bridge, syncs, builds `assembleDebug`, verifies the APK exists, and uploads it as `Phantom-Patcher-APK`.

## Important limitations
- The patch button performs preflight only. No compatible game-specific native patch engine is included, and it will not claim a patch succeeded.
- The diagnostic terminal is deliberately restricted to an allowlist; it is not an arbitrary root shell.
- The file browser's direct filesystem access depends on Android shell/root permissions. Android scoped-storage restrictions can still block some locations.
- This source ZIP has not been built in this environment because npm dependency installation did not complete. Use the workflow for a clean dependency install and APK build; inspect its logs if any step fails.
