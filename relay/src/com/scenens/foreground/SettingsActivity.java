package com.scenens.foreground;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Date;
import java.util.Locale;

public final class SettingsActivity extends Activity {
    private static final String MODULE_URL = "https://github.com/121WW64/SceneNS-NoMount";
    private static final String RELAY_URL = "https://github.com/121WW64/SceneNS-Foreground-Relay";
    private static final float[] PRESETS = {0.2f, 0.5f, 1.0f, 2.0f};
    private static final String[] PRESET_LABELS = {"0.2 秒", "0.5 秒", "1 秒", "2 秒", "自定义"};

    private SettingsStore store;
    private Ui ui;
    private Handler handler;

    private LinearLayout statusCard;
    private View statusDot;
    private TextView statusTitle;
    private TextView statusSubtitle;
    private TextView statusForeground;
    private TextView statusScene;
    private TextView statusFake;
    private TextView statusInterval;

    private TextView intervalValue;
    private final TextView[] chips = new TextView[5];

    private Switch fakeSwitch;
    private boolean updatingSwitch = false;

    private LinearLayout restartRow;
    private TextView restartSubtitle;
    private TextView restartArrow;
    private ProgressBar restartProgress;
    private boolean restarting = false;
    private Boolean lastConnected = null;

    private LinearLayout daemonRow;
    private TextView daemonSubtitle;
    private TextView daemonArrow;
    private ProgressBar daemonProgress;
    private boolean daemonRestarting = false;

    private final Runnable refreshRunnable = new Runnable() {
        @Override public void run() {
            refreshStatus();
            handler.postDelayed(this, 1200L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        store = new SettingsStore(this);
        ui = new Ui(this);
        handler = new Handler(Looper.getMainLooper());
        applySystemBars();
        buildUi();
        updateIntervalUi(store.getInterval());
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(refreshRunnable);
        handler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshRunnable);
    }

    private void applySystemBars() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(ui.bg);
        window.setNavigationBarColor(ui.bg);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (ui.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            if (ui.dark) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(ui.bg);

        LinearLayout root = ui.vertical();
        root.setPadding(ui.dp(16f), ui.dp(14f), ui.dp(16f), ui.dp(32f));

        /* Header */
        LinearLayout header = ui.vertical();
        header.addView(ui.text("SceneNS 前台转接", 26f, ui.textPrimary, true));
        LinearLayout metaRow = ui.horizontal();
        metaRow.setPadding(0, ui.dp(4f), 0, 0);
        TextView subtitle = ui.text("LSPosed 模块 · 依赖 SceneNS NoMount 模块",
                13f, ui.textSecondary, false);
        metaRow.addView(subtitle, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        metaRow.addView(ui.text("v" + versionName(), 12f, ui.textTertiary, false));
        header.addView(metaRow);
        root.addView(header);

        /* Status */
        root.addView(ui.sectionTitle("状态"));
        buildStatusCard(root);

        /* Interval */
        root.addView(ui.sectionTitle("前台采样"));
        buildIntervalCard(root);

        /* Accessibility */
        root.addView(ui.sectionTitle("无障碍"));
        buildAccessibilityCard(root);

        /* Scene control */
        root.addView(ui.sectionTitle("Scene 控制"));
        buildSceneCard(root);

        /* Maintenance */
        root.addView(ui.sectionTitle("维护"));
        buildMaintenanceCard(root);

        /* Capability */
        root.addView(ui.sectionTitle("能力范围声明"));
        buildCapabilityCard(root);

        /* Dependency / about */
        root.addView(ui.sectionTitle("依赖与关于"));
        buildAboutCard(root);

        TextView footer = ui.text("设置保存在本应用 SharedPreferences，模块以 root 读取并同步 · 不需要 root",
                12f, ui.textTertiary, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(ui.dp(8f), ui.dp(20f), ui.dp(8f), 0);
        root.addView(footer);

        scroll.addView(root);
        setContentView(scroll);
    }

    private void buildStatusCard(LinearLayout root) {
        statusCard = ui.card();
        statusCard.setClickable(true);
        statusCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openUrl(MODULE_URL);
            }
        });

        LinearLayout head = ui.horizontal();
        head.setPadding(ui.dp(18f), ui.dp(15f), ui.dp(18f), ui.dp(4f));
        statusDot = ui.dot(ui.danger);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(ui.dp(9f), ui.dp(9f));
        dotLp.rightMargin = ui.dp(8f);
        head.addView(statusDot, dotLp);
        statusTitle = ui.text("检查依赖…", 15f, ui.textPrimary, true);
        head.addView(statusTitle);
        statusCard.addView(head);

        statusSubtitle = ui.text("", 13f, ui.textSecondary, false);
        statusSubtitle.setPadding(ui.dp(18f), ui.dp(2f), ui.dp(18f), ui.dp(12f));
        statusCard.addView(statusSubtitle);

        statusCard.addView(insetDivider());
        statusForeground = valueText();
        statusCard.addView(infoRow("当前前台", statusForeground));
        statusCard.addView(insetDivider());
        statusScene = valueText();
        statusCard.addView(infoRow("Scene 进程", statusScene));
        statusCard.addView(insetDivider());
        statusFake = valueText();
        statusCard.addView(infoRow("无障碍伪装", statusFake));
        statusCard.addView(insetDivider());
        statusInterval = valueText();
        statusCard.addView(infoRow("采样间隔", statusInterval));

        root.addView(statusCard, ui.matchWrap(0));
    }

