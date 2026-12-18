# OfflinePay

OfflinePay is a 100% offline Android UPI payment assistant built with Kotlin and Jetpack Compose. It enables QR scanning, on-device fraud risk checks, NPCI `*99#` USSD payment handoff, offline balance checks, and local transaction history without any internet or network permissions.

## Key Features

- **Zero-Internet Architecture**: `INTERNET` and `ACCESS_NETWORK_STATE` permissions are explicitly stripped in `AndroidManifest.xml` (`tools:node="remove"`).
- **Offline QR & Contact Target Resolution**:
  - CameraX + bundled ML Kit barcode scanning (`ScanScreen`) with flashlight toggle and gallery QR import.
  - Contact picker (`ACTION_PICK`) without requiring `READ_CONTACTS` permission.
- **USSD handoff** uses `*99*1*3#` for UPI IDs and `*99*1*1#` for contacts. The app copies the recipient for pasting into the phone prompt. If a shortcut fails, the retry dialog offers the `*99#` menu.
- **Payment history** stores each attempt before opening the dialer. Interrupted attempts reopen without redialing. Choose **Check later in History** to defer the decision. Tap a pending record to review it.
- **Duplicate warnings** appear for the same normalized recipient and amount when an attempt is pending or was confirmed in the last ten minutes. Check bank activity before retrying.
- **Personal records** show user-reported outcomes. OfflinePay cannot verify a bank transfer or an entered reference. Only user-confirmed payments count toward spending and payee statistics.
- **On-Device Fraud Risk Engine (`FraudRiskEngine`)**:
  - Evaluates NPCI's ₹5,000 USSD limit, suspicious VPA/note keywords, historical spend anomalies, velocity checks, and trusted-payee overrides locally using Room.
- **Local History, Preferences & Localization**:
  - Room database (`transactions` and `payees` tables), CSV export (`Intent.ACTION_SEND`), and DataStore preferences for preferred bank SIM and per-app language switching (English, Hindi, Telugu).

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (navy background, blue controls and amber warnings)
- **Local Storage**: Room + DataStore Preferences
- **Scanning**: CameraX + ML Kit Barcode Scanning (bundled)
- **SDK**: `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`
- **Current Version**: `1.9.0` (`versionCode = 14`)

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

