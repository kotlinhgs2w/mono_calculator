# MONO Calculator

Native Android calculator with a monochrome double-outline / liquid-glass inspired interface.

## Build APK
The GitHub Actions workflow builds a debug APK on every push to the default branch and on manual runs:
1. Open **Actions**.
2. Select **Android APK** and run it (or wait for the push build).
3. Open the successful run and download the **MONO-Calculator-debug** artifact.
4. Extract the ZIP and install `app-debug.apk` on an Android device.

## Features
- Basic arithmetic with normal operator precedence and parentheses-ready expression parsing.
- Decimal input, percent, clear, backspace, sign toggle and copy result.
- Dot-matrix-style display and monochrome glass-effect buttons.
- No internet permission and no third-party runtime dependencies.

The workflow creates a debug APK for testing. A signed release build is needed for Play Store distribution.
