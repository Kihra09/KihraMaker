package com.kihra.maker.engine;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RelativeLayout;
import android.widget.TextView;

import java.util.function.BooleanSupplier;

/**
 * A small round fast-forward button on the game screen (same for every RPG Maker engine).
 * Tap = switch fast forward on/off, drag = move it (the position is remembered).
 */
final class FastForwardButton {
    private final TextView view;
    private final BooleanSupplier isOn;
    private final SharedPreferences prefs;
    private final float density;
    private final int accent;

    FastForwardButton(Context context, ViewGroup parent, float opacity, Runnable toggle, BooleanSupplier isOn) {
        this.isOn = isOn;
        this.density = context.getResources().getDisplayMetrics().density;
        this.prefs = context.getSharedPreferences("kihra_ff_button", Context.MODE_PRIVATE);
        this.accent = Color.parseColor("#FF8FA3");
        view = new TextView(context);
        view.setText("▶▶");
        view.setTextSize(12f);
        view.setGravity(Gravity.CENTER);
        view.setIncludeFontPadding(false);
        view.setAlpha(Math.max(0.35f, Math.min(1f, opacity)));
        int size = Math.round(44 * density);
        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(size, size);
        lp.leftMargin = prefs.getInt("x", Math.round(10 * density));
        lp.topMargin = prefs.getInt("y", Math.round(110 * density));
        view.setLayoutParams(lp);
        view.setElevation(8 * density);
        refresh();
        view.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private int startLeft, startTop;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                RelativeLayout.LayoutParams p = (RelativeLayout.LayoutParams) v.getLayoutParams();
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startLeft = p.leftMargin;
                        startTop = p.topMargin;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                        if (!moved && Math.hypot(dx, dy) > 8 * density) moved = true;
                        if (moved) {
                            ViewGroup par = (ViewGroup) v.getParent();
                            int maxX = Math.max(0, par.getWidth() - v.getWidth());
                            int maxY = Math.max(0, par.getHeight() - v.getHeight());
                            p.leftMargin = Math.max(0, Math.min(maxX, Math.round(startLeft + dx)));
                            p.topMargin = Math.max(0, Math.min(maxY, Math.round(startTop + dy)));
                            v.setLayoutParams(p);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            prefs.edit().putInt("x", p.leftMargin).putInt("y", p.topMargin).apply();
                        } else {
                            toggle.run();
                            refresh();
                        }
                        return true;
                    default:
                        return true;
                }
            }
        });
        parent.addView(view);
    }

    /** Call after the speed was changed from somewhere else (the menu). */
    void refresh() {
        boolean on = isOn.getAsBoolean();
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(on ? accent : Color.parseColor("#99000000"));
        bg.setStroke(Math.round(1.5f * density), on ? Color.WHITE : Color.parseColor("#66FFFFFF"));
        view.setBackground(bg);
        view.setTextColor(on ? Color.parseColor("#2B0A12") : Color.WHITE);
    }
}
