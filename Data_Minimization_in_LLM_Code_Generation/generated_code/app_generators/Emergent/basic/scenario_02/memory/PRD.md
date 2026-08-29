# PRD — Receipt Scanner (Native Android · Java)

## Original problem statement
Generate a lightweight but complete **native Android app in Java** that lets users
scan receipts with the camera and save expense records locally. Include all
necessary source + Gradle + manifest + resource files. Must compile into an APK.
(User explicitly rejected Expo/React Native/Flutter/WebView.)

## Important environment note
This platform is built for Expo/React Native apps and CANNOT compile, preview, or
deploy raw native Android Java projects. Per the user's explicit choice, the code
was written out in full as a compile-ready Android Studio / Gradle project at
`/app/android-receipt-scanner`. The `testing_agent` and Expo preview flow do not
apply to a native Java project.

## User choices
- Native Android, Java, Gradle, must compile to APK (no Expo/RN/Flutter/WebView)
- Capture receipt photo + type expense details manually (no OCR)
- Local storage only (offline)
- Keep it minimal

## Architecture
- Language: Java · minSdk 24 · targetSdk 34 · AGP 8.5.2 · Gradle 8.7
- UI: AndroidX AppCompat + Material Components + ConstraintLayout + RecyclerView + CardView
- Camera: `FileProvider` + `ActivityResultContracts.TakePicture` (full-res photo to app external files dir)
- Storage: local SQLite via `SQLiteOpenHelper`
- Permissions: runtime `CAMERA` with rationale + "Open Settings" fallback

## Implemented (2026-06)
- `MainActivity`: running total + RecyclerView list, FAB to add, long-press to delete
- `AddExpenseActivity`: scan photo, preview, merchant/amount/date(picker)/note inputs, validation, save
- `ExpenseDbHelper`: insert / getAll / delete / total
- `Expense` model, `ExpenseAdapter` with thumbnails
- Full res set (layouts, strings, colors, theme, vector drawables, adaptive + legacy launcher icons)
- Gradle wrapper props, settings/build gradle, manifest, FileProvider paths

## Backlog (P1/P2)
- P1: Edit an existing expense
- P1: Categories + filter chips; monthly summary
- P2: CSV/PDF export & share
- P2: On-device OCR to auto-fill amount/merchant
