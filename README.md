# OfflinePay

OfflinePay is a 100% offline Android UPI payment assistant built with Kotlin and Jetpack Compose. It enables QR scanning, on-device fraud risk checks, NPCI `*99#` USSD payment handoff, offline balance checks, and local transaction history without any internet or network permissions.

## Key Features

- **Zero-Internet Architecture**: `INTERNET` and `ACCESS_NETWORK_STATE` permissions are explicitly stripped in `AndroidManifest.xml` (`tools:node="remove"`).
- **Offline QR & Contact Target Resolution**:
  - CameraX + bundled ML Kit barcode scanning (`ScanScreen`) with flashlight toggle and gallery QR import.
  - Contact picker (`ACTION_PICK`) without requiring `READ_CONTACTS` permission.
- **Smart USSD (`*99#`) Payment Handoff**:
  - UPI IDs route directly via `*99*1*3#` (`UssdMmiBuilder.USSD_UPI_PATH`) with automatic clipboard copy so merchant VPAs and soundboxes are preserved.
  - Mobile numbers route via direct MMI `*99*1*1*{mobile}*{amount}#`.
  - Direct auto-dialing via `Intent.ACTION_CALL` (with `Intent.ACTION_DIAL` fallback if `CALL_PHONE` permission is denied) for both payments and `*99*3#` balance checks.
- **Post-Call Verification & Minimal Receipt**:
  - `UssdPendingScreen` holds until the user confirms USSD completion before recording the transaction.
  - `PaymentSuccessScreen` provides a minimal merchant proof card and allows saving the real NPCI/bank Reference ID (RefId/UTR) from the USSD confirmation dialog.
- **On-Device Fraud Risk Engine (`FraudRiskEngine`)**:
  - Evaluates NPCI's ₹5,000 USSD limit, suspicious VPA/note keywords, historical spend anomalies, velocity checks, and trusted-payee overrides locally using Room.
- **Local History, Preferences & Localization**:
  - Room database (`transactions` and `payees` tables), CSV export (`Intent.ACTION_SEND`), and DataStore preferences for preferred bank SIM and per-app language switching (English, Hindi, Telugu).

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (dark minimalist theme)
- **Local Storage**: Room + DataStore Preferences
- **Scanning**: CameraX + ML Kit Barcode Scanning (bundled)
- **SDK**: `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`
- **Current Version**: `1.8.2` (`versionCode = 10`)

## Permissions Declared

Only the following permissions are declared in `app/src/main/AndroidManifest.xml`:
- `android.permission.CAMERA` (QR scanning)
- `android.permission.CALL_PHONE` (direct `*99#` USSD dialing; falls back to `ACTION_DIAL` if denied)
- `android.permission.POST_NOTIFICATIONS` (payment guide notification during USSD handoff)

`INTERNET` and `ACCESS_NETWORK_STATE` are explicitly removed.

## Project Structure

```text
app/src/main/java/com/offlinepay/
├── data/
│   ├── local/           # Room database, DAOs, entities, DataStore preferences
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

## Build & Test

Run unit tests:
```powershell
.\gradlew.bat test
```

Build debug APK:
```powershell
.\gradlew.bat assembleDebug
```

The generated APK is located at `app/build/outputs/apk/debug/app-debug.apk`.

