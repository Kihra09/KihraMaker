package com.kihra.maker.engine;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.content.Context;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.ViewGroup.LayoutParams;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.Toast;

import com.hatkid.mkxpz.gamepad.Gamepad;
import com.hatkid.mkxpz.gamepad.GamepadButton;
import com.hatkid.mkxpz.gamepad.GamepadConfig;
import com.kihra.maker.data.PlayLog;
import com.kihra.maker.data.SessionLog;
import com.kihra.maker.data.Shots;

import org.easyrpg.player.player.EasyRpgPlayerActivity;
import org.libsdl.app.SDLActivity;

import java.io.File;
import java.io.FileOutputStream;

/**
 * RPG Maker 2000/2003 screen: the EasyRPG engine inside KihraMaker's own game screen (same on-screen
 * controls, layout editor, gestures, wallpaper, menu, achievement pop-up and play time as the other
 * RPG Maker versions). EasyRPG's own settings stay available from the menu.
 */
public class EasyGameActivity extends EasyRpgPlayerActivity {
    private static final String TAG = "KihraMaker[Easy]";

    private final Gamepad mGamepad = new Gamepad();
    private boolean mGamepadInvisible = false;
    private String mGameId = "";
    private boolean mHaptics = true;
    private long mSegmentStart = 0L;
    private Handler mHandler;
    private Vibrator mVibrator;
    private ControlsEditor mControls;
    private GestureHandler mGestures;
    private AchievementPopup mAch;
    private boolean mFast = false;
    private FastForwardButton mFastButton;
    private final java.util.HashMap<Integer, Integer> mPadMap = new java.util.HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (mBrokenLibraries) return;

        mHandler = new Handler(getMainLooper());
        keepLandscape();
        mVibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        mGameId = getIntent().getStringExtra(EngineLauncher.EXTRA_GAME_ID);
        if (mGameId == null) mGameId = "";
        SessionLog.gameStarted(getApplicationContext());
        parsePadMap(getIntent().getStringExtra(EngineLauncher.EXTRA_PADMAP));
        mHaptics = getIntent().getBooleanExtra(EngineLauncher.EXTRA_HAPTICS, true);

        int opacity = Math.round(getIntent().getFloatExtra(EngineLauncher.EXTRA_CONTROLS_OPACITY, 0.6f) * 100f);
        GamepadConfig cfg = new GamepadConfig();
        cfg.opacity = Math.max(10, Math.min(100, opacity));
        cfg.scale = Math.max(50, Math.min(150, getIntent().getIntExtra(EngineLauncher.EXTRA_CONTROLS_SCALE, 100)));
        cfg.diagonalMovement = getIntent().getBooleanExtra(EngineLauncher.EXTRA_DIAGONAL, false);

