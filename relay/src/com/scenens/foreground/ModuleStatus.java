package com.scenens.foreground;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;

/** Parses the status heartbeat written by the native scene-fg daemon. */
public final class ModuleStatus {
    private static final long MAX_AGE_MS = 15000L;

    public final boolean connected;
    public final String foreground;
    public final boolean sceneAlive;
    public final long timestamp;
    public final String dataDir;
    public final String moduleVersion;

    private ModuleStatus(boolean connected, String foreground, boolean sceneAlive,
                         long timestamp, String dataDir, String moduleVersion) {
        this.connected = connected;
        this.foreground = foreground;
        this.sceneAlive = sceneAlive;
        this.timestamp = timestamp;
        this.dataDir = dataDir;
        this.moduleVersion = moduleVersion;
    }

    public static ModuleStatus read(File filesDir) {
        long ts = 0L;
        String fg = null;
        boolean scene = false;
        String dataDir = null;
        String moduleVersion = null;
        File f = new File(filesDir, "relay_status");
        if (f.isFile()) {
            BufferedReader reader = null;
            try {
                reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
                String line;
                while ((line = reader.readLine()) != null) {
                    int eq = line.indexOf('=');
                    if (eq <= 0) continue;
                    String key = line.substring(0, eq).trim();
                    String value = line.substring(eq + 1).trim();
                    if ("ts".equals(key)) {
                        try { ts = Long.parseLong(value); } catch (Throwable ignored) {}
                    } else if ("fg".equals(key)) {
                        if (value.length() > 0 && !"-".equals(value)) fg = value;
                    } else if ("scene".equals(key)) {
                        scene = "1".equals(value) || "true".equalsIgnoreCase(value);
                    } else if ("data".equals(key)) {
                        if (value.length() > 0 && !"-".equals(value)) dataDir = value;
                    } else if ("mod".equals(key)) {
                        if (value.length() > 0 && !"-".equals(value)) moduleVersion = value;
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                try { if (reader != null) reader.close(); } catch (Throwable ignored) {}
            }
        }
        boolean fresh = ts > 0L && System.currentTimeMillis() - ts <= MAX_AGE_MS;
        return new ModuleStatus(fresh, fg, scene, ts, dataDir, moduleVersion);
    }
}
