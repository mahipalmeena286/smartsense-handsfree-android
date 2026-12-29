# SmartSense – AI Hands-Free Control

Production-quality native Android application (Kotlin + Jetpack Compose + Material 3 + CameraX + MediaPipe Tasks Vision + MediaSession + AccessibilityService) for hands-free smartphone control using three independent, simultaneous control systems.

## Three Control Systems

1. **Eye & Eyelid Gesture Control (MediaPipe Face Landmarker)**
   - Uses bundled `face_landmarker.task` (100% on-device) fusing eye blendshapes (`eyeBlinkLeft`, `eyeBlinkRight`) with 6-point Eye Aspect Ratio (EAR).
   - Single blink → Scroll Down
   - Double blink → Scroll Up
   - Long eye closure → Pause / Resume scrolling
   - Left eye wink → Previous action
   - Right eye wink → Next action
   - Long blink → Configurable custom action
   - Includes guided 6-second eye calibration, anti-false-blink filtering, sensitivity/timing sliders, and floating indicator pill.

2. **Earphone & Headphone Button Control (MediaSession + AudioManager)**
   - Wired, USB-C, Bluetooth, and compatible TWS earbuds support via `MediaSessionCompat`, `MediaButtonReceiver`, `AudioDeviceCallback`, and volume observer.
   - Single press → Play / Pause
   - Double press → Next
   - Triple press → Previous
   - Long press → Back
   - Volume + / Volume - → Adjust media volume
   - Custom button remapping, live detected-button badges, and direct fallback controls.
   - *Note*: Some Bluetooth/TWS manufacturers reserve triple-press or long-press for voice assistants/ANC firmware features. Unsupported keys are clearly indicated rather than claimed universally.

3. **AI Finger & Hand Gesture Control (MediaPipe Hand Landmarker)**
   - Uses bundled `hand_landmarker.task` (21 landmarks + handedness, 100% on-device).
   - 8 static poses: Index Up (Scroll Up), Index Down (Scroll Down), Two Fingers Up (Next), Two Fingers Sideways (Previous), Open Palm (Stop Scrolling), Closed Fist (Pause/Resume), Thumb Up (Play/Resume), Thumb Down (Back).
   - 4 dynamic swipes: Move Up, Move Down, Move Left, Move Right.
   - Includes left/right hand filtering, confidence meter, hold activation delay, cooldown, and calibration.

## Smart Scrolling & Multi-Mode Priority

- Continuous automatic scrolling with smooth acceleration ramp, direction toggle, presets (Very Slow to Very Fast), and per-app speed profiles (YouTube, Instagram, Facebook, Chrome, Firefox, Adobe PDF Reader).
- Configurable priority arbitration (`Earphone` / `Finger` / `Eye`) with cross-mode conflict guard and stop/pause protection.

## Privacy Guarantee

- 100% on-device inference (no `INTERNET` permission required).
- Camera frames are analyzed transiently in RAM and immediately recycled.
- Zero facial images or video frames are stored or uploaded.
- Android cloud backup is disabled (`allowBackup="false"`).
- CameraX releases the camera immediately when Eye & Finger Control are disabled.

## Build Commands

```bash
./gradlew clean
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew bundleRelease
```

## Signing Configuration

Release builds look for signing credentials in either environment variables or an untracked `keystore.properties` file at the project root:

```properties
storeFile=/path/to/smartsense-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=smartsense
keyPassword=YOUR_KEY_PASSWORD
```

Environment variable equivalents:
- `SMARTSENSE_KEYSTORE_PATH`
- `SMARTSENSE_KEYSTORE_PASSWORD`
- `SMARTSENSE_KEY_ALIAS`
- `SMARTSENSE_KEY_PASSWORD`

Generate a keystore with:

```bash
keytool -genkeypair -v -keystore smartsense-release.jks \
  -alias smartsense -keyalg RSA -keysize 2048 -validity 10000
```

Verify APK signatures with:

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/debug/app-debug.apk
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```
