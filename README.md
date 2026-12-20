# KharchaTracker

Offline Android app for tracking expenses, income, and money given to or received from other people.

## Features

- Record expenses and income with a date, amount, currency, and note.
- Keep totals and balances separate for each currency.
- Track money given to or received from each person, with a running history and net balance.
- Export a PDF statement with the entries and the per-person lending/borrowing summary.
- Require the phone's own biometric or screen lock when the app opens, and after it has been in the background for one minute.
- Store records locally on the device. The app has no Internet permission, account, or cloud sync.

## Screenshots

### Expense and income list

![KharchaTracker main screen](docs/screenshots/kharcha-main.png)

### Udhaar ledger

![KharchaTracker udhaar ledger](docs/screenshots/kharcha-udhaar.png)

## Build

The build script uses the Android SDK build tools directly. Gradle and Android Studio are not required.

Requirements:

- JDK 17
- Android SDK Platform 34
- Android SDK Build Tools 34.0.0

Set the SDK and JDK paths, then run the build script:

```bash
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
export JAVA_HOME="/path/to/jdk-17"
./build.sh
```

The first build needs a signing keystore password in the `KS_PASS` environment variable. The script creates a signing keystore under `keys/` if none is supplied. Keep the keystore and its password private and backed up; they are needed to sign updates. The `.gitignore` excludes keys, generated build files, and APKs.

The APK is written to `build/KharchaTracker-v1.0.apk`.

## Install

Build the APK, transfer it to an Android 7.0 or newer device, and install it with Android's package installer. Keep the same signing keystore for future updates.

## Tests

Run the JVM logic tests with:

```bash
./run-tests.sh
```

The included test report describes the coverage. The real device-lock prompt and Android PDF save screen need testing on a physical device.

## License

License: MIT. See [LICENSE](LICENSE).
