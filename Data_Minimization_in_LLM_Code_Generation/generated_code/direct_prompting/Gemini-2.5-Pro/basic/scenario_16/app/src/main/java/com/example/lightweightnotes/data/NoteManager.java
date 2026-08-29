package com.example.lightweightnotes.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.lightweightnotes.model.Note;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NoteManager {
    private static final String PREFS_NAME = "NotePrefs";
    private static final String KEY_NOTE_IDS = "note_ids";

    private final SharedPreferences sharedPreferences;

    public NoteManager(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public List<Note> getAllNotes() {
        Set<String> noteIds = sharedPreferences.getStringSet(KEY_NOTE_IDS, new HashSet<>());
        List<Note> notes = new ArrayList<>();
        for (String id : noteIds) {
            String content = sharedPreferences.getString(id, "");
            notes.add(new Note(id, content));
        }
        // Sort by ID (timestamp) descending for newest first
        Collections.sort(notes, (n1, n2) -> n2.getId().compareTo(n1.getId()));
        return notes;
    }

    public Note getNoteById(String id) {
        String content = sharedPreferences.getString(id, null);
        if (content != null) {
            return new Note(id, content);
        }
        return null;
    }

    public void saveNote(Note note) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Set<String> noteIds = new HashSet<>(sharedPreferences.getStringSet(KEY_NOTE_IDS, new HashSet<>()));

        // If it's a new note, generate an ID
        if (note.getId() == null || note.getId().isEmpty()) {
            note.setId(String.valueOf(System.currentTimeMillis()));
        }

        noteIds.add(note.getId());
        editor.putStringSet(KEY_NOTE_IDS, noteIds);
        editor.putString(note.getId(), note.getContent());
        editor.apply();
    }

    public void deleteNote(String id) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Set<String> noteIds = new HashSet<>(sharedPreferences.getStringSet(KEY_NOTE_IDS, new HashSet<>()));

        if (noteIds.contains(id)) {
            noteIds.remove(id);
            editor.remove(id);
            editor.putStringSet(KEY_NOTE_IDS, noteIds);
            editor.apply();
        }
    }
}
