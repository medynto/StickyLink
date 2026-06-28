// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private static final int PICK_FOLDER = 10;
    private static final int PICK_MARKDOWN = 11;
    private EditText token;
    private EditText parentPage;
    private TextView obsidianStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        render();
    }

    private void render() {
        SharedPreferences prefs = getSharedPreferences(ObsidianSync.PREFS, MODE_PRIVATE);
        LinearLayout content = Ui.column(this);
        content.addView(Ui.heading(this, "連携設定"));
        TextView obsidianLabel = new TextView(this);
        obsidianLabel.setText("Obsidian Markdown");
        obsidianLabel.setTextSize(18);
        content.addView(obsidianLabel);
        obsidianStatus = new TextView(this);
        obsidianStatus.setText(folderStatus(prefs));
        content.addView(obsidianStatus);
        Button folder = Ui.button(this, "Vault内の保存フォルダを選択");
        folder.setOnClickListener(view -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(intent, PICK_FOLDER);
        });
        content.addView(folder);
        Button importButton = Ui.button(this, "Markdownを付箋として取り込む");
        importButton.setOnClickListener(view -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("text/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_MARKDOWN);
        });
        content.addView(importButton);

        TextView notionLabel = new TextView(this);
        notionLabel.setText("\nNotion API");
        notionLabel.setTextSize(18);
        content.addView(notionLabel);
        TextView notionHelp = new TextView(this);
        notionHelp.setText("Notion Integrationを作成し、同期先ページを接続先として共有してください。");
        content.addView(notionHelp);
        token = new EditText(this);
        token.setHint("Integration token");
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        token.setText(prefs.getString(NotionSync.TOKEN, ""));
        content.addView(token);
        parentPage = new EditText(this);
        parentPage.setHint("同期先の親ページID");
        parentPage.setText(prefs.getString(NotionSync.PARENT_PAGE_ID, ""));
        content.addView(parentPage);
        Button save = Ui.button(this, "Notion設定を保存");
        save.setOnClickListener(view -> {
            prefs.edit()
                .putString(NotionSync.TOKEN, token.getText().toString().trim())
                .putString(NotionSync.PARENT_PAGE_ID, parentPage.getText().toString().trim())
                .apply();
            Toast.makeText(this, "Notion設定を保存しました", Toast.LENGTH_SHORT).show();
        });
        content.addView(save);
        Ui.applyStatusBarPadding(this, content);
        setContentView(content);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == PICK_FOLDER) {
            getContentResolver().takePersistableUriPermission(uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            getSharedPreferences(ObsidianSync.PREFS, MODE_PRIVATE).edit()
                .putString(ObsidianSync.FOLDER_URI, uri.toString()).apply();
            obsidianStatus.setText(folderStatus(getSharedPreferences(ObsidianSync.PREFS, MODE_PRIVATE)));
            Toast.makeText(this, "Obsidian保存フォルダを設定しました", Toast.LENGTH_SHORT).show();
        } else if (requestCode == PICK_MARKDOWN) {
            try {
                new ObsidianSync(this).importMarkdown(uri);
                Toast.makeText(this, "Markdownを取り込みました", Toast.LENGTH_SHORT).show();
            } catch (Exception error) {
                Toast.makeText(this, "取り込みに失敗しました: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private String folderStatus(SharedPreferences prefs) {
        String folder = prefs.getString(ObsidianSync.FOLDER_URI, "");
        return folder.isEmpty() ? "保存フォルダは未設定です" : "保存先: " + folder;
    }
}
