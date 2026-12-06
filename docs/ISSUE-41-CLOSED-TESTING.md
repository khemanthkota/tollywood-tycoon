# Closed testing preparation

The existing Play app is `com.cinematycoonbid.game`. The proposed version name is 1.2.1. Repository history includes a 1.2.0 build with code 12 and a QA build with code 13. Play Console App Bundle Explorer is the source for the highest uploaded version code across tracks and past uploads.

The earlier APK used the Android debug certificate. Android compares the signing certificates when an APK has the same application ID as an installed app. An upload-key-signed bundle goes to Play, which signs the APK delivered to devices with the app signing key. That Play-delivered update is the path that preserves the installed app and its existing data. Leave the 1.2.0 app installed.

## Build and verify from the approved commit

Set `PLAY_VERSION_CODE` to an unused value above the highest code confirmed in Play Console, and `BUNDLETOOL_JAR` to the local bundletool executable JAR. The repository's default code 13 is used for the unsigned QA bundle only until confirmed. Release and debug builds use API 24 as their minimum. The release targets API 36, which meets Play's Android update requirement effective August 31, 2026 and keeps the compatibility grant for LAN on Android 17. Compile SDK remains 37.

```sh
bash gradlew :app:testReleaseUnitTest :app:lintRelease :app:bundleRelease \
  -PplayVersionCode="$PLAY_VERSION_CODE"
java -jar "$BUNDLETOOL_JAR" validate --bundle=app/build/outputs/bundle/release/app-release.aab
```

Sign locally or via a secure secret binding using the registered Play upload keystore. The following command prompts for passwords interactively. Keep the keystore outside the checkout. `UPLOAD_KEYSTORE` and `UPLOAD_KEY_ALIAS` identify the existing key.

```sh
jarsigner -keystore "$UPLOAD_KEYSTORE" \
  -signedjar cinema-tycoon-closed-testing.aab \
  app/build/outputs/bundle/release/app-release.aab "$UPLOAD_KEY_ALIAS"
jarsigner -verify -verbose -certs cinema-tycoon-closed-testing.aab
keytool -printcert -jarfile cinema-tycoon-closed-testing.aab
java -jar "$BUNDLETOOL_JAR" validate --bundle=cinema-tycoon-closed-testing.aab
sha256sum cinema-tycoon-closed-testing.aab
```

Compare the resulting signer SHA-256 against **App integrity → Upload key certificate**. The app signing certificate is the separate certificate used for device upgrades. Check the Play Console device catalog, Data safety, content rating, privacy policy and test-track declarations before submission. Microphone permission is optional and used by voice commands when requested. Internet access and local cleartext HTTP/WebSocket are needed for LAN party play. Verify the optional microphone declaration and LAN behavior on devices.

For a local clean-install test on the same phone, run `bash gradlew :app:assembleDebug -PsideBySideDebug=true`. This produces `com.cinematycoonbid.game.qa` with its own data. Use the device checklist for the separate Play-signed upgrade with an existing career.

- [Google Play target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Android local network permission](https://developer.android.com/privacy-and-security/local-network-permission)
- [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756)
