package com.scenens.relay;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.os.Handler;
import android.os.Looper;
import io.github.libxposed.api.XposedModuleInterface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;

public final class Relay extends XposedModule {
    private static final String SCENE = "com.omarea.vtools";
    private static final String[] PATHS = {
        "/data/user/0/com.omarea.vtools/files/foreground",
        "/data/local/tmp/scenens_foreground"
    };

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        if (param == null || !SCENE.equals(param.getPackageName()) || !param.isFirstPackage()) return;
        final ClassLoader cl = param.getClassLoader();
        installWindowGuard(cl);
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    // Wait until Scene's application context has been initialized.
                    Thread.sleep(4000L);
                    Class<?> au0 = Class.forName("a.au0", false, cl);
                    Field au0j = au0.getDeclaredField("j");
                    Field au0k = au0.getDeclaredField("k");
                    au0j.setAccessible(true);
                    au0k.setAccessible(true);
                    Object u41c = null;
                    Field u41e = null, u41d = null;
                    try {
                        Class<?> u41 = Class.forName("a.u41", false, cl);
                        Field u41cField = u41.getDeclaredField("c");
                        u41cField.setAccessible(true);
                        u41c = u41cField.get(null);
                        if (u41c != null) {
                            u41e = u41c.getClass().getDeclaredField("e");
                            u41d = u41c.getClass().getDeclaredField("d");
                            u41e.setAccessible(true);
                            u41d.setAccessible(true);
                        }
                    } catch (Throwable ignored) {
                    }
                    Class<?> ff0 = Class.forName("a.ff0", false, cl);
                    Field ff0lField = ff0.getDeclaredField("l");
                    ff0lField.setAccessible(true);
                    Object ff0l = ff0lField.get(null);
                    Class<?> ye0 = Class.forName("a.ye0", false, cl);
                    Method dispatch = ye0.getDeclaredMethod("a", ff0, HashMap.class);
                    dispatch.setAccessible(true);
                    final Handler main = new Handler(Looper.getMainLooper());
                    final Object finalU41c = u41c;
                    final Field finalU41e = u41e;
                    final Field finalU41d = u41d;
                    float lastInterval = -1f;
                    while (true) {
                        float interval = readInterval();
                        if (interval != lastInterval) {
                            lastInterval = interval;
                        }
                        String pkg = readFirst();
                        if (pkg != null && pkg.length() > 0 && !isValidPackage(pkg)) {
                            pkg = null;
                        }
                        if (pkg != null && pkg.length() > 0) {
                            Object current = au0j.get(null);
                            if (!pkg.equals(current)) {
                                final String value = pkg;
                                main.post(new Runnable() {
                                    @Override public void run() {
                                        try {
                                            au0j.set(null, value);
                                            au0k.set(null, null);
                                            if (finalU41c != null && finalU41e != null) {
                                                finalU41e.set(finalU41c, value);
                                                finalU41d.set(finalU41c, "");
                                            }
                                            dispatch.invoke(null, ff0l, null);
                                                    } catch (Throwable ignored) {
                                        }
                                    }
                                });
                            }
                        }
                        long delay = (long) (interval * 1000f);
                        if (delay < 100L) delay = 100L;
                        if (delay > 3600000L) delay = 3600000L;
                        Thread.sleep(delay);
                    }
                } catch (Throwable ignored) {
                }
            }
        }, "SceneNSForegroundRelay");
        t.setDaemon(true);
        t.start();
    }

    private void installWindowGuard(final ClassLoader cl) {
        try {
            Class<?> wmg = Class.forName("android.view.WindowManagerGlobal", false, cl);
            for (final Method method : wmg.getDeclaredMethods()) {
                if (!"addView".equals(method.getName())) continue;
                method.setAccessible(true);
                hook(method).intercept(new XposedInterface.Hooker() {
                    @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                        try {
                            return chain.proceed();
                        } catch (Throwable t) {
                            if (t instanceof WindowManager.BadTokenException) {
                                return null;
                            }
                            throw t;
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean isValidPackage(String pkg) {
        return pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+");
    }

    private float readInterval() {
        float fileValue = readIntervalFile();
        if (fileValue > 0f) return fileValue;
        try {
            Object app = Class.forName("android.app.ActivityThread")
                .getMethod("currentApplication").invoke(null);
            if (app instanceof Context) {
                Bundle result = ((Context) app).getContentResolver().call(
                    Uri.parse("content://com.scenens.foreground.config"),
                    "interval", null, null);
                if (result != null) {
                    float value = result.getFloat("interval", 0.5f);
                    if (value < 0.1f) value = 0.1f;
                    if (value > 3600f) value = 3600f;
                    return value;
                }
            }
        } catch (Throwable ignored) {
        }
        return 0.5f;
    }

    private float readIntervalFile() {
        try {
            File f = new File("/data/local/tmp/scenens_interval");
            if (!f.isFile()) return -1f;
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[64];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            float value = Float.parseFloat(out.toString("UTF-8").trim());
            if (value < 0.1f) value = 0.1f;
            if (value > 3600f) value = 3600f;
            return value;
        } catch (Throwable ignored) {
        }
        return -1f;
    }

    private static String readFirst() {
        for (String path : PATHS) {
            try {
                File f = new File(path);
                if (!f.isFile()) continue;
                FileInputStream in = new FileInputStream(f);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[256];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close();
                String s = out.toString("UTF-8").trim();
                if (s.length() > 0) return s;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }
}
