package com.jiashouna.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jiashouna.app.App;
import com.jiashouna.app.R;
import com.jiashouna.app.api.ApiClient;
import java.util.HashMap;

public class SpaceDetailActivity extends BaseActivity {
    private int spaceId;
    private int houseId;
    private String spaceName;

    private TextView tvTitle;
    private LinearLayout layoutBreadcrumb;
    private LinearLayout layoutContainerTabs;
    private LinearLayout layoutItems;
    private TextView tvItemsTitle;
    private LinearLayout layoutLoading;
    private LinearLayout layoutEmpty;

    private TextView tvSpaceIcon, tvSpaceName, tvSpaceDesc, tvItemCount, tvExpiringCount;

    private JsonArray currentChildren = new JsonArray();
    private int selectedContainerId = 0; // 0=显示全部
    private JsonObject currentSpaceData = null; // 保存当前空间数据，用于编辑

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_space_detail);
        applyDotBackground(); // 原型点阵背景

        spaceId = getIntent().getIntExtra("space_id", 0);
        spaceName = getIntent().getStringExtra("space_name");
        houseId = getIntent().getIntExtra("house_id", 0);
        if (houseId <= 0) {
            houseId = App.getInstance().getCurrentHouseId();
        }

        tvTitle = findViewById(R.id.tv_title);
        // 隐藏标题，只保留返回按钮
        if (tvTitle != null) tvTitle.setVisibility(View.GONE);
        layoutBreadcrumb = findViewById(R.id.layout_breadcrumb);
        tvSpaceIcon = findViewById(R.id.tv_space_icon);
        tvSpaceName = findViewById(R.id.tv_space_name);
        tvSpaceDesc = findViewById(R.id.tv_space_desc);
        tvItemCount = findViewById(R.id.tv_item_count);
        tvExpiringCount = findViewById(R.id.tv_expiring_count);
        layoutContainerTabs = findViewById(R.id.layout_subspaces);
        layoutItems = findViewById(R.id.layout_items);
        tvItemsTitle = findViewById(R.id.tv_items_title);
        layoutLoading = findViewById(R.id.layout_loading);
        layoutEmpty = findViewById(R.id.layout_empty);

        // 标题已隐藏，不再设置标题文本
        // if (spaceName != null) tvTitle.setText(spaceName);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_add).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddItemActivity.class);
            intent.putExtra("space_id", spaceId);
            intent.putExtra("house_id", houseId);
            startActivity(intent);
        });

        // 编辑空间按钮
        View btnEditSpace = findViewById(R.id.btn_edit_space);
        if (btnEditSpace != null) {
            btnEditSpace.setOnClickListener(v -> {
                Intent intent = new Intent(this, AddSpaceActivity.class);
                intent.putExtra("edit_space_id", spaceId);
                intent.putExtra("house_id", houseId);
                intent.putExtra("space_name", spaceName);
                // 传递父空间信息
                if (currentSpaceData != null) {
                    int parentId = currentSpaceData.has("parent_id") ? currentSpaceData.get("parent_id").getAsInt() : 0;
                    String parentName = currentSpaceData.has("parent_name") && !currentSpaceData.get("parent_name").isJsonNull()
                        ? currentSpaceData.get("parent_name").getAsString() : "";
                    if (parentId > 0) {
                        intent.putExtra("parent_id", parentId);
                        intent.putExtra("parent_space_name", parentName);
                    }
                }
                startActivity(intent);
            });
        }

        // 二维码按钮
        View btnQrCode = findViewById(R.id.btn_qr_code);
        if (btnQrCode != null) {
            btnQrCode.setOnClickListener(v -> {
                Intent intent = new Intent(this, SpaceQrActivity.class);
                intent.putExtra("space_id", spaceId);
                intent.putExtra("space_name", spaceName);
                startActivity(intent);
            });
        }

        loadSpaceDetail();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 重新加载当前选中容器的物品
        if (selectedContainerId > 0) {
            loadItemsForSpace(selectedContainerId);
        } else if (spaceId > 0) {
            loadItemsForSpace(spaceId);
        }
    }

    private void loadSpaceDetail() {
        HashMap<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(spaceId));

        ApiClient.get("space.php?action=detail", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        JsonObject space = data.has("space") ? data.getAsJsonObject("space") : data;
                        bindSpaceInfo(space);
                    } catch (Exception e) {
                        Toast.makeText(SpaceDetailActivity.this, "数据解析错误", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() ->
                    Toast.makeText(SpaceDetailActivity.this, "加载失败: " + msg, Toast.LENGTH_SHORT).show()
                );
            }
        });
    }

    private void bindSpaceInfo(JsonObject space) {
        currentSpaceData = space; // 保存当前空间数据
        String icon = space.has("icon") && !space.get("icon").isJsonNull()
                ? space.get("icon").getAsString() : "📦";
        String name = space.has("name") ? space.get("name").getAsString() : "";
        String desc = space.has("description") && !space.get("description").isJsonNull()
                ? space.get("description").getAsString() : "";
        int itemCount = space.has("item_count") ? space.get("item_count").getAsInt() : 0;
        int expiringCount = space.has("expiring_count") ? space.get("expiring_count").getAsInt() : 0;

        // 标题已隐藏，不再设置标题文本
        // tvTitle.setText(name);
        tvSpaceIcon.setText(icon);
        tvSpaceName.setText(name);
        tvSpaceDesc.setText(desc.isEmpty() ? "收纳空间" : desc);
        tvItemCount.setText(String.valueOf(itemCount));
        tvExpiringCount.setText(String.valueOf(expiringCount));

        // 面包屑
        buildBreadcrumb(space);

        // 子空间(容器)
        JsonArray children = new JsonArray();
        if (space.has("children") && !space.get("children").isJsonNull()) {
            children = space.getAsJsonArray("children");
        }
        currentChildren = children;
        buildContainerTabs(children);

        // 默认加载当前空间物品
        selectedContainerId = 0;
        loadItemsForSpace(spaceId);
    }

    // ==================== 横向容器标签 ====================

    private void buildContainerTabs(JsonArray children) {
        layoutContainerTabs.removeAllViews();

        if (children.size() == 0) {
            // 没有子空间，隐藏标签栏
            return;
        }

        // 标题行
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12), dp(16), dp(4));

        TextView title = new TextView(this);
        title.setText("📁 容器");
        title.setTextSize(14);
        title.setTextColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk, 0xFF22262B));
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title);

        layoutContainerTabs.addView(header);

        // 横向滚动标签
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setFillViewport(true);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setPadding(dp(16), dp(8), dp(16), dp(8));

        // "全部"标签
        TextView allTab = createTab("全部", "📋", selectedContainerId == 0);
        allTab.setOnClickListener(v -> {
            selectedContainerId = 0;
            buildContainerTabs(currentChildren);
            loadItemsForSpace(spaceId);
        });
        tabRow.addView(allTab);

        // 各容器标签
        for (int i = 0; i < children.size(); i++) {
            JsonObject child = children.get(i).getAsJsonObject();
            int childId = child.has("id") ? child.get("id").getAsInt() : 0;
            String childName = child.has("name") ? child.get("name").getAsString() : "";
            String childIcon = child.has("icon") && !child.get("icon").isJsonNull()
                ? child.get("icon").getAsString() : "📦";

            int finalId = childId;
            TextView tab = createTab(childName, childIcon, selectedContainerId == childId);
            tab.setOnClickListener(v -> {
                selectedContainerId = finalId;
                buildContainerTabs(currentChildren);
                loadItemsForSpace(finalId);
            });
            tabRow.addView(tab);
        }

        hsv.addView(tabRow);
        layoutContainerTabs.addView(hsv);
    }

    private TextView createTab(String name, String icon, boolean selected) {
        TextView tv = new TextView(this);
        tv.setText(icon + " " + name);
        tv.setTextSize(13);
        tv.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(8));
        tv.setLayoutParams(lp);

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(dp(20));
        if (selected) {
            bg.setColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
            tv.setTextColor(Color.WHITE);
            tv.setTypeface(null, Typeface.BOLD);
        } else {
            bg.setColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiSurfaceSoft, 0xFFF1EFE9));
            bg.setStroke(dp(1), com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiLine, 0xFFE8E5DE));
            tv.setTextColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk2, 0xFF66706A));
        }
        tv.setBackground(bg);
        return tv;
    }

    // ==================== 加载物品 ====================

    private void loadItemsForSpace(int targetSpaceId) {
        layoutItems.removeAllViews();
        layoutLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);

        HashMap<String, String> params = new HashMap<>();
        if (houseId > 0) {
            params.put("house_id", String.valueOf(houseId));
        }
        params.put("space_id", String.valueOf(targetSpaceId));

        if (selectedContainerId == 0) {
            params.put("include_children", "1");
        }

        android.util.Log.d("SpaceDetail", "Loading items: houseId=" + houseId + " spaceId=" + targetSpaceId + " includeChildren=" + (selectedContainerId == 0));

        ApiClient.get("goods.php?action=list", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                if (isFinishing()) return;
                android.util.Log.d("SpaceDetail", "Items response: " + (data != null ? data.toString().substring(0, Math.min(300, data.toString().length())) : "null"));
                runOnUiThread(() -> {
                    layoutLoading.setVisibility(View.GONE);
                    try {
                        JsonArray list = new JsonArray();
                        if (data != null && data.has("list") && !data.get("list").isJsonNull()) {
                            list = data.getAsJsonArray("list");
                        }
                        if (list.size() == 0 && selectedContainerId == 0) {
                            // Fallback: try loading by house_id only (without space_id filter)
                            android.util.Log.d("SpaceDetail", "Empty result, trying fallback with house_id only");
                            loadItemsFallback(houseId);
                        } else {
                            buildItemsList(list);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        loadItemsFallback(houseId);
                    }
                });
            }
            @Override public void onError(String msg) {
                if (isFinishing()) return;
                android.util.Log.e("SpaceDetail", "Items error: " + msg);
                runOnUiThread(() -> {
                    layoutLoading.setVisibility(View.GONE);
                    layoutEmpty.setVisibility(View.VISIBLE);
                    tvItemsTitle.setText("📦 物品列表（0）");
                    Toast.makeText(SpaceDetailActivity.this, "物品加载失败: " + msg, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // ==================== 物品列表(HTML样式) ====================

    private void buildItemsList(JsonArray list) {
        layoutItems.removeAllViews();

        if (list.size() == 0) {
            tvItemsTitle.setText("📦 物品列表（0）");
            layoutEmpty.setVisibility(View.VISIBLE);
            return;
        }

        layoutEmpty.setVisibility(View.GONE);
        tvItemsTitle.setText("📦 物品列表（" + list.size() + "）");

        for (int i = 0; i < list.size(); i++) {
            JsonObject item = list.get(i).getAsJsonObject();
            layoutItems.addView(createItemRow(item, i < list.size() - 1));
        }
    }

    private View createItemRow(JsonObject item, boolean showDivider) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));

        // 物品图片
        String coverImage = item.has("cover_image") && !item.get("cover_image").isJsonNull() ? item.get("cover_image").getAsString() : "";
        android.widget.ImageView imgIcon = new android.widget.ImageView(this);
        imgIcon.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        android.graphics.drawable.GradientDrawable iconBg = new android.graphics.drawable.GradientDrawable();
        iconBg.setCornerRadius(dp(10));
        iconBg.setColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiPrimarySoft, 0xFFE7F0EA));
        imgIcon.setBackground(iconBg);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        imgIcon.setLayoutParams(iconLp);
        if (!coverImage.isEmpty()) {
            try {
                com.bumptech.glide.Glide.with(this)
                    .load(coverImage)
                    .placeholder(R.drawable.bg_quick_item)
                    .error(R.drawable.bg_quick_item)
                    .centerCrop()
                    .into(imgIcon);
            } catch (Exception e) {
                imgIcon.setImageResource(R.drawable.bg_quick_item);
            }
        } else {
            imgIcon.setImageResource(R.drawable.bg_quick_item);
        }

        // 信息列
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        infoLp.setMarginStart(dp(12));
        info.setLayoutParams(infoLp);

        TextView name = new TextView(this);
        name.setText(item.has("name") ? item.get("name").getAsString() : "");
        name.setTextSize(14);
        name.setTextColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk, 0xFF22262B));
        name.setTypeface(null, Typeface.BOLD);

        // 元数据行：数量 · 状态
        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        metaLp.topMargin = dp(2);
        metaRow.setLayoutParams(metaLp);

        int qty = 0;
        try {
            if (item.has("quantity") && !item.get("quantity").isJsonNull()) {
                qty = (int) Double.parseDouble(item.get("quantity").getAsString());
            }
        } catch (Exception ignored) {}
        String unit = item.has("unit") && !item.get("unit").isJsonNull()
                ? item.get("unit").getAsString() : "件";

        TextView qtyTv = new TextView(this);
        qtyTv.setText("× " + qty + unit);
        qtyTv.setTextSize(11);
        qtyTv.setTextColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk2, 0xFF66706A));

        TextView sep = new TextView(this);
        sep.setText(" · ");
        sep.setTextSize(11);
        sep.setTextColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk3, 0xFF6E746E));

        TextView statusTv = new TextView(this);
        String statusText = "✓ 在库";
        int statusColor = com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiPrimary, 0xFF2F6B5F);

        // 检查是否临期
        if (item.has("expiry_date") && !item.get("expiry_date").isJsonNull()) {
            String expDate = item.get("expiry_date").getAsString();
            try {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                long expMillis = sdf.parse(expDate).getTime();
                long daysLeft = (expMillis - System.currentTimeMillis()) / (24 * 60 * 60 * 1000);
                if (daysLeft < 0) {
                    statusText = "⚠ 已过期";
                    statusColor = com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiClay, 0xFF9E4A32);
                } else if (daysLeft <= 7) {
                    statusText = "⚠ " + daysLeft + "天后过期";
                    statusColor = com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiAmber, 0xFF8A5A2B);
                } else if (daysLeft <= 30) {
                    statusText = "⏰ " + daysLeft + "天后过期";
                    statusColor = com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiAmber, 0xFF8A5A2B);
                }
            } catch (Exception ignored) {}
        }

        // 检查库存阈值
        if (item.has("stock_threshold") && !item.get("stock_threshold").isJsonNull()) {
            int threshold = (int) Double.parseDouble(item.get("stock_threshold").getAsString());
            if (threshold > 0 && qty <= threshold) {
                statusText = "⚠ 库存不足";
                statusColor = com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiAmber, 0xFF8A5A2B);
            }
        }

        statusTv.setText(statusText);
        statusTv.setTextSize(11);
        statusTv.setTextColor(statusColor);

        metaRow.addView(qtyTv);
        metaRow.addView(sep);
        metaRow.addView(statusTv);

        info.addView(name);
        info.addView(metaRow);

        // 箭头
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(18);
        arrow.setTextColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk3, 0xFF6E746E));

        row.addView(imgIcon);
        row.addView(info);
        row.addView(arrow);

        // 点击打开详情
        int itemId = 0;
        try {
            if (item.has("id") && !item.get("id").isJsonNull()) {
                itemId = item.get("id").getAsInt();
            }
        } catch (Exception ignored) {}
        final int finalItemId = itemId;
        if (finalItemId > 0) {
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> {
                Intent intent = new Intent(this, ItemDetailActivity.class);
                intent.putExtra("goods_id", finalItemId);
                startActivity(intent);
            });
        }

        // 分隔线
        if (showDivider) {
            LinearLayout wrapper = new LinearLayout(this);
            wrapper.setOrientation(LinearLayout.VERTICAL);
            wrapper.addView(row);
            View divider = new View(this);
            divider.setBackgroundColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiSurfaceSoft, 0xFFF1EFE9));
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
            divLp.setMarginStart(dp(76));
            divider.setLayoutParams(divLp);
            wrapper.addView(divider);
            return wrapper;
        }

        return row;
    }

    // ==================== 面包屑 ====================

    private void buildBreadcrumb(JsonObject space) {
        layoutBreadcrumb.removeAllViews();
        JsonArray path = new JsonArray();
        if (space.has("path") && !space.get("path").isJsonNull()) {
            path = space.getAsJsonArray("path");
        }

        if (path.size() == 0) {
            addBreadcrumbItem("🏠 我的家", false);
            addBreadcrumbSep();
            addBreadcrumbItem(space.has("name") ? space.get("name").getAsString() : "", true);
        } else {
            for (int i = 0; i < path.size(); i++) {
                JsonObject p = path.get(i).getAsJsonObject();
                String pName = p.has("name") ? p.get("name").getAsString() : "";
                boolean isLast = (i == path.size() - 1);
                addBreadcrumbItem(i == 0 ? "🏠 " + pName : pName, isLast);
                if (!isLast) addBreadcrumbSep();
            }
        }
    }

    private void addBreadcrumbItem(String text, boolean isBold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTextColor(isBold ? com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk, 0xFF22262B) : com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk2, 0xFF66706A));
        if (isBold) tv.setTypeface(null, Typeface.BOLD);
        layoutBreadcrumb.addView(tv);
    }

    private void addBreadcrumbSep() {
        TextView tv = new TextView(this);
        tv.setText("/");
        tv.setTextSize(12);
        tv.setTextColor(com.jiashouna.app.utils.ThemeManager.color(SpaceDetailActivity.this, R.attr.uiInk3, 0xFF6E746E));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(dp(4));
        lp.setMarginEnd(dp(4));
        tv.setLayoutParams(lp);
        layoutBreadcrumb.addView(tv);
    }

    private void showEmpty() {
        layoutEmpty.setVisibility(View.VISIBLE);
    }

    /**
     * Fallback: 当空间内物品查询为空时，尝试按house_id查询所有物品
     */
    private void loadItemsFallback(int targetHouseId) {
        android.util.Log.d("SpaceDetail", "Fallback: loading all items for house " + targetHouseId);
        HashMap<String, String> params = new HashMap<>();
        params.put("house_id", String.valueOf(targetHouseId > 0 ? targetHouseId : 0));
        params.put("page_size", "200");

        ApiClient.get("goods.php?action=list", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                if (isFinishing()) return;
                android.util.Log.d("SpaceDetail", "Fallback response: " + (data != null ? data.toString().substring(0, Math.min(300, data.toString().length())) : "null"));
                runOnUiThread(() -> {
                    layoutLoading.setVisibility(View.GONE);
                    try {
                        JsonArray list = new JsonArray();
                        if (data != null && data.has("list") && !data.get("list").isJsonNull()) {
                            list = data.getAsJsonArray("list");
                        }
                        android.util.Log.d("SpaceDetail", "Fallback items count: " + list.size());
                        if (list.size() == 0) {
                            tvItemsTitle.setText("📦 物品列表（0）");
                            layoutEmpty.setVisibility(View.VISIBLE);
                        } else {
                            // Filter items for this space
                            JsonArray filtered = new JsonArray();
                            for (int i = 0; i < list.size(); i++) {
                                JsonObject item = list.get(i).getAsJsonObject();
                                int itemSpaceId = item.has("space_id") ? item.get("space_id").getAsInt() : 0;
                                if (itemSpaceId == spaceId) {
                                    filtered.add(item);
                                }
                            }
                            if (filtered.size() > 0) {
                                buildItemsList(filtered);
                            } else {
                                // Show all items if no match for this space
                                buildItemsList(list);
                            }
                        }
                    } catch (Exception e) {
                        layoutEmpty.setVisibility(View.VISIBLE);
                    }
                });
            }
            @Override public void onError(String msg) {
                if (isFinishing()) return;
                runOnUiThread(() -> {
                    layoutLoading.setVisibility(View.GONE);
                    layoutEmpty.setVisibility(View.VISIBLE);
                    tvItemsTitle.setText("📦 物品列表（0）");
                });
            }
        });
    }

    private int dp(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
