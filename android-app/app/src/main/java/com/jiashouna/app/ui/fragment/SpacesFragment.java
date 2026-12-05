package com.jiashouna.app.ui.fragment;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.fragment.app.Fragment;
import com.google.gson.*;
import com.jiashouna.app.App;
import com.jiashouna.app.R;
import com.jiashouna.app.api.ApiClient;
import com.jiashouna.app.ui.AddSpaceActivity;
import com.jiashouna.app.ui.SpaceDetailActivity;
import java.util.*;

public class SpacesFragment extends Fragment {
    private LinearLayout layoutSpaces;
    private LinearLayout emptyView;
    private LinearLayout addSpaceHint;
    private TextView tvSelectedHouse;
    private int selectedHouseId = 0;
    private JsonArray houses = new JsonArray();

    // Track expanded state of rooms
    private HashMap<Integer, Boolean> expandedState = new HashMap<>();

    private void loadExpandedState() {
        if (getActivity() == null) return;
        android.content.SharedPreferences sp = getActivity().getSharedPreferences("space_expand_state", android.content.Context.MODE_PRIVATE);
        java.util.Map<String, ?> all = sp.getAll();
        for (java.util.Map.Entry<String, ?> entry : all.entrySet()) {
            try {
                int id = Integer.parseInt(entry.getKey());
                expandedState.put(id, (Boolean) entry.getValue());
            } catch (Exception ignored) {}
        }
    }

    private void saveExpandedState(int roomId, boolean expanded) {
        expandedState.put(roomId, expanded);
        if (getActivity() == null) return;
        getActivity().getSharedPreferences("space_expand_state", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean(String.valueOf(roomId), expanded).apply();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_spaces, container, false);

        layoutSpaces = v.findViewById(R.id.layout_spaces);
        emptyView = v.findViewById(R.id.empty_view);
        addSpaceHint = v.findViewById(R.id.btn_add_space_hint);
        tvSelectedHouse = v.findViewById(R.id.tv_selected_house);

        loadExpandedState();

        // 新建按钮
        v.findViewById(R.id.btn_add_space).setOnClickListener(x ->
            startActivity(new Intent(getActivity(), AddSpaceActivity.class)));

        // 搜索按钮
        v.findViewById(R.id.btn_search).setOnClickListener(x -> {
            // TODO: search spaces
        });

        loadHouses();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHouses();
    }

