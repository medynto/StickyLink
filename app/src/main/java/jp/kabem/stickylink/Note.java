// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import org.json.JSONException;
import org.json.JSONObject;

public class Note {
    public long id;
    public String title;
    public String body;
    public long updatedAt;
    public String notionPageId;
    public String widgetShape;
    public int widgetOpacity;
    public String widgetBackgroundColor;
    public String widgetTextColor;
    public int widgetFontSize;
    public String widgetTextPosition;
    public String editorCursorPosition;
    public boolean widgetShowTitle;

    public Note(long id, String title, String body, long updatedAt, String notionPageId) {
        this(id, title, body, updatedAt, notionPageId, "rectangle", 100,
            "#FFF19A", "#574716", 15, "top", "end", true);
    }

    public Note(long id, String title, String body, long updatedAt, String notionPageId,
                String widgetShape, int widgetOpacity, String widgetBackgroundColor,
                String widgetTextColor, int widgetFontSize, String widgetTextPosition,
                String editorCursorPosition, boolean widgetShowTitle) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.updatedAt = updatedAt;
        this.notionPageId = notionPageId;
        this.widgetShape = widgetShape;
        this.widgetOpacity = widgetOpacity;
        this.widgetBackgroundColor = widgetBackgroundColor;
        this.widgetTextColor = widgetTextColor;
        this.widgetFontSize = widgetFontSize;
        this.widgetTextPosition = widgetTextPosition;
        this.editorCursorPosition = editorCursorPosition;
        this.widgetShowTitle = widgetShowTitle;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject value = new JSONObject();
        value.put("id", id);
        value.put("title", title);
        value.put("body", body);
        value.put("updatedAt", updatedAt);
        value.put("notionPageId", notionPageId);
        value.put("widgetShape", widgetShape);
        value.put("widgetOpacity", widgetOpacity);
        value.put("widgetBackgroundColor", widgetBackgroundColor);
        value.put("widgetTextColor", widgetTextColor);
        value.put("widgetFontSize", widgetFontSize);
        value.put("widgetTextPosition", widgetTextPosition);
        value.put("editorCursorPosition", editorCursorPosition);
        value.put("widgetShowTitle", widgetShowTitle);
        return value;
    }

    public static Note fromJson(JSONObject value) {
        return new Note(
            value.optLong("id"),
            value.optString("title"),
            value.optString("body"),
            value.optLong("updatedAt"),
            value.optString("notionPageId"),
            value.optString("widgetShape", "rectangle"),
            value.optInt("widgetOpacity", 100),
            value.optString("widgetBackgroundColor", "#FFF19A"),
            value.optString("widgetTextColor", "#574716"),
            value.optInt("widgetFontSize", 15),
            value.optString("widgetTextPosition", "top"),
            value.optString("editorCursorPosition", "end"),
            value.optBoolean("widgetShowTitle", true)
        );
    }
}
