package com.jiashouna.app.ui;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.jiashouna.app.R;
import com.jiashouna.app.ui.widget.DotBackgroundDrawable;
import com.jiashouna.app.utils.ThemeManager;

/** 所有 Activity 的基类：在视图 inflate 之前应用用户选择的主题。 */
public abstract class BaseActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        ThemeManager.apply(this);
        super.onCreate(savedInstanceState);
    }

    /**
     * 给根布局叠加一层点阵背景（对应原型 .app 的 radial-gradient 点阵）。
     * 纯色底 + 点阵，不拦截点击。二级页在 setContentView 之后调用。
     */
    protected void applyDotBackground() {
        View root = findViewById(android.R.id.content);
        if (root == null) return;
        // content FrameLayout 本身通常透明，取 uiBg 作为底色
        int bg = ThemeManager.color(this, R.attr.uiBg, 0xFFF6F4EF);
        int dot = ThemeManager.color(this, R.attr.uiPrimaryDot, 0x0D2F6B5F);
        DotBackgroundDrawable d = new DotBackgroundDrawable(bg, dot, getResources().getDisplayMetrics().density);
        root.setBackground(d);
    }
}
