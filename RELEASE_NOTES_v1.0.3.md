## SmartSense – AI Hands-Free Control v1.0.3

Critical root-cause fixes discovered from live device testing!

### Critical Bugs Fixed
1. **Removed accidental blind timer scrolling from `Open` and `Start` buttons:**
   - Previously, tapping **Open** on an app in **Target Apps** or tapping the green **Start** button started a blind continuous timer loop (`scrollEngine.startContinuous()`) that scrolled even when the camera was completely covered!
   - Now **Start AI Control** and **Open** ONLY start real AI tracking (**Eye / Hand / Earphone**) — zero blind timer scrolling.
   - Continuous timer auto-scroll is cleanly isolated inside **Scroll Settings → Optional Auto-Scroll Timer (No Camera)** (OFF by default).

2. **Fixed catastrophic 30-FPS `ForegroundService` AudioFocus/Notification spam:**
   - Previously, `orchestrator.uiState.collectLatest` fired on every camera frame (15–30x/sec), repeatedly calling `earphoneController.start()` (`requestAudioFocus` + spawning `AudioTrack` threads!) and `nm.notify()`. This choked Android's `AudioService` and notification manager, breaking Bluetooth buttons and live tracking.
   - Now uses `.map { ServiceSnapshot(...) }.distinctUntilChanged()` so `start()`, camera re-binding, and notification updates only fire on real state transitions.

3. **Android 14/15 Camera FGS Promotion & Universal `YUV_420_888` Format:**
   - Re-promotes Foreground Service type to include `FOREGROUND_SERVICE_TYPE_CAMERA` when camera permission is granted after service start.
   - Switched CameraX `ImageAnalysis` to universal `YUV_420_888` to avoid row-stride issues on mid-range camera HALs.
   - Added live **FPS** indicator on Dashboard and **Recent Hardware Events** history + **Accessibility Key Hook / Service Running / BT Button Focus** checklist on **Earphone Control**.

### Build & Verification Summary
- **Unit Tests:** 20 / 20 passed (`EnginesUnitTest`: 3, `ScrollSafetyTest`: 4, `EyeBlinkStateMachineTest`: 8, `HandGestureClassifierTest`: 5)
- **Debug APK:** `SmartSense-v1.0.3-debug.apk` (`com.smartsense.handsfree.debug`, `versionCode=4`, v2 signed, SHA-256: `4c39c54dbfc40548f948ede2f668abedacf6186e3a40a0952bf8e394d9384aaf`)
- **Release APK:** `SmartSense-v1.0.3-release.apk` (`com.smartsense.handsfree`, `versionCode=4`, R8 minified, v2+v3 signed, SHA-256: `784e0e0d3c28ade7d92590ba34fac4e358b9b0554b476f7287911cc25ffc19f7`)
- **Release AAB:** `SmartSense-v1.0.3-release.aab` (`com.smartsense.handsfree`, `versionCode=4`, `bundletool validate` PASSED, SHA-256: `ecd18f543910e576b09d8a71f5d10224f9db05349d647f92bb31358d61f7f5cb`)
