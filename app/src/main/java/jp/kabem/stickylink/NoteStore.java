// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class NoteStore {
    private static final String PREFS = "sticky_link";
    private static final String NOTES = "notes";
    private final SharedPreferences preferences;

    public NoteStore(Context context) {
        preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Note> all() {
        List<Note> notes = new ArrayList<>();
        try {
            JSONArray values = new JSONArray(preferences.getString(NOTES, "[]"));
            for (int index = 0; index < values.length(); index++) {
                notes.add(Note.fromJson(values.getJSONObject(index)));
            }
        } catch (JSONException ignored) {
        }
        Collections.sort(notes, Comparator.comparingLong((Note note) -> note.updatedAt).reversed());
        return notes;
    }

    public Note find(long id) {
        for (Note note : all()) {
            if (note.id == id) return note;
        }
        return null;
    }

    public Note save(Note note) {
        List<Note> notes = all();
        if (note.id == 0) note.id = System.currentTimeMillis();
        note.updatedAt = System.currentTimeMillis();
        boolean replaced = false;
        for (int index = 0; index < notes.size(); index++) {
            if (notes.get(index).id == note.id) {
                notes.set(index, note);
                replaced = true;
                break;
            }
        }
        if (!replaced) notes.add(note);
        write(notes);
        return note;
    }

    public void delete(long id) {
        List<Note> notes = all();
        notes.removeIf(note -> note.id == id);
        write(notes);
    }

    private void write(List<Note> notes) {
        JSONArray values = new JSONArray();
        for (Note note : notes) {
            try {
                values.put(note.toJson());
            } catch (JSONException ignored) {
            }
        }
        preferences.edit().putString(NOTES, values.toString()).apply();
    }
}

