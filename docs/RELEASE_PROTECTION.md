# Release and local content protection

## Release builds

Application-owned Kotlin packages are included in release R8 optimization. Keep rules preserve annotated WebView bridge methods, the Cast options provider and enum names used as persistent identities. The release QA workflow verifies that app-owned classes are renamed and that required assets and bridge strings are present. It does not upload the release APK or its mapping. Debug builds remain unobfuscated. A passing static check is not proof of runtime compatibility: exercise the release on Android, hotspot, TV and existing careers before publishing.

## Imported content packs

The portable source JSON is unchanged. On import the application validates the entire pack, then encrypts its private stored copy using AES-256-GCM, with a fresh randomized IV and authenticated format header. The key is created in AndroidKeyStore for the installation; neither the APK nor the exported JSON contains that key. The stored file is excluded from backups. An existing valid plaintext pack migrates atomically on load; unsuccessful migration retains the original. An unreadable or tampered store is not silently deleted. Re-import the original source if the device key is unavailable. Keep your portable original separately; it is not encrypted by this application. Content-pack removal restores default presentation without changing career saves.

## Boundaries and follow-up

- This does not encrypt the Git repository, packaged HTML/JavaScript, film datasets, or career saves. Offline executable content can ultimately be inspected; obfuscation is not secrecy.
- Repository visibility is an owner decision. Never publish release mappings alongside distributable builds.
- Save encryption needs a separate upgrade and recovery plan; avoid changes to existing careers until device migration is tested.
- Content packs currently overlay native themes, existing profiles and supported building/equipment/stage artwork; new roster identities, other asset types and web-game theme integration remain separate features.

## Imported 3D preview assets

Building, film-set and camera files use separate atomic encrypted copies in the app's no-backup storage with authenticated category markers. Category swaps, damaged files and invalid replacement imports are rejected. Raw user geometry is decoded only by the bounded CPU preview parser. A reviewed eligible model may optionally appear in the existing CPU gameplay scene, subject to the model guide's strict limits; no imported GLB is passed to a native renderer. Original GLB files remain portable plaintext; bundled assets and executable scripts are not encrypted by this feature.

## Release asset boundary gate

Optimized APK verification now rejects authoring source files, source maps, imported encrypted stores, authoring/staging paths and unexpected bundled GLBs under assets/. This prevents accidental production distribution of development inputs, not extraction of required browser assets. The three bundled studio models and required HTML/JS remain available. Do not rely on local encryption for secrecy of executable assets; private repository ownership is still a separate decision.

See the [folder architecture audit](FOLDER_ARCHITECTURE.md) for module and content import boundaries.
