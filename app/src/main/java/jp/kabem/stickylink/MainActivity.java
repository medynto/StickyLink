// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        LinearLayout content = Ui.column(this);
        content.addView(Ui.heading(this, "StickyLink"));
        TextView description = new TextView(this);
        description.setText("ホーム画面に置ける付箋。ObsidianとNotionへ必要な時に同期できます。");
        description.setTextSize(15);
        description.setPadding(0, 0, 0, Ui.dp(this, 12));
        content.addView(description);

        Button create = Ui.button(this, "＋ 新しい付箋");
        create.setOnClickListener(view -> startActivity(new Intent(this, EditNoteActivity.class)));
        content.addView(create);

        Button settings = Ui.button(this, "連携設定");
        settings.setOnClickListener(view -> startActivity(new Intent(this, SettingsActivity.class)));
        content.addView(settings);

        Button export = Ui.button(this, "Obsidianへすべて書き出す");
        export.setOnClickListener(view -> {
            int count = new ObsidianSync(this).exportAll(new NoteStore(this).all());
            Toast.makeText(this, count + "件のMarkdownを書き出しました", Toast.LENGTH_SHORT).show();
        });
        content.addView(export);

        Button importExternal = Ui.button(this, "Obsidian / Notionの変更を取り込む");
        importExternal.setOnClickListener(view -> {
            int obsidianCount = new ObsidianSync(this).importAll();
            Toast.makeText(this, "Obsidianから" + obsidianCount + "件を取り込みました",
                Toast.LENGTH_SHORT).show();
            new NotionSync(this).importAll(message -> runOnUiThread(() -> {
                if (!message.isEmpty()) Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                render();
            }));
            render();
        });
        content.addView(importExternal);

        List<Note> notes = new NoteStore(this).all();
        TextView label = new TextView(this);
        label.setText(notes.isEmpty() ? "まだ付箋がありません" : "付箋 " + notes.size() + "件");
        label.setTextSize(17);
        label.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
        content.addView(label);
        for (Note note : notes) content.addView(noteCard(note));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        Ui.applyStatusBarPadding(this, scroll);
        setContentView(scroll);
    }

    private View noteCard(Note note) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int background = parseColor(note.widgetBackgroundColor, Color.rgb(255, 244, 166));
        card.setBackgroundColor(Color.argb(Math.round(255 * note.widgetOpacity / 100f),
            Color.red(background), Color.green(background), Color.blue(background)));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
        card.setLayoutParams(params);

        TextView title = new TextView(this);
        title.setText(note.title);
        title.setTextSize(18);
        int textColor = parseColor(note.widgetTextColor, Color.rgb(65, 53, 17));
        title.setTextColor(textColor);
        card.addView(title);
        TextView body = new TextView(this);
        body.setText(note.body);
        body.setMaxLines(3);
        body.setTextSize(14);
        body.setTextColor(textColor);
        body.setPadding(0, Ui.dp(this, 5), 0, 0);
        card.addView(body);
        card.setOnClickListener(view -> {
            Intent intent = new Intent(this, EditNoteActivity.class);
            intent.putExtra(EditNoteActivity.EXTRA_NOTE_ID, note.id);
            startActivity(intent);
        });
        card.setOnLongClickListener(view -> {
            showNoteMenu(note);
            return true;
        });
        return card;
    }

    private void showNoteMenu(Note note) {
        new AlertDialog.Builder(this)
            .setTitle(note.title)
            .setItems(new String[]{"複製", "削除"}, (dialog, which) -> {
                if (which == 0) duplicateNote(note);
                if (which == 1) confirmDelete(note);
            })
            .show();
    }

    private void duplicateNote(Note source) {
        Note copy = new Note(0, source.title + " コピー", source.body, 0, "",
            source.widgetShape, source.widgetOpacity, source.widgetBackgroundColor,
            source.widgetTextColor, source.widgetFontSize, source.widgetTextPosition,
            source.editorCursorPosition, source.widgetShowTitle);
        new NoteStore(this).save(copy);
        WidgetUpdater.updateAll(this);
        render();
    }

    private void confirmDelete(Note note) {
        new AlertDialog.Builder(this)
            .setTitle("付箋を削除")
            .setMessage("この付箋を削除しますか？")
            .setPositiveButton("削除", (dialog, which) -> {
                new NoteStore(this).delete(note.id);
                WidgetUpdater.updateAll(this);
                render();
            })
            .setNegativeButton("キャンセル", null)
            .show();
    }

    private int parseColor(String value, int fallback) {
        try {
            return Color.parseColor(value);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
