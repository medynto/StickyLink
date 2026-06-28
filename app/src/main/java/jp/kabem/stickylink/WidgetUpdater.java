// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.RemoteViews;

public final class WidgetUpdater {
    private static final String PREFS = "sticky_link_widgets";

    private WidgetUpdater() {}

    public static void bind(Context context, int appWidgetId, long noteId) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong("note_" + appWidgetId, noteId).apply();
        update(context, AppWidgetManager.getInstance(context), appWidgetId);
    }

    public static void remove(Context context, int appWidgetId) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove("note_" + appWidgetId).apply();
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, StickyNoteWidget.class));
        for (int id : ids) update(context, manager, id);
    }

    public static void update(Context context, AppWidgetManager manager, int appWidgetId) {
        long noteId = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong("note_" + appWidgetId, 0);
        Note note = new NoteStore(context).find(noteId);
        Bundle options = manager.getAppWidgetOptions(appWidgetId);
        RemoteViews views = new RemoteViews(context.getPackageName(), layoutFor(options));
        views.setImageViewBitmap(R.id.widget_background, background(context, options, note));
        views.setTextViewText(R.id.widget_title, note == null ? "StickyLink" : note.title);
        views.setTextViewText(R.id.widget_body, note == null ? "タップして付箋を編集" : note.body);
        views.setViewVisibility(R.id.widget_title,
            note == null || note.widgetShowTitle ? View.VISIBLE : View.GONE);
        int textColor = parseColor(note == null ? "#574716" : note.widgetTextColor, Color.rgb(87, 71, 22));
        int fontSize = note == null ? 15 : note.widgetFontSize;
        views.setTextColor(R.id.widget_title, textColor);
        views.setTextColor(R.id.widget_body, textColor);
        views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, fontSize + 2);
        views.setTextViewTextSize(R.id.widget_body, TypedValue.COMPLEX_UNIT_SP, fontSize);
        views.setInt(R.id.widget_content, "setGravity", gravityFor(note));

        Intent intent = new Intent(context, note == null ? MainActivity.class : EditNoteActivity.class);
        if (note != null) intent.putExtra(EditNoteActivity.EXTRA_NOTE_ID, note.id);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(
            context, appWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);
        manager.updateAppWidget(appWidgetId, views);
    }

    private static int layoutFor(Bundle options) {
        int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180);
        int height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110);
        if (width < 180 || height < 100) return R.layout.widget_sticky_note_compact;
        if (width >= 280 || height >= 180) return R.layout.widget_sticky_note_large;
        return R.layout.widget_sticky_note;
    }

    private static Bitmap background(Context context, Bundle options, Note note) {
        int widthDp = Math.max(90, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180));
        int heightDp = Math.max(60, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110));
        int width = widthDp;
        int height = heightDp;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        int color = parseColor(note == null ? "#FFF19A" : note.widgetBackgroundColor,
            Color.rgb(255, 241, 154));
        int opacity = note == null ? 100 : note.widgetOpacity;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.argb(Math.round(255 * opacity / 100f),
            Color.red(color), Color.green(color), Color.blue(color)));
        float radius = note != null && "rounded".equals(note.widgetShape) ? 14 : 0;
        canvas.drawRoundRect(new RectF(0, 0, width, height), radius, radius, paint);
        return bitmap;
    }

    private static int gravityFor(Note note) {
        String position = note == null ? "top" : note.widgetTextPosition;
        if ("center".equals(position)) return Gravity.CENTER_VERTICAL;
        if ("bottom".equals(position)) return Gravity.BOTTOM;
        return Gravity.TOP;
    }

    private static int parseColor(String value, int fallback) {
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
