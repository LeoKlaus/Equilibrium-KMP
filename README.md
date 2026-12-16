# Equilibrium-KMP

This is a new app to replace the old native iOS and Flutter apps for [Equilibrium](https://github.com/LeoKlaus/Equilibrium).
On iOS, not much has changed, the Android and Web builds have some bigger UI changes.

The iOS build is available through [TestFlight here](https://testflight.apple.com/join/dyzEZYMs), the web version is
bundled with the [latest hub version](https://github.com/LeoKlaus/Equilibrium/releases/latest).
There are currently no pre-built binaries for Android, so you will have to build the app yourself.

## Screenshots
![Screenshots from iOS, Android and Chrome](./screenshots/Screens.webp)


## Building the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and
options:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app:
    - Hot reload: `./gradlew :desktopApp:hotRun --auto`
    - Standard run: `./gradlew :desktopApp:run`
- Web app:
    - Wasm target (faster, modern browsers): `./gradlew :webApp:wasmJsBrowserDevelopmentRun`
    - JS target (slower, supports older browsers): `./gradlew :webApp:jsBrowserDevelopmentRun`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.
