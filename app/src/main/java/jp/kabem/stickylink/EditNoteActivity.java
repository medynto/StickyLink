// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

public class EditNoteActivity extends Activity {
    public static final String EXTRA_NOTE_ID = "note_id";
    public static final String EXTRA_APP_WIDGET_ID = "app_widget_id";
    public static final String EXTRA_CONFIGURE_WIDGET = "configure_widget";
    private Note note;
    private boolean configureWidget;
    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private EditText title;
    private EditText body;
    private CheckBox showTitle;
    private String draftShape;
    private int draftOpacity;
    private String draftBackgroundColor;
    private String draftTextColor;
    private int draftFontSize;
    private String draftTextPosition;
    private String draftCursorPosition;
    private boolean draftShowTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        long noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, 0);
        configureWidget = getIntent().getBooleanExtra(EXTRA_CONFIGURE_WIDGET, false);
        appWidgetId = getIntent().getIntExtra(EXTRA_APP_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        note = new NoteStore(this).find(noteId);
        if (note == null) note = new Note(0, "", "", 0, "");
        copySettingsFromNote();
        render();
    }

    private void render() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(toolbar());

        LinearLayout content = Ui.column(this);
        content.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 10));
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        title = new EditText(this);
        title.setHint("タイトル");
        title.setText(note.title);
        title.setSingleLine(true);
        title.setTextSize(16);
        title.setMinHeight(Ui.dp(this, 40));
        title.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        titleRow.addView(title, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        showTitle = new CheckBox(this);
        showTitle.setText("表示");
        showTitle.setChecked(draftShowTitle);
        showTitle.setOnCheckedChangeListener((button, checked) -> draftShowTitle = checked);
        titleRow.addView(showTitle);
        content.addView(titleRow);
        body = new EditText(this);
        body.setHint("本文");
        body.setText(note.body);
        body.setGravity(android.view.Gravity.TOP);
        body.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        body.setMinLines(14);
        content.addView(body);
        moveCursor();

        Button obsidian = Ui.button(this, "保存してObsidianへ書き出す");
        obsidian.setOnClickListener(view -> {
            saveNote();
            boolean result = new ObsidianSync(this).export(note);
            Toast.makeText(this, result ? "Markdownを書き出しました"
                : "先に連携設定でフォルダを選択してください", Toast.LENGTH_LONG).show();
        });
        content.addView(obsidian);
        Button notion = Ui.button(this, "保存してNotionへ同期");
        notion.setOnClickListener(view -> {
            saveNote();
            new NotionSync(this).sync(note, message ->
                runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show()));
        });
        content.addView(notion);
        if (note.id != 0) {
            Button delete = Ui.button(this, "この付箋を削除");
            delete.setOnClickListener(view -> confirmDelete(note));
            content.addView(delete);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        Ui.applyStatusBarPadding(this, root);
        setContentView(root);
    }

    private LinearLayout toolbar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2));
        Button save = toolbarButton("保存");
        save.setOnClickListener(view -> save());
        bar.addView(save);
        Button settings = toolbarButton("設定");
        settings.setOnClickListener(view -> showSettingsDialog());
        bar.addView(settings);
        Button cancel = toolbarButton("キャンセル");
        cancel.setOnClickListener(view -> finish());
        bar.addView(cancel);
        return bar;
    }

    private Button toolbarButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setLayoutParams(new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return button;
    }

    private void showSettingsDialog() {
        LinearLayout content = Ui.column(this);
        Spinner shape = spinner(new String[]{"角丸", "長方形"});
        shape.setSelection("rounded".equals(draftShape) ? 0 : 1);
        addSetting(content, "スタイル", shape);

        TextView opacityValue = new TextView(this);
        SeekBar opacity = new SeekBar(this);
        opacity.setMax(3);
        opacity.setProgress(opacityStep(draftOpacity));
        opacityValue.setText(getString(R.string.opacity_format, opacityPercent(opacity.getProgress())));
        opacity.setOnSeekBarChangeListener(seekListener(progress ->
            opacityValue.setText(getString(R.string.opacity_format, opacityPercent(progress)))));
        content.addView(opacityValue);
        content.addView(opacity);

        TextView fontSizeValue = new TextView(this);
        SeekBar fontSize = new SeekBar(this);
        fontSize.setMax(24);
        fontSize.setProgress(Math.max(0, Math.min(24, draftFontSize - 6)));
        fontSizeValue.setText(getString(R.string.font_size_format, fontSize.getProgress() + 6));
        fontSize.setOnSeekBarChangeListener(seekListener(progress ->
            fontSizeValue.setText(getString(R.string.font_size_format, progress + 6))));
        content.addView(fontSizeValue);
        content.addView(fontSize);

        Spinner textPosition = spinner(new String[]{"上揃え", "中央揃え", "下揃え"});
        textPosition.setSelection(positionIndex(draftTextPosition));
        addSetting(content, "文字位置", textPosition);
        Spinner cursorPosition = spinner(new String[]{"テキストの末尾", "テキストの先頭"});
        cursorPosition.setSelection("start".equals(draftCursorPosition) ? 1 : 0);
        addSetting(content, "開いた時のカーソル", cursorPosition);

        String[] localBackground = {draftBackgroundColor};
        String[] localText = {draftTextColor};
        Button background = colorButton("付箋カラー", localBackground[0]);
        background.setOnClickListener(view -> ColorPickerDialog.show(this, "付箋カラー",
            localBackground[0], selected -> {
                localBackground[0] = selected;
                styleColorButton(background, selected);
            }));
        content.addView(background);
        Button text = colorButton("フォントカラー", localText[0]);
        text.setOnClickListener(view -> ColorPickerDialog.show(this, "フォントカラー",
            localText[0], selected -> {
                localText[0] = selected;
                styleColorButton(text, selected);
            }));
        content.addView(text);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("付箋の設定")
            .setView(scroll(content))
            .setPositiveButton("反映", (value, which) -> {
                draftShape = shape.getSelectedItemPosition() == 1 ? "rectangle" : "rounded";
                draftOpacity = opacityPercent(opacity.getProgress());
                draftFontSize = fontSize.getProgress() + 6;
                draftTextPosition = textPosition(textPosition.getSelectedItemPosition());
                draftCursorPosition = cursorPosition.getSelectedItemPosition() == 1 ? "start" : "end";
                draftBackgroundColor = localBackground[0];
                draftTextColor = localText[0];
            })
            .setNegativeButton("キャンセル", null)
            .create();
        dialog.show();
    }

    private Button colorButton(String label, String color) {
        Button button = Ui.button(this, label + "  " + color);
        styleColorButton(button, color);
        return button;
    }

    private void styleColorButton(Button button, String color) {
        int parsed = parseColor(color, Color.LTGRAY);
        button.setText(button.getText().toString().split("  ")[0] + "  " + color);
        button.setBackgroundColor(parsed);
        button.setTextColor(contrastColor(parsed));
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, values));
        return spinner;
    }

    private void addSetting(LinearLayout panel, String label, Spinner spinner) {
        TextView caption = new TextView(this);
        caption.setText(label);
        caption.setTextSize(16);
        caption.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 2));
        panel.addView(caption);
        panel.addView(spinner);
    }

    private ScrollView scroll(LinearLayout content) {
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        return scroll;
    }

    private SeekBar.OnSeekBarChangeListener seekListener(ProgressChanged changed) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                changed.run(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        };
    }

    private void copySettingsFromNote() {
        draftShape = note.widgetShape;
        draftOpacity = note.widgetOpacity;
        draftBackgroundColor = note.widgetBackgroundColor;
        draftTextColor = note.widgetTextColor;
        draftFontSize = note.widgetFontSize;
        draftTextPosition = note.widgetTextPosition;
        draftCursorPosition = note.editorCursorPosition;
        draftShowTitle = note.widgetShowTitle;
    }

    private void save() {
        saveNote();
        if (configureWidget && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetUpdater.bind(this, appWidgetId, note.id);
            Intent result = new Intent();
            result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            setResult(RESULT_OK, result);
        }
        finish();
    }

    private void saveNote() {
        String resolvedTitle = title.getText().toString().trim();
        note.title = resolvedTitle.isEmpty() ? "無題の付箋" : resolvedTitle;
        note.body = body.getText().toString();
        draftShowTitle = showTitle.isChecked();
        note.widgetShape = draftShape;
        note.widgetOpacity = draftOpacity;
        note.widgetBackgroundColor = draftBackgroundColor;
        note.widgetTextColor = draftTextColor;
        note.widgetFontSize = draftFontSize;
        note.widgetTextPosition = draftTextPosition;
        note.editorCursorPosition = draftCursorPosition;
        note.widgetShowTitle = draftShowTitle;
        new NoteStore(this).save(note);
        WidgetUpdater.updateAll(this);
        Toast.makeText(this, "保存しました", Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete(Note target) {
        new AlertDialog.Builder(this)
            .setTitle("付箋を削除")
            .setMessage("この付箋を削除しますか？")
            .setPositiveButton("削除", (dialog, which) -> {
                new NoteStore(this).delete(target.id);
                WidgetUpdater.updateAll(this);
                finish();
            })
            .setNegativeButton("キャンセル", null)
            .show();
    }

    private void moveCursor() {
        int cursor = "start".equals(draftCursorPosition) ? 0 : body.getText().length();
        body.setSelection(cursor);
    }

    private int opacityStep(int percent) {
        if (percent <= 25) return 0;
        if (percent <= 50) return 1;
        if (percent <= 75) return 2;
        return 3;
    }

    private int opacityPercent(int step) {
        return (step + 1) * 25;
    }

    private int positionIndex(String value) {
        if ("center".equals(value)) return 1;
        if ("bottom".equals(value)) return 2;
        return 0;
    }

    private String textPosition(int position) {
        if (position == 1) return "center";
        if (position == 2) return "bottom";
        return "top";
    }

    private int parseColor(String value, int fallback) {
        try {
            return Color.parseColor(value);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private int contrastColor(int color) {
        double brightness = Color.red(color) * 0.299 + Color.green(color) * 0.587
            + Color.blue(color) * 0.114;
        return brightness > 160 ? Color.BLACK : Color.WHITE;
    }

    private interface ProgressChanged {
        void run(int progress);
    }
}
