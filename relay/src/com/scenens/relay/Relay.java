package com.scenens.relay;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.List;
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
    private static final String FILES_DIR = "/data/user/0/com.omarea.vtools/files";
    private static final String[] PATHS = {
        FILES_DIR + "/foreground",
        "/data/local/tmp/scenens_foreground"
    };
    private static final String FOREGROUND_REV_FILE = FILES_DIR + "/foreground_rev";
    private static final String SCREEN_ON_REV_FILE = FILES_DIR + "/scenens_screen_on";
    private static final String INTERVAL_FILE = FILES_DIR + "/scenens_interval";
    private static final String FAKE_ACCESSIBILITY_FILE = FILES_DIR + "/scenens_fake_accessibility";
    private static final String LEGACY_SCREEN_ON_REV_FILE = "/data/local/tmp/scenens_screen_on";
    private static final String LEGACY_FAKE_ACCESSIBILITY_FILE = "/data/local/tmp/scenens_fake_accessibility";
    private static final String LEGACY_INTERVAL_FILE = "/data/local/tmp/scenens_interval";
    private static volatile boolean fakeAccessibilityEnabled = false;

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        if (param == null || !SCENE.equals(param.getPackageName()) || !param.isFirstPackage()) return;
        final ClassLoader cl = param.getClassLoader();
        installWindowGuard(cl);
        installAccessibilityFake(cl);
        installStandbyGuard(cl);
        installStandbyNotificationGuard(cl);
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
                    Object ff0o = null;
                    try {
                        Field ff0oField = ff0.getDeclaredField("o");
                        ff0oField.setAccessible(true);
                        ff0o = ff0oField.get(null);
                    } catch (Throwable ignored) {
                    }
                    Class<?> ye0 = Class.forName("a.ye0", false, cl);
                    Method dispatch = ye0.getDeclaredMethod("a", ff0, HashMap.class);
                    dispatch.setAccessible(true);
                    final Handler main = new Handler(Looper.getMainLooper());
                    final Object finalU41c = u41c;
                    final Field finalU41e = u41e;
                    final Field finalU41d = u41d;
                    final Object finalFf0o = ff0o;
                    float lastInterval = -1f;
                    long lastGeneration = -1L;
                    long lastScreenOn = -1L;
                    while (true) {
                        fakeAccessibilityEnabled = readFakeAccessibilityFlag();
                        long generation = readForegroundGeneration();
                        long screenOn = readScreenOnGeneration();
                        if (screenOn != lastScreenOn) {
                            lastScreenOn = screenOn;
                            main.post(new Runnable() {
                                @Override public void run() {
                                    if (finalFf0o == null) return;
                                    try {
                                        dispatch.invoke(null, finalFf0o, null);
                                    } catch (Throwable ignored) {
                                    }
                                }
                            });
                        }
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
                            if (!pkg.equals(current) || generation != lastGeneration) {
                                lastGeneration = generation;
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
                                            try {
                                                dispatch.invoke(null, ff0l, null);
                                            } catch (Throwable ignored) {
                                            }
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

    private void installAccessibilityFake(final ClassLoader cl) {
        fakeAccessibilityEnabled = readFakeAccessibilityFlag();
        try {
            Method isEnabled = AccessibilityManager.class.getDeclaredMethod("isEnabled");
            isEnabled.setAccessible(true);
            hook(isEnabled).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    if (!fakeAccessibilityEnabled) return chain.proceed();
                    return Boolean.TRUE;
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Method getList = AccessibilityManager.class.getDeclaredMethod(
                "getEnabledAccessibilityServiceList", int.class);
            getList.setAccessible(true);
            hook(getList).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    Object result = chain.proceed();
                    if (!fakeAccessibilityEnabled) return result;
                    List<AccessibilityServiceInfo> merged = new ArrayList<>();
                    if (result instanceof List) {
                        for (Object item : (List<?>) result) {
                            if (item instanceof AccessibilityServiceInfo) {
                                AccessibilityServiceInfo info = (AccessibilityServiceInfo) item;
                                String id = info.getId();
                                if (id != null && id.contains("AccessibilitySceneMode")) {
                                    return result;
                                }
                                merged.add(info);
                            }
                        }
                    }
                    merged.add(makeFakeServiceInfo());
                    return merged;
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Method getString = Settings.Secure.class.getDeclaredMethod(
                "getString", android.content.ContentResolver.class, String.class);
            getString.setAccessible(true);
            hook(getString).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    Object key = chain.getArg(1);
                    Object original = chain.proceed();
                    if (fakeAccessibilityEnabled && "enabled_accessibility_services".equals(key)) {
                        String service = "com.omarea.vtools/com.omarea.vtools.AccessibilitySceneMode";
                        String value = original == null ? "" : original.toString();
                        if (!value.contains(service)) {
                            return value.isEmpty() ? service : value + ":" + service;
                        }
                    }
                    return original;
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Method getInt = Settings.Secure.class.getDeclaredMethod(
                "getInt", android.content.ContentResolver.class, String.class, int.class);
            getInt.setAccessible(true);
            hook(getInt).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    if (fakeAccessibilityEnabled && "accessibility_enabled".equals(chain.getArg(1))) return 1;
                    return chain.proceed();
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Method getId = AccessibilityServiceInfo.class.getDeclaredMethod("getId");
            getId.setAccessible(true);
            hook(getId).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    Object id = chain.proceed();
                    if (!fakeAccessibilityEnabled) return id;
                    if (id == null || id.toString().length() == 0) {
                        return "com.omarea.vtools/com.omarea.vtools.AccessibilitySceneMode";
                    }
                    return id;
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Method getResolve = AccessibilityServiceInfo.class.getDeclaredMethod("getResolveInfo");
            getResolve.setAccessible(true);
            hook(getResolve).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    Object value = chain.proceed();
                    if (!fakeAccessibilityEnabled) return value;
                    return value != null ? value : makeFakeResolveInfo();
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private void installStandbyGuard(final ClassLoader cl) {
        try {
            final Class<?> yq = Class.forName("a.yq", false, cl);
            final Method setMode = yq.getDeclaredMethod(
                    "e", String.class, String.class, String.class);
            final Method applyForeground = yq.getDeclaredMethod("f", String.class);
            setMode.setAccessible(true);
            applyForeground.setAccessible(true);
            hook(setMode).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    Object app = chain.getArg(1);
                    if ("standby".equals(app)) {
                        String pkg = readFirst();
                        if (isUsableForeground(pkg)) {
                            try {
                                // Ignore "standby" when a real foreground app is known:
                                // keep the app/mode instead of switching Scene to its
                                // global standby profile.
                                applyForeground.invoke(chain.getThisObject(), pkg);
                                return null;
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                    return chain.proceed();
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static boolean isUsableForeground(String pkg) {
        if (pkg == null || !isValidPackage(pkg)) return false;
        return !"com.android.systemui".equals(pkg)
                && !"com.omarea.vtools".equals(pkg)
                && !"NotificationShade".equals(pkg)
                && !"StatusBar".equals(pkg);
    }


    private void installStandbyNotificationGuard(final ClassLoader cl) {
        try {
            Class<?> sm = Class.forName("a.sm", false, cl);
            Method g = sm.getDeclaredMethod("g", String.class, String.class, String.class, String.class);
            g.setAccessible(true);
            hook(g).intercept(new XposedInterface.Hooker() {
                @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    java.util.List<Object> list = chain.getArgs();
                    Object[] args = new Object[list.size()];
                    for (int i = 0; i < args.length; i++) args[i] = list.get(i);
                    if (args.length >= 2 && "standby".equals(args[0])) {
                        String app = args[1] instanceof String ? (String) args[1] : null;
                        String pkg = isUsableForeground(app) ? app : readFirst();
                        args[0] = isUsableForeground(pkg) ? pkg : "android";
                    }
                    return chain.proceed(args);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private ResolveInfo makeFakeResolveInfo() {
        ResolveInfo resolveInfo = new ResolveInfo();
        ServiceInfo serviceInfo = new ServiceInfo();
        serviceInfo.packageName = "com.omarea.vtools";
        serviceInfo.name = "com.omarea.vtools.AccessibilitySceneMode";
        resolveInfo.serviceInfo = serviceInfo;
        return resolveInfo;
    }

    private AccessibilityServiceInfo makeFakeServiceInfo() {
        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        try {
            ResolveInfo resolveInfo = makeFakeResolveInfo();
            for (java.lang.reflect.Field field : AccessibilityServiceInfo.class.getDeclaredFields()) {
                if (field.getType() == ResolveInfo.class) {
                    field.setAccessible(true);
                    field.set(info, resolveInfo);
                    break;
                }
            }
            info.eventTypes = 32 | 2048 | 4194304;
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
            info.flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        } catch (Throwable ignored) {
        }
        return info;
    }

    private void installWindowGuard(final ClassLoader cl) {
        try {
            Class<?> wmg = Class.forName("android.view.WindowManagerGlobal", false, cl);
            for (final Method method : wmg.getDeclaredMethods()) {
                String name = method.getName();
                if (!"addView".equals(name)
                        && !"removeView".equals(name)
                        && !"removeViewImmediate".equals(name)) {
                    continue;
                }
                method.setAccessible(true);
                final boolean addView = "addView".equals(name);
                hook(method).intercept(new XposedInterface.Hooker() {
                    @Override public Object intercept(XposedInterface.Chain chain) throws Throwable {
                        if (!addView) {
                            try {
                                return chain.proceed();
                            } catch (IllegalArgumentException ignored) {
                                // A monitor add may have been skipped; Scene still
                                // tries to remove it later. Do not kill the process.
                                return null;
                            }
                        }
                        try {
                            return chain.proceed();
                        } catch (Throwable t) {
                            if (!(t instanceof WindowManager.BadTokenException)) throw t;
                            Object paramsArg = chain.getArg(1);
                            Object viewArg = chain.getArg(0);
                            if (paramsArg instanceof WindowManager.LayoutParams
                                    && viewArg instanceof View) {
                                WindowManager.LayoutParams lp = (WindowManager.LayoutParams) paramsArg;
                                if (lp.type == 2032) {
                                    View view = (View) viewArg;
                                    if (Settings.canDrawOverlays(view.getContext())) {
                                        // The accessibility service is not bound (or its
                                        // token is stale). Fall back to the app overlay so
                                        // the monitor window can still be attached.
                                        lp.type = 2038;
                                        try {
                                            return chain.proceed();
                                        } catch (Throwable ignored) {
                                        }
                                    }
                                }
                            }
                            // Never let one bad monitor window kill the Scene process.
                            return null;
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

    private static boolean readFakeAccessibilityFlag() {
        String value = readFirstString(FAKE_ACCESSIBILITY_FILE, LEGACY_FAKE_ACCESSIBILITY_FILE);
        return value != null && ("1".equals(value) || "true".equalsIgnoreCase(value));
    }

    private static long readForegroundGeneration() {
        return readLongFile(FOREGROUND_REV_FILE);
    }

    private static long readScreenOnGeneration() {
        long value = readLongFile(SCREEN_ON_REV_FILE);
        if (value == 0L) value = readLongFile(LEGACY_SCREEN_ON_REV_FILE);
        return value;
    }

    private static long readLongFile(String path) {
        try {
            File f = new File(path);
            if (!f.isFile()) return 0L;
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[32];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return Long.parseLong(out.toString("UTF-8").trim());
        } catch (Throwable ignored) {
        }
        return 0L;
    }

    private float readInterval() {
        float fileValue = readIntervalFile();
        if (fileValue > 0f) return fileValue;
        return 0.5f;
    }

    private float readIntervalFile() {
        float value = readFloatFile(INTERVAL_FILE);
        if (value < 0f) value = readFloatFile(LEGACY_INTERVAL_FILE);
        return value;
    }

    private static float readFloatFile(String path) {
        String text = readFirstString(path);
        if (text == null) return -1f;
        try {
            float value = Float.parseFloat(text);
            if (value < 0.1f) value = 0.1f;
            if (value > 3600f) value = 3600f;
            return value;
        } catch (Throwable ignored) {
            return -1f;
        }
    }

    private static String readFirstString(String... paths) {
        for (String path : paths) {
            try {
                File f = new File(path);
                if (!f.isFile()) continue;
                FileInputStream in = new FileInputStream(f);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[512];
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

    private static String readFirst() {
        return readFirstString(PATHS);
    }
}
