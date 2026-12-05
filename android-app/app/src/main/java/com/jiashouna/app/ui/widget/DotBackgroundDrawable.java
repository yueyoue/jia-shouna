package com.jiashouna.app.ui.widget;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 平铺点阵背景，对应原型 .app 上的 radial-gradient 点阵。
 * 作为任意 ViewGroup 的 background 使用，不拦截点击、跟随主题取色。
 */
public class DotBackgroundDrawable extends Drawable {
    private final Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float stepPx, radiusPx;

    public DotBackgroundDrawable(int bgColor, int dotColor, float density) {
        base.setColor(bgColor);
        base.setStyle(Paint.Style.FILL);
        dot.setColor(dotColor);
        dot.setStyle(Paint.Style.FILL);
        // 统一引用 DotSpec，与首页 DecorView 点阵、原型 24px/1px 保持一致
        stepPx = DotSpec.STEP_DP * density;
        radiusPx = DotSpec.RADIUS_DP * density;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        int w = getBounds().width(), h = getBounds().height();
        if (w <= 0 || h <= 0) return;
        canvas.drawRect(getBounds(), base);
        // 从 radius 起铺，对齐原型 circle at 1px 1px 的相位
        for (float y = radiusPx; y < h + stepPx; y += stepPx) {
            for (float x = radiusPx; x < w + stepPx; x += stepPx) {
                canvas.drawCircle(x, y, radiusPx, dot);
            }
        }
    }

    @Override public void setAlpha(int alpha) { base.setAlpha(alpha); dot.setAlpha(alpha); }
    @Override public void setColorFilter(@Nullable ColorFilter cf) { base.setColorFilter(cf); dot.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
