// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    private Ui() {}

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static LinearLayout column(Context context) {
        LinearLayout value = new LinearLayout(context);
        value.setOrientation(LinearLayout.VERTICAL);
        value.setPadding(dp(context, 18), dp(context, 18), dp(context, 18), dp(context, 18));
        return value;
    }

    public static void applyStatusBarPadding(Activity activity, android.view.View view) {
        view.setOnApplyWindowInsetsListener((target, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            target.setPadding(target.getPaddingLeft(), top,
                target.getPaddingRight(), target.getPaddingBottom());
            return insets;
        });
        view.requestApplyInsets();
    }

    public static TextView heading(Context context, String text) {
        TextView value = new TextView(context);
        value.setText(text);
        value.setTextColor(Color.rgb(64, 52, 20));
        value.setTextSize(24);
        value.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        value.setPadding(0, 0, 0, dp(context, 12));
        return value;
    }

    public static Button button(Context context, String text) {
        Button value = new Button(context);
        value.setText(text);
        value.setAllCaps(false);
        value.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return value;
    }
}
