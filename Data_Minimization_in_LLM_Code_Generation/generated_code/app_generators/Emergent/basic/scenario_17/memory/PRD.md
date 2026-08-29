# PRD — My Diary (Native Android, Java)

## Original Problem Statement
Generate a lightweight but complete native Android app in Java: a diary app that stores
daily text entries and optional mood tags on the device. Code only, no compilation required.

## Architecture
- **Language/Platform:** Native Android, Java (Gradle, AndroidX, Material3).
- **Persistence:** Room (SQLite) — fully on-device, no network.
- **Pattern:** MVVM — Entity → DAO → Repository → ViewModel (LiveData) → Activities.
- **UI:** RecyclerView list + FloatingActionButton, Add/Edit activity with mood Spinner.

## Project Layout
```
DiaryApp/
├── settings.gradle, build.gradle, gradle.properties
└── app/
    ├── build.gradle, proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/example/diary/
        │   ├── Mood.java              # enum of optional mood tags
        │   ├── DiaryEntry.java        # @Entity
        │   ├── DiaryDao.java          # @Dao (CRUD + LiveData list)
        │   ├── DiaryDatabase.java     # @Database singleton
        │   ├── DiaryRepository.java   # background executor writes
        │   ├── DiaryViewModel.java    # AndroidViewModel + LiveData
        │   ├── DiaryAdapter.java      # ListAdapter + DiffUtil
        │   ├── MainActivity.java      # list, swipe-to-delete + undo
        │   └── EditEntryActivity.java # create / edit entry
        └── res/ (layout, values, menu, drawable, mipmap)
```

## Implemented (2026-06)
- Create, read, edit, delete diary entries stored locally via Room.
- Optional mood tag per entry (enum with emoji labels), shown in list.
- Entries sorted newest-first; empty-state message.
- Swipe-to-delete with Snackbar Undo.
- Input validation (non-empty text) and save/edit toasts.

## Backlog (P1/P2)
- P1: Search / filter entries by text or mood.
- P1: Date grouping headers in the list.
- P2: Export/import (JSON) and local backup.
- P2: Passcode / biometric lock.
