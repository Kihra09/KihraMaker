package com.kihra.maker.engine;

import android.content.Context;
import com.kihra.maker.data.SessionLog;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Small text patches applied to a game's JavaScript while it is served (the files on disk are never
 * touched). Patches come from the app (assets/web_patches.json) and from an optional
 * "kihra_patches.json" in the game folder, so a fix for one game can be added without a new app build.
 * Entry: {"id":"..", "files":["rpg_core.js"] or ["*"], "find":"text", "replace":"text"}.
 */
final class WebPatches {
    private static final long MAX_BYTES = 6L * 1024 * 1024;

    private static final class P {
        String id, find, replace;
        Set<String> files = new HashSet<>();
        boolean all;
    }

    private final List<P> patches = new ArrayList<>();
    private final Set<String> logged = new HashSet<>();
    private final Context context;

    WebPatches(Context context, File gameRoot) {
        this.context = context.getApplicationContext();
        try (java.io.InputStream in = context.getAssets().open("web_patches.json")) {
            load(new String(readAll(in), StandardCharsets.UTF_8), "app");
        } catch (Exception ignored) { }
        File own = new File(gameRoot, "kihra_patches.json");
        if (own.isFile()) {
            try {
                load(new String(java.nio.file.Files.readAllBytes(own.toPath()), StandardCharsets.UTF_8), "game");
            } catch (Exception e) {
                SessionLog.webLine(this.context, "kihra_patches.json is invalid: " + e.getMessage());
            }
        }
    }

    private void load(String text, String origin) throws Exception {
        JSONArray arr = new JSONArray(text);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            P p = new P();
            p.id = o.optString("id", origin + "#" + i);
            p.find = o.optString("find", "");
            p.replace = o.optString("replace", "");
            if (p.find.isEmpty()) continue;
            JSONArray f = o.optJSONArray("files");
            if (f == null) p.all = true;
            else for (int j = 0; j < f.length(); j++) {
                String n = f.getString(j).toLowerCase(Locale.ROOT);
                if (n.equals("*")) p.all = true; else p.files.add(n);
            }
            patches.add(p);
        }
    }

    boolean any() { return !patches.isEmpty(); }

    /** Returns patched bytes, or null when nothing applies (the caller then streams the file as usual). */
    byte[] apply(File f) {
        if (patches.isEmpty() || f.length() > MAX_BYTES) return null;
        String name = f.getName().toLowerCase(Locale.ROOT);
        List<P> todo = new ArrayList<>();
        for (P p : patches) if (p.all || p.files.contains(name)) todo.add(p);
        if (todo.isEmpty()) return null;
        try {
            String src = new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            String out = src;
            for (P p : todo) {
                if (out.contains(p.find)) {
                    out = out.replace(p.find, p.replace);
                    if (logged.add(p.id + "@" + name)) SessionLog.webLine(context, "patch applied: " + p.id + " in " + name);
                }
            }
            return out.equals(src) ? null : out.getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] readAll(java.io.InputStream in) throws java.io.IOException {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toByteArray();
    }
}
