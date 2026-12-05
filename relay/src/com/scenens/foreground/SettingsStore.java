package com.scenens.foreground;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Single source of truth for SceneNS settings.
 *
 * Only app-private SharedPreferences is used. No module file, no /data/local/tmp
 * file and no external storage is read or written here.
 */
public final class SettingsStore {
    public static final float DEFAULT_INTERVAL = 0.5f;
    public static final float MIN_INTERVAL = 0.1f;
    public static final float MAX_INTERVAL = 3600f;

    private static final String FILE = "scenens";
    private static final String KEY_INTERVAL = "interval_seconds";
    private static final String KEY_FAKE = "fake_accessibility";
    private static final String KEY_VERSION = "settings_version";
    private static final int VERSION = 2;

    private final SharedPreferences prefs;

    public SettingsStore(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        migrate();
    }

    public float getInterval() {
        try {
            return normalize(prefs.getFloat(KEY_INTERVAL, DEFAULT_INTERVAL));
        } catch (Throwable ignored) {
            return DEFAULT_INTERVAL;
        }
    }

    public boolean setInterval(float value) {
        float normalized = normalize(value);
        if (Float.isNaN(value) || Float.isInfinite(value)
                || value < MIN_INTERVAL || value > MAX_INTERVAL) {
            return false;
        }
        return prefs.edit().putFloat(KEY_INTERVAL, normalized).putInt(KEY_VERSION, VERSION).commit();
    }

    public boolean resetInterval() {
        return prefs.edit().putFloat(KEY_INTERVAL, DEFAULT_INTERVAL).putInt(KEY_VERSION, VERSION).commit();
    }

    public boolean isFakeAccessibilityEnabled() {
        try {
            return prefs.getBoolean(KEY_FAKE, false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean setFakeAccessibilityEnabled(boolean enabled) {
        return prefs.edit().putBoolean(KEY_FAKE, enabled).putInt(KEY_VERSION, VERSION).commit();
    }

    private void migrate() {
        int version = prefs.getInt(KEY_VERSION, 0);
        if (version >= VERSION) return;

        float interval;
        boolean fake;
        try {
            interval = normalize(prefs.getFloat(KEY_INTERVAL, DEFAULT_INTERVAL));
        } catch (Throwable ignored) {
            interval = DEFAULT_INTERVAL;
        }
        try {
            fake = prefs.getBoolean(KEY_FAKE, false);
        } catch (Throwable ignored) {
            fake = false;
        }
        prefs.edit()
            .putFloat(KEY_INTERVAL, interval)
            .putBoolean(KEY_FAKE, fake)
            .putInt(KEY_VERSION, VERSION)
            .commit();
    }

    private static float normalize(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return DEFAULT_INTERVAL;
        if (value < MIN_INTERVAL) return MIN_INTERVAL;
        if (value > MAX_INTERVAL) return MAX_INTERVAL;
        return value;
    }
}
