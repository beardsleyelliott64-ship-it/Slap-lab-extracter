# Phantom APK Extractor 1.1

Quest-focused Android APK exporter with an IL2CPP metadata archive scanner.

## Features
- Search installed apps by display name or package name.
- Export a single installed package as `.apk`.
- Export split installed packages as `.apks` archives containing the base and split APKs.
- Sort installed apps alphabetically or by installed APK size.
- Filter user apps or all visible apps.
- View export history and clear it.
- Tap an app card for package/version/size details.
- Select an APK archive and extract `global-metadata.dat` if that file is actually packaged inside it.

## IL2CPP metadata extractor
Tap **EXTRACT GLOBAL-METADATA.DAT**, select an APK, and the app searches the APK ZIP entries for a file named `global-metadata.dat`. If found, it asks where to save it. This does not reconstruct missing metadata, access another app's private data directory, defeat Android sandboxing, or bypass game authentication. If the selected APK does not contain the file, the app reports that it was not found.

Some Unity games store IL2CPP metadata outside the APK in app-private storage, or omit it from the distributed package. In those cases this feature cannot recover it from the APK alone.

## Build
The GitHub Actions workflow builds a debug APK on pushes to `main` or via **Actions → Build Phantom APK Extractor → Run workflow**. Download the `Phantom-APK-Extractor` artifact.

## Android permissions
The app requests package visibility to list installed applications. It does not request Usage Access and no longer includes the Active Game Scanner.
