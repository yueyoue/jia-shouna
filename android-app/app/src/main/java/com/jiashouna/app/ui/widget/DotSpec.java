package com.jiashouna.app.ui.widget;

/**
 * 点阵背景的唯一定义源，对应原型 shared.css 的：
 *   background-size: 24px 24px;
 *   radial-gradient(circle at 1px 1px, var(--deco-dot) 1px, transparent 1.6px)
 * 首页 DecorView 与二级页 DotBackgroundDrawable 都引用此处，避免尺寸各自漂移。
 */
public final class DotSpec {
    /** 网格步长（dp） */
    public static final float STEP_DP = 24f;
    /** 圆点半径（dp） */
    public static final float RADIUS_DP = 1f;
    /** 抗锯齿 fade 终点（dp），对应 CSS 的 1.6px */
    public static final float FADE_DP = 1.6f;

    private DotSpec() {}
}
