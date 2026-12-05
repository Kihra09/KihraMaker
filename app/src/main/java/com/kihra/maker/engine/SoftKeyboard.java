package com.kihra.maker.engine;

import android.app.Activity;
import android.content.Context;
import android.view.inputmethod.InputMethodManager;

/** Shows the phone's keyboard over a game (for name entry and games that want typing). */
final class SoftKeyboard {
    private SoftKeyboard() {}

    static void toggle(Activity a) {
        InputMethodManager imm = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);
    }
}
