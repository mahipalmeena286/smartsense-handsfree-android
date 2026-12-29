## SmartSense – AI Hands-Free Control v1.0.1

Major reliability & usability update fixing runaway/infinite scrolling and adding the **Target Apps** installed-app selector!

### What's Fixed & New
- **Fixed Runaway / Infinite Scrolling:**
  - Scrolling now ONLY runs when the screen is ON and an allowed app is open (never SmartSense itself, lockscreen/SystemUI, or Settings).
  - Tapping **Start Scrolling** inside SmartSense enters **`Waiting for App`** mode and begins automatically once you open an enabled app (like YouTube or Instagram).
  - Switching away from an enabled app or locking the phone immediately pauses/stops scrolling (`ACTION_SCREEN_OFF` receiver).
  - Eye/Hand `Pause / Resume` gestures no longer accidentally launch an endless auto-scroll loop when idle/stopped.
  - Cancelled gestures (when you touch the screen) no longer fire `fallbackNodeScroll`.
  - Fixed `continuousStartedAtMs` safety auto-stop timer check (`Long?` instead of `0L` sentinel); configurable 1–60 min timer (default 10 min).
  - Upgraded the floating indicator pill with explicit **`⏸/▶` Pause** and red **`■` Stop** buttons usable inside any app.
- **New Target Apps Selector (`Apps` tab):**
  - Lists all launchable installed apps on your phone (real icons, names, search bar, All / Selected / Popular filters).
  - Toggle ON/OFF which apps SmartSense can control (e.g., Instagram, YouTube, Chrome, Facebook, PDF readers).
  - Per-app scroll speed slider and one-tap **`Open`** button to launch & arm scrolling immediately.
- **Fixed Camera Handoff During Calibration:**
  - Opening Eye/Hand Calibration cleanly pauses the foreground service's CameraX binding and restores it automatically on exit.

### Build & Verification Summary
- **Unit Tests:** 19 / 19 passed (`EnginesUnitTest`: 3, `ScrollSafetyTest`: 4, `EyeBlinkStateMachineTest`: 7, `HandGestureClassifierTest`: 5)
- **Debug APK:** `SmartSense-v1.0.1-debug.apk` (`com.smartsense.handsfree.debug`, `versionCode=2`, v2 signed, SHA-256: `27070931cffd10067991b5f13b1084a54ccd2cc759afe4eab93b23ab7160ae17`)
- **Release APK:** `SmartSense-v1.0.1-release.apk` (`com.smartsense.handsfree`, `versionCode=2`, R8 minified, v2+v3 signed, SHA-256: `c88fb34b1efd80e397c3b61bd3391697066048d70daba949ddaa73167382539d`)
- **Release AAB:** `SmartSense-v1.0.1-release.aab` (`com.smartsense.handsfree`, `versionCode=2`, `bundletool validate` PASSED, SHA-256: `baf2cba5a4b6722ccee63a84c3100e5b10d7eeac138edb2c7e1f9d35119c1881`)
