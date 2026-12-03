package ua.artur.keyboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.PersistableBundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

public class KeyboardInputMethodService extends InputMethodService implements KeyboardView.Actions {
    private KeyboardView keyboardView;
    private boolean english;
    private boolean symbols;
    private boolean shifted;
    private EditorInfo currentEditor;
    private ClipboardManager clipboardManager;
    private ClipboardManager.OnPrimaryClipChangedListener clipboardListener;
    private boolean clipboardListenerRegistered;
    private String clipboardText;

    @Override
    public void onCreate() {
        super.onCreate();
        clipboardManager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboardListener = this::refreshClipboardPreview;

        Window imeWindow = getWindow() == null ? null : getWindow().getWindow();
        if (imeWindow != null) {
            imeWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            imeWindow.setNavigationBarColor(Color.TRANSPARENT);
            if (Build.VERSION.SDK_INT >= 29) imeWindow.setNavigationBarContrastEnforced(false);
        }
    }

    @Override
    public View onCreateInputView() {
        keyboardView = new KeyboardView(this, this);
        keyboardView.setLanguage(english);
        keyboardView.setSymbols(symbols);
        keyboardView.setShifted(shifted);
        keyboardView.setEditorInfo(currentEditor);
        keyboardView.setClipboardPreview(clipboardText, isPrivateInputField());
        return keyboardView;
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        currentEditor = attribute;
        if (keyboardView != null) {
            keyboardView.setClipboardPreview(clipboardText, isPrivateInputField());
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        currentEditor = info;
        if (keyboardView != null) keyboardView.setEditorInfo(info);
        registerClipboardListener();
        refreshClipboardPreview();
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        unregisterClipboardListener();
        clipboardText = null;
        if (keyboardView != null) {
            keyboardView.setClipboardPreview(null, isPrivateInputField());
        }
        super.onFinishInputView(finishingInput);
    }

    @Override
    public void onDestroy() {
        unregisterClipboardListener();
        super.onDestroy();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public void onText(String text) {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        connection.commitText(text, 1);
        if (shifted && !symbols) {
            shifted = false;
            refreshKeyboard();
        }
    }

    @Override
    public void onSpace() {
        InputConnection connection = getCurrentInputConnection();
        if (connection != null) connection.commitText(" ", 1);
    }

    @Override
    public void onDelete() {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            connection.deleteSurroundingTextInCodePoints(1, 0);
        } else {
            CharSequence before = connection.getTextBeforeCursor(2, 0);
            int count = before != null && before.length() >= 2
                    && Character.isHighSurrogate(before.charAt(before.length() - 2))
                    && Character.isLowSurrogate(before.charAt(before.length() - 1)) ? 2 : 1;
            connection.deleteSurroundingText(count, 0);
        }
    }

    @Override
    public void onEnter() {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        int action = currentEditor == null
                ? EditorInfo.IME_ACTION_NONE
                : currentEditor.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean suppressAction = currentEditor != null
                && (currentEditor.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        if (!suppressAction && action != EditorInfo.IME_ACTION_NONE
                && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            connection.performEditorAction(action);
        } else {
            connection.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
            connection.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
        }
    }

    @Override
    public void onShift() {
        shifted = !shifted;
        refreshKeyboard();
    }

    @Override
    public void onLanguage() {
        english = !english;
        symbols = false;
        refreshKeyboard();
    }

    @Override
    public void onSymbols() {
        symbols = !symbols;
        refreshKeyboard();
    }

    @Override
    public void onEmoji() {
        onText("🙂");
    }

    @Override
    public void onPasteClipboard() {
        if (clipboardText == null || isPrivateInputField()) return;
        InputConnection connection = getCurrentInputConnection();
        if (connection != null) connection.commitText(clipboardText, 1);
    }

    @Override
    public void onOpenSettings() {
        android.content.Intent intent = new android.content.Intent(this, MainActivity.class);
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private void refreshKeyboard() {
        if (keyboardView != null) {
            keyboardView.setLanguage(english);
            keyboardView.setSymbols(symbols);
            keyboardView.setShifted(shifted);
            keyboardView.refreshKeys();
        }
    }

    private void registerClipboardListener() {
        if (clipboardManager == null || clipboardListenerRegistered) return;
        try {
            clipboardManager.addPrimaryClipChangedListener(clipboardListener);
            clipboardListenerRegistered = true;
        } catch (SecurityException ignored) {
            clipboardText = null;
        }
    }

    private void unregisterClipboardListener() {
        if (clipboardManager == null || !clipboardListenerRegistered) return;
        clipboardManager.removePrimaryClipChangedListener(clipboardListener);
        clipboardListenerRegistered = false;
    }

    private void refreshClipboardPreview() {
        String text = null;
        if (!isPrivateInputField() && clipboardManager != null) {
            try {
                if (clipboardManager.hasPrimaryClip()) {
                    ClipData clip = clipboardManager.getPrimaryClip();
                    if (clip != null && clip.getItemCount() > 0 && !isSensitiveClip(clip)) {
                        CharSequence itemText = clip.getItemAt(0).getText();
                        if (itemText != null) text = itemText.toString();
                    }
                }
            } catch (SecurityException ignored) {
                text = null;
            }
        }
        clipboardText = text;
        if (keyboardView != null) {
            keyboardView.setClipboardPreview(clipboardText, isPrivateInputField());
        }
    }

    private boolean isSensitiveClip(ClipData clip) {
        if (Build.VERSION.SDK_INT < 24) return false;
        PersistableBundle extras = clip.getDescription().getExtras();
        return extras != null && extras.getBoolean("android.content.extra.IS_SENSITIVE", false);
    }

    private boolean isPrivateInputField() {
        if (currentEditor == null) return false;
        if ((currentEditor.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) return true;

        int inputClass = currentEditor.inputType & EditorInfo.TYPE_MASK_CLASS;
        int variation = currentEditor.inputType & EditorInfo.TYPE_MASK_VARIATION;
        if (inputClass == EditorInfo.TYPE_CLASS_TEXT) {
            return variation == EditorInfo.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == EditorInfo.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == EditorInfo.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        }
        return inputClass == EditorInfo.TYPE_CLASS_NUMBER
                && variation == EditorInfo.TYPE_NUMBER_VARIATION_PASSWORD;
    }
}
