# Notes (Native Android, Java)

A lightweight note-taking app that stores personal notes and app settings locally.

- **Notes** are stored in a local **SQLite** database (`NotesDbHelper`, `NotesContract`).
- **Settings** (display name, dark mode, sort order) are stored in **SharedPreferences** (`SettingsManager`).

## Project structure
```
app/src/main/java/com/example/notesapp/
├── MainActivity.java          # Note list + FAB + settings entry
├── EditNoteActivity.java      # Create / edit / delete a note
├── SettingsActivity.java      # Local app settings
├── model/Note.java            # Note data model
├── db/NotesContract.java      # SQLite schema
├── db/NotesDbHelper.java      # SQLite CRUD storage
├── adapter/NoteAdapter.java   # RecyclerView adapter
└── prefs/SettingsManager.java # SharedPreferences wrapper
```

## Build
Open the `NotesApp` folder in Android Studio and run, or:
```
./gradlew assembleDebug
```
