# PilotSlot repair notes

## Changes in this repair pass
- Touch input now starts a spin only when the on-screen SPIN button is tapped; SPACE remains supported.
- Coin balance is persisted with LibGDX Preferences and saved after wagers and payouts.
- Added a visible SPIN button.
- JNI rejects null, malformed, oversized, or invalid payline input before calling the native engine.
- Added `test/engine_test.cpp` for native output invariants.

## Native engine test (host with a C++17 compiler)
From the project root:

```sh
c++ -std=c++17 -O2 test/engine_test.cpp -o engine_test
./engine_test
c++ -std=c++17 -O2 test/rtp.cpp -o rtp_test
./rtp_test
```

## Android build
Open this folder (the folder containing `settings.gradle`) in Android Studio or VS Code with Android tooling. Install Android SDK Platform 35, Android NDK, and CMake 3.22.1 or newer. Then run:

```sh
./gradlew :app:assembleDebug
```

A Gradle wrapper is not included in the supplied archive, so generate one from an installed Gradle distribution (`gradle wrapper --gradle-version 8.9`) before using the wrapper command. Android APK build has not been verified in this repair environment.

## Notes
The game remains a simulated, single-player slot game. The fixed wager and existing paytable/distribution were not changed. The RTP simulation is an estimate from the configured random distribution, not a guarantee for an individual session.
