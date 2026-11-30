# iQOO Minimal Launcher (Olauncher-inspired)

A lightweight, distraction-free Kotlin + Jetpack Compose launcher tailored for **iQOO / vivo devices (such as the iQOO Z10x on Android 16 / OriginOS 6)**.

## Build an APK Without Android Studio

### Option 1: GitHub Actions (Zero Local Setup)
1. Push this project to a GitHub repository.
2. Open the **Actions** tab and run **Build Android APK** (or push to `main`/`master`).
3. Download `iQOO-Minimal-Launcher-debug` (`app-debug.apk`) directly to your iQOO Z10x and install it.

### Option 2: Command Line on Fedora / Linux (SDK + Gradle Only)
1. Install Java 17 and ADB:
   `sudo dnf install java-17-openjdk-devel android-tools`
2. Download the official Android Command-line Tools (`commandlinetools-linux-*.zip`), extract to `~/Android/Sdk/cmdline-tools/latest`, and accept licenses:
   `yes | sdkmanager --licenses && sdkmanager "platforms;android-36" "build-tools;35.0.0"`
3. Build and install via USB debugging:
   `export ANDROID_HOME=~/Android/Sdk && gradle assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk`
