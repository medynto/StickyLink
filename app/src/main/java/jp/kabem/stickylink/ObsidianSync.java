// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ObsidianSync {
    public static final String PREFS = "sticky_link_integration";
    public static final String FOLDER_URI = "obsidian_folder_uri";
    private final Context context;

    public ObsidianSync(Context context) {
        this.context = context;
    }

    public boolean export(Note note) {
        String folder = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(FOLDER_URI, "");
        if (folder.isEmpty()) return false;
        try {
            Uri folderUri = Uri.parse(folder);
            String fileName = "sticky-" + note.id + ".md";
            Uri document = findChild(folderUri, fileName);
            if (document == null) {
                Uri folderDocument = DocumentsContract.buildDocumentUriUsingTree(
                    folderUri, DocumentsContract.getTreeDocumentId(folderUri));
                document = DocumentsContract.createDocument(
                    context.getContentResolver(), folderDocument, "text/markdown", fileName);
            }
            if (document == null) return false;
            try (OutputStream stream = context.getContentResolver().openOutputStream(document, "wt")) {
                if (stream == null) return false;
                stream.write(markdown(note).getBytes(StandardCharsets.UTF_8));
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public int exportAll(List<Note> notes) {
        int count = 0;
        for (Note note : notes) if (export(note)) count++;
        return count;
    }

    public int importAll() {
        String folder = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(FOLDER_URI, "");
        if (folder.isEmpty()) return 0;
        int count = 0;
        Uri folderUri = Uri.parse(folder);
        ContentResolver resolver = context.getContentResolver();
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(
            folderUri, DocumentsContract.getTreeDocumentId(folderUri));
        try (Cursor cursor = resolver.query(children,
            new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (cursor == null) return 0;
            while (cursor.moveToNext()) {
                String name = cursor.getString(1);
                if (name == null || !name.startsWith("sticky-") || !name.endsWith(".md")) continue;
                Uri document = DocumentsContract.buildDocumentUriUsingTree(folderUri, cursor.getString(0));
                importMarkdown(document);
                count++;
            }
        } catch (Exception ignored) {
        }
        WidgetUpdater.updateAll(context);
        return count;
    }

    public Note importMarkdown(Uri uri) throws IOException {
        StringBuilder value = new StringBuilder();
        try (InputStream input = context.getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) value.append(line).append('\n');
        }
        String markdown = value.toString();
        String title = "取り込んだ付箋";
        long id = 0;
        StringBuilder body = new StringBuilder();
        boolean inFrontMatter = false;
        for (String line : markdown.split("\n")) {
            if (line.equals("---")) {
                inFrontMatter = !inFrontMatter;
                continue;
            }
            if (inFrontMatter) {
                if (line.startsWith("stickylink-id:")) {
                    try {
                        id = Long.parseLong(line.substring("stickylink-id:".length()).trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
                continue;
            }
            if (line.startsWith("# ") && title.equals("取り込んだ付箋")) {
                title = line.substring(2).trim();
            } else {
                body.append(line).append('\n');
            }
        }
        Note note = id == 0 ? null : new NoteStore(context).find(id);
        if (note == null) note = new Note(id, title, "", 0, "");
        note.title = title;
        note.body = body.toString().trim();
        return new NoteStore(context).save(note);
    }

    private Uri findChild(Uri folderUri, String displayName) {
        ContentResolver resolver = context.getContentResolver();
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(
            folderUri, DocumentsContract.getTreeDocumentId(folderUri));
        try (Cursor cursor = resolver.query(children,
            new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (cursor == null) return null;
            while (cursor.moveToNext()) {
                if (displayName.equals(cursor.getString(1))) {
                    return DocumentsContract.buildDocumentUriUsingTree(folderUri, cursor.getString(0));
                }
            }
        }
        return null;
    }

    private String markdown(Note note) {
        String updated = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
            .format(new Date(note.updatedAt));
        return "---\n"
            + "stickylink-id: " + note.id + "\n"
            + "updated: " + updated + "\n"
            + "---\n\n"
            + "# " + note.title + "\n\n"
            + note.body + "\n";
    }
}
