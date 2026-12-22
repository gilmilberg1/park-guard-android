# Park Guard

An Android app that notices when you start street parking in Pango and reminds you to stop it when you drive away.

- **Detecting parking:** an accessibility service reads only Pango's window (`com.unicell.pangoandroid`) and looks for words that mean parking is running or stopped. The words can be edited in the app's learn mode, which also records Pango's screen texts for tuning.
- **Detecting that you left:** the car's Bluetooth connecting, Google activity recognition (in a vehicle), or leaving a geofence around where parking started.
- **Alert:** a high-priority notification with sound and vibration and an "open Pango" button. It repeats every few minutes until you react. The app never stops parking by itself.
- **Fallbacks:** a manual "I started parking" button and a quick-settings tile.

Install the latest version: https://github.com/gilmilberg1/park-guard-android/releases/latest/download/ParkGuard.apk

The app is installed from that link, not from Google Play, because Play doesn't allow this use of accessibility.

## Building

`./gradlew assembleRelease` builds an unsigned APK. CI does this on every push. Release APKs are signed outside the repo with a private key that is never committed.
