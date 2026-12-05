package org.easyrpg.player.player;

import android.content.res.AssetManager;
import org.libsdl.app.SDLActivity;

/**
 * The part of the EasyRPG Player Android port that its native code needs. The class name, the
 * static natives and the methods the engine calls through JNI must keep their exact names.
 * KihraMaker's own screen (com.kihra.maker.engine.EasyGameActivity) extends this class and adds the
 * controls, menu and achievements. EasyRPG Player is MIT licensed (c) the EasyRPG Project.
 *
 * This class extends the SDL3 SDLActivity (package org.libsdl.app, from SDL3's Android library);
 * the SDL2 classes used by the XP/VX/VX Ace engine live in package kihra.sdl2.
 */
public class EasyRpgPlayerActivity extends SDLActivity {
    public static final String TAG_COMMAND_LINE = "command_line";
    public static final String TAG_RTP_PATH = "rtp_path";

    @Override
    protected String[] getLibraries() {
        return new String[] {
            "SDL3",
            "easyrpg_android"
        };
    }

    @Override
    protected String[] getArguments() {
        String[] args = getIntent().getStringArrayExtra(TAG_COMMAND_LINE);
        return args == null ? new String[] {} : args;
    }

    /** Called by the engine through JNI to find a RTP folder (a plain path, or empty). */
    public String getRtpPath() {
        String p = getIntent().getStringExtra(TAG_RTP_PATH);
        return p == null ? "" : p;
    }

    /** Called by the engine through JNI to read files packed in the APK. */
    public static AssetManager getAssetManager() {
        return getContext().getAssets();
    }

    public static native void openSettings();

    public static native void endGame();

    public static native void resetGame();

    public static native void toggleFps();
}
