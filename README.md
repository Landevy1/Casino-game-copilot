# Pilot Slot

Pilot Slot is a LibGDX Android slot-game demo with a C++ reel engine.

## Build

Install JDK 17, Android SDK Platform 35, NDK `27.0.12077973`, and CMake 3.22.1, then run:

```sh
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Native engine checks

```sh
c++ -std=c++17 -O2 test/engine_test.cpp -o /tmp/engine_test
/tmp/engine_test
c++ -std=c++17 -O2 test/rtp.cpp -o /tmp/rtp_test
/tmp/rtp_test
```

GitHub Actions runs the Android build and native engine checks on pushes to `main`, pull requests, or manual dispatch. The debug APK is uploaded as a workflow artifact.