    private void buildIntervalCard(LinearLayout root) {
        LinearLayout card = ui.card();

        intervalValue = valueText();
        LinearLayout intervalRow = settingRow("采样间隔",
                "读取当前前台并发送给 Scene 的周期", intervalValue, false);
        card.addView(intervalRow);
        card.addView(insetDivider());

        LinearLayout presets = ui.horizontal();
        presets.setPadding(ui.dp(14f), ui.dp(10f), ui.dp(14f), ui.dp(4f));
        for (int i = 0; i < PRESET_LABELS.length; i++) {
            final int index = i;
            TextView chip = new TextView(this);
            chip.setText(PRESET_LABELS[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            chip.setClickable(true);
            chip.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(40f), 1f);
            lp.leftMargin = ui.dp(3f);
            lp.rightMargin = ui.dp(3f);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (index < PRESETS.length) {
                        applyInterval(PRESETS[index], false);
                    } else {
                        showCustomIntervalDialog();
                    }
                }
            });
            chips[i] = chip;
            presets.addView(chip, lp);
        }
        card.addView(presets);

        TextView hint = ui.text("间隔越短越及时；0.5 秒为推荐值，可自定义 0.1–3600 秒。",
                12f, ui.textSecondary, false);
        hint.setPadding(ui.dp(18f), ui.dp(2f), ui.dp(18f), ui.dp(6f));
        card.addView(hint);

        LinearLayout resetRow = ui.horizontal();
        resetRow.setPadding(ui.dp(18f), ui.dp(10f), ui.dp(18f), ui.dp(12f));
        resetRow.setClickable(true);
        resetRow.setBackground(ui.rippleOnly());
        resetRow.addView(ui.text("恢复默认（0.5 秒）", 14f, ui.accent, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        resetRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                applyInterval(SettingsStore.DEFAULT_INTERVAL, true);
            }
        });
        card.addView(resetRow);

        root.addView(card, ui.matchWrap(0));
    }

    private void buildAccessibilityCard(LinearLayout root) {
        LinearLayout card = ui.card();
        fakeSwitch = new Switch(this);
        fakeSwitch.setShowText(false);
        fakeSwitch.setChecked(store.isFakeAccessibilityEnabled());

        LinearLayout row = settingRow("伪装已有无障碍权限",
                "让 Scene 认为自己已拥有无障碍权限", fakeSwitch, true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                fakeSwitch.toggle();
            }
        });
        card.addView(row);

        TextView hint = ui.text("只提供前台包名信息，不提供真实窗口树、节点树、文本/viewId、点击、广告跳过、自动授权或真实无障碍事件。",
                12.5f, ui.textSecondary, false);
        hint.setPadding(ui.dp(18f), 0, ui.dp(18f), ui.dp(14f));
        hint.setLineSpacing(0f, 1.2f);
        card.addView(hint);

        fakeSwitch.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                if (!store.setFakeAccessibilityEnabled(isChecked)) {
                    updatingSwitch = true;
                    buttonView.setChecked(!isChecked);
                    updatingSwitch = false;
                    toast("保存失败");
                    return;
                }
                refreshStatus();
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle("需要重启 Scene")
                        .setMessage(isChecked
                                ? "已开启无障碍伪装。重启 Scene 后才会完全生效。"
                                : "已关闭无障碍伪装。重启 Scene 后才会完全生效。")
                        .setNegativeButton("稍后", null)
                        .setPositiveButton("重启 Scene", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dialog, int which) {
                                startRestartScene();
                            }
                        })
                        .show();
            }
        });

        root.addView(card, ui.matchWrap(0));
    }

    private void buildSceneCard(LinearLayout root) {
        LinearLayout card = ui.card();
        restartRow = ui.horizontal();
        restartRow.setPadding(ui.dp(18f), ui.dp(12f), ui.dp(18f), ui.dp(12f));
        restartRow.setMinimumHeight(ui.dp(56f));
        restartRow.setClickable(true);
        restartRow.setBackground(ui.rippleOnly());

        LinearLayout col = ui.vertical();
        col.addView(ui.text("重启 Scene", 16f, ui.textPrimary, false));
        restartSubtitle = ui.text("强制结束并后台拉起 Scene（需要 root 授权）",
                12.5f, ui.textSecondary, false);
        restartSubtitle.setPadding(0, ui.dp(2f), 0, 0);
        col.addView(restartSubtitle);
        restartRow.addView(col, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout rightBox = new FrameLayout(this);
        restartArrow = ui.text("›", 22f, ui.textTertiary, false);
        restartArrow.setGravity(Gravity.CENTER);
        rightBox.addView(restartArrow, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        restartProgress = new ProgressBar(this);
        restartProgress.setIndeterminate(true);
        restartProgress.setVisibility(View.GONE);
        FrameLayout.LayoutParams progressLp = new FrameLayout.LayoutParams(
                ui.dp(20f), ui.dp(20f), Gravity.CENTER);
        rightBox.addView(restartProgress, progressLp);
        restartRow.addView(rightBox, new LinearLayout.LayoutParams(ui.dp(28f), ui.dp(28f)));
        restartRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startRestartScene();
            }
        });
        card.addView(restartRow);
        root.addView(card, ui.matchWrap(0));
    }

    private void buildMaintenanceCard(LinearLayout root) {
        LinearLayout card = ui.card();

        daemonRow = ui.horizontal();
        daemonRow.setPadding(ui.dp(18f), ui.dp(12f), ui.dp(18f), ui.dp(12f));
        daemonRow.setMinimumHeight(ui.dp(56f));
        daemonRow.setClickable(true);
        daemonRow.setBackground(ui.rippleOnly());
        LinearLayout col = ui.vertical();
        col.addView(ui.text("重启模块守护进程", 16f, ui.textPrimary, false));
        daemonSubtitle = ui.text("重启 scene-fg 前台采集（需要 root 授权）",
                12.5f, ui.textSecondary, false);
        daemonSubtitle.setPadding(0, ui.dp(2f), 0, 0);
        col.addView(daemonSubtitle);
        daemonRow.addView(col, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout rightBox = new FrameLayout(this);
        daemonArrow = ui.text("›", 22f, ui.textTertiary, false);
        daemonArrow.setGravity(Gravity.CENTER);
        rightBox.addView(daemonArrow, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        daemonProgress = new ProgressBar(this);
        daemonProgress.setIndeterminate(true);
        daemonProgress.setVisibility(View.GONE);
        rightBox.addView(daemonProgress, new FrameLayout.LayoutParams(
                ui.dp(20f), ui.dp(20f), Gravity.CENTER));
        daemonRow.addView(rightBox, new LinearLayout.LayoutParams(ui.dp(28f), ui.dp(28f)));
        daemonRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startRestartDaemon();
            }
        });
        card.addView(daemonRow);
        card.addView(insetDivider());

        LinearLayout diagRow = clickableRow("诊断信息",
                "查看版本、依赖状态与文件（只在应用内显示，不写文件）",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        showDiagnostics();
                    }
                });
        card.addView(diagRow);

        root.addView(card, ui.matchWrap(0));
    }

    private LinearLayout clickableRow(String title, String subtitle, View.OnClickListener listener) {
        LinearLayout row = ui.horizontal();
        row.setPadding(ui.dp(18f), ui.dp(12f), ui.dp(18f), ui.dp(12f));
        row.setMinimumHeight(ui.dp(56f));
        row.setClickable(true);
        row.setBackground(ui.rippleOnly());
        LinearLayout col = ui.vertical();
        col.addView(ui.text(title, 16f, ui.textPrimary, false));
        TextView sub = ui.text(subtitle, 12.5f, ui.textSecondary, false);
        sub.setPadding(0, ui.dp(2f), 0, 0);
        col.addView(sub);
        row.addView(col, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(ui.text("›", 22f, ui.textTertiary, false));
        row.setOnClickListener(listener);
        return row;
    }

    private void startRestartDaemon() {
        if (daemonRestarting) return;
        daemonRestarting = true;
        setDaemonBusy(true);
        new Thread(new Runnable() {
            @Override public void run() {
                String id = runRoot("id");
                final String message;
                if (id == null || !id.contains("uid=0")) {
                    message = "软件未获得 root 授权，重启模块守护进程未执行";
                } else {
                    ModuleStatus status = ModuleStatus.read(getFilesDir());
                    String data = safeDataDir(status.dataDir);
                    String command =
                            "BIN=$(ls /data/adb/modules/scene_ns/bin/scene-fg /data/adb/modules/*/scene/bin/scene-fg 2>/dev/null | head -1); "
                            + "DATA=" + data + "; "
                            + "PID=$(cat \"$DATA/scene_fg.pid\" 2>/dev/null); "
                            + "[ -n \"$PID\" ] && kill -9 \"$PID\" 2>/dev/null; sleep 1; "
                            + "[ -x \"$BIN\" ] || { echo NOBIN; exit 0; }; "
                            + "/bin/setsid \"$BIN\" --data \"$DATA\" >/dev/null 2>&1 & "
                            + "sleep 1; echo OK";
                    String result = runRoot(command);
                    if (result == null) {
                        message = "重启模块守护进程失败";
                    } else if (result.contains("NOBIN")) {
                        message = "未找到模块守护进程，请确认 SceneNS NoMount 模块已安装";
                    } else if (result.contains("OK")) {
                        message = "模块守护进程已重启";
                    } else {
                        message = "重启模块守护进程失败";
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        daemonRestarting = false;
                        setDaemonBusy(false);
                        toast(message);
                        handler.postDelayed(new Runnable() {
                            @Override public void run() {
                                lastConnected = null;
                                refreshStatus();
                            }
                        }, 1500L);
                    }
                });
            }
        }, "SceneDaemonRestart").start();
    }

    private void setDaemonBusy(boolean busy) {
        if (daemonArrow != null) daemonArrow.setVisibility(busy ? View.GONE : View.VISIBLE);
        if (daemonProgress != null) daemonProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        if (daemonRow != null) daemonRow.setEnabled(!busy);
        if (daemonSubtitle != null) {
            daemonSubtitle.setText(busy
                    ? "正在重启模块守护进程…"
                    : "重启 scene-fg 前台采集（需要 root 授权）");
        }
    }

    private String safeDataDir(String data) {
        if (data == null || data.length() == 0) return "/data/adb/systemrw";
        if (!data.matches("[A-Za-z0-9_./-]+")) return "/data/adb/systemrw";
        return data;
    }

    private void showDiagnostics() {
        ModuleStatus st = ModuleStatus.read(getFilesDir());
        StringBuilder sb = new StringBuilder();
        sb.append("SceneNS Foreground Relay v").append(versionName()).append('\n');
        sb.append("依赖模块：SceneNS NoMount");
        if (st.moduleVersion != null) sb.append(" v").append(st.moduleVersion);
        sb.append('\n');
        sb.append("模块状态：").append(st.connected ? "已连接" : "未连接 / 心跳超时").append('\n');
        sb.append("当前前台：").append(st.foreground != null ? st.foreground : "—").append('\n');
        sb.append("Scene 进程：").append(st.sceneAlive ? "运行中" : "未运行 / 未知").append('\n');
        sb.append("采样间隔：").append(formatSeconds(store.getInterval())).append('\n');
        sb.append("无障碍伪装：").append(store.isFakeAccessibilityEnabled() ? "已开启" : "已关闭").append('\n');
        sb.append("心跳时间：").append(st.timestamp > 0L
                ? new Date(st.timestamp).toString() : "—").append('\n');
        sb.append("模块数据目录：").append(st.dataDir != null ? st.dataDir : "—").append('\n');
        sb.append("运行时状态：仅保存在本应用与 Scene 私有目录，不写入 /data/local/tmp。");
        final String text = sb.toString();
        new AlertDialog.Builder(this)
                .setTitle("诊断信息")
                .setMessage(text)
                .setNegativeButton("关闭", null)
                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        try {
                            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(ClipData.newPlainText("SceneNS 诊断", text));
                                toast("已复制诊断信息");
                            }
                        } catch (Throwable ignored) {
                            toast("复制失败");
                        }
                    }
                })
                .show();
    }

    private void buildCapabilityCard(LinearLayout root) {
        LinearLayout card = ui.card();
        TextView intro = ui.text("本软件只帮助 Scene 获取前台应用信息，不提供其他无障碍能力：",
                13.5f, ui.textSecondary, false);
        intro.setPadding(ui.dp(18f), ui.dp(14f), ui.dp(18f), ui.dp(6f));
        intro.setLineSpacing(0f, 1.2f);
        card.addView(intro);

        addCapabilityRow(card, "✓", "前台包名、代次与亮屏刷新", ui.success);
        addCapabilityRow(card, "✕", "真实窗口树", ui.danger);
        addCapabilityRow(card, "✕", "真实节点树", ui.danger);
        addCapabilityRow(card, "✕", "文本 / viewId 读取", ui.danger);
        addCapabilityRow(card, "✕", "自动点击、广告跳过、自动授权", ui.danger);
        addCapabilityRow(card, "✕", "真实无障碍事件", ui.danger);

        root.addView(card, ui.matchWrap(0));
    }

    private void addCapabilityRow(LinearLayout card, String mark, String text, int markColor) {
        LinearLayout row = ui.horizontal();
        row.setPadding(ui.dp(18f), ui.dp(5f), ui.dp(18f), ui.dp(5f));
        TextView m = ui.text(mark, 14f, markColor, true);
        m.setGravity(Gravity.CENTER);
        row.addView(m, new LinearLayout.LayoutParams(ui.dp(22f),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(ui.text(text, 13.5f, ui.textSecondary, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);
    }

    private void buildAboutCard(LinearLayout root) {
        LinearLayout card = ui.card();

        card.addView(linkRow("SceneNS NoMount 模块",
                "必需依赖 · github.com/121WW64/SceneNS-NoMount", MODULE_URL));
        card.addView(insetDivider());
        card.addView(linkRow("SceneNS Foreground Relay",
                "本软件源码与更新 · github.com/121WW64/SceneNS-Foreground-Relay", RELAY_URL));
        card.addView(insetDivider());

        TextView notice = ui.text("仅安装本软件无法工作：前台包名由 SceneNS NoMount 模块（v3.1.18+）采集，并由原生 Binder 守护进程写入 Scene 私有目录。",
                12.5f, ui.textSecondary, false);
        notice.setPadding(ui.dp(18f), ui.dp(12f), ui.dp(18f), ui.dp(14f));
        notice.setLineSpacing(0f, 1.25f);
        card.addView(notice);

        root.addView(card, ui.matchWrap(0));
    }

    /* ---------------------------------------------------------------- */
    /* UI helpers                                                       */
    /* ---------------------------------------------------------------- */

    private TextView valueText() {
        TextView v = ui.text("—", 14f, ui.textSecondary, false);
        v.setGravity(Gravity.END);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        return v;
    }

    private View insetDivider() {
        View v = ui.divider();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, ui.dp(0.7f)));
        lp.leftMargin = ui.dp(18f);
        lp.rightMargin = ui.dp(18f);
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout infoRow(String label, TextView value) {
        LinearLayout row = ui.horizontal();
        row.setPadding(ui.dp(18f), ui.dp(12f), ui.dp(18f), ui.dp(12f));
        row.addView(ui.text(label, 14f, ui.textSecondary, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.15f);
        valueLp.leftMargin = ui.dp(10f);
        row.addView(value, valueLp);
        return row;
    }

    private LinearLayout settingRow(String title, String subtitle, View right, boolean clickable) {
        LinearLayout row = ui.horizontal();
        row.setPadding(ui.dp(18f), ui.dp(12f), ui.dp(18f), ui.dp(12f));
        row.setMinimumHeight(ui.dp(56f));

        LinearLayout col = ui.vertical();
        col.addView(ui.text(title, 16f, ui.textPrimary, false));
        if (subtitle != null) {
            TextView s = ui.text(subtitle, 12.5f, ui.textSecondary, false);
            s.setPadding(0, ui.dp(2f), 0, 0);
            col.addView(s);
        }
        row.addView(col, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (right != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = ui.dp(10f);
            row.addView(right, lp);
        }
        if (clickable) {
            row.setClickable(true);
            row.setBackground(ui.rippleOnly());
        }
        return row;
    }

    private LinearLayout linkRow(String title, String subtitle, final String url) {
        LinearLayout row = ui.horizontal();
        row.setPadding(ui.dp(18f), ui.dp(12f), ui.dp(18f), ui.dp(12f));
        row.setMinimumHeight(ui.dp(56f));
        row.setClickable(true);
        row.setBackground(ui.rippleOnly());

        LinearLayout col = ui.vertical();
        col.addView(ui.text(title, 16f, ui.textPrimary, false));
        TextView s = ui.text(subtitle, 12.5f, ui.textSecondary, false);
        s.setPadding(0, ui.dp(2f), 0, 0);
        col.addView(s);
        row.addView(col, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(ui.text("›", 22f, ui.textTertiary, false));
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openUrl(url);
            }
        });
        return row;
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setBackground(selected
                ? ui.selectable(ui.accent, ui.chipRadius)
                : ui.selectable(ui.chipBg, ui.chipRadius));
        chip.setTextColor(selected ? selectedChipTextColor() : ui.textPrimary);
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
    }

    private int selectedChipTextColor() {
        double luminance = (0.299 * Color.red(ui.accent)
                + 0.587 * Color.green(ui.accent)
                + 0.114 * Color.blue(ui.accent)) / 255.0;
        return luminance > 0.62 ? 0xFF111113 : Color.WHITE;
    }

    private void updateIntervalUi(float value) {
        String text = formatSeconds(value);
        if (intervalValue != null) intervalValue.setText(text);
        if (statusInterval != null) statusInterval.setText(text);
        boolean matched = false;
        for (int i = 0; i < PRESETS.length; i++) {
            boolean selected = Math.abs(value - PRESETS[i]) < 0.001f;
            if (selected) matched = true;
            if (chips[i] != null) styleChip(chips[i], selected);
        }
        if (chips[PRESETS.length] != null) styleChip(chips[PRESETS.length], !matched);
    }

    private void applyInterval(float value, boolean isReset) {
        boolean saved = isReset ? store.resetInterval() : store.setInterval(value);
        if (!saved) {
            toast("保存失败");
            return;
        }
        float actual = store.getInterval();
        updateIntervalUi(actual);
        if (isReset) {
            toast("已恢复默认 " + formatSeconds(actual));
        } else {
            toast("已保存：" + formatSeconds(actual));
        }
    }

    private void showCustomIntervalDialog() {
        LinearLayout box = ui.vertical();
        box.setPadding(ui.dp(20f), ui.dp(8f), ui.dp(20f), 0);

        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(formatPlain(store.getInterval()));
        input.setSelectAllOnFocus(true);
        input.setTextColor(ui.textPrimary);
        input.setHintTextColor(ui.textTertiary);
        input.setHint("0.5");
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        input.setPadding(ui.dp(14f), ui.dp(12f), ui.dp(14f), ui.dp(12f));
        input.setBackground(ui.round(ui.chipBg, ui.chipRadius));
        box.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView hint = ui.text("范围 0.1–3600 秒，默认 0.5 秒。", 12f, ui.textSecondary, false);
        hint.setPadding(ui.dp(2f), ui.dp(8f), 0, 0);
        box.addView(hint);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("自定义采样间隔")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override public void onShow(DialogInterface d) {
                Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                save.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        String text = input.getText().toString().trim();
                        float value;
                        try {
                            value = Float.parseFloat(text);
                        } catch (Exception e) {
                            toast("请输入有效数字");
                            return;
                        }
                        if (Float.isNaN(value) || Float.isInfinite(value)
                                || value < SettingsStore.MIN_INTERVAL
                                || value > SettingsStore.MAX_INTERVAL) {
                            toast("范围：0.1 到 3600 秒");
                            return;
                        }
                        applyInterval(value, false);
                        dialog.dismiss();
                    }
                });
            }
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
    }

    private void refreshStatus() {
        if (statusCard == null) return;
        ModuleStatus status = ModuleStatus.read(getFilesDir());
        if (lastConnected == null || lastConnected != status.connected) {
            lastConnected = status.connected;
            statusCard.setBackground(status.connected
                    ? ui.selectable(ui.card, ui.radius)
                    : ui.selectable(ui.warnBg, ui.radius));
            setDotColor(statusDot, status.connected ? ui.success : ui.warnTitle);
        }
        if (status.connected) {
            statusTitle.setText("依赖模块已连接");
            statusTitle.setTextColor(ui.textPrimary);
            statusSubtitle.setText(status.moduleVersion != null
                    ? "SceneNS NoMount v" + status.moduleVersion + " 正在提供前台与亮屏信息（点按查看模块）。"
                    : "SceneNS NoMount 正在提供前台与亮屏信息（点按查看模块）。");
            statusSubtitle.setTextColor(ui.textSecondary);
            statusForeground.setText(status.foreground != null ? status.foreground : "—");
            statusScene.setText(status.sceneAlive ? "运行中" : "未运行");
            statusScene.setTextColor(status.sceneAlive ? ui.success : ui.danger);
        } else {
            statusTitle.setText("未检测到依赖模块");
            statusTitle.setTextColor(ui.warnTitle);
            statusSubtitle.setText("前台转接无法工作。请刷入 SceneNS NoMount v3.1.18+ 模块并重启设备（点按查看模块）。");
            statusSubtitle.setTextColor(ui.warnText);
            statusForeground.setText("—");
            statusForeground.setTextColor(ui.textSecondary);
            statusScene.setText("—");
            statusScene.setTextColor(ui.textSecondary);
        }
        if (status.connected) {
            statusForeground.setTextColor(ui.textSecondary);
        }
        statusFake.setText(store.isFakeAccessibilityEnabled() ? "已开启" : "已关闭");
        statusFake.setTextColor(store.isFakeAccessibilityEnabled() ? ui.accent : ui.textSecondary);
        statusInterval.setText(formatSeconds(store.getInterval()));
    }

    private void setDotColor(View view, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        view.setBackground(d);
    }

    /* ---------------------------------------------------------------- */
    /* Root actions                                                     */
    /* ---------------------------------------------------------------- */

    private void startRestartScene() {
        if (restarting) return;
        restarting = true;
        setRestartBusy(true);
        new Thread(new Runnable() {
            @Override public void run() {
                String id = runRoot("id");
                final String message;
                if (id == null || !id.contains("uid=0")) {
                    message = "软件未获得 root 授权，重启 Scene 未执行";
                } else {
                    String result = runRoot(
                            "am force-stop com.omarea.vtools; sleep 3; "
                            + "cmd activity start-service -n com.omarea.vtools/.services.EditorFileService; "
                            + "echo OK");
                    if (result == null || !result.contains("OK")) {
                        message = "重启 Scene 失败";
                    } else {
                        message = "重启 Scene 成功";
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        restarting = false;
                        setRestartBusy(false);
                        toast(message);
                        handler.postDelayed(new Runnable() {
                            @Override public void run() {
                                refreshStatus();
                            }
                        }, 1500L);
                    }
                });
            }
        }, "SceneRootRestart").start();
    }

    private void setRestartBusy(boolean busy) {
        if (restartArrow != null) restartArrow.setVisibility(busy ? View.GONE : View.VISIBLE);
        if (restartProgress != null) restartProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        if (restartRow != null) restartRow.setEnabled(!busy);
        if (restartSubtitle != null) {
            restartSubtitle.setText(busy
                    ? "正在重启 Scene…"
                    : "强制结束并后台拉起 Scene（需要 root 授权）");
        }
    }

    private String runRoot(String command) {
        BufferedReader reader = null;
        try {
            Process process = Runtime.getRuntime().exec(new String[]{"su", "-c", command});
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) out.append(line).append('\n');
            process.waitFor();
            if (process.exitValue() != 0) return null;
            return out.toString();
        } catch (Throwable ignored) {
            return null;
        } finally {
            try { if (reader != null) reader.close(); } catch (Throwable ignored) {}
        }
    }

    private void openUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Throwable ignored) {
            toast("无法打开链接");
        }
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable ignored) {
            return "1.11.0";
        }
    }

    private String formatSeconds(float value) {
        if (Math.abs(value - Math.round(value)) < 0.001f) {
            return Math.round(value) + " 秒";
        }
        return String.format(Locale.US, "%.1f", value) + " 秒";
    }

    private String formatPlain(float value) {
        if (Math.abs(value - Math.round(value)) < 0.001f) {
            return String.valueOf(Math.round(value));
        }
        return String.format(Locale.US, "%.1f", value);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
