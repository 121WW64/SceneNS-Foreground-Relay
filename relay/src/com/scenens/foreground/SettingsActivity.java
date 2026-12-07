package com.scenens.foreground;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;

public final class SettingsActivity extends Activity {
    private EditText input;
    private SettingsStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SettingsStore(this);
        float saved = store.getInterval();
        boolean fakeSaved = store.isFakeAccessibilityEnabled();

        int pad = dp(22);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(28), pad, pad);
        root.setBackgroundColor(Color.rgb(9, 13, 20));

        TextView title = new TextView(this);
        title.setText("SceneNS 前台转接");
        title.setTextColor(Color.rgb(244, 247, 251));
        title.setTextSize(24);
        root.addView(title);

        Button restartButton = new Button(this);
        restartButton.setText("重启 Scene");
        restartButton.setAllCaps(false);
        restartButton.setTextColor(Color.WHITE);
        restartButton.setBackgroundColor(Color.rgb(36, 120, 92));
        restartButton.setPadding(0, dp(10), 0, dp(4));
        restartButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                restartSceneWithRoot();
            }
        });
        root.addView(restartButton);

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

        Button resetButton = new Button(this);
        resetButton.setText("恢复默认");
        resetButton.setAllCaps(false);
        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                applyInterval(SettingsStore.DEFAULT_INTERVAL, true);
            }
        });

        Button saveButton = new Button(this);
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
                if (value < SettingsStore.MIN_INTERVAL || value > SettingsStore.MAX_INTERVAL) {
                    toast("范围：0.1 到 3600 秒");
                    return;
                }
                applyInterval(value, false);
            }
        });

        actions.addView(resetButton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(saveButton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(actions);

        Switch fakeSwitch = new Switch(this);
        fakeSwitch.setText("伪装已有无障碍权限");
        fakeSwitch.setTextColor(Color.rgb(244, 247, 251));
        fakeSwitch.setTextSize(14);
        fakeSwitch.setPadding(0, dp(24), 0, dp(4));
        fakeSwitch.setChecked(fakeSaved);
        final boolean[] updatingSwitch = new boolean[]{false};
        fakeSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch[0]) return;
                if (!store.setFakeAccessibilityEnabled(isChecked)) {
                    updatingSwitch[0] = true;
                    buttonView.setChecked(!isChecked);
                    updatingSwitch[0] = false;
                    toast("保存失败");
                    return;
                }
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

        TextView scopeTitle = new TextView(this);
        scopeTitle.setText("能力范围声明");
        scopeTitle.setTextColor(Color.rgb(244, 247, 251));
        scopeTitle.setTextSize(15);
        scopeTitle.setPadding(0, dp(20), 0, dp(6));
        root.addView(scopeTitle);

        TextView scope = new TextView(this);
        scope.setText("本软件只帮助 Scene 获取前台应用信息，不提供其他无障碍能力：\n"
            + "不提供真实窗口树；\n"
            + "不提供真实节点树；\n"
            + "不提供文本/viewId 读取；\n"
            + "不提供自动点击；\n"
            + "不提供广告跳过；\n"
            + "不提供自动授权；\n"
            + "不提供真实无障碍事件。");
        scope.setTextColor(Color.rgb(170, 182, 198));
        scope.setTextSize(12);
        scope.setLineSpacing(0f, 1.25f);
        scope.setPadding(0, 0, 0, 0);
        root.addView(scope);

        TextView foot = new TextView(this);
        foot.setText("保存到本应用，模块会同步给 Scene；不需要 root。");
        foot.setTextColor(Color.rgb(120, 132, 148));
        foot.setTextSize(12);
        foot.setPadding(0, dp(18), 0, 0);
        root.addView(foot);

        scroll.addView(root);
        setContentView(scroll);
    }

    private void applyInterval(float value, boolean isReset) {
        boolean saved = isReset ? store.resetInterval() : store.setInterval(value);
        if (!saved) {
            toast("保存失败");
            return;
        }
        float actual = store.getInterval();
        String formatted = String.format(Locale.US, "%.1f", actual);
        input.setText(formatted);
        if (isReset) {
            toast("已恢复默认 0.5 秒");
        } else {
            toast("保存成功：" + formatted + " 秒");
        }
    }

    private void restartSceneWithRoot() {
        new Thread(new Runnable() {
            @Override public void run() {
                String id = runRoot("id");
                if (id == null || !id.contains("uid=0")) {
                    toastOnUi("软件未获得 root 授权，重启 Scene 未执行");
                    return;
                }
                String result = runRoot(
                    "am force-stop com.omarea.vtools; sleep 3; "
                    + "cmd activity start-service -n com.omarea.vtools/.services.EditorFileService");
                if (result == null) {
                    toastOnUi("重启 Scene 失败");
                } else {
                    toastOnUi("重启 Scene 成功");
                }
            }
        }, "SceneRootRestart").start();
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

    private void toastOnUi(final String text) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                toast(text);
            }
        });
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
