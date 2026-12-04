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

import java.util.Locale;

public final class SettingsActivity extends Activity {
    private static final String PREFS = "scenens";
    private static final String KEY_INTERVAL = "interval_seconds";
    private static final float DEFAULT_INTERVAL = 0.5f;
    private EditText input;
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

        Button reset = new Button(this);
        reset.setText("恢复默认");
        reset.setAllCaps(false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                input.setText(String.format(Locale.US, "%.1f", DEFAULT_INTERVAL));
                save(DEFAULT_INTERVAL);
                toast("已恢复默认 0.5 秒");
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
                if (value < 0.1f || value > 3600f) {
                    toast("范围：0.1 到 3600 秒");
                    return;
                }
                input.setText(String.format(Locale.US, "%.1f", value));
                save(value);
                toast("已保存：" + String.format(Locale.US, "%.1f", value) + " 秒");
            }
        });

        actions.addView(reset, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(saveButton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(actions);

        TextView foot = new TextView(this);
        foot.setText("该设置只影响前台包名注入频率，不修改 Scene APK。");
        foot.setTextColor(Color.rgb(120, 132, 148));
        foot.setTextSize(12);
        foot.setPadding(0, dp(18), 0, 0);
        root.addView(foot);

        setContentView(root);
    }

    private void save(float value) {
        prefs.edit().putFloat(KEY_INTERVAL, value).apply();
        try {
            String cmd = "echo " + value + " > /data/local/tmp/scenens_interval; chmod 0644 /data/local/tmp/scenens_interval";
            Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
        } catch (Throwable ignored) {
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
