# Receipt Scanner (Native Android · Java)

A lightweight native Android app to snap a photo of a receipt with the camera
and save the expense (merchant, amount, date, note) locally on the device.

## Features
- Capture a receipt photo using the device camera (via `FileProvider` + `TakePicture`)
- Enter expense details manually
- Store records offline in a local **SQLite** database (`SQLiteOpenHelper`)
- Home screen with a running **total spent** and a scrollable list of receipts
- Long-press a row to delete it
- Runtime `CAMERA` permission handling with rationale + "Open Settings" fallback

## Tech
- Language: **Java**
- Min SDK 24, Target SDK 34
- AndroidX (AppCompat, Material, ConstraintLayout, RecyclerView, CardView)
- No Expo / React Native / Flutter / WebView — 100% native

## Project structure
```
android-receipt-scanner/
├── settings.gradle
├── build.gradle
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/example/receiptscanner/
        │   ├── MainActivity.java
        │   ├── AddExpenseActivity.java
        │   ├── ExpenseAdapter.java
        │   ├── ExpenseDbHelper.java
        │   └── Expense.java
        └── res/
            ├── layout/  (activity_main, activity_add_expense, item_expense)
            ├── values/  (strings, colors, themes)
            ├── drawable/ (ic_add, ic_camera, ic_receipt, bg_preview, ...)
            ├── mipmap/ + mipmap-anydpi-v26/ (launcher icons)
            └── xml/file_paths.xml
```

## Build & run
Open the `android-receipt-scanner` folder in Android Studio (or run
`./gradlew assembleDebug`) to produce a debug APK, then install on a device
or emulator running Android 7.0 (API 24) or higher.
