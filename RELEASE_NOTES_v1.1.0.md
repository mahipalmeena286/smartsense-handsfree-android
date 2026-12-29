# SmartSense v1.1.0 – Fingerprint-Style Enrollment & Template Matching

`versionCode`: **5** | `versionName`: **1.1.0** | Package: `com.smartsense.handsfree` (Debug: `.debug`)

## What's New in v1.1.0
- **Fingerprint-Style Setup Gate (Eye & Hand Control):** Neither Eye Control nor Finger/Hand Control can turn ON until you complete a 4-step camera enrollment & verification scan (0% → 100%).
- **Eye Blink Enrollment (`EyeEnrollmentScreen`):**
  1. Scan relaxed open-eye baseline (EAR + blendshape).
  2. Record 3 deliberate blinks (ultra-short natural blinks rejected).
  3. Record 2 double blinks.
  4. Perform 1 live verification blink using your newly computed personal thresholds before unlocking Eye Control.
- **Hand Pose Enrollment (`HandEnrollmentScreen`):**
  1. Record steady **Scroll Down** pose (10 samples).
  2. Record distinct **Scroll Up** pose (duplicate/too-similar poses rejected).
  3. Record distinct **Stop / Pause** pose.
  4. Re-show your **Scroll Down** pose to verify accuracy and unlock Finger Control.
- **Exact Movement Template Memory (`GestureTemplateMatcher`):**
  - Stores compact scale- and translation-invariant 42-D numeric hand landmark vectors in DataStore (`enrolledTemplates`) — NO video or photos are saved or uploaded.
  - Real-time cosine similarity + margin matching prioritizes your exact enrolled poses before falling back to generic rules.
- **Updated UI Badges:** Dashboard, Calibrate Hub, Eye Settings, and Hand Settings clearly show `Enroll Req` / `Setup required` vs `Verified ✓`, with quick **Re-Record** buttons.
- **On-Device Privacy Guarantee:** Zero `INTERNET` permission, `allowBackup="false"`, 100% local MediaPipe inference.

## Verification Summary
- Unit tests: **24 / 24 passed** (`0` failures, `0` errors)
- Debug APK (`SmartSense-v1.1.0-debug.apk`): `48 MB` — `apksigner` v2 verified — SHA-256: `eca7aee597af847141af7f84786cceeb2e89ae991a9a2ee574b90cfd097d87b5`
- Release APK (`SmartSense-v1.1.0-release.apk`): `27 MB` — `apksigner` v2 + v3 verified — SHA-256: `0ccf6cd3be3bd3b41eec88239921fe9352ee9991da941481be98be2828cecd5d`
- Release AAB (`SmartSense-v1.1.0-release.aab`): `29 MB` — `bundletool validate` OK — SHA-256: `cee1a6713661fa7d8bd14a02a3ed17c0e0a961dba1bb1aae78d5d383b225d9d8`

*Note: Physical camera/Bluetooth hardware testing cannot run inside the headless Linux build VM. Please install `SmartSense-v1.1.0-debug.apk` (or release APK), grant Camera + Accessibility permissions, complete the 4-step Eye/Hand enrollment scan in good lighting, and test in your selected target apps.*
