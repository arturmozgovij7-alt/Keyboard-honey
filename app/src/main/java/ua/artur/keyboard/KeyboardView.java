package ua.artur.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.animation.OvershootInterpolator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class KeyboardView extends LinearLayout {
    private enum KeyKind { LETTER, FUNCTION, ACTIVE_FUNCTION, LANGUAGE, SPACE, ENTER }

    interface Actions {
        void onText(String text);
        void onSpace();
        void onDelete();
        void onEnter();
        void onShift();
        void onLanguage();
        void onSymbols();
        void onEmoji();
        void onPasteClipboard();
        void onOpenSettings();
    }

    private final Actions actions;
    private final int keyboardBackground;
    private final int keyBackground;
    private final int functionBackground;
    private final int languageBackground;
    private final int primaryBackground;
    private final int primaryText;
    private final int onSurface;
    private final int onFunction;
    private final int onLanguage;
    private final int onSurfaceVariant;
    private final int onPrimaryContainer;
    private final int basePaddingLeft;
    private final int basePaddingRight;
    private final int basePaddingBottom;
    private boolean english;
    private boolean symbols;
    private boolean shifted;
    private EditorInfo editorInfo;
    private TextView clipboardPreview;
    private String clipboardText;
    private boolean clipboardHidden;

    KeyboardView(Context context, Actions actions) {
        super(context);
        this.actions = actions;
        keyboardBackground = context.getColor(R.color.surface_container);
        keyBackground = context.getColor(R.color.surface_key);
        functionBackground = context.getColor(R.color.secondary_container);
        languageBackground = context.getColor(R.color.primary_container);
        primaryBackground = context.getColor(R.color.primary);
        primaryText = context.getColor(R.color.on_primary);
        onSurface = context.getColor(R.color.on_surface);
        onFunction = context.getColor(R.color.on_secondary);
        onLanguage = context.getColor(R.color.on_primary_container);
        onSurfaceVariant = context.getColor(R.color.on_surface_variant);
        onPrimaryContainer = context.getColor(R.color.on_primary_container);
        setOrientation(VERTICAL);
        basePaddingLeft = dp(4);
        basePaddingRight = dp(4);
        basePaddingBottom = dp(7);
        setPadding(basePaddingLeft, dp(4), basePaddingRight, basePaddingBottom);
        setBackgroundColor(keyboardBackground);
        int systemUiFlags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (Build.VERSION.SDK_INT >= 26 && Color.luminance(keyboardBackground) > 0.5f) {
            systemUiFlags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        setSystemUiVisibility(systemUiFlags);
        refreshKeys();
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        int leftInset;
        int rightInset;
        int bottomInset;
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets navBarInsets = insets.getInsets(WindowInsets.Type.navigationBars());
            leftInset = navBarInsets.left;
            rightInset = navBarInsets.right;
            bottomInset = navBarInsets.bottom;
        } else {
            leftInset = insets.getSystemWindowInsetLeft();
            rightInset = insets.getSystemWindowInsetRight();
            bottomInset = insets.getSystemWindowInsetBottom();
        }

        int newLeft = basePaddingLeft + leftInset;
        int newRight = basePaddingRight + rightInset;
        int newBottom = basePaddingBottom + bottomInset;
        if (getPaddingLeft() != newLeft || getPaddingRight() != newRight || getPaddingBottom() != newBottom) {
            setPadding(newLeft, getPaddingTop(), newRight, newBottom);
        }

        if (bottomInset > 0 || leftInset > 0 || rightInset > 0) {
            return insets.replaceSystemWindowInsets(
                    0,
                    insets.getSystemWindowInsetTop(),
                    0,
                    0
            );
        }
        return insets;
    }

    void setLanguage(boolean english) { this.english = english; }
    void setSymbols(boolean symbols) { this.symbols = symbols; }
    void setShifted(boolean shifted) { this.shifted = shifted; }
    void setEditorInfo(EditorInfo editorInfo) { this.editorInfo = editorInfo; refreshKeys(); }
    void setClipboardPreview(String text, boolean hidden) {
        clipboardText = text;
        clipboardHidden = hidden;
        updateClipboardPreview();
    }

    void refreshKeys() {
        removeAllViews();
        addToolbar();
        if (symbols) {
            addLetterRow("1234567890", false);
            addLetterRow("@#$%&-+()", false);
            addSymbolThirdRow();
        } else {
            addLetterRow(english ? "qwertyuiop" : "йцукенгшщзхїґ", true);
            addLetterRow(english ? "asdfghjkl" : "фівапролджє", true);
            addLetterThirdRow();
        }
        addBottomRow();
    }

    private void addToolbar() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView language = makeKey(english ? "EN" : "UKR", KeyKind.LANGUAGE, 13, () -> actions.onLanguage());
        row.addView(language, fixedParams(dp(52), dp(43)));

        clipboardPreview = makeKey("", KeyKind.FUNCTION, 13, () -> actions.onPasteClipboard());
        clipboardPreview.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        clipboardPreview.setPadding(dp(11), 0, dp(8), 0);
        clipboardPreview.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(clipboardPreview, weightedParams(1f, dp(43)));
        updateClipboardPreview();

        TextView settings = makeKey("⋯", KeyKind.FUNCTION, 22, () -> actions.onOpenSettings());
        row.addView(settings, fixedParams(dp(48), dp(43)));
        LayoutParams params = new LayoutParams(-1, dp(49));
        params.bottomMargin = dp(2);
        addView(row, params);
    }

    private void addLetterRow(String characters, boolean applyShift) {
        List<String> labels = new ArrayList<>();
        for (int index = 0; index < characters.length(); index++) {
            String value = characters.substring(index, index + 1);
            labels.add(applyShift && shifted ? value.toUpperCase(Locale.ROOT) : value);
        }
        addRow(labels);
    }

    private void addLetterThirdRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        addWeightedKey(row, "⇧", 1.35f, shifted ? KeyKind.ACTIVE_FUNCTION : KeyKind.FUNCTION, 18, () -> actions.onShift());
        String chars = english ? "zxcvbnm" : "ячсмитьбю";
        for (int index = 0; index < chars.length(); index++) {
            String value = chars.substring(index, index + 1);
            String label = shifted ? value.toUpperCase(Locale.ROOT) : value;
            addWeightedKey(row, label, 1f, KeyKind.LETTER, 19, () -> {
                actions.onText(label);
                if (shifted) {
                    shifted = false;
                    refreshKeys();
                }
            });
        }
        addWeightedKey(row, "⌫", 1.35f, KeyKind.FUNCTION, 19, () -> actions.onDelete());
        addRowView(row);
    }

    private void addSymbolThirdRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String[] symbolsRow = {"=", "\\", "<", ">", "[", "]", "{", "}"};
        for (String symbol : symbolsRow) {
            addWeightedKey(row, symbol, 1f, KeyKind.LETTER, 18, () -> actions.onText(symbol));
        }
        addWeightedKey(row, "⌫", 1.4f, KeyKind.FUNCTION, 19, () -> actions.onDelete());
        addRowView(row);
    }

    private void addBottomRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        String symbolsLabel = symbols ? "АБВ" : "?123";
        addWeightedKey(row, symbolsLabel, 1.35f, KeyKind.FUNCTION, 14, () -> actions.onSymbols());
        addWeightedKey(row, ",", 0.9f, KeyKind.FUNCTION, 19, () -> actions.onText(","));
        addWeightedKey(row, "🙂", 0.95f, KeyKind.FUNCTION, 18, () -> actions.onEmoji());

        TextView space = makeKey(english ? "English" : "Українська", KeyKind.SPACE, 14, () -> actions.onSpace());
        row.addView(space, weightedParams(4.1f));

        addWeightedKey(row, ".", 0.9f, KeyKind.FUNCTION, 19, () -> actions.onText("."));
        TextView enterButton = makeKey(getEnterLabel(), KeyKind.ENTER, 16, () -> actions.onEnter());
        row.addView(enterButton, weightedParams(1.4f));
        addRowView(row);
    }

    private String getEnterLabel() {
        if (editorInfo == null) return "↵";
        switch (editorInfo.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_GO: return "→";
            case EditorInfo.IME_ACTION_SEARCH: return "⌕";
            case EditorInfo.IME_ACTION_SEND: return "➤";
            case EditorInfo.IME_ACTION_NEXT: return "⇥";
            case EditorInfo.IME_ACTION_DONE: return "✓";
            default: return "↵";
        }
    }

    private void addRow(List<String> labels) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        for (String label : labels) {
            addWeightedKey(row, label, 1f, KeyKind.LETTER, labels.size() > 11 ? 17 : 19,
                    () -> actions.onText(label));
        }
        addRowView(row);
    }

    private void addWeightedKey(LinearLayout row, String label, float weight,
                                KeyKind kind, int textSize, Runnable action) {
        TextView key = makeKey(label, kind, textSize, action);
        row.addView(key, weightedParams(weight));
    }

    private TextView makeKey(String label, KeyKind kind, int textSize, Runnable action) {
        TextView key = new TextView(getContext());
        key.setText(label);
        key.setGravity(Gravity.CENTER);
        key.setTextColor(keyTextColors(kind));
        key.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
        key.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        key.setSingleLine(true);
        key.setPadding(dp(1), 0, dp(1), 0);
        key.setBackground(keyBackgrounds(kind));
        key.setClickable(true);
        key.setFocusable(true);
        key.setOnClickListener(v -> action.run());
        key.setContentDescription(accessibleLabel(label));
        addExpressivePress(key);
        return key;
    }

    private void updateClipboardPreview() {
        if (clipboardPreview == null) return;
        if (clipboardHidden) {
            clipboardPreview.setText("📋  Буфер приховано");
            clipboardPreview.setContentDescription("Буфер обміну прихований у приватному полі");
            clipboardPreview.setEnabled(false);
        } else if (clipboardText == null || clipboardText.trim().isEmpty()) {
            clipboardPreview.setText("📋  Буфер порожній");
            clipboardPreview.setContentDescription("Буфер обміну порожній");
            clipboardPreview.setEnabled(false);
        } else {
            String singleLine = clipboardText.replace('\n', ' ').replace('\r', ' ');
            clipboardPreview.setText("📋  " + singleLine);
            clipboardPreview.setContentDescription("Вставити з буфера обміну: " + singleLine);
            clipboardPreview.setEnabled(true);
        }
    }

    private StateListDrawable keyBackgrounds(KeyKind kind) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, background(pressedBackground(kind), dp(20)));
        states.addState(new int[]{}, background(normalBackground(kind), dp(14)));
        return states;
    }

    private ColorStateList keyTextColors(KeyKind kind) {
        return new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{}},
                new int[]{pressedText(kind), normalText(kind)}
        );
    }

    private int normalBackground(KeyKind kind) {
        switch (kind) {
            case LETTER: return keyBackground;
            case LANGUAGE: return languageBackground;
            case ENTER: case ACTIVE_FUNCTION: return primaryBackground;
            default: return functionBackground;
        }
    }

    private int normalText(KeyKind kind) {
        switch (kind) {
            case LETTER: return onSurface;
            case LANGUAGE: return onLanguage;
            case ENTER: case ACTIVE_FUNCTION: return primaryText;
            case SPACE: return onSurfaceVariant;
            default: return onFunction;
        }
    }

    private int pressedBackground(KeyKind kind) {
        if (kind == KeyKind.SPACE) return languageBackground;
        if (kind == KeyKind.ENTER) return blend(primaryBackground, primaryText, 0.16f);
        return primaryBackground;
    }

    private int pressedText(KeyKind kind) {
        if (kind == KeyKind.SPACE) return onPrimaryContainer;
        return primaryText;
    }

    private void addExpressivePress(TextView key) {
        key.setOnTouchListener((view, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                view.animate().cancel();
                view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                view.animate().cancel();
                view.animate().scaleX(1f).scaleY(1f)
                        .setInterpolator(new OvershootInterpolator(1.5f))
                        .setDuration(220).start();
            }
            return false;
        });
    }

    private int blend(int from, int to, float amount) {
        int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * amount);
        int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * amount);
        int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * amount);
        return Color.rgb(red, green, blue);
    }

    private String accessibleLabel(String label) {
        switch (label) {
            case "⌫": return "Видалити символ";
            case "⇧": return "Shift";
            case "EN": case "UKR": return "Перемкнути мову";
            case "?123": return "Символи";
            case "АБВ": return "Літери";
            case "🙂": return "Смайлик";
            default: return label;
        }
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private LayoutParams weightedParams(float weight) {
        LayoutParams params = new LayoutParams(0, dp(50), weight);
        params.setMargins(dp(2), dp(4), dp(2), dp(4));
        return params;
    }

    private LayoutParams weightedParams(float weight, int height) {
        LayoutParams params = new LayoutParams(0, height, weight);
        params.setMargins(dp(2), 0, dp(2), 0);
        return params;
    }

    private LayoutParams fixedParams(int width, int height) {
        LayoutParams params = new LayoutParams(width, height);
        params.setMargins(dp(2), 0, dp(2), 0);
        return params;
    }

    private void addRowView(LinearLayout row) {
        LayoutParams params = new LayoutParams(-1, dp(58));
        addView(row, params);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
