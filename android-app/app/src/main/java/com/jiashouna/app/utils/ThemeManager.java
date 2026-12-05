package com.jiashouna.app.utils;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.StyleRes;
import androidx.core.content.ContextCompat;
import com.jiashouna.app.R;

/** 5 套主题的读取、保存与应用。主题必须在 Activity.setContentView 之前设置。 */
public final class ThemeManager {
    public static final String KEY = "app_theme";
    private static final String[] NAMES = {"暖森绿", "陶土奶油", "雾海蓝", "紫藤灰", "暖金奶油"};
    private static final int[] THEMES = {
        R.style.AppTheme, R.style.AppTheme_Terra, R.style.AppTheme_Ocean,
        R.style.AppTheme_Lilac, R.style.AppTheme_Honey
    };
    private static final int[] DOTS = {
        R.color.sage_primary, R.color.terra_primary, R.color.ocean_primary,
        R.color.lilac_primary, R.color.honey_primary
    };

    private ThemeManager() {}

    public static int count() { return THEMES.length; }

    public static int getIndex(Context context) {
        SharedPreferences p = context.getSharedPreferences("jiashouna", Context.MODE_PRIVATE);
        int i = p.getInt(KEY, 0);
        return (i >= 0 && i < THEMES.length) ? i : 0;
    }

    public static void setIndex(Context context, int index) {
        if (index < 0 || index >= THEMES.length) return;
        context.getSharedPreferences("jiashouna", Context.MODE_PRIVATE)
                .edit().putInt(KEY, index).apply();
    }

    @StyleRes
    public static int themeRes(Context context) { return THEMES[getIndex(context)]; }

    public static void apply(Activity activity) { activity.setTheme(themeRes(activity)); }

    public static String name(Context context) { return NAMES[getIndex(context)]; }

    public static int dotColor(Context context) {
        return ContextCompat.getColor(context, DOTS[getIndex(context)]);
    }

    public static int[] allDotColors(Context context) {
        int[] colors = new int[DOTS.length];
        for (int i = 0; i < DOTS.length; i++) colors[i] = ContextCompat.getColor(context, DOTS[i]);
        return colors;
    }

    /** 从当前主题解析语义色，供代码中动态创建的 View 使用。 */
    public static int color(Context context, int attrRes, int fallback) {
        android.util.TypedValue tv = new android.util.TypedValue();
        boolean ok = context.getTheme().resolveAttribute(attrRes, tv, true);
        if (ok && tv.type >= android.util.TypedValue.TYPE_FIRST_COLOR_INT
                && tv.type <= android.util.TypedValue.TYPE_LAST_COLOR_INT) return tv.data;
        return fallback;
    }
}
