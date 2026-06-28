// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class WidgetConfigActivity extends Activity {
    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);
        appWidgetId = getIntent().getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);

        LinearLayout content = Ui.column(this);
        content.addView(Ui.heading(this, "表示する付箋を選択"));
        Button create = Ui.button(this, "＋ 新しい付箋を作成");
        create.setOnClickListener(view -> createAndEdit());
        content.addView(create);
        List<Note> notes = new NoteStore(this).all();
        if (notes.isEmpty()) {
            TextView message = new TextView(this);
            message.setText("既存の付箋がありません。新しい付箋を作成できます。");
            content.addView(message);
        }
        for (Note note : notes) {
            Button button = Ui.button(this, note.title);
            button.setOnClickListener(view -> choose(note.id));
            content.addView(button);
        }
        Ui.applyStatusBarPadding(this, content);
        setContentView(content);
    }

    private void choose(long noteId) {
        WidgetUpdater.bind(this, appWidgetId, noteId);
        Intent result = new Intent();
        result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, result);
        finish();
    }

    private void createAndEdit() {
        Intent edit = new Intent(this, EditNoteActivity.class);
        edit.putExtra(EditNoteActivity.EXTRA_CONFIGURE_WIDGET, true);
        edit.putExtra(EditNoteActivity.EXTRA_APP_WIDGET_ID, appWidgetId);
        startActivity(edit);
        finish();
    }
}
