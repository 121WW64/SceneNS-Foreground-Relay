package com.scenens.foreground;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.Locale;

public final class SettingsActivity extends Activity {
    private static final String PREFS = "scenens";
    private static final String KEY_INTERVAL = "interval_seconds";
    private static final String KEY_FAKE_ACCESSIBILITY = "fake_accessibility";
    private static final String KEY_RESTART_SCENE = "restart_scene";
    private static final float DEFAULT_INTERVAL = 0.5f;
    private EditText input;
    private Button resetButton;
    private Button saveButton;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        float saved = prefs.getFloat(KEY_INTERVAL, DEFAULT_INTERVAL);

        int pad = dp(22);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(28), pad, pad);
        root.setBackgroundColor(Color.rgb(9, 13, 20));

        TextView title = new TextView(this);
        title.setText("SceneNS 前台转接");
        title.setTextColor(Color.rgb(244, 247, 251));
        title.setTextSize(24);
        title.setGravity(Gravity.START);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("设置每隔多少秒把当前前台包名发送给 Scene。默认 0.5 秒。");
        hint.setTextColor(Color.rgb(170, 182, 198));
        hint.setTextSize(13);
        hint.setPadding(0, dp(10), 0, dp(22));
        root.addView(hint);

        TextView label = new TextView(this);
        label.setText("发送间隔（秒）");
        label.setTextColor(Color.rgb(210, 220, 232));
        label.setTextSize(14);
        root.addView(label);

        input = new EditText(this);
        input.setSingleLine(true);
        input.setText(String.format(Locale.US, "%.1f", saved));
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setTextColor(Color.rgb(244, 247, 251));
        input.setHintTextColor(Color.rgb(120, 132, 148));
        input.setHint("0.5");
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackgroundColor(Color.rgb(22, 29, 40));
        root.addView(input, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(22), 0, 0);

        resetButton = new Button(this);
        resetButton.setText("恢复默认");
        resetButton.setAllCaps(false);
        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                applyInterval(DEFAULT_INTERVAL, true);
            }
        });

        saveButton = new Button(this);
        saveButton.setText("保存");
        saveButton.setAllCaps(false);
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String text = input.getText().toString().trim();
                float value;
                try {
                    value = Float.parseFloat(text);
                } catch (Exception e) {
                    toast("请输入有效数字");
                    return;
                }
                if (value < 0.1f || value > 3600f) {
                    toast("范围：0.1 到 3600 秒");
                    return;
                }
                applyInterval(value, false);
            }
        });

        actions.addView(resetButton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(saveButton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(actions);

        boolean moduleFlagPresent = new File("/data/local/tmp/scenens_fake_accessibility").isFile();
        boolean savedFake = moduleFlagPresent
            ? readModuleFakeFlag()
            : prefs.getBoolean(KEY_FAKE_ACCESSIBILITY, false);
        if (savedFake != prefs.getBoolean(KEY_FAKE_ACCESSIBILITY, false)) {
            prefs.edit().putBoolean(KEY_FAKE_ACCESSIBILITY, savedFake).commit();
        }
        Switch fakeSwitch = new Switch(this);
        fakeSwitch.setText("伪装已有无障碍权限");
        fakeSwitch.setTextColor(Color.rgb(244, 247, 251));
        fakeSwitch.setTextSize(14);
        fakeSwitch.setPadding(0, dp(24), 0, dp(4));
        fakeSwitch.setChecked(savedFake);
        fakeSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.edit().putBoolean(KEY_FAKE_ACCESSIBILITY, isChecked).commit();
                new AlertDialog.Builder(SettingsActivity.this)
                    .setTitle("需要重启 Scene")
                    .setMessage(isChecked
                        ? "已开启无障碍伪装。请重启 Scene，让它重新检查无障碍状态。"
                        : "已关闭无障碍伪装。请重启 Scene，让它恢复真实的无障碍状态检查。")
                    .setPositiveButton("知道了", null)
                    .show();
            }
        });
        root.addView(fakeSwitch);

        TextView fakeHint = new TextView(this);
        fakeHint.setText("默认关闭。切换后立即保存；Scene 需要重启才会完全生效。");
        fakeHint.setTextColor(Color.rgb(120, 132, 148));
        fakeHint.setTextSize(12);
        fakeHint.setPadding(0, dp(4), 0, 0);
        root.addView(fakeHint);

        Button restartButton = new Button(this);
        restartButton.setText("重启 Scene");
        restartButton.setAllCaps(false);
        restartButton.setPadding(0, dp(12), 0, 0);
        restartButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putLong(KEY_RESTART_SCENE, System.currentTimeMillis()).commit();
                toast("已发送重启请求：先结束 Scene，约 5 秒后后台拉起");
            }
        });
        root.addView(restartButton);

        TextView foot = new TextView(this);
        foot.setText("保存到本应用，模块会同步给 Scene；不需要 root。");
        foot.setTextColor(Color.rgb(120, 132, 148));
        foot.setTextSize(12);
        foot.setPadding(0, dp(18), 0, 0);
        root.addView(foot);

        setContentView(root);
    }

    private void applyInterval(final float value, final boolean isReset) {
        String formatted = String.format(Locale.US, "%.1f", value);
        prefs.edit().putFloat(KEY_INTERVAL, value).commit();
        input.setText(formatted);
        if (isReset) {
            toast("已恢复默认 0.5 秒，模块会同步给 Scene");
        } else {
            toast("保存成功：" + formatted + " 秒，模块会同步给 Scene");
        }
    }

    private long readRestartAck() {
        try {
            File f = new File("/data/local/tmp/scenens_restart_ack");
            if (!f.isFile()) return -1L;
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[32];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return Long.parseLong(out.toString("UTF-8").trim());
        } catch (Throwable ignored) {
        }
        return -1L;
    }

    private boolean readModuleFakeFlag() {
        try {
            File f = new File("/data/local/tmp/scenens_fake_accessibility");
            if (!f.isFile()) return false;
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            String value = out.toString("UTF-8").trim();
            return "1".equals(value) || "true".equalsIgnoreCase(value);
        } catch (Throwable ignored) {
        }
        return false;
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
