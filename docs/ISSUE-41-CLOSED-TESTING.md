# Closed testing preparation

**Release hold.** Keep the earlier `dc75174` bundle on hold while the updated Cinema Empire budget and sourcing build completes physical QA. Use the budget and sourcing cases in the [manual checklist](ISSUE-41-MANUAL-TESTING.md) for the retest.

The existing Play app is `com.cinematycoonbid.game`. Closed Testing Alpha currently serves 1.2.0 (code 12), as reported by the app owner. The proposed update is 1.2.1 (code 13). Check App Bundle Explorer for any higher or already-used version code before signing the update.

The earlier APK used the Android debug certificate. Android compares the signing certificates when an APK has the same application ID as an installed app. An upload-key-signed bundle goes to Play, which signs the APK delivered to devices with the app signing key. That Play-delivered update is the path that preserves the installed app and its existing data. Leave the 1.2.0 app installed.

## Build and verify from the approved commit

If App Bundle Explorer confirms code 12 is the highest upload, the provided unsigned bundle already has the proposed code 13. To rebuild for a different code, set `PLAY_VERSION_CODE` to an unused value above the highest upload. Set `BUNDLETOOL_JAR` to the local bundletool executable JAR. Release and debug builds require API 24 or newer. The release targets API 36, which meets Play's Android update requirement effective August 31, 2026 and keeps the compatibility grant for LAN on Android 17. Compile SDK remains 37.

```sh
bash gradlew :app:testDebugUnitTest :app:lintRelease :app:bundleRelease \
  -PplayVersionCode="$PLAY_VERSION_CODE"
java -jar "$BUNDLETOOL_JAR" validate --bundle=app/build/outputs/bundle/release/app-release.aab
```

Sign locally with the registered Play upload keystore after checking the certificate for the alias. Keep the keystore outside the checkout. These commands prompt for passwords interactively. Set `UPLOAD_KEYSTORE` to the local keystore path, `UPLOAD_KEY_ALIAS` to its registered key alias, and `UNSIGNED_AAB` to the downloaded or rebuilt candidate.

```sh
(
set -eu
expected='72:F6:6A:A9:17:86:07:93:38:60:CD:BD:4D:B1:A7:BC:C2:B0:C5:97:A1:42:AD:B1:24:04:5D:95:24:04:F7:EE'
key_certificate=$(keytool -J-Duser.language=en -J-Duser.country=US -list -v \
  -keystore "$UPLOAD_KEYSTORE" -alias "$UPLOAD_KEY_ALIAS")
key_fingerprint=$(printf '%s\n' "$key_certificate" | awk '$1 == "SHA256:" {print $2; exit}')
if [ "$key_fingerprint" != "$expected" ]; then
  echo 'Upload key certificate does not match App integrity.' >&2
  exit 1
fi
signed='cinema-tycoon-closed-testing.aab'
jarsigner -keystore "$UPLOAD_KEYSTORE" -signedjar "$signed" "$UNSIGNED_AAB" "$UPLOAD_KEY_ALIAS"
jarsigner -verify "$signed"
bundle_certificate=$(keytool -J-Duser.language=en -J-Duser.country=US -printcert -jarfile "$signed")
bundle_fingerprint=$(printf '%s\n' "$bundle_certificate" | awk '$1 == "SHA256:" {print $2; exit}')
if [ "$bundle_fingerprint" != "$expected" ]; then
  echo 'Signed bundle certificate does not match App integrity.' >&2
  exit 1
fi
java -jar "$BUNDLETOOL_JAR" validate --bundle="$signed"
sha256sum "$signed"
)
```

The app signing certificate is the separate certificate used for device upgrades. Check the Play Console device catalog, Data safety, content rating, privacy policy and test-track declarations before submission. Microphone permission is optional and used for Auction audio controls. Internet access and local cleartext HTTP/WebSocket are needed for LAN party play. After an approved Play upload, check both edge-to-edge warnings again in Console against the new bundle.

For a local clean-install test on the same phone, run `bash gradlew :app:assembleDebug -PsideBySideDebug=true`. This produces `com.cinematycoonbid.game.qa` with its own data. Use the device checklist for the separate Play-signed upgrade with an existing career.

- [Google Play target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Android local network permission](https://developer.android.com/privacy-and-security/local-network-permission)
- [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756)
