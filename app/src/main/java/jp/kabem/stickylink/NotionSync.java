// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executors;

public class NotionSync {
    public static final String TOKEN = "notion_token";
    public static final String PARENT_PAGE_ID = "notion_parent_page_id";
    private static final String VERSION = "2026-03-11";
    private final Context context;

    public interface Callback {
        void done(String message);
    }

    public NotionSync(Context context) {
        this.context = context;
    }

    public void sync(Note note, Callback callback) {
        SharedPreferences prefs = context.getSharedPreferences(ObsidianSync.PREFS, Context.MODE_PRIVATE);
        String token = prefs.getString(TOKEN, "").trim();
        String parentId = prefs.getString(PARENT_PAGE_ID, "").trim();
        if (token.isEmpty() || parentId.isEmpty()) {
            callback.done("先に連携設定でNotionトークンと親ページIDを入力してください");
            return;
        }
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                if (note.notionPageId == null || note.notionPageId.isEmpty()) {
                    JSONObject response = request("POST", "/v1/pages", token, createPageBody(note, parentId));
                    note.notionPageId = response.getString("id");
                    new NoteStore(context).save(note);
                    WidgetUpdater.updateAll(context);
                    callback.done("Notionに付箋ページを作成しました");
                } else {
                    request("PATCH", "/v1/pages/" + note.notionPageId, token, titleBody(note));
                    request("PATCH", "/v1/blocks/" + note.notionPageId + "/children", token, appendBody(note));
                    callback.done("Notionへ本文スナップショットを追記しました");
                }
            } catch (Exception error) {
                callback.done("Notion同期に失敗しました: " + error.getMessage());
            }
        });
    }

    public void importAll(Callback callback) {
        SharedPreferences prefs = context.getSharedPreferences(ObsidianSync.PREFS, Context.MODE_PRIVATE);
        String token = prefs.getString(TOKEN, "").trim();
        if (token.isEmpty()) {
            callback.done("");
            return;
        }
        Executors.newSingleThreadExecutor().execute(() -> {
            int count = 0;
            try {
                NoteStore store = new NoteStore(context);
                for (Note note : store.all()) {
                    if (note.notionPageId == null || note.notionPageId.isEmpty()) continue;
                    JSONObject page = request("GET", "/v1/pages/" + note.notionPageId, token, null);
                    JSONObject blocks = request("GET",
                        "/v1/blocks/" + note.notionPageId + "/children?page_size=100", token, null);
                    note.title = pageTitle(page, note.title);
                    note.body = blockText(blocks);
                    store.save(note);
                    count++;
                }
                WidgetUpdater.updateAll(context);
                callback.done("Notionから" + count + "件の付箋を取り込みました");
            } catch (Exception error) {
                callback.done("Notion取り込みに失敗しました: " + error.getMessage());
            }
        });
    }

    private JSONObject createPageBody(Note note, String parentId) throws Exception {
        JSONObject body = titleBody(note);
        body.put("parent", new JSONObject().put("type", "page_id").put("page_id", parentId));
        body.put("children", paragraphs(note.body, ""));
        return body;
    }

    private JSONObject titleBody(Note note) throws Exception {
        JSONObject text = new JSONObject().put("content", shortened(note.title));
        JSONObject title = new JSONObject().put("title",
            new JSONArray().put(new JSONObject().put("type", "text").put("text", text)));
        return new JSONObject().put("properties", new JSONObject().put("title", title));
    }

    private JSONObject appendBody(Note note) throws Exception {
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        return new JSONObject().put("children", paragraphs(note.body, "更新 " + time + "\n"));
    }

    private JSONArray paragraphs(String content, String prefix) throws Exception {
        JSONArray blocks = new JSONArray();
        String value = prefix + content;
        if (value.isEmpty()) value = " ";
        for (int start = 0; start < value.length(); start += 1800) {
            blocks.put(paragraph(value.substring(start, Math.min(value.length(), start + 1800))));
        }
        return blocks;
    }

    private JSONObject paragraph(String content) throws Exception {
        JSONObject text = new JSONObject().put("content", content);
        JSONObject richText = new JSONObject().put("type", "text").put("text", text);
        JSONObject paragraph = new JSONObject().put("rich_text", new JSONArray().put(richText));
        return new JSONObject().put("object", "block").put("type", "paragraph").put("paragraph", paragraph);
    }

    private String shortened(String value) {
        return value.length() <= 1800 ? value : value.substring(0, 1800);
    }

    private String pageTitle(JSONObject page, String fallback) {
        JSONObject properties = page.optJSONObject("properties");
        if (properties == null) return fallback;
        JSONObject title = properties.optJSONObject("title");
        if (title == null) return fallback;
        String resolved = richText(title.optJSONArray("title"));
        return resolved.isEmpty() ? fallback : resolved;
    }

    private String blockText(JSONObject blocks) {
        JSONArray results = blocks.optJSONArray("results");
        if (results == null) return "";
        StringBuilder body = new StringBuilder();
        for (int index = 0; index < results.length(); index++) {
            JSONObject block = results.optJSONObject(index);
            if (block == null) continue;
            JSONObject content = block.optJSONObject(block.optString("type"));
            if (content == null) continue;
            String text = richText(content.optJSONArray("rich_text"));
            if (text.isEmpty()) continue;
            if (body.length() > 0) body.append('\n');
            body.append(text);
        }
        return body.toString();
    }

    private String richText(JSONArray values) {
        if (values == null) return "";
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < values.length(); index++) {
            JSONObject value = values.optJSONObject(index);
            if (value != null) text.append(value.optString("plain_text"));
        }
        return text.toString();
    }

    private JSONObject request(String method, String path, String token, JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL("https://api.notion.com" + path).openConnection();
        connection.setRequestMethod(method);
        connection.setRequestProperty("Authorization", "Bearer " + token);
        connection.setRequestProperty("Notion-Version", VERSION);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        if (body != null) {
            connection.setDoOutput(true);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        int status = connection.getResponseCode();
        InputStream stream = status >= 200 && status < 300
            ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder response = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
            }
        }
        if (status < 200 || status >= 300) {
            throw new IllegalStateException("HTTP " + status + " " + response);
        }
        return response.length() == 0 ? new JSONObject() : new JSONObject(response.toString());
    }
}