        mGestures = new GestureHandler(mLayout,
                getIntent().getStringExtra(EngineLauncher.EXTRA_GESTURES),
                getResources().getDisplayMetrics().density,
                () -> { if (mHaptics) tick(); },
                SDLActivity::onNativeKeyDown, SDLActivity::onNativeKeyUp);
        mGamepadInvisible = false;
        mGamepad.init(cfg, mGamepadInvisible);
        final GamepadButton.OnKeyDownListener downL = key -> {
            if (mHaptics) tick();
            SDLActivity.onNativeKeyDown(key);
        };
        final GamepadButton.OnKeyUpListener upL = SDLActivity::onNativeKeyUp;
        mGamepad.setOnKeyDownListener(downL::onKeyDown);
        mGamepad.setOnKeyUpListener(upL::onKeyUp);
        if (mLayout != null) {
            mGamepad.attachTo(this, mLayout);
            File base = getExternalFilesDir(null);
            if (base == null) base = getFilesDir();
            String layout = getIntent().getStringExtra(EngineLauncher.EXTRA_LAYOUT);
            if (layout == null || layout.isEmpty()) layout = Shots.INSTANCE.key(mGameId);
            mControls = new ControlsEditor(this, mLayout,
                    new File(base, "controls/" + layout + ".json"),
                    new File(base, "controls/default.json"),
                    getIntent().getBooleanExtra(EngineLauncher.EXTRA_JOYSTICK, false),
                    cfg.diagonalMovement, cfg.opacity, downL, upL, this::showMenu);
            mControls.install();
            mFastButton = new FastForwardButton(this, mLayout, getIntent().getFloatExtra(EngineLauncher.EXTRA_CONTROLS_OPACITY, 0.6f), this::toggleFastForward, () -> mFast);
            setupWallpaper();
            mAch = new AchievementPopup(this, mLayout, () -> {
                if (mSegmentStart > 0) {
                    long now = System.currentTimeMillis();
                    PlayLog.append(getApplicationContext(), mGameId, mSegmentStart, now);
                    mSegmentStart = now;
                }
            });
            mAch.start();
        }
    }

    /**
     * SDL3 changes the screen orientation by itself when the game window is created (it follows the window
     * size and its orientation hint), which put 2000/2003 games in portrait. The game screen is always
     * landscape, so put it back whenever SDL changes it.
     */
    private final Runnable mOrientationGuard = new Runnable() {
        @Override
        public void run() {
            if (isFinishing()) return;
            if (getRequestedOrientation() != android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }
            mHandler.postDelayed(this, 300);
        }
    };

    private void keepLandscape() {
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        mHandler.post(mOrientationGuard);
    }

    // ---- Wallpaper: the screen is shrunk to the game's aspect ratio with a picture behind it ----

    private void setupWallpaper() {
        String wallpaper = getIntent().getStringExtra(EngineLauncher.EXTRA_WALLPAPER);
        final boolean fill = getIntent().getBooleanExtra(EngineLauncher.EXTRA_FILL, false);
        if (wallpaper == null || wallpaper.isEmpty() || fill || mSurface == null) return;
        Bitmap bg = BitmapFactory.decodeFile(wallpaper);
        if (bg == null) return;
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(bg);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mLayout.addView(iv, 0, new RelativeLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        mLayout.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> fitSurface(r - l, b - t, 4f / 3f));
    }

    private void fitSurface(int width, int height, float aspect) {
        if (width <= 0 || height <= 0 || mSurface == null) return;
        int w, h;
        if ((float) width / height > aspect) {
            h = height;
            w = Math.round(height * aspect);
        } else {
            w = width;
            h = Math.round(width / aspect);
        }
        LayoutParams cur = mSurface.getLayoutParams();
        if (cur != null && cur.width == w && cur.height == h) return;
        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(w, h);
        lp.addRule(RelativeLayout.CENTER_IN_PARENT);
        mSurface.setLayoutParams(lp);
    }

    private void tick() {
        try {
            if (mVibrator == null || !mVibrator.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mVibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK));
            } else {
                mVibrator.vibrate(VibrationEffect.createOneShot(12, 80));
            }
        } catch (Exception ignored) {
        }
    }

    private void parsePadMap(String text) {
        if (text == null || text.isEmpty()) return;
        for (String pair : text.split(",")) {
            String[] p = pair.split(":");
            if (p.length != 2) continue;
            try {
                mPadMap.put(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
            } catch (NumberFormatException ignored) {
            }
        }
    }

    // ---- Menu ----

    private void showMenu() {
        final String[] items = {
                "Screenshot",
                mFast ? "Fast forward: turn off" : "Fast forward: on",
                "Show / hide FPS",
                "2000/2003 engine settings",
                "Reset game (back to the title)",
                "Edit layout",
                "Keyboard",
                "Exit game",
        };
        new AlertDialog.Builder(this)
                .setTitle("Menu")
                .setItems(items, (d, i) -> {
                    switch (i) {
                        case 0: takeScreenshot(); break;
                        case 1: toggleFastForward(); break;
                        case 2: toggleFps(); break;
                        case 3: openSettings(); break;
                        case 4: confirmReset(); break;
                        case 5: if (mControls != null) mControls.toggle(); break;
                        case 6: SoftKeyboard.toggle(this); break;
                        case 7: confirmExit(); break;
                        default: break;
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    /** EasyRPG's fast-forward key is F (held); the menu item holds it down until it is turned off. */
    private void toggleFastForward() {
        mFast = !mFast;
        if (mFast) SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_F);
        else SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_F);
        if (mFastButton != null) mFastButton.refresh();
        Toast.makeText(this, mFast ? "Fast forward on" : "Normal speed", Toast.LENGTH_SHORT).show();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle("Reset the game?")
                .setMessage("Goes back to the title screen. Progress that wasn't saved in the game is lost.")
                .setPositiveButton("Reset", (d, w) -> resetGame())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmExit() {
        new AlertDialog.Builder(this)
                .setTitle("Exit the game?")
                .setMessage("Progress that wasn't saved in the game is lost.")
                .setPositiveButton("Exit", (d, w) -> finish())
                .setNegativeButton("Keep playing", null)
                .show();
    }

    private void takeScreenshot() {
        final SurfaceView sv = mSurface;
        if (sv == null || sv.getWidth() <= 0 || sv.getHeight() <= 0) return;
        final Bitmap bmp = Bitmap.createBitmap(sv.getWidth(), sv.getHeight(), Bitmap.Config.ARGB_8888);
        final HandlerThread ht = new HandlerThread("kihra-shot");
        ht.start();
        try {
            PixelCopy.request(sv, bmp, result -> {
                if (result == PixelCopy.SUCCESS) {
                    try {
                        File out = Shots.newFile(getApplicationContext(), mGameId);
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                        }
                        runOnUiThread(() -> Toast.makeText(this, "Screenshot saved to the gallery", Toast.LENGTH_SHORT).show());
                    } catch (Exception e) {
                        Log.w(TAG, "Screenshot failed", e);
                    }
                }
                ht.quitSafely();
            }, new Handler(ht.getLooper()));
        } catch (Exception e) {
            Log.w(TAG, "Screenshot failed", e);
            ht.quitSafely();
        }
    }

    // ---- Play time ----

    @Override
    protected void onResume() {
        super.onResume();
        mSegmentStart = System.currentTimeMillis();
    }

    @Override
    protected void onPause() {
        super.onPause();
        flushPlayTime();
    }

    private void flushPlayTime() {
        if (mSegmentStart > 0) {
            PlayLog.append(getApplicationContext(), mGameId, mSegmentStart, System.currentTimeMillis());
            mSegmentStart = 0L;
        }
    }

    @Override
    protected void onDestroy() {
        if (mHandler != null) mHandler.removeCallbacks(mOrientationGuard);
        if (mAch != null) mAch.stop();
        flushPlayTime();
        SessionLog.gameEnded(getApplicationContext());
        super.onDestroy();
        // The engine runs in its own process (see AndroidManifest): end it with the game.
        System.exit(0);
    }

    // ---- Input ----

    @Override
    public boolean dispatchKeyEvent(KeyEvent evt) {
        int code = evt.getKeyCode();
        if (code == KeyEvent.KEYCODE_BACK) {
            if (evt.getAction() == KeyEvent.ACTION_UP) showMenu();
            return true;
        }
        if (code != KeyEvent.KEYCODE_VOLUME_UP && code != KeyEvent.KEYCODE_VOLUME_DOWN
                && code != KeyEvent.KEYCODE_VOLUME_MUTE && code != KeyEvent.KEYCODE_HEADSETHOOK) {
            if (!mGamepadInvisible) {
                mGamepad.hideView();
                mGamepadInvisible = true;
            }
        }
        Integer mapped = mPadMap.get(code);
        if (mapped != null && (evt.getSource() & (android.view.InputDevice.SOURCE_GAMEPAD | android.view.InputDevice.SOURCE_JOYSTICK)) != 0) {
            if (evt.getAction() == KeyEvent.ACTION_DOWN && evt.getRepeatCount() == 0) {
                SDLActivity.onNativeKeyDown(mapped);
            } else if (evt.getAction() == KeyEvent.ACTION_UP) {
                SDLActivity.onNativeKeyUp(mapped);
            }
            return true;
        }
        if (mGamepad.processGamepadEvent(evt)) return true;
        return super.dispatchKeyEvent(evt);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent evt) {
        if (mGamepadInvisible) {
            mGamepad.showView();
            mGamepadInvisible = false;
        }
        if (mGestures != null && !(mControls != null && mControls.isEditing())) mGestures.onTouch(evt);
        return super.dispatchTouchEvent(evt);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent evt) {
        if (mGamepad.processDPadEvent(evt)) return true;
        return super.onGenericMotionEvent(evt);
    }
}