    private void loadHouses() {
        int userId = App.getInstance().getUserId();
        if (userId <= 0) {
            showEmpty();
            return;
        }

        HashMap<String, String> params = new HashMap<>();
        params.put("user_id", String.valueOf(userId));
        ApiClient.get("house.php?action=list", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                if (getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    try {
                        if (data.has("list")) {
                            houses = data.getAsJsonArray("list");
                            if (houses.size() > 0) {
                                // 优先使用当前选择的家庭
                                int currentId = App.getInstance().getCurrentHouseId();
                                int targetId = 0;
                                for (int i = 0; i < houses.size(); i++) {
                                    int hid = houses.get(i).getAsJsonObject().get("id").getAsInt();
                                    if (hid == currentId) { targetId = hid; break; }
                                }
                                if (targetId == 0) targetId = houses.get(0).getAsJsonObject().get("id").getAsInt();
                                selectHouse(targetId);
                            } else {
                                showEmpty();
                            }
                        } else {
                            showEmpty();
                        }
                    } catch (Exception e) {
                        showEmpty();
                    }
                });
            }
            @Override public void onError(String msg) {
                if (getActivity() != null) getActivity().runOnUiThread(() -> showEmpty());
            }
        });
    }

    private void selectHouse(int houseId) {
        selectedHouseId = houseId;
        App.getInstance().setCurrentHouseId(houseId);

        // Update house name
        for (int i = 0; i < houses.size(); i++) {
            JsonObject h = houses.get(i).getAsJsonObject();
            if (h.get("id").getAsInt() == houseId) {
                tvSelectedHouse.setText(h.get("name").getAsString());
                break;
            }
        }

        loadSpaces(houseId);
    }

    private void loadSpaces(int houseId) {
        HashMap<String, String> params = new HashMap<>();
        params.put("house_id", String.valueOf(houseId));
        ApiClient.get("space.php?action=tree", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                if (getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    try {
                        JsonArray tree = data.has("tree") ? data.getAsJsonArray("tree") : new JsonArray();
                        renderSpaces(tree);
                    } catch (Exception e) {
                        showEmpty();
                    }
                });
            }
            @Override public void onError(String msg) {
                if (getActivity() != null) getActivity().runOnUiThread(() -> showEmpty());
            }
        });
    }

    private void renderSpaces(JsonArray tree) {
        layoutSpaces.removeAllViews();
        emptyView.setVisibility(View.GONE);

        if (tree.size() == 0) {
            emptyView.setVisibility(View.VISIBLE);
            addSpaceHint.setVisibility(View.GONE);
            return;
        }

        addSpaceHint.setVisibility(View.VISIBLE);

        for (int i = 0; i < tree.size(); i++) {
            JsonObject room = tree.get(i).getAsJsonObject();
            int roomId = room.get("id").getAsInt();

            // Check if this room has children
            boolean hasChildren = room.has("children") && !room.get("children").isJsonNull()
                && room.getAsJsonArray("children").size() > 0;

            // Room card container (white card with border)
            LinearLayout roomCard = new LinearLayout(getActivity());
            roomCard.setOrientation(LinearLayout.VERTICAL);
            roomCard.setBackgroundResource(R.drawable.bg_room_card);
            LinearLayout.LayoutParams roomLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) roomLp.topMargin = dp(12);
            roomCard.setLayoutParams(roomLp);

            // Room header (clickable row)
            LinearLayout roomHeader = createRoomHeader(room, hasChildren);
            roomCard.addView(roomHeader);

            // Sub-items container (initially hidden if expanded state says so)
            LinearLayout subItemsContainer = new LinearLayout(getActivity());
            subItemsContainer.setOrientation(LinearLayout.VERTICAL);
            subItemsContainer.setBackgroundResource(R.drawable.bg_sub_items_container);
            subItemsContainer.setPadding(dp(0), dp(0), dp(0), dp(8));

            boolean isExpanded = expandedState.containsKey(roomId) ? expandedState.get(roomId) : true;
            subItemsContainer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);

            if (hasChildren) {
                JsonArray children = room.getAsJsonArray("children");
                for (int j = 0; j < children.size(); j++) {
                    // Add dashed divider between sub-items
                    if (j > 0) {
                        subItemsContainer.addView(createDashedDivider());
                    }
                    JsonObject child = children.get(j).getAsJsonObject();
                    View childItem = createSubItemRecursive(child, j == children.size() - 1, 0);
                    subItemsContainer.addView(childItem);
                }
            }

            roomCard.addView(subItemsContainer);

            // Toggle expand/collapse on header click
            final int finalRoomId = roomId;
            final LinearLayout finalSubItems = subItemsContainer;
            final TextView[] arrowRef = new TextView[1];
            // Find the arrow in header
            roomHeader.post(() -> {
                for (int k = 0; k < ((LinearLayout) roomHeader).getChildCount(); k++) {
                    View child = ((LinearLayout) roomHeader).getChildAt(k);
                    if (child instanceof TextView) {
                        String text = ((TextView) child).getText().toString();
                        if (text.equals("▼") || text.equals("▶")) {
                            arrowRef[0] = (TextView) child;
                            break;
                        }
                    }
                }
            });

            // Click on room name: navigate to space detail
            roomHeader.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), SpaceDetailActivity.class);
                intent.putExtra("space_id", finalRoomId);
                intent.putExtra("space_name", room.has("name") ? room.get("name").getAsString() : "");
                intent.putExtra("house_id", selectedHouseId);
                startActivity(intent);
            });

            if (hasChildren) {
                // Click on arrow: toggle expand/collapse
                roomHeader.post(() -> {
                    if (arrowRef[0] != null) {
                        arrowRef[0].setOnClickListener(v -> {
                            boolean currentlyExpanded = finalSubItems.getVisibility() == View.VISIBLE;
                            if (currentlyExpanded) {
                                finalSubItems.setVisibility(View.GONE);
                                saveExpandedState(finalRoomId, false);
                                arrowRef[0].setText("▶");
                            } else {
                                finalSubItems.setVisibility(View.VISIBLE);
                                saveExpandedState(finalRoomId, true);
                                arrowRef[0].setText("▼");
                            }
                        });
                    }
                });
            }

            layoutSpaces.addView(roomCard);
        }
    }

    private LinearLayout createRoomHeader(JsonObject room, boolean hasChildren) {
        int id = room.get("id").getAsInt();
        String name = room.has("name") ? room.get("name").getAsString() : "";
        String icon = room.has("icon") && !room.get("icon").isJsonNull() ? room.get("icon").getAsString() : "🏠";
        int itemCount = room.has("item_count") ? room.get("item_count").getAsInt() : 0;
        boolean isExpanded = expandedState.containsKey(id) ? expandedState.get(id) : true;

        LinearLayout header = new LinearLayout(getActivity());
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(16), dp(16), dp(16));
        header.setClickable(true);
        header.setFocusable(true);

        // Add ripple effect
        android.util.TypedValue outValue = new android.util.TypedValue();
        getActivity().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
        header.setBackgroundResource(outValue.resourceId);

        // Icon
        TextView tvIcon = new TextView(getActivity());
        tvIcon.setText(icon);
        tvIcon.setTextSize(24);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        iconLp.gravity = Gravity.CENTER_VERTICAL;
        tvIcon.setLayoutParams(iconLp);
        header.addView(tvIcon);

        // Info
        LinearLayout info = new LinearLayout(getActivity());
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        infoLp.gravity = Gravity.CENTER_VERTICAL;
        infoLp.leftMargin = dp(12);
        info.setLayoutParams(infoLp);

        TextView tvName = new TextView(getActivity());
        tvName.setText(name);
        tvName.setTextSize(18);
        tvName.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk, 0xFF22262B));
        tvName.setTypeface(null, Typeface.BOLD);
        info.addView(tvName);

        TextView tvDesc = new TextView(getActivity());
        tvDesc.setText(itemCount + " 件物品");
        tvDesc.setTextSize(12);
        tvDesc.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
        info.addView(tvDesc);

        header.addView(info);

        // Expand arrow (only if has children)
        if (hasChildren) {
            TextView arrow = new TextView(getActivity());
            arrow.setText(isExpanded ? "▼" : "▶");
            arrow.setTextSize(14);
            arrow.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
            LinearLayout.LayoutParams arrowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            arrowLp.gravity = Gravity.CENTER_VERTICAL;
            arrow.setLayoutParams(arrowLp);
            header.addView(arrow);
        }

        return header;
    }

    /**
     * 递归创建子空间项，支持任意层级嵌套
     */
    private View createSubItemRecursive(JsonObject space, boolean isLast, int depth) {
        int id = space.get("id").getAsInt();
        String name = space.has("name") ? space.get("name").getAsString() : "";
        String icon = space.has("icon") && !space.get("icon").isJsonNull() ? space.get("icon").getAsString() : "📦";
        int itemCount = space.has("item_count") ? space.get("item_count").getAsInt() : 0;
        boolean hasChildren = space.has("children") && !space.get("children").isJsonNull()
            && space.getAsJsonArray("children").size() > 0;

        // 整体容器
        LinearLayout wrapper = new LinearLayout(getActivity());
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 当前行
        LinearLayout row = new LinearLayout(getActivity());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int leftPad = dp(44) + depth * dp(24);
        row.setPadding(leftPad, dp(10), dp(16), dp(10));
        row.setClickable(true);
        row.setFocusable(true);

        android.util.TypedValue outValue = new android.util.TypedValue();
        getActivity().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
        row.setBackgroundResource(outValue.resourceId);

        // 展开/折叠箭头（如果有子级）
        if (hasChildren) {
            TextView arrow = new TextView(getActivity());
            boolean isExpanded = expandedState.containsKey(id) ? expandedState.get(id) : true;
            arrow.setText(isExpanded ? "▼" : "▶");
            arrow.setTextSize(12);
            arrow.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
            arrow.setPadding(0, 0, dp(8), 0);
            row.addView(arrow);

            // 子容器
            LinearLayout childContainer = new LinearLayout(getActivity());
            childContainer.setOrientation(LinearLayout.VERTICAL);
            childContainer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);

            JsonArray children = space.getAsJsonArray("children");
            for (int j = 0; j < children.size(); j++) {
                // Add dashed divider between sub-items
                if (j > 0) {
                    childContainer.addView(createDashedDivider());
                }
                JsonObject child = children.get(j).getAsJsonObject();
                View childItem = createSubItemRecursive(child, j == children.size() - 1, depth + 1);
                childContainer.addView(childItem);
            }

            // 箭头点击切换展开
            final LinearLayout finalChildContainer = childContainer;
            final TextView finalArrow = arrow;
            arrow.setOnClickListener(v -> {
                boolean currentlyExpanded = finalChildContainer.getVisibility() == View.VISIBLE;
                finalChildContainer.setVisibility(currentlyExpanded ? View.GONE : View.VISIBLE);
                finalArrow.setText(currentlyExpanded ? "▶" : "▼");
                saveExpandedState(id, !currentlyExpanded);
            });

            // 行点击跳转详情
            row.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), SpaceDetailActivity.class);
                intent.putExtra("space_id", id);
                intent.putExtra("space_name", name);
                intent.putExtra("house_id", selectedHouseId);
                startActivity(intent);
            });

            // 图标
            TextView tvIcon = new TextView(getActivity());
            tvIcon.setText(icon);
            tvIcon.setTextSize(18);
            row.addView(tvIcon);

            // 信息
            LinearLayout info = new LinearLayout(getActivity());
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            infoLp.leftMargin = dp(10);
            info.setLayoutParams(infoLp);

            TextView tvName = new TextView(getActivity());
            tvName.setText(name);
            tvName.setTextSize(15);
            tvName.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk, 0xFF22262B));
            info.addView(tvName);

            TextView tvCount = new TextView(getActivity());
            tvCount.setText(itemCount + " 件");
            tvCount.setTextSize(11);
            tvCount.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
            info.addView(tvCount);

            row.addView(info);

            // 更多按钮
            TextView moreBtn = new TextView(getActivity());
            moreBtn.setText("⋮");
            moreBtn.setTextSize(16);
            moreBtn.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
            moreBtn.setGravity(Gravity.CENTER);
            moreBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
            moreBtn.setOnClickListener(v -> showSpaceContextMenu(v, id, name));
            row.addView(moreBtn);

            wrapper.addView(row);
            wrapper.addView(childContainer);
        } else {
            // 无子级 - 普通行
            // 图标
            TextView tvIcon = new TextView(getActivity());
            tvIcon.setText(icon);
            tvIcon.setTextSize(18);
            row.addView(tvIcon);

            // 信息
            LinearLayout info = new LinearLayout(getActivity());
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            infoLp.leftMargin = dp(10);
            info.setLayoutParams(infoLp);

            TextView tvName = new TextView(getActivity());
            tvName.setText(name);
            tvName.setTextSize(15);
            tvName.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk, 0xFF22262B));
            info.addView(tvName);

            TextView tvCount = new TextView(getActivity());
            tvCount.setText(itemCount + " 件");
            tvCount.setTextSize(11);
            tvCount.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
            info.addView(tvCount);

            row.addView(info);

            // 更多按钮
            TextView moreBtn = new TextView(getActivity());
            moreBtn.setText("⋮");
            moreBtn.setTextSize(16);
            moreBtn.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
            moreBtn.setGravity(Gravity.CENTER);
            moreBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
            moreBtn.setOnClickListener(v -> showSpaceContextMenu(v, id, name));
            row.addView(moreBtn);

            // 点击跳转
            row.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), SpaceDetailActivity.class);
                intent.putExtra("space_id", id);
                intent.putExtra("space_name", name);
                intent.putExtra("house_id", selectedHouseId);
                startActivity(intent);
            });

            wrapper.addView(row);
        }

        return wrapper;
    }

    private View createSubItem(JsonObject space, boolean isLast) {
        int id = space.get("id").getAsInt();
        String name = space.has("name") ? space.get("name").getAsString() : "";
        String icon = space.has("icon") && !space.get("icon").isJsonNull() ? space.get("icon").getAsString() : "📦";
        int itemCount = space.has("item_count") ? space.get("item_count").getAsInt() : 0;

        // Outer container with tree line effect
        FrameLayout treeContainer = new FrameLayout(getActivity());
        LinearLayout.LayoutParams treeLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        treeContainer.setLayoutParams(treeLp);

        // Vertical tree line
        View verticalLine = new View(getActivity());
        verticalLine.setBackgroundColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiLine, 0xFFE8E5DE));
        FrameLayout.LayoutParams vertLp = new FrameLayout.LayoutParams(dp(2), FrameLayout.LayoutParams.MATCH_PARENT);
        vertLp.leftMargin = dp(23);
        // For last item, don't extend to bottom
        if (isLast) {
            // Use a shorter line
            FrameLayout.LayoutParams shortLineLp = new FrameLayout.LayoutParams(dp(2), dp(24));
            shortLineLp.leftMargin = dp(23);
            shortLineLp.topMargin = dp(0);
            verticalLine.setLayoutParams(shortLineLp);
        } else {
            verticalLine.setLayoutParams(vertLp);
        }
        treeContainer.addView(verticalLine);

        // Horizontal tree line
        View horizontalLine = new View(getActivity());
        horizontalLine.setBackgroundColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiLine, 0xFFE8E5DE));
        FrameLayout.LayoutParams horizLp = new FrameLayout.LayoutParams(dp(14), dp(2));
        horizLp.leftMargin = dp(23);
        horizLp.topMargin = dp(23);
        horizontalLine.setLayoutParams(horizLp);
        treeContainer.addView(horizontalLine);

        // Content row
        LinearLayout row = new LinearLayout(getActivity());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(44), dp(12), dp(16), dp(12));
        row.setClickable(true);
        row.setFocusable(true);

        android.util.TypedValue outValue = new android.util.TypedValue();
        getActivity().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
        row.setBackgroundResource(outValue.resourceId);

        // Container icon
        TextView tvIcon = new TextView(getActivity());
        tvIcon.setText(icon);
        tvIcon.setTextSize(20);
        row.addView(tvIcon);

        // Info
        LinearLayout info = new LinearLayout(getActivity());
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        infoLp.leftMargin = dp(12);
        info.setLayoutParams(infoLp);

        TextView tvName = new TextView(getActivity());
        tvName.setText(name);
        tvName.setTextSize(16);
        tvName.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk, 0xFF22262B));
        info.addView(tvName);

        TextView tvCount = new TextView(getActivity());
        tvCount.setText(itemCount + " 件");
        tvCount.setTextSize(12);
        tvCount.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
        info.addView(tvCount);

        row.addView(info);

        // More menu button
        TextView moreBtn = new TextView(getActivity());
        moreBtn.setText("⋮");
        moreBtn.setTextSize(18);
        moreBtn.setTextColor(com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiInk2, 0xFF66706A));
        moreBtn.setGravity(Gravity.CENTER);
        moreBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        moreBtn.setOnClickListener(v -> showSpaceContextMenu(v, id, name));
        row.addView(moreBtn);

        treeContainer.addView(row);

        // Click to navigate
        row.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), SpaceDetailActivity.class);
            intent.putExtra("space_id", id);
            intent.putExtra("space_name", name);
            intent.putExtra("house_id", selectedHouseId);
            startActivity(intent);
        });

        return treeContainer;
    }

    private void showSpaceContextMenu(View anchor, int spaceId, String spaceName) {
        PopupMenu popup = new PopupMenu(getActivity(), anchor);
        popup.getMenu().add(0, 1, 0, "查看详情");
        popup.getMenu().add(0, 2, 0, "删除");
        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    Intent intent = new Intent(getActivity(), SpaceDetailActivity.class);
                    intent.putExtra("space_id", spaceId);
                    intent.putExtra("space_name", spaceName);
                    intent.putExtra("house_id", selectedHouseId);
                    startActivity(intent);
                    return true;
                case 2:
                    confirmDeleteSpace(spaceId, spaceName);
                    return true;
            }
            return false;
        });
        popup.show();
    }

    private void confirmDeleteSpace(int spaceId, String spaceName) {
        new android.app.AlertDialog.Builder(getActivity())
            .setTitle("删除空间")
            .setMessage("确定要删除「" + spaceName + "」吗？\n该空间下的所有子空间和物品将被移除。")
            .setPositiveButton("删除", (d, w) -> deleteSpace(spaceId))
            .setNegativeButton("取消", null)
            .show();
    }

    private void deleteSpace(int spaceId) {
        JsonObject body = new JsonObject();
        body.addProperty("id", spaceId);
        ApiClient.post("space.php?action=delete", body, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                if (getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "已删除", Toast.LENGTH_SHORT).show();
                    loadSpaces(selectedHouseId);
                });
            }
            @Override public void onError(String msg) {
                if (getActivity() != null) getActivity().runOnUiThread(() ->
                    Toast.makeText(getContext(), "删除失败: " + msg, Toast.LENGTH_SHORT).show()
                );
            }
        });
    }

    private void showEmpty() {
        emptyView.setVisibility(View.VISIBLE);
        layoutSpaces.removeAllViews();
        addSpaceHint.setVisibility(View.GONE);
    }

    /**
     * 创建虚线分隔线
     */
    private View createDashedDivider() {
        android.graphics.drawable.GradientDrawable dash = new android.graphics.drawable.GradientDrawable();
        dash.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        dash.setStroke(dp(1), com.jiashouna.app.utils.ThemeManager.color(requireActivity(), R.attr.uiLine, 0xFFE8E5DE), dp(6), dp(4));
        dash.setColor(Color.TRANSPARENT);

        View divider = new View(getActivity());
        divider.setBackground(dash);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        lp.leftMargin = dp(44);
        lp.rightMargin = dp(16);
        divider.setLayoutParams(lp);
        return divider;
    }

    private int dp(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
