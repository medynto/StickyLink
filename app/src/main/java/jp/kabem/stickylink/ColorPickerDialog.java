// SPDX-License-Identifier: GPL-3.0-or-later
package jp.kabem.stickylink;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

public final class ColorPickerDialog {
    public interface Callback {
        void selected(String color);
    }

    private static final int[] PRESETS = {
        0xFFF44336, 0xFFFF7A21, 0xFFFFD600, 0xFF42D96B,
        0xFF16C7E8, 0xFF3F51F5, 0xFF9C27D8, 0xFFFF26D7,
        0xFFFFFFFF, 0xFFE0E0E0, 0xFF9E9E9E, 0xFF212121
    };

    private ColorPickerDialog() {}

    public static void show(Context context, String title, String initialColor, Callback callback) {
        new Picker(context, title, initialColor, callback).show();
    }

    private static class Picker {
        private final Context context;
        private final String title;
        private final Callback callback;
        private final SeekBar hue;
        private final SeekBar saturation;
        private final SeekBar brightness;
        private final SeekBar red;
        private final SeekBar green;
        private final SeekBar blue;
        private final TextView preview;
        private final TextView hueValue;
        private final TextView saturationValue;
        private final TextView brightnessValue;
        private final TextView redValue;
        private final TextView greenValue;
        private final TextView blueValue;
        private final EditText hex;
        private boolean syncing;
        private int color;

        Picker(Context context, String title, String initialColor, Callback callback) {
            this.context = context;
            this.title = title;
            this.callback = callback;
            color = parseColor(initialColor, Color.WHITE);
            hue = slider(360);
            saturation = slider(100);
            brightness = slider(100);
            red = slider(255);
            green = slider(255);
            blue = slider(255);
            preview = new TextView(context);
            hueValue = value();
            saturationValue = value();
            brightnessValue = value();
            redValue = value();
            greenValue = value();
            blueValue = value();
            hex = new EditText(context);
        }

