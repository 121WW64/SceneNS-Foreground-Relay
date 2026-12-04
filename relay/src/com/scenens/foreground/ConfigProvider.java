package com.scenens.foreground;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

public final class ConfigProvider extends ContentProvider {
    public static final String AUTHORITY = "com.scenens.foreground.config";
    public static final String PREFS = "scenens";
    public static final String KEY_INTERVAL = "interval_seconds";
    public static final float DEFAULT_INTERVAL = 0.5f;

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        if ("interval".equals(method)) {
            SharedPreferences prefs = getContext().getSharedPreferences(PREFS, 0);
            float value = prefs.getFloat(KEY_INTERVAL, DEFAULT_INTERVAL);
            if (value < 0.1f) value = 0.1f;
            if (value > 3600f) value = 3600f;
            Bundle result = new Bundle();
            result.putFloat("interval", value);
            return result;
        }
        return null;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
