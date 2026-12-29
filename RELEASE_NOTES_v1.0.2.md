## SmartSense – AI Hands-Free Control v1.0.2

Root-cause fixes for **non-stop scrolling** and **Bluetooth / TWS earphone button control**!

### Root Causes Fixed
1. **Looking-down & Natural Blink Scroll Loop Fixed (`EyeBlinkStateMachine.kt`)**
   - Raised blendshape threshold (`~0.68–0.78`) so looking down at your phone (`0.45–0.55`) no longer registers as closed eyes.
   - Tightened default `minBlinkMs = 240 ms`, `gestureCooldownMs = 1300 ms`, `sensitivity = 0.40`.
   - Added open-eye recovery window (`>= 120 ms` clearly open before counting a new blink) and strict dual EAR + blendshape agreement.
   - Blocked Android Home launchers via `CATEGORY_HOME` query so home screens never scroll.
   - Floating red `■` Stop button now halts scrolling and all active modes cleanly when needed.

2. **Bluetooth / TWS Earphone Control Fixed (`EarphoneController.kt`, `SmartSenseMediaButtonReceiver.kt`, `SmartSenseAccessibilityService.kt`)**
   - Configured explicit `MediaButtonReceiver` `PendingIntent` + `PlaybackStateCompat.STATE_PLAYING` so Android 12–15 routes AVRCP Bluetooth button presses to SmartSense.
   - Added `AudioFocusRequest` + one-shot 50ms silent `AudioTrack` prime so Android's `MediaSessionService` registers SmartSense as the active media session.
   - Fixed self-feedback loop in `sendMediaKey` (`isActive = false` + 550ms suppress window) so forwarded Play/Pause/Next/Prev reaches YouTube/Spotify/etc.
   - Processed `ACTION_MEDIA_BUTTON` broadcasts synchronously inside `onReceive` (no Android 12+ foreground start delay).
   - Added `flagRequestFilterKeyEvents` + `AccessibilityService.onKeyEvent` to catch headset & volume keys globally across apps.
   - Added **BT Button Focus**, **Acquire Bluetooth Button Focus** button, **Live Raw Hardware Signal** log, and Bluetooth profile proxy earbud-name lookup on `EarphoneConfigScreen`.

### Build & Verification Summary
- **Unit Tests:** 20 / 20 passed (`EnginesUnitTest`: 3, `ScrollSafetyTest`: 4, `EyeBlinkStateMachineTest`: 8, `HandGestureClassifierTest`: 5)
- **Debug APK:** `SmartSense-v1.0.2-debug.apk` (`com.smartsense.handsfree.debug`, `versionCode=3`, v2 signed, SHA-256: `e1e370b5e89621f20403add645ff9e609d1f3d6ea714c32d436547bc15be0161`)
- **Release APK:** `SmartSense-v1.0.2-release.apk` (`com.smartsense.handsfree`, `versionCode=3`, R8 minified, v2+v3 signed, SHA-256: `a85d498a6e159b64e9b915083dc5d5f65d4eec362a95488d2f53a448d526f209`)
- **Release AAB:** `SmartSense-v1.0.2-release.aab` (`com.smartsense.handsfree`, `versionCode=3`, `bundletool validate` PASSED, SHA-256: `7bc730a7ab9bb3b55d07beba3f4ae56d38c0c9d06e738931ede52c8a6c389dea`)
