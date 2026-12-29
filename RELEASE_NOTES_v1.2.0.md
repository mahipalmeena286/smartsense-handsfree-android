# SmartSense v1.2.0 – हिन्दी (Hindi) Language Support

`versionCode`: **6** | `versionName`: **1.2.0** | Package: `com.smartsense.handsfree` (Debug: `.debug`)

## What's New in v1.2.0
- **Complete Hindi (हिन्दी) Localization:** Every screen, card, bottom navigation tab, dropdown action, fingerprint-style enrollment wizard, calibration guide, earphone diagnostics, permissions, privacy, and about screen now supports natural Hindi alongside English.
- **Instant In-App Language Switcher:**
  - 1-tap **`हिं` / `EN`** quick toggle right next to the app subtitle on the Home Dashboard.
  - Full **`भाषा / Language`** selector (`System` / `English` / `हिन्दी`) at the top of Settings, persisted in DataStore.
- **Android 13+ Per-App Language Support:** Added `res/values-hi/strings.xml`, `res/xml/locales_config.xml`, `android:localeConfig`, and `LocaleManager` sync so Android System Settings, Accessibility description, and Notification channels follow your chosen language.
- **JVM-Safe Localization Engine:** Fixed the >255-parameter JVM `ClassFormatError` caught by unit tests by converting `AppStrings` to an `abstract class` with `EnglishStrings` / `HindiStrings` singletons.
- **Includes Everything from v1.1.0:** Fingerprint-style 4-step Eye & Hand enrollment + template matching, target app allowlist, Bluetooth/Earphone diagnostics, and 100% on-device privacy (zero `INTERNET` permission).

## Verification Summary
- Unit tests: **26 / 26 passed** (`0` failures, `0` errors) — includes `AppStringsTest`
- Debug APK (`SmartSense-v1.2.0-debug.apk`): `48 MB` — `apksigner` v2 verified — SHA-256: `b9d5a9556071494bfc53146be8b154a7473aa7f9e50316b5684665ee3badc3d8`
- Release APK (`SmartSense-v1.2.0-release.apk`): `27 MB` — `apksigner` v2 + v3 verified — SHA-256: `59617b8d895fcae18a4dd45c91532f63c2960000131e2d7024a5ac3801f9a0aa`
- Release AAB (`SmartSense-v1.2.0-release.aab`): `29 MB` — `bundletool validate` OK — SHA-256: `1092ec5b77dff47521497c31275e77f12595ae12c58fff3451ad074aec30e651`

*Note: Physical camera/Bluetooth/UI rendering on Android cannot run inside the headless Linux build VM.*
