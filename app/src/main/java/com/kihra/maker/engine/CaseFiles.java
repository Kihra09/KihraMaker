package com.kihra.maker.engine;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Case-insensitive file lookup for engines that ask for "Iconset" while the file is "IconSet.png"
 * (Windows doesn't care about capitals, Android does). Folders are listed only when a lookup misses,
 * and each listing is cached, so normal loading costs nothing.
 */
final class CaseFiles {
    private static final String[][] SAME_KIND = {
            {"png", "jpg", "jpeg", "bmp", "gif", "webp"},
            {"ogg", "m4a", "mp3", "wav", "mid", "midi", "wma", "opus"},
            {"webm", "mp4", "ogv", "mov"},
    };

    private final Map<File, Map<String, String>> dirs = new ConcurrentHashMap<>();

    private Map<String, String> list(File dir) {
        Map<String, String> m = dirs.get(dir);
        if (m == null) {
            m = new HashMap<>();
            String[] names = dir.list();
            if (names != null) for (String n : names) m.put(n.toLowerCase(Locale.ROOT), n);
            dirs.put(dir, m);
        }
        return m;
    }

    private static String ext(String name) {
        int d = name.lastIndexOf('.');
        return d < 0 ? "" : name.substring(d + 1).toLowerCase(Locale.ROOT);
    }

    private static String[] kindOf(String ext) {
        for (String[] k : SAME_KIND) for (String e : k) if (e.equals(ext)) return k;
        return null;
    }

    /** The real file for a relative path, ignoring capitals (and trying the same kind of extension), or null. */
    File resolve(File root, String rel) {
        String[] parts = rel.replace('\\', '/').split("/");
        File cur = root;
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty() || part.equals(".")) continue;
            Map<String, String> m = list(cur);
            String hit = m.get(part.toLowerCase(Locale.ROOT));
            if (hit == null && i == parts.length - 1) hit = sameNameOtherExt(m, part);
            if (hit == null) return null;
            cur = new File(cur, hit);
        }
        return cur.isFile() ? cur : null;
    }

    private static String sameNameOtherExt(Map<String, String> m, String part) {
        String ext = ext(part);
        String[] kind = kindOf(ext);
        if (kind == null) return null;
        String base = part.substring(0, part.length() - ext.length() - 1).toLowerCase(Locale.ROOT);
        for (String e : kind) {
            String hit = m.get(base + "." + e);
            if (hit != null) return hit;
        }
        return null;
    }
}
