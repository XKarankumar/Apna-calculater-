# CUSTOM HISAB CALCULATOR

**Owner:** Hardik Kumar  
**Package Name:** `com.hardikkumar.simplesmscalculator`  
**Theme:** Strictly Monochrome (Black, White, and Grey)  
**Architecture:** Native Android Kotlin • Jetpack Compose (Material 3) • MVVM • Offline-First Room SQLite  

---

## Features

1. **10 Working Business Calculators**
   - सामान्य कैलकुलेटर (Standard Calculator with BODMAS & %)
   - प्रतिशत कैलकुलेटर (Percentage Calculator)
   - GST Calculator (Exclusive / Inclusive, CGST+SGST / IGST)
   - छूट Calculator (Discount & Stacked Discount)
   - लाभ / हानि Calculator (Profit & Loss + Margin %)
   - EMI Calculator (Monthly EMI, Principal/Interest Split, Amortization Schedule)
   - ब्याज Calculator (Simple & Compound Interest, Annual & Monthly Desi % modes)
   - KG कीमत Calculator (Quantity × Rate with decimal quantities & Budget → Weight)
   - वजन बदलें Calculator (Unit Converter with strict Mass vs Volume separation)
   - जोड़-घटाव Calculator (Running Parchaa / Tape Calculator)

2. **Custom Weight & Unit System**
   - Built-in Mass (`KG`, `GM`, `MG`, `TON`) and Volume (`L`, `ML`, `KL`) units kept strictly separated.
   - Add, edit, and delete custom units with configurable conversion factors.

3. **Udhaar & Jama Business Ledger + Audit Trail**
   - Customer profiles with opening balance, SMS consent toggle, and live remaining balance.
   - Automatic balance recalculation on every Udhaar / Jama entry.
   - Immutable Audit Log preserving previous snapshots on edits and soft-deletes.

4. **Real Android SMS Alerts & Scheduled Reminders**
   - Play-safe user-initiated SMS fallback (`ACTION_SENDTO` `smsto:`) plus optional direct `SmsManager` sending with carrier `SENT` / `DELIVERED` status tracking.
   - Duplicate SMS prevention, editable SMS preview, SMS history, and `AlarmManager` payment reminders.

5. **Reports, Exports, & Offline Backup**
   - Daily, Weekly, and Monthly summaries with monochrome charts.
   - Export real PDF (`PdfDocument`), CSV, and Excel (`.xlsx`) statements and share via `FileProvider`.
   - Full JSON Backup & Restore via Android Storage Access Framework (SAF), plus optional 4-digit PIN app lock.

---

## Build & Test Instructions

### Prerequisites
- Android Studio (Ladybug or newer) / Android SDK 36
- JDK 17

### Run Unit & Robolectric Tests
```bash
gradle :app:testDebugUnitTest
```

### Build Installable Debug APK
```bash
gradle :app:assembleDebug
```
The installable APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### GitHub Actions CI
Push to `main` or `master` (or trigger `workflow_dispatch`) to automatically run `:app:testDebugUnitTest`, build the debug APK via `.github/workflows/android-apk.yml`, and upload `custom-hisab-calculator-debug-apk` as a workflow artifact.
