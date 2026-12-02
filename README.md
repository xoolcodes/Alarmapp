# Alarmapp

## Tap to Wake

Tap to Wake is a native Android alarm app. Pair an NFC card, choose a time, and
the alarm rings with a full-screen prompt until the paired card is scanned.
The alarm notification and sound continue if the screen is dismissed; Android
still allows the user to go Home, force-stop the app, or change system settings.

### Build

Install Android SDK command-line tools and accept the SDK licenses, then install
Android platform 37 and build-tools 37.0.0. Set `ANDROID_HOME` to the SDK path.
With Java 17 or newer available, build the debug APK using the checked-in wrapper:

```sh
export ANDROID_HOME="$HOME/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### NFC compatibility

The app pairs on the NFC tag's identifier, not by reading or copying its data.
This works with many NFC cards and tags that expose a stable identifier,
including compatible MIFARE cards. It cannot support every credential: some
cards hide or randomize identifiers, some require issuer keys, and low-frequency
125 kHz RFID cards are not NFC and cannot be read by a phone's NFC radio.
Android also cannot make an ordinary app impossible to leave or force-stop.