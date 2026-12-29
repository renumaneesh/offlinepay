# OfflinePay

OfflinePay is a 100% offline Android UPI payment assistant built with Kotlin and Jetpack Compose. It enables offline QR scanning, on-device fraud risk checks, NPCI `*99#` (NUUP) USSD payment handoff, offline balance checks, and local transaction history without any internet or network permissions.

---

## Project Status Summary

| Metric | Current State |
| :--- | :--- |
| **Latest Version** | `1.9.0` (`versionCode = 14`) |
| **Platform / SDK** | Android (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`) |
| **Language & UI** | Kotlin + Jetpack Compose (Material 3 dark navy/blue theme) |
| **Network Access** | **Zero** (`INTERNET` and `ACCESS_NETWORK_STATE` stripped) |
| **Local Persistence** | Room Database (`version = 4` with `migration3To4`) + DataStore Preferences |
| **Unit Tests** | **74 / 74 passing** (`.\gradlew.bat test`) |
| **Localization** | English (`values`), Hindi (`values-hi`), Telugu (`values-te`) |

---

## End-to-End Payment Flow

```text
ScanScreen (CameraX QR / Gallery QR / Contact Picker / Balance *99*3#)
        │
        ▼
ConfirmationScreen (Editable Amount, Note, Trusted Payee, On-Device FraudRiskEngine)
        │
        ▼
UssdHandoffDialog (Duplicate 10-min Check + Clipboard Copy + CALL_PHONE / ACTION_DIAL)
        │  Dials *99*1*3# (UPI ID) or *99*1*1# (Mobile Number)
        ▼
UssdPendingScreen (Persisted in Room; recovers on app restart; Defer / Confirm / Cancel)
        │
        ▼
PaymentSuccessScreen (Personal record + optional Bank Ref ID / UTR entry) ──▶ HistoryScreen
```

---

## Key Features

- **Zero-Internet Architecture**: `INTERNET` and `ACCESS_NETWORK_STATE` permissions are explicitly stripped in `app/src/main/AndroidManifest.xml` (`tools:node="remove"`).
- **Offline QR & Contact Target Resolution**:
  - CameraX + bundled ML Kit barcode scanning (`ScanScreen`) with flashlight toggle and gallery QR import.
  - Contact picker (`Intent.ACTION_PICK`) with 10-digit Indian mobile normalization (`ContactNormalizer`) and no `READ_CONTACTS` permission.
- **Smart NPCI `*99#` USSD Handoff**:
  - Routes all UPI IDs via `*99*1*3#` (`UssdMmiBuilder.USSD_UPI_PATH`) and mobile numbers via `*99*1*1#` (`UssdMmiBuilder.USSD_MOBILE_PATH`), avoiding carrier VoLTE truncation of chained MMI parameters.
  - Automatically copies the recipient UPI ID or mobile number to the clipboard for quick pasting into the system USSD prompt.
  - Uses `Intent.ACTION_CALL` when `CALL_PHONE` is granted (with `Intent.ACTION_DIAL` fallback) for payments and `*99*3#` bank balance checks (`DialerHelper`).
- **Pending Payment Recovery & Duplicate Protection**:
  - Writes each payment attempt to Room (`pending = 1`) before launching the dialer (`PaymentRepositoryImpl.beginPayment`).
  - Interrupted sessions automatically reopen on `UssdPendingScreen` on relaunch, or can be deferred via **Check later in History**.
  - Warns users about potential duplicate payments for the same normalized recipient and amount within a 10-minute window (`TransactionDao.hasDuplicate`).
- **On-Device Fraud Risk Engine (`FraudRiskEngine`)**:
  - Evaluates NPCI's ₹5,000 USSD transaction limit, impersonation/phishing VPA keywords (with minimum `HIGH` risk floor), suspicious note keywords (minimum `MEDIUM` risk floor), historical spend anomalies, 1h/24h velocity checks, and trusted-payee overrides locally.
- **Local History, Preferences & Export**:
  - Room database (`transactions` and `payees` tables), CSV export via `Intent.ACTION_SEND`, DataStore preferences for preferred bank SIM (`SIM 1`, `SIM 2`, `Always Ask`), in-app language switcher, and an offline `*99#` FAQ.

---

## Security, Privacy & Permissions

Only three runtime/manifest permissions are declared in `app/src/main/AndroidManifest.xml`:
- `android.permission.CAMERA` — offline QR code scanning.
- `android.permission.CALL_PHONE` — direct `*99#` USSD dialing (falls back to `ACTION_DIAL` if denied).
- `android.permission.POST_NOTIFICATIONS` — local status-bar guide notification during USSD handoff.

Explicitly excluded/removed:
- `INTERNET` and `ACCESS_NETWORK_STATE` (`tools:node="remove"`).
- `READ_CONTACTS`, `RECEIVE_SMS`, and `BIND_ACCESSIBILITY_SERVICE` (kept out so sideloaded APKs install cleanly without Google Play Protect blocks).

---

## Evolution & Version History

| Version | Milestone | Highlights |
| :--- | :--- | :--- |
| **Phases 1–6** | Core Foundation | CameraX + ML Kit QR scan, UPI parser, Confirmation UI, Contact picker, Room DB + History, `*99*3#` balance check, `FraudRiskEngine`, USSD handoff, Settings, CSV export, EN/HI/TE localization. |
| **v1.7 – v1.7.1** | Direct UPI Path | Routed all VPAs (including numeric `@ybl`/`@paytm` IDs) through `*99*1*3#`; removed experimental Accessibility Service to clear Play Protect blocks. |
| **v1.8 – v1.8.2** | Auto-Dial & Pending Flow | Added `ACTION_CALL` auto-dialing (including `*99*3#` balance check), `UssdPendingScreen`, and `PaymentSuccessScreen` with manual RefId storage; removed `RECEIVE_SMS` to clear Play Protect blocks. |
| **v1.8.3 – v1.8.5** | Contact USSD Fix | Unified all contact payments on short `*99*1*1#` + clipboard copy + `ACTION_CALL` after testing carrier truncation of chained MMI strings. |
| **v1.9.0** | Recovery & Safety | Room DB v4 (`migration3To4`) for persistent pending recovery, 10-minute duplicate payment warning, `FraudRiskEngine` risk floors, honest self-reported receipt copy, and blue/navy UI refresh. |

---

## Known Limitations & Future Scope

- **Merchant App / Soundbox Delay**: USSD (`*99#`) credits the recipient's bank account over cellular rails, and both parties receive bank SMS offline, while third-party payment app histories and speaker boxes rely on cloud webhooks over internet.
- **Self-Reported Confirmation**: Because Android `ACTION_CALL`/`ACTION_DIAL` does not return USSD session results and `RECEIVE_SMS`/`AccessibilityService` are excluded for sideload safety, OfflinePay records user-confirmed outcomes rather than bank-verified settlement.
- **Pending Polish**:
  - Sync `values-hi/strings.xml` and `values-te/strings.xml` with the updated `v1.9.0` English copy.
  - Add automated DAO/migration tests covering `migration3To4` and `PaymentRepositoryImpl` pending/duplicate flows.

---

## Project Structure

```text
app/src/main/java/com/offlinepay/
├── data/
│   ├── local/           # AppDatabase (v4), DAOs, entities, DataStore preferences
│   └── repository/      # PaymentRepositoryImpl
├── di/                  # Manual AppContainer DI
├── domain/
│   ├── engine/          # FraudRiskEngine
│   ├── model/           # PaymentTarget, UpiPayload, RiskAssessment
│   └── repository/      # PaymentRepository interface
├── ui/
│   ├── components/      # RiskBanner, ViewfinderOverlay
│   ├── confirm/         # ConfirmationScreen, UssdHandoffDialog, UssdPendingScreen
│   ├── history/         # HistoryScreen
│   ├── scan/            # ScanScreen, CameraPreview
│   ├── settings/        # SettingsScreen
│   ├── success/         # PaymentSuccessScreen
│   ├── theme/           # Color, Theme, Type
│   └── MainActivity.kt
└── util/                # UpiParser, UssdMmiBuilder, DialerHelper, ContactNormalizer,
                         # PayeeNormalizer, LocaleHelper, PaymentNotificationHelper
```

---

## Build & Test

Run all unit tests (`74` tests):
```powershell
.\gradlew.bat test
```

Build debug APK:
```powershell
.\gradlew.bat assembleDebug
```

The generated APK is located at `app/build/outputs/apk/debug/app-debug.apk`.
