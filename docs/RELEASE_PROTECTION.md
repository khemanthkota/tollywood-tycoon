# Release and local content protection

## Release builds

R8 optimization is off from 1.2.4. In 1.2.3 it was limited to some packages with the experimental `packageScope` setting, and the release crashed on a real phone with `IllegalAccessError: Class kotlin.text.e extended by class lp2 is inaccessible`. App class names are therefore readable in the APK. The release QA workflow checks required assets and bridge strings, then installs the release build on an emulator and opens each game. Do not turn optimization on again unless that step passes. Also exercise the release on a phone, hotspot, TV and existing careers before publishing.

## Imported content packs

The portable source JSON is unchanged. On import the application validates the entire pack, then encrypts its private stored copy using AES-256-GCM, with a fresh randomized IV and authenticated format header. The key is created in AndroidKeyStore for the installation; neither the APK nor the exported JSON contains that key. The stored file is excluded from backups. An existing valid plaintext pack migrates atomically on load; unsuccessful migration retains the original. An unreadable or tampered store is not silently deleted. Re-import the original source if the device key is unavailable. Keep your portable original separately; it is not encrypted by this application. Content-pack removal restores default presentation without changing career saves.

## Boundaries and follow-up

- This does not encrypt the Git repository, packaged HTML/JavaScript, film datasets, or career saves. Offline executable content can ultimately be inspected; obfuscation is not secrecy.
- Repository visibility is an owner decision. Never publish release mappings alongside distributable builds.
- Career-save encryption backend is staged in QA; normal player saves remain unchanged until portable recovery and explicit opt-in are validated.
- Content packs currently overlay native themes, existing profiles and supported building/equipment/stage artwork; new roster identities, other asset types and web-game theme integration remain separate features.

## Imported 3D preview assets

Building, film-set and camera files use separate atomic encrypted copies in the app's no-backup storage with authenticated category markers. Category swaps, damaged files and invalid replacement imports are rejected. Raw user geometry is decoded only by the bounded CPU preview parser. A reviewed eligible model may optionally appear in the existing CPU gameplay scene, subject to the model guide's strict limits; no imported GLB is passed to a native renderer. Original GLB files remain portable plaintext; bundled assets and executable scripts are not encrypted by this feature.

## Release asset boundary gate

Release APK verification rejects authoring source files, source maps, imported encrypted stores, authoring/staging paths and unexpected bundled GLBs under assets/. This prevents accidental production distribution of development inputs, not extraction of required browser assets. The three bundled studio models and required HTML/JS remain available. Do not rely on local encryption for secrecy of executable assets; private repository ownership is still a separate decision.

See the [folder architecture audit](FOLDER_ARCHITECTURE.md) for module and content import boundaries.

## Career-save encryption migration (phase 28, backend only)

The version-1 career JSON can be wrapped in an authenticated AES-256-GCM envelope under a separate AndroidKeyStore alias. Each encryption uses a fresh IV and authenticates the career slot. The explicit internal migration method validates the existing JSON, reads back the encrypted payload for exact equality, then replaces the same preference value in one commit. Stale writers, unreadable envelopes, wrong keys and cross-slot swaps are rejected; subsequent successful saves for protected slots stay encrypted. No normal gameplay path calls migration yet. Normal saves and backups remain unchanged.

Device-bound keys cannot reliably survive app data removal, uninstall or device transfer. The encrypted preference may be included in current Android backups but the installation key is not portable. Do not enable player-facing migration until an independent portable recovery/export and restore path has been implemented and tested; an encrypted copy alone is not a usable cross-device backup. Keep legacy saves untouched until then. QA uses isolated disposable career slots.

## Portable career backup and restore (phase 29)

Cinema Empire career menu: Export encrypted backup or Restore encrypted backup. Backups use a passphrase of 12–256 characters, PBKDF2-HMAC-SHA256 (600,000 iterations and fresh 16-byte salt) and AES-256-GCM with a fresh IV. The portable file does not depend on AndroidKeyStore. It preserves the exact version-1 career JSON, cash journal and tutorial preference; restoration validates the entire payload before creating a separate slot. Existing slots are never replaced. The 32 MiB plaintext payload limit applies to backup only, not gameplay saves. Passphrases are not persisted; there is no reset or recovery if both password and accessible original career are lost. Keep the file and passphrase separately and test restoration before deleting an original career.

Normal local career encryption remains disabled by default; the recovery feature is being validated before any player-facing migration toggle. Restoring creates a normal local career under the existing save policy. Unsupported crypto providers and unreadable files fail closed.

If a local career is unreadable, its slot remains listed as unavailable instead of blocking the career menu. The player can restore a portable backup independently; the unreadable original is not automatically deleted.

## Player-directed local career encryption (phase 30)

Phases 28 and 29 passed hosted build and device validation. The career menu now provides Protect local career for accessible unencrypted careers, and a Local save encrypted status for protected ones. Choose a passphrase and save a recovery file. The app closes the file, reopens it, compares the exact encrypted bytes, authenticates and decodes it, then compares the current career JSON and tutorial setting under the save lock. Only then may the existing explicit migration run. If anything changes or fails, success is not reported. This does not prove a cloud provider has synchronized the backup to its server; retain a separate copy and verify recovery. A failed preference commit triggers best-effort rollback. There is no automatic migration or plaintext downgrade.

The portable backup captures only that moment in time. Export fresh backups periodically and retain the passphrases; uninstalling, clearing app data, or changing phones can remove the installation key. An imported career is independent and starts with normal local saves. Protect it separately if desired. Physical document-provider behavior remains a release QA gate.

## Recovery validation (phase 31)

Both normal exports and protection-gated exports now use the same close/reopen/exact-byte verification path. A provider that cannot reopen a destination, writes an incomplete file, returns different data or fails closing the writer is not reported as a successful export. The verification callback runs only after these checks. Local encryption also authenticates the verified file and compares it against the current career under the save lock. Regression coverage includes a local ContentResolver document stream and independent PBKDF2/AES-GCM reference ciphertext with a multilingual passphrase. The backup dialog detects unavailable cryptographic algorithms and disables backup operations rather than substituting weaker algorithms. Old Android providers and physical document pickers still require compatibility testing; remote synchronization is not proven by local readback.

## QA delivery gate (phase 33)

The hotspot workflow runs `tools/verify_qa_apk.sh` before uploading its side-by-side QA APK. It checks the commit-qualified filename, ZIP integrity, Android SDK signature verification, expected debug-only application ID, exact HTML/JS/CSS/GLB source paths, absence of authoring/private files, and generates a SHA-256 checksum sidecar. This is a QA/debug signature, not a production signing credential. The protected release workflow continues to build an unsigned optimized release without publishing the mapping or APK. Final hosted validation pending.
