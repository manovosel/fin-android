# FIN Android companion

The minimal native Android companion for a FIN installation. It pairs the phone with FIN and nothing else:
it scans the pairing QR code the FIN server console prints, redeems it, keeps the capture credential
encrypted with an Android Keystore key, and shows the pairing status.

FIN stays the main application. This app holds no budgeting, accounting or domain logic.

## Requirements

- JDK 17
- Android SDK with `platforms/android-34`, `build-tools/34.0.0` and `platform-tools` (`ANDROID_HOME`)
- Google Play services on the phone (the QR scan uses Google's code scanner, so no camera permission is needed)

## Build

```
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk` (debug-signed, no release signing).

## Install on a phone

```
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Pair a phone

1. On the FIN server console: `php api.php create-pairing --label="My phone"`. It prints a QR code that is
   valid for ten minutes and works once.
2. On the phone: open **FIN Companion** and tap **Scan pairing QR code**, then scan the QR code.

The screen shows *Not paired*, or *Paired with &lt;FIN host&gt;* and the pairing date. A failed or expired
pairing shows a plain error.

## Tests

```
./gradlew :app:testDebugUnitTest
```

JVM unit tests cover the QR-payload parsing and the redeem-response handling.

## Scope

Pairing only. Payment capture, notification access, mobile authentication and biometrics are separate,
later items; there is no FIN UI or WebView here.

## License

AGPL-3.0-or-later.

Copyright (C) 2026 Marijo Novosel.

The full license text is in [LICENSE](LICENSE).