        void show() {
            LinearLayout content = column();
            content.setPadding(Ui.dp(context, 14), Ui.dp(context, 8),
                Ui.dp(context, 14), Ui.dp(context, 8));
            content.addView(presets());
            preview.setMinHeight(Ui.dp(context, 48));
            content.addView(preview);

            LinearLayout hexRow = row();
            hex.setSingleLine(true);
            hex.setInputType(InputType.TYPE_CLASS_TEXT);
            hexRow.addView(hex, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            Button applyHex = smallButton("カラーコードを反映");
            applyHex.setOnClickListener(view -> applyHex());
            hexRow.addView(applyHex);
            content.addView(hexRow);

            content.addView(label("HSV"));
            content.addView(sliderRow("H", hue, hueValue));
            content.addView(sliderRow("S", saturation, saturationValue));
            content.addView(sliderRow("V", brightness, brightnessValue));
            content.addView(label("RGB"));
            content.addView(sliderRow("R", red, redValue));
            content.addView(sliderRow("G", green, greenValue));
            content.addView(sliderRow("B", blue, blueValue));
            syncFromColor();

            AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(scroll(content))
                .setPositiveButton("反映", (value, which) -> callback.selected(selectedColor()))
                .setNegativeButton("キャンセル", null)
                .create();
            dialog.show();
        }

        private GridLayout presets() {
            GridLayout grid = new GridLayout(context);
            grid.setColumnCount(4);
            grid.setPadding(0, 0, 0, Ui.dp(context, 8));
            for (int preset : PRESETS) {
                Button button = new Button(context);
                GradientDrawable background = new GradientDrawable();
                background.setColor(preset);
                background.setStroke(Ui.dp(context, 1), Color.DKGRAY);
                button.setBackground(background);
                GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                params.width = 0;
                params.height = Ui.dp(context, 54);
                params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                params.setMargins(Ui.dp(context, 3), Ui.dp(context, 3),
                    Ui.dp(context, 3), Ui.dp(context, 3));
                button.setLayoutParams(params);
                button.setOnClickListener(view -> {
                    color = preset;
                    syncFromColor();
                });
                grid.addView(button);
            }
            return grid;
        }

        private LinearLayout sliderRow(String caption, SeekBar slider, TextView value) {
            LinearLayout row = row();
            TextView label = new TextView(context);
            label.setText(caption);
            label.setTextSize(16);
            row.addView(label, new LinearLayout.LayoutParams(Ui.dp(context, 26),
                LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(slider, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(value, new LinearLayout.LayoutParams(Ui.dp(context, 44),
                LinearLayout.LayoutParams.WRAP_CONTENT));
            return row;
        }

        private SeekBar slider(int max) {
            SeekBar slider = new SeekBar(context);
            slider.setMax(max);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (!fromUser || syncing) return;
                    if (seekBar == hue || seekBar == saturation || seekBar == brightness) {
                        syncFromHsv();
                    } else {
                        syncFromRgb();
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            return slider;
        }

        private void syncFromHsv() {
            color = Color.HSVToColor(new float[]{
                hue.getProgress(), saturation.getProgress() / 100f, brightness.getProgress() / 100f
            });
            syncFromColor();
        }

        private void syncFromRgb() {
            color = Color.rgb(red.getProgress(), green.getProgress(), blue.getProgress());
            syncFromColor();
        }

        private void applyHex() {
            int parsed = parseColor(hex.getText().toString(), Integer.MIN_VALUE);
            if (parsed == Integer.MIN_VALUE) {
                hex.setError("例: #FFF19A");
                return;
            }
            color = parsed;
            syncFromColor();
        }

        private void syncFromColor() {
            syncing = true;
            float[] hsv = new float[3];
            Color.colorToHSV(color, hsv);
            hue.setProgress(Math.round(hsv[0]));
            saturation.setProgress(Math.round(hsv[1] * 100));
            brightness.setProgress(Math.round(hsv[2] * 100));
            red.setProgress(Color.red(color));
            green.setProgress(Color.green(color));
            blue.setProgress(Color.blue(color));
            hueValue.setText(String.valueOf(hue.getProgress()));
            saturationValue.setText(String.valueOf(saturation.getProgress()));
            brightnessValue.setText(String.valueOf(brightness.getProgress()));
            redValue.setText(String.valueOf(red.getProgress()));
            greenValue.setText(String.valueOf(green.getProgress()));
            blueValue.setText(String.valueOf(blue.getProgress()));
            hex.setText(hexColor());
            GradientDrawable background = new GradientDrawable();
            background.setColor(color);
            background.setStroke(Ui.dp(context, 1), Color.DKGRAY);
            preview.setBackground(background);
            syncing = false;
        }

        private String hexColor() {
            return String.format(Locale.US, "#%06X", 0xFFFFFF & color);
        }

        private String selectedColor() {
            color = parseColor(hex.getText().toString(), color);
            return hexColor();
        }

        private TextView label(String text) {
            TextView value = new TextView(context);
            value.setText(text);
            value.setTextSize(18);
            value.setPadding(0, Ui.dp(context, 8), 0, 0);
            return value;
        }

        private TextView value() {
            TextView value = new TextView(context);
            value.setGravity(android.view.Gravity.CENTER_VERTICAL);
            return value;
        }

        private Button smallButton(String text) {
            Button button = new Button(context);
            button.setText(text);
            button.setAllCaps(false);
            return button;
        }

        private LinearLayout column() {
            LinearLayout layout = new LinearLayout(context);
            layout.setOrientation(LinearLayout.VERTICAL);
            return layout;
        }

        private LinearLayout row() {
            LinearLayout layout = new LinearLayout(context);
            layout.setOrientation(LinearLayout.HORIZONTAL);
            layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
            return layout;
        }

        private ScrollView scroll(View view) {
            ScrollView scroll = new ScrollView(context);
            scroll.addView(view);
            return scroll;
        }

        private int parseColor(String value, int fallback) {
            try {
                if (value == null || value.trim().isEmpty()) return fallback;
                return Color.parseColor(value.trim());
            } catch (RuntimeException ignored) {
                return fallback;
            }
        }
    }
}
