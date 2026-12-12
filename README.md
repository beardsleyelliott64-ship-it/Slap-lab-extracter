# Phantom APK Extractor 1.2 — ZIP Injector

Quest-focused Android APK exporter with IL2CPP metadata extraction and a guarded ZIP-to-APK asset injector.

## Existing features
- Search installed apps by display name or package name.
- Export a single installed package as `.apk`.
- Export split installed packages as `.apks` archives containing the base and split APKs.
- Sort installed apps alphabetically or by installed APK size.
- Filter user apps or all visible apps.
- View and clear export history.
- Extract `global-metadata.dat` when it is packaged inside a selected APK.

## APK ZIP Injector
1. Select the source APK.
2. Select a ZIP archive.
3. Review the ZIP preview.
4. Choose an output filename and location.
5. Phantom rebuilds the APK, adds supported files beneath `assets/phantom-injected/`, removes stale v1 signature records, then signs the rebuilt APK with its bundled local development signing identity.

### Safety and compatibility limits
- This is an **asset packer**, not a universal executable mod injector. Files are added under `assets/phantom-injected/`; the target app must already have code that knows how to read those assets.
- DEX, JAR, class, DLL, C# source, native `.so`, nested APK, shell/batch/executable files, AndroidManifest.xml, and ZIP signature metadata are skipped. The injector does not patch game code, bypass authentication, or alter native libraries.
- ZIP path traversal is rejected. ZIP input is limited to 500 entries, 64 MB per file and 256 MB total uncompressed data.
- The rebuilt APK has a different signing certificate from the original. Android will normally refuse it as an update over the official install; uninstalling the original may be required. Back up app data first.
- The included PKCS#12 key is a **development/test key embedded in the app**. It is not private or suitable for publishing production apps. Anyone with the app/source can extract it. Do not use it to sign trusted releases.
- The app writes a new output file; it does not overwrite or delete the original APK.

## IL2CPP metadata extractor
Select an APK and scan its ZIP entries for `global-metadata.dat`. This cannot recover metadata stored only in protected app-private storage or omitted from the APK.

## Build
The GitHub Actions workflow builds a debug APK on pushes to `main` or manually via **Actions → Build Phantom APK Extractor → Run workflow**. Download the `Phantom-APK-Extractor` artifact.

The injector uses Android's `apksig` library (`com.android.tools.build:apksig:8.7.3`) to sign rebuilt APKs.

## Android permissions
The app requests package visibility to list installed applications. It does not request Usage Access.
