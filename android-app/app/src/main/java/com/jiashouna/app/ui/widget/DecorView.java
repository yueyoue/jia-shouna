package com.jiashouna.app.ui.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathEffect;
import android.graphics.DashPathEffect;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import com.jiashouna.app.R;

/**
 * 轻量装饰 View：对应原型里的点阵、同心弧、虚线圈、斜纹和星光。
 * 全部用 Canvas 绘制，不占布局层级，不拦截点击。
 */
public class DecorView extends View {
    private static final int DOTS = 0, ARCS = 1, DASH = 2, STRIPES = 3, SPARKLE = 4;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int mode;
    private float dp;
    private int dotColor, lineColor, clayColor;

    public DecorView(Context context) { this(context, null); }
    public DecorView(Context context, AttributeSet attrs) { this(context, attrs, 0); }

    public DecorView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        dp = getResources().getDisplayMetrics().density;
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.DecorView);
        mode = a.getInt(R.styleable.DecorView_decorMode, DOTS);
        a.recycle();
        dotColor = resolve(context, R.attr.uiPrimaryDot, 0x0D2F6B5F);
        lineColor = resolve(context, R.attr.uiPrimaryLine, 0x332F6B5F);
        clayColor = resolve(context, R.attr.uiClayLine, 0x299E4A32);
        setWillNotDraw(false);
    }

    private static int resolve(Context c, int attr, int fallback) {
        TypedValue tv = new TypedValue();
        if (c.getTheme().resolveAttribute(attr, tv, true)
                && tv.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) return tv.data;
        return fallback;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        switch (mode) {
            case DOTS: drawDots(canvas, w, h); break;
            case ARCS: drawArcs(canvas, w); break;
            case DASH: drawDash(canvas, w, h); break;
            case STRIPES: drawStripes(canvas, w, h); break;
            case SPARKLE: drawSparkle(canvas, w, h); break;
            default: break;
        }
    }

    private void drawDots(Canvas c, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(dotColor);
        // 统一引用 DotSpec，与二级页点阵、原型 24px/1px 保持一致
        float step = DotSpec.STEP_DP * dp, r = DotSpec.RADIUS_DP * dp;
        // 从 r 起铺，对齐原型 circle at 1px 1px 的相位（左上角就有第一个点）
        for (float y = r; y < h + step; y += step) {
            for (float x = r; x < w + step; x += step) c.drawCircle(x, y, r, paint);
        }
    }

    private void drawArcs(Canvas c, int w) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1 * dp);
        paint.setColor(lineColor);
        float cx = w - 34 * dp, cy = -46 * dp;
        c.drawCircle(cx, cy, 75 * dp, paint);
        paint.setAlpha(Math.round(Color.alpha(lineColor) * 0.55f));
        c.drawCircle(cx, cy, 93 * dp, paint);
        paint.setAlpha(Math.round(Color.alpha(lineColor) * 0.30f));
        c.drawCircle(cx, cy, 111 * dp, paint);
    }

    private void drawDash(Canvas c, int w, int h) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f * dp);
        paint.setColor(lineColor);
        PathEffect effect = new DashPathEffect(new float[]{6 * dp, 6 * dp}, 0);
        paint.setPathEffect(effect);
        c.drawCircle(w - 55 * dp, h / 2f, Math.min(w, h) * 0.36f, paint);
        paint.setPathEffect(null);
    }

    private void drawStripes(Canvas c, int w, int h) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3 * dp);
        paint.setColor(clayColor);
        float size = Math.min(84 * dp, w);
        for (float x = w - size; x < w + h; x += 9 * dp) {
            c.drawLine(x, 0, x - h, h, paint);
        }
    }

    private void drawSparkle(Canvas c, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(lineColor);
        float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f;
        path.reset();
        path.moveTo(cx, cy - r);
        path.quadTo(cx + r * .12f, cy - r * .12f, cx + r, cy);
        path.quadTo(cx + r * .12f, cy + r * .12f, cx, cy + r);
        path.quadTo(cx - r * .12f, cy + r * .12f, cx - r, cy);
        path.quadTo(cx - r * .12f, cy - r * .12f, cx, cy - r);
        c.drawPath(path, paint);
    }
}
