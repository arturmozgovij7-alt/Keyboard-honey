package ua.artur.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void applySystemBarInsets(View view) {
        final int baseLeft = view.getPaddingLeft();
        final int baseTop = view.getPaddingTop();
        final int baseRight = view.getPaddingRight();
        final int baseBottom = view.getPaddingBottom();
        view.setOnApplyWindowInsetsListener((target, insets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets systemBars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                );
                left = systemBars.left;
                top = systemBars.top;
                right = systemBars.right;
                bottom = systemBars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
                if (Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) {
                    android.view.DisplayCutout cutout = insets.getDisplayCutout();
                    left = Math.max(left, cutout.getSafeInsetLeft());
                    top = Math.max(top, cutout.getSafeInsetTop());
                    right = Math.max(right, cutout.getSafeInsetRight());
                    bottom = Math.max(bottom, cutout.getSafeInsetBottom());
                }
            }
            target.setPadding(baseLeft + left, baseTop + top, baseRight + right, baseBottom + bottom);
            return insets;
        });
        view.requestApplyInsets();
    }

    private int color(int resource) {
        return getColor(resource);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(34), dp(22), dp(24));
        page.setBackgroundColor(color(R.color.background));
        setContentView(page);
        applySystemBarInsets(page);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("EXPRESSIVE KEYBOARD");
        eyebrow.setTextColor(color(R.color.primary));
        eyebrow.setTextSize(12);
        eyebrow.setLetterSpacing(0.12f);
        eyebrow.setTypeface(roundedTypeface(Typeface.BOLD));
        page.addView(eyebrow, new LinearLayout.LayoutParams(-1, -2));

        TextView title = new TextView(this);
        title.setText("Клавіатура");
        title.setTextColor(color(R.color.text_primary));
        title.setTextSize(32);
        title.setTypeface(roundedTypeface(Typeface.BOLD));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(7);
        page.addView(title, titleParams);

        TextView intro = new TextView(this);
        intro.setText("Твоя клавіатура для щоденного набору. Увімкни її в системі й обери для введення.");
        intro.setTextColor(color(R.color.on_surface_variant));
        intro.setTextSize(16);
        intro.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams introParams = new LinearLayout.LayoutParams(-1, -2);
        introParams.topMargin = dp(8);
        page.addView(intro, introParams);

        LinearLayout languageCard = new LinearLayout(this);
        languageCard.setOrientation(LinearLayout.VERTICAL);
        languageCard.setPadding(dp(18), dp(16), dp(18), dp(16));
        languageCard.setBackground(rounded(color(R.color.surface_container), dp(24)));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(24);
        page.addView(languageCard, cardParams);

        TextView languageTag = new TextView(this);
        languageTag.setText("EN  ·  UKR");
        languageTag.setTextColor(color(R.color.on_primary_container));
        languageTag.setTextSize(12);
        languageTag.setTypeface(roundedTypeface(Typeface.BOLD));
        languageTag.setGravity(Gravity.CENTER);
        languageTag.setPadding(dp(12), dp(6), dp(12), dp(6));
        languageTag.setBackground(rounded(color(R.color.primary_container), dp(18)));
        languageCard.addView(languageTag, new LinearLayout.LayoutParams(-2, -2));

        TextView languageTitle = new TextView(this);
        languageTitle.setText("English + Українська");
        languageTitle.setTextColor(color(R.color.text_primary));
        languageTitle.setTextSize(18);
        languageTitle.setTypeface(roundedTypeface(Typeface.BOLD));
        LinearLayout.LayoutParams languageTitleParams = new LinearLayout.LayoutParams(-1, -2);
        languageTitleParams.topMargin = dp(10);
        languageCard.addView(languageTitle, languageTitleParams);

        TextView languageHint = new TextView(this);
        languageHint.setText("Перемикай розкладку кнопкою EN / UKR на клавіатурі.");
        languageHint.setTextColor(color(R.color.on_surface_variant));
        languageHint.setTextSize(14);
        languageHint.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams languageHintParams = new LinearLayout.LayoutParams(-1, -2);
        languageHintParams.topMargin = dp(4);
        languageCard.addView(languageHint, languageHintParams);

        Button enable = createActionButton(
                "Увімкнути клавіатуру",
                color(R.color.primary), color(R.color.on_primary),
                blend(color(R.color.primary), color(R.color.on_primary), 0.14f), color(R.color.on_primary),
                this::openKeyboardSettings
        );
        LinearLayout.LayoutParams enableParams = new LinearLayout.LayoutParams(-1, dp(56));
        enableParams.topMargin = dp(24);
        page.addView(enable, enableParams);

        Button choose = createActionButton(
                "Вибрати клавіатуру",
                color(R.color.secondary_container), color(R.color.on_secondary),
                color(R.color.primary_container), color(R.color.on_primary_container),
                this::showKeyboardPicker
        );
        LinearLayout.LayoutParams chooseParams = new LinearLayout.LayoutParams(-1, dp(56));
        chooseParams.topMargin = dp(10);
        page.addView(choose, chooseParams);

        TextView privacy = new TextView(this);
        privacy.setText("Набраний текст обробляється локально. Підказки та інші функції можна буде додати згодом.");
        privacy.setTextColor(color(R.color.on_surface_variant));
        privacy.setTextSize(14);
        privacy.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams privacyParams = new LinearLayout.LayoutParams(-1, -2);
        privacyParams.topMargin = dp(22);
        page.addView(privacy, privacyParams);
    }

    private Button createActionButton(String label, int background, int foreground,
                                      int pressedBackground, int pressedForeground, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setTextColor(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{}},
                new int[]{pressedForeground, foreground}
        ));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, rounded(pressedBackground, dp(22)));
        states.addState(new int[]{}, rounded(background, dp(22)));
        button.setBackgroundTintList(null);
        button.setBackground(states);
        button.setElevation(dp(1));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private Typeface roundedTypeface(int style) {
        return Typeface.create("sans-serif-rounded", style);
    }

    private GradientDrawable rounded(int fill, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private int blend(int from, int to, float amount) {
        int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * amount);
        int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * amount);
        int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * amount);
        return Color.rgb(red, green, blue);
    }

    private void showKeyboardPicker() {
        InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null) manager.showInputMethodPicker();
    }

    private void openKeyboardSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
        } catch (Exception ignored) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
