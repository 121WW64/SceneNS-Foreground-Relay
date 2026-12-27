package com.scenens.foreground;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Small HyperOS/MIUI-flavoured visual kit. Everything is drawn from platform
 * drawables so the APK stays dependency free and the build needs no res/.
 */
public final class Ui {
    public final boolean dark;
    public final int bg;
    public final int card;
    public final int textPrimary;
    public final int textSecondary;
    public final int textTertiary;
    public final int divider;
    public final int accent;
    public final int accentSoft;
    public final int chipBg;
    public final int warnBg;
    public final int warnTitle;
    public final int warnText;
    public final int success;
    public final int successSoft;
    public final int danger;
    public final int ripple;
    public final float radius;
    public final float chipRadius;

    private final Activity activity;

    public Ui(Activity activity) {
        this.activity = activity;
        Configuration cfg = activity.getResources().getConfiguration();
        this.dark = (cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;

        bg = dark ? 0xFF000000 : 0xFFF2F3F5;
        card = dark ? 0xFF1C1C1E : 0xFFFFFFFF;
        textPrimary = dark ? 0xFFF5F5F7 : 0xFF111113;
        textSecondary = dark ? 0xFF9A9AA0 : 0xFF6E6E73;
        textTertiary = dark ? 0xFF6E6E73 : 0xFF9A9A9F;
        divider = dark ? 0xFF2C2C2E : 0xFFECECEE;

        int themeAccent = resolveColor(android.R.attr.colorAccent, 0xFF3482FF);
        accent = themeAccent;
        accentSoft = blend(accent, card, dark ? 0.78f : 0.86f);
        chipBg = dark ? 0xFF2C2C2E : 0xFFF0F1F3;

        warnBg = dark ? 0xFF33260C : 0xFFFFF4E5;
        warnTitle = dark ? 0xFFFFC56B : 0xFF9A5B00;
        warnText = dark ? 0xFFD8B985 : 0xFF8A5A12;
        success = dark ? 0xFF36C46F : 0xFF16A34A;
        successSoft = dark ? 0xFF12301F : 0xFFE8F7EE;
        danger = dark ? 0xFFFF5A52 : 0xFFD93025;

        ripple = dark ? 0x33FFFFFF : 0x1F000000;
        radius = dp(18f);
        chipRadius = dp(13f);
    }

    public static float dp(Activity a, float value) {
        return value * a.getResources().getDisplayMetrics().density;
    }

    public int dp(float value) {
        return Math.round(dp(activity, value));
    }

    public int resolveColor(int attr, int fallback) {
        TypedValue tv = new TypedValue();
        if (activity.getTheme().resolveAttribute(attr, tv, true)) {
            if (tv.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return tv.data;
            }
            if (tv.resourceId != 0) {
                try {
                    return activity.getColor(tv.resourceId);
                } catch (Throwable ignored) {
                }
            }
        }
        return fallback;
    }

    /** Mix c1 toward c2 by ratio (0..1). */
    public static int blend(int c1, int c2, float ratio) {
        float r = Math.max(0f, Math.min(1f, ratio));
        int a = (int) (Color.alpha(c1) * (1 - r) + Color.alpha(c2) * r);
        int red = (int) (Color.red(c1) * (1 - r) + Color.red(c2) * r);
        int green = (int) (Color.green(c1) * (1 - r) + Color.green(c2) * r);
        int blue = (int) (Color.blue(c1) * (1 - r) + Color.blue(c2) * r);
        return Color.argb(a, red, green, blue);
    }

    public GradientDrawable round(int color, float corner) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(corner);
        return d;
    }

    public Drawable selectable(int color, float corner) {
        GradientDrawable content = round(color, corner);
        GradientDrawable mask = round(0xFFFFFFFF, corner);
        return new RippleDrawable(ColorStateList.valueOf(ripple), content, mask);
    }

    public Drawable rippleOnly() {
        return new RippleDrawable(ColorStateList.valueOf(ripple), null, null);
    }

    public TextView text(String value, float sizeSp, int color, boolean medium) {
        TextView tv = new TextView(activity);
        tv.setText(value);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif",
                Typeface.NORMAL));
        tv.setLineSpacing(0f, 1.15f);
        return tv;
    }

    public LinearLayout vertical() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(android.view.Gravity.CENTER_VERTICAL);
        return l;
    }

    public LinearLayout card() {
        LinearLayout box = vertical();
        box.setBackground(round(card, radius));
        box.setClipToOutline(true);
        return box;
    }

    public TextView sectionTitle(String value) {
        TextView tv = text(value, 13f, textSecondary, true);
        tv.setPadding(dp(16f), dp(18f), dp(16f), dp(7f));
        return tv;
    }

    public View divider() {
        View v = new View(activity);
        v.setBackgroundColor(divider);
        return v;
    }

    public LinearLayout.LayoutParams matchWrap(int topMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topMarginDp);
        return lp;
    }

    public LinearLayout.LayoutParams wrapWrap(int topMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topMarginDp);
        return lp;
    }

    public View dot(int colorDp) {
        View v = new View(activity);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(colorDp);
        v.setBackground(d);
        return v;
    }
}
