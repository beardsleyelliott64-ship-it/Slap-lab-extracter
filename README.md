# Phantom APK Extractor 1.3 — safer ZIP asset packer

Quest-focused Android APK exporter with IL2CPP metadata extraction and a guarded ZIP-to-APK **data asset packer**.

## Existing features
- Search installed apps by display name or package name.
- Export a single installed package as `.apk`.
- Export split installed packages as `.apks` archives containing the base and split APKs.
- Sort installed apps alphabetically or by installed APK size.
- Filter user apps or all visible apps.
- View and clear export history.
- Extract `global-metadata.dat` when it is packaged inside a selected APK.

## Injector improvements in 1.3
- Validates the selected source is an APK containing `AndroidManifest.xml`.
- Rejects unsafe paths, traversal, empty path segments, excessively long names and duplicate ZIP paths.
- Enforces 500-entry, 64 MB-per-file and 256 MB-total uncompressed payload limits.
- Rejects collisions with existing APK entries rather than silently overwriting game files.
- Excludes executable payloads, native libraries, nested APKs, Android manifests, Unity managed/runtime folders and signing metadata.
- Adds accepted data files only beneath `assets/phantom-injected/`.
- Rebuilds and signs the APK, then verifies the generated signature with `apksig` before exporting it.
- Deletes temporary build files on success or failure and never overwrites the original APK.
- Shows a clear success/failure result and warns about the changed signing identity.

## Important compatibility limits
This is a **data-only asset packer**, not a universal executable mod injector. It does not compile C# source, load plugins, patch IL2CPP, replace native libraries, bypass authentication or make arbitrary ZIP files executable. The target app must already contain code that reads `assets/phantom-injected/` for the added files to have any effect.

The rebuilt APK is signed with Phantom's bundled local development key. Its signing certificate differs from the original developer's certificate, so Android will normally reject it as an update over the official installation. You may need to uninstall the original first; back up app data before doing so. The bundled key is not suitable for production or trusted releases.

## Build
GitHub Actions builds a debug APK on pushes to `main` or manually via **Actions → Build Phantom APK Extractor → Run workflow**. Download the `Phantom-APK-Extractor` artifact.

The injector uses Android's `apksig` library (`com.android.tools.build:apksig:8.7.3`) for APK signing and post-signature verification.
