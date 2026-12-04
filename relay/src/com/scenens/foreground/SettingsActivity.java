package com.scenens.foreground;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class SettingsActivity extends Activity {
    private static final String PREFS = "scenens";
    private static final String KEY_INTERVAL = "interval_seconds";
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

        TextView foot = new TextView(this);
        foot.setText("保存时会检测 root；成功或失败都会提示。该设置不修改 Scene APK。");
        foot.setTextColor(Color.rgb(120, 132, 148));
        foot.setTextSize(12);
        foot.setPadding(0, dp(18), 0, 0);
        root.addView(foot);

        setContentView(root);
    }

    private void applyInterval(final float value, final boolean isReset) {
        final String formatted = String.format(Locale.US, "%.1f", value);
        saveButton.setEnabled(false);
        resetButton.setEnabled(false);
        new Thread(new Runnable() {
            @Override public void run() {
                String error = null;
                try {
                    RootResult check = runSu("id");
                    if (!check.ok || !check.output.contains("uid=0")) {
                        error = "未检测到 root 权限";
                    } else {
                        String cmd = "printf '%s\\n' '" + formatted
                            + "' > /data/local/tmp/scenens_interval"
                            + " && chmod 0644 /data/local/tmp/scenens_interval";
                        RootResult write = runSu(cmd);
                        if (!write.ok) {
                            error = "root 已授权，但写入配置文件失败";
                        }
                    }
                } catch (Throwable e) {
                    error = "root 执行失败";
                }
                final String finalError = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        saveButton.setEnabled(true);
                        resetButton.setEnabled(true);
                        if (finalError != null) {
                            toast("保存失败：" + finalError);
                            return;
                        }
                        prefs.edit().putFloat(KEY_INTERVAL, value).apply();
                        input.setText(formatted);
                        if (isReset) {
                            toast("已恢复默认 0.5 秒");
                        } else {
                            toast("保存成功：" + formatted + " 秒");
                        }
                    }
                });
            }
        }, "SceneNS-Save").start();
    }

    private RootResult runSu(String command) throws Exception {
        Process process = new ProcessBuilder("su", "-c", command)
            .redirectErrorStream(true)
            .start();
        boolean finished = process.waitFor(8, TimeUnit.SECONDS);
        if (!finished) {
            process.destroy();
            return new RootResult(false, "timeout");
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), "UTF-8"));
        StringBuilder output = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            output.append(line).append('\n');
        }
        reader.close();
        return new RootResult(process.exitValue() == 0, output.toString());
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class RootResult {
        final boolean ok;
        final String output;

        RootResult(boolean ok, String output) {
            this.ok = ok;
            this.output = output;
        }
    }
}
