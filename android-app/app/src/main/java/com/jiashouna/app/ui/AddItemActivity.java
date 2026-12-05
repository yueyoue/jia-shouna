package com.jiashouna.app.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jiashouna.app.App;
import com.jiashouna.app.R;
import com.jiashouna.app.api.ApiClient;
import com.jiashouna.app.db.LocalDb;
import com.jiashouna.app.model.Goods;
import com.jiashouna.app.utils.NetworkUtils;
import com.jiashouna.app.ui.BarcodeScanActivity;

import java.io.*;
import java.util.*;

public class AddItemActivity extends BaseActivity {
    private EditText etName, etBarcode, etBrand, etSpec, etManufacturer, etQuantity, etExpiryDays, etPrice, etNote, etThreshold;
    private Spinner etUnit;
    private EditText etPurchaseDate;
    private TextView tvExpiryDateAuto;
    private Spinner spExpiryUnit, spCategory, spExpiryReminder, spSeason;
    private View btnCreateOutfit;
    private LinearLayout layoutRecommend;
    private String selectedPurchaseDate = "";
    private View spacePicker;
    private TextView tvSpaceName, tvSpacePath, tvScanHint;
    private Switch swPrivate;
    private TextView btnSave, btnSaveContinue;
    private TextView btnStartScan, btnAddPhoto, btnAddTag, btnAlbum;
    private LinearLayout scanContainer, llPhotos, llTags;
    private TextView tabScan, tabPhoto, tabManual, tabAi;

    // 分类相关容器
    private LinearLayout layoutFieldsFood, layoutFieldsClothing, layoutFieldsDigital, layoutFieldsCosmetics;
    private View layoutShoeSize, layoutSizeOnly;

    // 分类扩展字段
    private EditText etSize, etColor, etMaterial, etShoeSize;
    private EditText etModel, etSerialNumber, etWarranty;
    private EditText etEffect, etSkinType;
    private int selectedSpaceId = 0;
    private LocalDb localDb;
    private JsonArray spaceList = new JsonArray();
    private JsonArray tagList = new JsonArray();
    private List<Integer> selectedTagIds = new ArrayList<>();
    private List<String> selectedTagNames = new ArrayList<>();
    private List<Bitmap> photos = new ArrayList<>();
    private List<String> existingImagePaths = new ArrayList<>(); // 已上传的图片路径

    private static final int REQUEST_BARCODE = 100;
    private static final int REQUEST_PHOTO = 101;
    private static final int REQUEST_GALLERY = 102;
    private static final int REQUEST_CAMERA_PERMISSION = 103;
    private static final int REQUEST_AI_PHOTO = 104;

    private boolean isEditMode = false;
    private int editGoodsId = 0;
    private int pendingOutfitId = 0; // 待关联的套装ID
    private String lastAiImagePath = ""; // AI识别上传的服务器图片路径，用于取消时清理

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_item);
        applyDotBackground(); // 原型点阵背景

        localDb = new LocalDb(this);

        // 检查编辑模式
        isEditMode = getIntent().getBooleanExtra("edit_mode", false);
        editGoodsId = getIntent().getIntExtra("goods_id", 0);

        String mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "scan";

        etName = findViewById(R.id.et_name);
        etBarcode = findViewById(R.id.et_barcode);
        etBrand = findViewById(R.id.et_brand);
        etSpec = findViewById(R.id.et_spec);
        etManufacturer = findViewById(R.id.et_manufacturer);
        etQuantity = findViewById(R.id.et_quantity);
        etUnit = findViewById(R.id.et_unit);

        // 问题10: 单位Spinner
        String[] unitOptions = {"个", "盒", "瓶", "包", "袋", "罐", "箱", "件", "套"};
        android.widget.ArrayAdapter<String> unitAdapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_spinner_item, unitOptions);
        unitAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        etUnit.setAdapter(unitAdapter);
        etExpiryDays = findViewById(R.id.et_expiry_days);
        etPrice = findViewById(R.id.et_price);
        etThreshold = findViewById(R.id.et_threshold);
        etPurchaseDate = findViewById(R.id.et_purchase_date);
        etNote = findViewById(R.id.et_note);
        spExpiryUnit = findViewById(R.id.sp_expiry_unit);
        spacePicker = findViewById(R.id.space_picker);
        tvSpaceName = findViewById(R.id.tv_space_name);
        tvSpacePath = findViewById(R.id.tv_space_path);
        swPrivate = findViewById(R.id.sw_private);
        btnSave = findViewById(R.id.btn_save);
        btnSaveContinue = findViewById(R.id.btn_save_continue);
        tvExpiryDateAuto = findViewById(R.id.tv_expiry_date_auto);
        scanContainer = findViewById(R.id.scan_container);
        tabScan = findViewById(R.id.tab_scan);
        tabPhoto = findViewById(R.id.tab_photo);
        tabManual = findViewById(R.id.tab_manual);
        tabAi = findViewById(R.id.tab_ai);
        tvScanHint = findViewById(R.id.tv_scan_hint);
        btnStartScan = findViewById(R.id.btn_start_scan);
        btnAddPhoto = findViewById(R.id.btn_add_photo);
        btnAlbum = findViewById(R.id.btn_album);
        btnAddTag = findViewById(R.id.btn_add_tag);
        llPhotos = findViewById(R.id.ll_photos);
        llTags = findViewById(R.id.ll_tags);

        // 分类相关容器和字段
        layoutFieldsFood = findViewById(R.id.layout_fields_food);
        layoutFieldsClothing = findViewById(R.id.layout_fields_clothing);
        layoutFieldsDigital = findViewById(R.id.layout_fields_digital);
        layoutFieldsCosmetics = findViewById(R.id.layout_fields_cosmetics);
        layoutShoeSize = findViewById(R.id.layout_shoe_size);
        layoutSizeOnly = findViewById(R.id.layout_size_only);
        etSize = findViewById(R.id.et_size);
        etColor = findViewById(R.id.et_color);
        etMaterial = findViewById(R.id.et_material);
        etShoeSize = findViewById(R.id.et_shoe_size);
        etModel = findViewById(R.id.et_model);
        etSerialNumber = findViewById(R.id.et_serial_number);
        etWarranty = findViewById(R.id.et_warranty);
        etEffect = findViewById(R.id.et_effect);
        etSkinType = findViewById(R.id.et_skin_type);

        // 初始化分类 Spinner
        spCategory = findViewById(R.id.sp_category);
        String[] categoryOptions = {"食品", "药品", "日用品", "数码", "化妆品", "服装", "鞋帽", "图书", "其他"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categoryOptions);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(categoryAdapter);
        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateCategoryFields(position);
                // 药品分类时，根据名称自动识别药品类型并写入备注
                if (position == 1) {
                    String name = etName.getText().toString().trim();
                    if (!name.isEmpty()) {
                        String medicineType = identifyItemFunction(name, "药品");
                        if (!medicineType.isEmpty() && !medicineType.equals("药品")) {
                            String currentNote = etNote.getText().toString().trim();
                            if (currentNote.isEmpty() || currentNote.equals("药品")) {
                                etNote.setText(medicineType);
                            }
                        }
                    }
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // 初始化过期提醒 Spinner
        spExpiryReminder = findViewById(R.id.sp_expiry_reminder);

        // 服装季节 Spinner
        spSeason = findViewById(R.id.sp_season);
        if (spSeason != null) {
            String[] seasonOptions = {"不指定", "春", "夏", "秋", "冬", "四季", "春秋"};
            ArrayAdapter<String> seasonAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, seasonOptions);
            seasonAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spSeason.setAdapter(seasonAdapter);
        }

        // 加入套装按钮 - 弹出选择对话框
        btnCreateOutfit = findViewById(R.id.btn_create_outfit);
        if (btnCreateOutfit != null) {
            btnCreateOutfit.setOnClickListener(v -> showOutfitDialog());
        }
        if (spExpiryReminder != null) {
            String[] reminderOptions = {"不提醒", "过期前3天", "过期前7天", "过期前14天", "过期前30天"};
            ArrayAdapter<String> reminderAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, reminderOptions);
            reminderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spExpiryReminder.setAdapter(reminderAdapter);
        }

        // 选项卡
        tabScan.setOnClickListener(v -> switchTab("scan"));
        tabPhoto.setOnClickListener(v -> switchTab("photo"));
        tabManual.setOnClickListener(v -> switchTab("manual"));
        tabAi.setOnClickListener(v -> switchTab("ai"));

        btnStartScan.setOnClickListener(v -> startBarcodeScan());

        // 相册按钮
        btnAlbum.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, "选择照片"), REQUEST_GALLERY);
        });

        // 返回按钮
        View tvBack = findViewById(R.id.tv_back);
        if (tvBack != null) {
            tvBack.setOnClickListener(v -> finish());
        }

        switchTab(mode);

        // 空间选择
        spacePicker.setOnClickListener(v -> showSpacePickerDialog());

        // 推荐存放位置
        layoutRecommend = findViewById(R.id.layout_recommend);

        // 物品名称变化时触发推荐
        etName.addTextChangedListener(new android.text.TextWatcher() {
            private java.util.Timer timer;
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                if (timer != null) timer.cancel();
                timer = new java.util.Timer();
                timer.schedule(new java.util.TimerTask() {
                    @Override public void run() {
                        loadRecommendations();
                        // 药品分类时，名称变化自动识别药品类型
                        runOnUiThread(() -> {
                            if (spCategory != null && spCategory.getSelectedItemPosition() == 1) {
                                String name = etName.getText().toString().trim();
                                if (!name.isEmpty()) {
                                    String medicineType = identifyItemFunction(name, "药品");
                                    if (!medicineType.isEmpty() && !medicineType.equals("药品")) {
                                        String currentNote = etNote.getText().toString().trim();
                                        if (currentNote.isEmpty() || currentNote.equals("药品")) {
                                            etNote.setText(medicineType);
                                        }
                                    }
                                }
                            }
                        });
                    }
                }, 800);
            }
        });

        // 添加照片 - 问题7: 直接调用相机
        btnAddPhoto.setOnClickListener(v -> startPhotoCapture());

        // 添加标签
        btnAddTag.setOnClickListener(v -> showTagDialog());

        // 规格变化时自动判断单位
        if (etSpec != null) {
            etSpec.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(android.text.Editable s) {
                    autoDetectUnit();
                }
            });
        }

        // 保存返回
        btnSave.setOnClickListener(v -> saveItem(false));

        // 保存继续
        btnSaveContinue.setOnClickListener(v -> saveItem(true));

        // 购买日期 - 年月日快速选择
        etPurchaseDate.setOnClickListener(v -> showDatePicker());

        // 保质期单位选择器
        if (spExpiryUnit != null) {
            String[] units = {"天", "月", "年"};
            android.widget.ArrayAdapter<String> expiryUnitAdapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_spinner_item, units);
            expiryUnitAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spExpiryUnit.setAdapter(expiryUnitAdapter);
            spExpiryUnit.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) { calcExpiryDate(); }
                @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
        }

        // 保质期天数变化时自动计算过期日期
        etExpiryDays.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) { calcExpiryDate(); }
        });

        loadSpaces();
        loadTags();

        // 问题5: 编辑模式加载数据
        if (isEditMode && editGoodsId > 0) {
            loadItemForEdit(editGoodsId);
        }

        // 恢复上次选择的空间
        int lastSpaceId = getSharedPreferences("add_item_prefs", MODE_PRIVATE).getInt("last_space_id", 0);
        String lastSpaceName = getSharedPreferences("add_item_prefs", MODE_PRIVATE).getString("last_space_name", "");
        String lastSpacePath = getSharedPreferences("add_item_prefs", MODE_PRIVATE).getString("last_space_path", "");
        if (lastSpaceId > 0 && !lastSpaceName.isEmpty()) {
            selectedSpaceId = lastSpaceId;
            tvSpaceName.setText(lastSpaceName);
            tvSpacePath.setText(lastSpacePath);
        }
    }

    private void switchTab(String mode) {
        tabScan.setBackgroundResource(R.drawable.bg_tab_inactive_glass);
        tabPhoto.setBackgroundResource(R.drawable.bg_tab_inactive_glass);
        tabManual.setBackgroundResource(R.drawable.bg_tab_inactive_glass);
        tabAi.setBackgroundResource(R.drawable.bg_tab_inactive_glass);
        tabScan.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
        tabPhoto.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
        tabManual.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
        tabAi.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
        tabScan.setTypeface(null, android.graphics.Typeface.NORMAL);
        tabPhoto.setTypeface(null, android.graphics.Typeface.NORMAL);
        tabManual.setTypeface(null, android.graphics.Typeface.NORMAL);
        tabAi.setTypeface(null, android.graphics.Typeface.NORMAL);

        switch (mode) {
            case "scan":
                tabScan.setBackgroundResource(R.drawable.bg_tab_active_filled);
                tabScan.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurface, 0xFFFFFFFF));
                tabScan.setTypeface(null, android.graphics.Typeface.BOLD);
                scanContainer.setVisibility(View.VISIBLE);
                tvScanHint.setText("点击下方按钮开始扫码识别条形码");
                btnStartScan.setText("📷 开始扫码");
                btnStartScan.setOnClickListener(v -> startBarcodeScan());
                break;
            case "photo":
                tabPhoto.setBackgroundResource(R.drawable.bg_tab_active_filled);
                tabPhoto.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurface, 0xFFFFFFFF));
                tabPhoto.setTypeface(null, android.graphics.Typeface.BOLD);
                scanContainer.setVisibility(View.VISIBLE);
                tvScanHint.setText("拍照识别物品,自动填充信息");
                btnStartScan.setText("📸 拍照识别");
                btnStartScan.setOnClickListener(v -> startPhotoCapture());
                break;
            case "manual":
                tabManual.setBackgroundResource(R.drawable.bg_tab_active_filled);
                tabManual.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurface, 0xFFFFFFFF));
                tabManual.setTypeface(null, android.graphics.Typeface.BOLD);
                scanContainer.setVisibility(View.GONE);
                break;
            case "ai":
                tabAi.setBackgroundResource(R.drawable.bg_tab_active_filled);
                tabAi.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurface, 0xFFFFFFFF));
                tabAi.setTypeface(null, android.graphics.Typeface.BOLD);
                scanContainer.setVisibility(View.VISIBLE);
                tvScanHint.setText("AI 智能识别:拍照自动提取物品信息");
                btnStartScan.setText("AI 智能识别");
                btnStartScan.setOnClickListener(v -> startAiRecognize());
                break;
        }
    }

    /**
     * 根据分类选择更新字段显示/隐藏
     */
    private void updateCategoryFields(int categoryPosition) {
        // 先全部隐藏
        if (layoutFieldsFood != null) layoutFieldsFood.setVisibility(View.GONE);
        if (layoutFieldsClothing != null) layoutFieldsClothing.setVisibility(View.GONE);
        if (layoutFieldsDigital != null) layoutFieldsDigital.setVisibility(View.GONE);
        if (layoutFieldsCosmetics != null) layoutFieldsCosmetics.setVisibility(View.GONE);
        if (layoutShoeSize != null) layoutShoeSize.setVisibility(View.GONE);
        if (layoutSizeOnly != null) layoutSizeOnly.setVisibility(View.GONE);

        // 更新容器标题
        TextView tvClothingHeader = findViewById(R.id.tv_clothing_header);

        // 分类选项: 0=食品, 1=药品, 2=日用品, 3=数码, 4=化妆品, 5=服装, 6=鞋帽, 7=其他
        switch (categoryPosition) {
            case 0: // 食品
            case 1: // 药品
                if (layoutFieldsFood != null) layoutFieldsFood.setVisibility(View.VISIBLE);
                break;
            case 2: // 日用品
                if (layoutFieldsClothing != null) {
                    layoutFieldsClothing.setVisibility(View.VISIBLE);
                    if (tvClothingHeader != null) tvClothingHeader.setText("📦 日用品信息");
                }
                // 日用品不显示尺码和鞋码
                if (layoutSizeOnly != null) layoutSizeOnly.setVisibility(View.GONE);
                if (layoutShoeSize != null) layoutShoeSize.setVisibility(View.GONE);
                break;
            case 3: // 数码
                if (layoutFieldsDigital != null) layoutFieldsDigital.setVisibility(View.VISIBLE);
                break;
            case 4: // 化妆品
                if (layoutFieldsCosmetics != null) layoutFieldsCosmetics.setVisibility(View.VISIBLE);
                break;
            case 5: // 服装
                if (layoutFieldsClothing != null) {
                    layoutFieldsClothing.setVisibility(View.VISIBLE);
                    if (tvClothingHeader != null) tvClothingHeader.setText("👔 服装信息");
                }
                if (layoutSizeOnly != null) layoutSizeOnly.setVisibility(View.VISIBLE);
                if (layoutShoeSize != null) layoutShoeSize.setVisibility(View.GONE);
                if (btnCreateOutfit != null) btnCreateOutfit.setVisibility(View.VISIBLE);
                break;
            case 6: // 鞋帽
                if (layoutFieldsClothing != null) {
                    layoutFieldsClothing.setVisibility(View.VISIBLE);
                    if (tvClothingHeader != null) tvClothingHeader.setText("👟 鞋帽信息");
                }
                if (layoutSizeOnly != null) layoutSizeOnly.setVisibility(View.VISIBLE);
                if (layoutShoeSize != null) layoutShoeSize.setVisibility(View.VISIBLE);
                if (btnCreateOutfit != null) btnCreateOutfit.setVisibility(View.VISIBLE);
                break;
            case 7: // 其他
                if (layoutFieldsClothing != null) {
                    layoutFieldsClothing.setVisibility(View.VISIBLE);
                    if (tvClothingHeader != null) tvClothingHeader.setText("📦 其他信息");
                }
                // 其他不显示尺码和鞋码
                if (layoutSizeOnly != null) layoutSizeOnly.setVisibility(View.GONE);
                if (layoutShoeSize != null) layoutShoeSize.setVisibility(View.GONE);
                if (btnCreateOutfit != null) btnCreateOutfit.setVisibility(View.GONE);
                break;
        }
    }

    /**
     * 将分类名称映射到 Spinner 位置
     */
    private int getCategoryPosition(String category) {
        if (category == null || category.isEmpty()) return -1;
        switch (category) {
            case "食品": return 0;
            case "药品": return 1;
            case "日用品": return 2;
            case "数码": return 3;
            case "化妆品": return 4;
            case "服装": return 5;
            case "鞋帽": return 6;
            case "其他": return 7;
            default:
                // 尝试模糊匹配
                if (category.contains("食") || category.contains("饮") || category.contains("奶") || category.contains("粮")) return 0;
                if (category.contains("药") || category.contains("医")) return 1;
                if (category.contains("日用") || category.contains("清洁") || category.contains("洗")) return 2;
                if (category.contains("数码") || category.contains("电子") || category.contains("手机") || category.contains("电脑")) return 3;
                if (category.contains("化妆") || category.contains("护肤") || category.contains("美容")) return 4;
                if (category.contains("服装") || category.contains("衣") || category.contains("裤")) return 5;
                if (category.contains("鞋") || category.contains("帽")) return 6;
                return 7; // 默认"其他"
        }
    }

    /**
     * 将API返回的分类映射到Spinner选项
     */
    private String mapCategoryToSpinner(String apiCategory) {
        if (apiCategory == null) return "其他";
        String cat = apiCategory.toLowerCase();
        if (cat.contains("食") || cat.contains("饮") || cat.contains("奶") || cat.contains("粮") || cat.contains("food")) return "食品";
        if (cat.contains("药") || cat.contains("医") || cat.contains("medicine")) return "药品";
        if (cat.contains("日用") || cat.contains("清洁") || cat.contains("洗") || cat.contains("daily")) return "日用品";
        if (cat.contains("数码") || cat.contains("电子") || cat.contains("手机") || cat.contains("tech")) return "数码";
        if (cat.contains("化妆") || cat.contains("护肤") || cat.contains("美容") || cat.contains("cosmetic")) return "化妆品";
        if (cat.contains("服装") || cat.contains("衣") || cat.contains("裤") || cat.contains("cloth")) return "服装";
        if (cat.contains("鞋") || cat.contains("帽") || cat.contains("shoe")) return "鞋帽";
        if (cat.contains("书") || cat.contains("book") || cat.contains("图书") || cat.contains("读")) return "图书";
        return "其他";
    }

    private void startAiRecognize() {
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
            return;
        }
        Intent aiIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            java.io.File storageDir = getExternalCacheDir();
            if (storageDir != null && !storageDir.exists()) storageDir.mkdirs();
            java.io.File photoFile = java.io.File.createTempFile("ai_photo_", ".jpg", storageDir);
            cameraImageUri = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            aiIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);
            aiIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            aiIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}
        startActivityForResult(aiIntent, REQUEST_AI_PHOTO);
    }

    private void callAiRecognize(byte[] imageBytes) {
        Toast.makeText(this, "AI 正在识别...", Toast.LENGTH_SHORT).show();
        android.util.Log.d("AddItem", "callAiRecognize: imageBytes.length=" + imageBytes.length);
        okhttp3.MultipartBody.Builder builder = new okhttp3.MultipartBody.Builder()
            .setType(okhttp3.MultipartBody.FORM)
            .addFormDataPart("image", "photo.jpg",
                okhttp3.RequestBody.create(okhttp3.MediaType.parse("image/jpeg"), imageBytes));
        int houseId = App.getInstance().getCurrentHouseId();
        if (selectedSpaceId > 0) builder.addFormDataPart("space_id", String.valueOf(selectedSpaceId));
        if (houseId > 0) builder.addFormDataPart("house_id", String.valueOf(houseId));
        okhttp3.Request.Builder reqBuilder = new okhttp3.Request.Builder()
            .url(App.BASE_URL + "image-recognize.php?action=recognize")
            .post(builder.build());
        String token = App.getInstance().getToken();
        if (token != null && !token.isEmpty()) reqBuilder.addHeader("Authorization", "Bearer " + token);
        new okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .build()
            .newCall(reqBuilder.build())
            .enqueue(new okhttp3.Callback() {
                @Override public void onFailure(okhttp3.Call call, java.io.IOException e) {
                    runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "AI 识别失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
                @Override public void onResponse(okhttp3.Call call, okhttp3.Response response) throws java.io.IOException {
                    String body = response.body() != null ? response.body().string() : "";
                    android.util.Log.d("AddItem", "AI response code=" + response.code() + " body=" + body.substring(0, Math.min(200, body.length())));
                    runOnUiThread(() -> handleAiResult(body));
                }
            });
    }

    private void handleAiResult(String responseBody) {
        try {
            JsonObject json = com.google.gson.JsonParser.parseString(responseBody).getAsJsonObject();
            int code = json.has("code") && !json.get("code").isJsonNull() ? json.get("code").getAsInt() : -1;
            if (code != 0) {
                String msg = json.has("msg") && !json.get("msg").isJsonNull() ? json.get("msg").getAsString() : "识别失败";
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                return;
            }
            if (!json.has("data") || json.get("data").isJsonNull()) {
                Toast.makeText(this, "识别失败: 返回数据为空", Toast.LENGTH_SHORT).show();
                return;
            }
            JsonObject data = json.getAsJsonObject("data");
            if (data == null) {
                Toast.makeText(this, "识别失败: 返回数据为空", Toast.LENGTH_SHORT).show();
                return;
            }
            // 记录服务器图片路径，用于取消时清理
            lastAiImagePath = safeGetString(data, "image_path");
            // 兼容两种返回格式: image-recognize.php 和 ai/recognize.php
            String tmpName = safeGetString(data, "suggested_name");
            if (tmpName.isEmpty()) tmpName = safeGetString(data, "goods_name");
            final String name = tmpName;
            String tmpBrand = safeGetString(data, "suggested_brand");
            if (tmpBrand.isEmpty()) tmpBrand = safeGetString(data, "brand");
            final String brand = tmpBrand;
            final String barcode = safeGetString(data, "barcode");
            String expireDate = safeGetString(data, "expire_date");
            double confidence = safeGetDouble(data, "confidence");
            if (data.has("suggested_space_id") && !data.get("suggested_space_id").isJsonNull()) {
                try {
                    int sid = data.get("suggested_space_id").getAsInt();
                    if (sid > 0) {
                        selectedSpaceId = sid;
                        String sn = safeGetString(data, "suggested_space_name");
                        tvSpaceName.setText(sn);
                    }
                } catch (Exception ignored) {}
            }
            if (!name.isEmpty()) etName.setText(name);
            if (!barcode.isEmpty()) etBarcode.setText(barcode);
            if (!brand.isEmpty()) etBrand.setText(brand);
            if (!expireDate.isEmpty()) {
                try {
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    java.util.Date expiry = sdf.parse(expireDate);
                    if (expiry != null) {
                        int days = (int) ((expiry.getTime() - System.currentTimeMillis()) / 86400000L);
                        if (days > 0) etExpiryDays.setText(String.valueOf(days));
                    }
                } catch (Exception ignored) {}
            }
            // 问题5: 提取分类(兼容两种格式)
            String category = safeGetString(data, "suggested_category");
            if (category.isEmpty()) category = safeGetString(data, "category");
            final String spec = safeGetString(data, "spec");
            final String storageTip = safeGetString(data, "storage_tip");

            // 根据物品名称识别功能/用途
            final String itemFunction = identifyItemFunction(name, category);
            // 合并存储建议和功能识别
            String combinedNote = "";
            if (!storageTip.isEmpty()) combinedNote += storageTip;
            if (!itemFunction.isEmpty()) {
                if (!combinedNote.isEmpty()) combinedNote += "\n";
                combinedNote += "功能: " + itemFunction;
            }
            final String finalCombinedNote = combinedNote;

            // AI识别颜色和季节
            String aiColor = safeGetString(data, "color");
            String aiSeason = safeGetString(data, "season");
            // 自动填入颜色
            if (!aiColor.isEmpty() && etColor != null) {
                etColor.setText(aiColor);
            }
            // 自动选中季节 Spinner
            if (!aiSeason.isEmpty() && spSeason != null) {
                for (int i = 0; i < spSeason.getCount(); i++) {
                    if (spSeason.getItemAtPosition(i).toString().equals(aiSeason)) {
                        spSeason.setSelection(i);
                        break;
                    }
                }
            }
            String msg = "名称: " + name;
            if (!brand.isEmpty()) msg += "\n品牌: " + brand;
            if (!spec.isEmpty()) msg += "\n规格: " + spec;
            if (!category.isEmpty()) msg += "\n分类: " + category;
            if (!storageTip.isEmpty()) msg += "\n存放建议: " + storageTip;
            msg += "\n置信度: " + String.format(Locale.getDefault(), "%.0f%%", confidence * 100);

            // 计算分类Spinner位置
            final int categoryPos = getCategoryPosition(category);

            // 构建可选择性填入的对话框
            LinearLayout dialogLayout = new LinearLayout(this);
            dialogLayout.setOrientation(LinearLayout.VERTICAL);
            dialogLayout.setPadding(dp(24), dp(16), dp(24), dp(8));

            // 识别结果概览
            TextView tvSummary = new TextView(this);
            tvSummary.setText("识别置信度: " + String.format(Locale.getDefault(), "%.0f%%", confidence * 100));
            tvSummary.setTextSize(13);
            tvSummary.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
            tvSummary.setPadding(0, 0, 0, dp(12));
            dialogLayout.addView(tvSummary);

            // 每个字段一个复选框
            java.util.List<android.widget.CheckBox> checkBoxes = new java.util.ArrayList<>();

            if (!name.isEmpty()) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText("名称: " + name);
                cb.setChecked(true);
                cb.setTextSize(14);
                dialogLayout.addView(cb);
                checkBoxes.add(cb);
            }
            if (!brand.isEmpty()) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText("品牌: " + brand);
                cb.setChecked(true);
                cb.setTextSize(14);
                dialogLayout.addView(cb);
                checkBoxes.add(cb);
            }
            if (!spec.isEmpty()) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText("规格: " + spec);
                cb.setChecked(true);
                cb.setTextSize(14);
                dialogLayout.addView(cb);
                checkBoxes.add(cb);
            }
            if (!barcode.isEmpty()) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText("条码: " + barcode);
                cb.setChecked(true);
                cb.setTextSize(14);
                dialogLayout.addView(cb);
                checkBoxes.add(cb);
            }
            if (!category.isEmpty()) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText("分类: " + category);
                cb.setChecked(true);
                cb.setTextSize(14);
                dialogLayout.addView(cb);
                checkBoxes.add(cb);
            }
            if (!storageTip.isEmpty()) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText("存放建议: " + finalCombinedNote);
                cb.setChecked(etNote.getText().toString().trim().isEmpty());
                cb.setTextSize(14);
                dialogLayout.addView(cb);
                checkBoxes.add(cb);
            } else if (!itemFunction.isEmpty()) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText("功能: " + itemFunction);
                cb.setChecked(etNote.getText().toString().trim().isEmpty());
                cb.setTextSize(14);
                dialogLayout.addView(cb);
                checkBoxes.add(cb);
            }

            // 全选/全不选
            android.widget.CheckBox cbAll = new android.widget.CheckBox(this);
            cbAll.setText("全选");
            cbAll.setChecked(true);
            cbAll.setTextSize(13);
            cbAll.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
            cbAll.setOnCheckedChangeListener((btn, checked) -> {
                for (android.widget.CheckBox cb : checkBoxes) cb.setChecked(checked);
            });
            // 插入到最前面
            dialogLayout.addView(cbAll, 1);

            // 字段名到复选框的映射
            final String fName = name, fBrand = brand, fSpec = spec, fBarcode = barcode, fCategory = category, fStorageTip = finalCombinedNote.isEmpty() ? storageTip : finalCombinedNote;

            new AlertDialog.Builder(this).setTitle("AI 识别结果").setView(dialogLayout)
                .setPositiveButton("填入选中项", (d, w) -> {
                    for (android.widget.CheckBox cb : checkBoxes) {
                        if (!cb.isChecked()) continue;
                        String text = cb.getText().toString();
                        if (text.startsWith("名称:")) etName.setText(fName);
                        else if (text.startsWith("品牌:")) etBrand.setText(fBrand);
                        else if (text.startsWith("规格:")) etSpec.setText(fSpec);
                        else if (text.startsWith("条码:")) etBarcode.setText(fBarcode);
                        else if (text.startsWith("分类:") && categoryPos >= 0) spCategory.setSelection(categoryPos);
                        else if (text.startsWith("存放建议:")) etNote.setText(fStorageTip);
                        else if (text.startsWith("功能:")) etNote.setText(fStorageTip);
                    }
                    // 将AI识别的照片添加到物品图片
                    if (cameraImageUri != null) {
                        try {
                            Bitmap aiPhoto = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), cameraImageUri);
                            if (aiPhoto != null) addPhotoToList(aiPhoto);
                        } catch (Exception ignored) {}
                    }
                    Toast.makeText(this, "✅ 已填入选中项", Toast.LENGTH_SHORT).show();
                    // AI识别填入后立即检查重复
                    checkDuplicateImmediate(fBarcode, fName, fBrand, fSpec);
                    lastAiImagePath = ""; // 已使用，不清理
                })
                .setNeutralButton("全部填入", (d, w) -> {
                    if (!fName.isEmpty()) etName.setText(fName);
                    if (!fBarcode.isEmpty()) etBarcode.setText(fBarcode);
                    if (!fBrand.isEmpty()) etBrand.setText(fBrand);
                    if (!fSpec.isEmpty()) etSpec.setText(fSpec);
                    if (!fStorageTip.isEmpty() && etNote.getText().toString().trim().isEmpty()) etNote.setText(fStorageTip);
                    if (categoryPos >= 0) spCategory.setSelection(categoryPos);
                    if (cameraImageUri != null) {
                        try {
                            Bitmap aiPhoto = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), cameraImageUri);
                            if (aiPhoto != null) addPhotoToList(aiPhoto);
                        } catch (Exception ignored) {}
                    }
                    Toast.makeText(this, "✅ 已填入全部", Toast.LENGTH_SHORT).show();
                    // AI识别填入后立即检查重复
                    checkDuplicateImmediate(fBarcode, fName, fBrand, fSpec);
                    lastAiImagePath = ""; // 已使用，不清理
                })
                .setNegativeButton("重新识别", (d, w) -> {
                    // 删除已上传的服务器图片
                    deleteServerImage(lastAiImagePath);
                    lastAiImagePath = "";
                    startAiRecognize();
                })
                .show();
        } catch (Exception e) {
            android.util.Log.e("AddItem", "AI result parse error: " + e.getMessage(), e);
            // 解析失败也清理图片
            deleteServerImage(lastAiImagePath);
            lastAiImagePath = "";
            String detail = e.getClass().getSimpleName() + ": " + (e.getMessage() != null ? e.getMessage() : "null");
            new AlertDialog.Builder(this)
                .setTitle("解析失败")
                .setMessage("错误: " + detail + "\n\n原始数据:\n" + (responseBody != null ? responseBody.substring(0, Math.min(300, responseBody.length())) : "null"))
                .setPositiveButton("确定", null)
                .show();
        }
    }

    /** 安全获取 JsonObject 中的字符串值,避免 null/NPE */
    private static String safeGetString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        try { return obj.get(key).getAsString(); } catch (Exception e) { return ""; }
    }

    /** 安全获取 JsonObject 中的 double 值,兼容 int/double/string 类型 */
    private static double safeGetDouble(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return 0;
        try {
            com.google.gson.JsonElement el = obj.get(key);
            if (el.getAsJsonPrimitive().isNumber()) return el.getAsDouble();
            return Double.parseDouble(el.getAsString());
        } catch (Exception e) { return 0; }
    }

    /**
     * 根据物品名称识别功能/用途，写入备注
     * 例如：药品识别出感冒药、消炎药等
     */
    private String identifyItemFunction(String name, String category) {
        if (name == null || name.isEmpty()) return "";

        // 药品功能识别 - 扩展匹配
        if ("药品".equals(category) || name.contains("药") || name.contains("胶囊") || name.contains("片剂")
            || name.contains("颗粒") || name.contains("口服液") || name.contains("滴丸") || name.contains("软膏")
            || name.contains("注射") || name.contains("糖浆") || name.contains("冲剂") || name.contains("丸")
            || name.contains("散") || name.contains("膏") || name.contains("丹") || name.contains("酊")
            || name.contains("栓") || name.contains("贴") || name.contains("喷雾") || name.contains("滴剂")) {
            if (name.contains("感冒") || name.contains("感康") || name.contains("白加黑") || name.contains("泰诺")
                || name.contains("新康泰克") || name.contains("快克") || name.contains("999") || name.contains("板蓝根")
                || name.contains("感冒灵") || name.contains("氨酚") || name.contains("酚麻美敏") || name.contains("维C银翘")
                || name.contains("小柴胡") || name.contains("连花清瘟") || name.contains("抗病毒"))
                return "感冒药";
            if (name.contains("消炎") || name.contains("阿莫西林") || name.contains("头孢") || name.contains("青霉素")
                || name.contains("罗红霉素") || name.contains("阿奇霉素") || name.contains("左氧氟沙星") || name.contains("诺氟沙星")
                || name.contains("甲硝唑") || name.contains("克林霉素") || name.contains("克拉霉素"))
                return "消炎药/抗生素";
            if (name.contains("退烧") || name.contains("退热") || name.contains("布洛芬") || name.contains("对乙酰氨基酚")
                || name.contains("美林") || name.contains("芬必得") || name.contains("萘普生") || name.contains("双氯芬酸"))
                return "退烧/止痛药";
            if (name.contains("胃") || name.contains("健胃") || name.contains("吗丁啉") || name.contains("奥美拉唑")
                || name.contains("达喜") || name.contains("斯达舒") || name.contains("雷贝拉唑") || name.contains("泮托拉唑")
                || name.contains("铝碳酸镁") || name.contains("蒙脱石") || name.contains("藿香正气") || name.contains("整肠"))
                return "胃药";
            if (name.contains("止咳") || name.contains("川贝") || name.contains("枇杷") || name.contains("蜜炼")
                || name.contains("右美沙芬") || name.contains("复方甘草") || name.contains("蛇胆川贝") || name.contains("急支糖浆"))
                return "止咳药";
            if (name.contains("维生素") || name.contains("VC") || name.contains("VB") || name.contains("钙")
                || name.contains("铁") || name.contains("锌") || name.contains("鱼肝油") || name.contains("叶酸")
                || name.contains("辅酶Q10") || name.contains("益生菌") || name.contains("DHA") || name.contains("蛋白粉"))
                return "保健品/营养补充";
            if (name.contains("创可贴") || name.contains("碘伏") || name.contains("纱布") || name.contains("棉签")
                || name.contains("酒精") || name.contains("红药水") || name.contains("云南白药") || name.contains("双氧水")
                || name.contains("绷带") || name.contains("止血"))
                return "外伤用药/急救用品";
            if (name.contains("眼药") || name.contains("滴眼") || name.contains("眼膏") || name.contains("玻璃酸钠")
                || name.contains("左氧氟沙星滴眼") || name.contains("妥布霉素"))
                return "眼药";
            if (name.contains("过敏") || name.contains("氯雷他定") || name.contains("西替利嗪") || name.contains("扑尔敏")
                || name.contains("依巴斯汀") || name.contains("孟鲁司特") || name.contains("鼻炎") || name.contains("抗组胺"))
                return "抗过敏药";
            if (name.contains("降压") || name.contains("硝苯地平") || name.contains("氨氯地平") || name.contains("缬沙坦")
                || name.contains("厄贝沙坦") || name.contains("美托洛尔") || name.contains("氢氯噻嗪") || name.contains("卡托普利"))
                return "降压药";
            if (name.contains("降糖") || name.contains("二甲双胍") || name.contains("格列") || name.contains("胰岛素")
                || name.contains("阿卡波糖") || name.contains("达格列净"))
                return "降糖药";
            if (name.contains("安眠") || name.contains("安定") || name.contains("褪黑素") || name.contains("酸枣仁")
                || name.contains("艾司唑仑") || name.contains("佐匹克隆"))
                return "安神/助眠药";
            return "药品";
        }

        // 食品功能识别
        if ("食品".equals(category)) {
            if (name.contains("奶") || name.contains("酸奶") || name.contains("纯牛奶"))
                return "乳制品";
            if (name.contains("饼干") || name.contains("薯片") || name.contains("巧克力") || name.contains("糖果")
                || name.contains("坚果") || name.contains("果脯"))
                return "零食";
            if (name.contains("酱油") || name.contains("醋") || name.contains("盐") || name.contains("糖")
                || name.contains("味精") || name.contains("鸡精") || name.contains("辣椒") || name.contains("花椒"))
                return "调味品";
            if (name.contains("可乐") || name.contains("雪碧") || name.contains("果汁") || name.contains("奶茶")
                || name.contains("咖啡") || name.contains("矿泉水"))
                return "饮料";
        }

        // 日用品功能识别
        if ("日用品".equals(category)) {
            if (name.contains("洗衣") || name.contains("洗洁精") || name.contains("柔顺剂"))
                return "清洁用品";
            if (name.contains("纸巾") || name.contains("抽纸") || name.contains("卷纸") || name.contains("湿巾"))
                return "纸巾";
            if (name.contains("牙膏") || name.contains("牙刷") || name.contains("漱口水"))
                return "口腔护理";
            if (name.contains("洗发") || name.contains("沐浴") || name.contains("洗手"))
                return "洗护用品";
        }

        // 数码功能识别
        if ("数码".equals(category)) {
            if (name.contains("充电线") || name.contains("数据线") || name.contains("充电器") || name.contains("适配器"))
                return "充电配件";
            if (name.contains("耳机") || name.contains("音箱") || name.contains("麦克风"))
                return "音频设备";
            if (name.contains("手机壳") || name.contains("膜") || name.contains("保护套"))
                return "手机配件";
        }

        return "";
    }

    private void startBarcodeScan() {
        try {
            Intent intent = new Intent(this, BarcodeScanActivity.class);
            startActivityForResult(intent, REQUEST_BARCODE);
        } catch (Exception e) {
            Toast.makeText(this, "扫码启动失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private Uri cameraImageUri;

    private void startPhotoCapture() {
        // 检查相机权限
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
            return;
        }
        doStartPhotoCapture();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                doStartPhotoCapture();
            } else {
                Toast.makeText(this, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void doStartPhotoCapture() {
        try {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            // 创建临时文件保存拍照结果
            java.io.File photoFile = null;
            try {
                java.io.File storageDir = getExternalCacheDir();
                if (storageDir != null && !storageDir.exists()) storageDir.mkdirs();
                photoFile = java.io.File.createTempFile("photo_", ".jpg", storageDir);
            } catch (Exception ignored) {}

            if (photoFile != null) {
                cameraImageUri = androidx.core.content.FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", photoFile);
                intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);
                intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }

            startActivityForResult(intent, REQUEST_PHOTO);
        } catch (Exception e) {
            Toast.makeText(this, "相机启动失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showPhotoOptions() {
        String[] options = {"拍照", "从相册选择"};
        new AlertDialog.Builder(this)
            .setTitle("添加照片")
            .setItems(options, (d, which) -> {
                if (which == 0) {
                    startPhotoCapture();
                } else {
                    Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                    startActivityForResult(intent, REQUEST_GALLERY);
                }
            })
            .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;

        if (requestCode == REQUEST_BARCODE && data != null) {
            String barcode = data.getStringExtra("SCAN_RESULT");
            if (barcode != null && !barcode.isEmpty()) {
                // 检查是否是空间二维码
                if (barcode.startsWith("JSN:SPACE:")) {
                    String spaceCode = barcode.substring("JSN:SPACE:".length());
                    lookupSpaceCode(spaceCode);
                    return;
                }
                etBarcode.setText(barcode);
                lookupBarcode(barcode);
                // 扫码后立即检查库中是否有相同条形码的物品
                checkDuplicateImmediate(barcode, null, null, null);
            }
        } else if (requestCode == REQUEST_PHOTO) {
            try {
                Bitmap bitmap = null;
                if (cameraImageUri != null) {
                    try {
                        bitmap = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), cameraImageUri);
                        bitmap = fixPhotoOrientation(cameraImageUri, bitmap);
                    } catch (Exception ignored) {}
                }
                if (bitmap == null && data != null) {
                    Bundle extras = data.getExtras();
                    if (extras != null) bitmap = (Bitmap) extras.get("data");
                }
                if (bitmap != null) {
                    addPhotoToList(bitmap);
                } else {
                    Toast.makeText(this, "拍照获取失败", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "拍照处理失败", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQUEST_AI_PHOTO) {
            try {
                Bitmap bitmap = null;
                if (cameraImageUri != null) {
                    try {
                        bitmap = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), cameraImageUri);
                        bitmap = fixPhotoOrientation(cameraImageUri, bitmap);
                    } catch (Exception e) { android.util.Log.e("AddItem", "load from URI failed", e); }
                }
                if (bitmap == null && data != null) {
                    Bundle extras = data.getExtras();
                    if (extras != null) bitmap = (Bitmap) extras.get("data");
                }
                if (bitmap != null) {
                    bitmap = resizeBitmap(bitmap, 1600);
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                    android.util.Log.d("AddItem", "AI photo size: " + baos.size() + " bytes");
                    callAiRecognize(baos.toByteArray());
                } else {
                    Toast.makeText(this, "拍照获取失败,请重试", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "拍照处理失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
                android.util.Log.e("AddItem", "AI photo error", e);
            }
        } else if (requestCode == REQUEST_GALLERY && data != null) {
            try {
                Uri imageUri = data.getData();
                if (imageUri != null) {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                    // 修正EXIF方向信息，确保照片正面显示
                    bitmap = fixPhotoOrientation(imageUri, bitmap);
                    Bitmap compressed = resizeBitmap(bitmap, 1600);
                    addPhotoToList(compressed);
                    // 从相册选取后调用AI识别（压缩后发送，避免超过2MB限制）
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    compressed.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                    callAiRecognize(baos.toByteArray());
                }
            } catch (Exception e) {
                Toast.makeText(this, "图片加载失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * 编辑模式:显示已有的远程图片
     */
    private void addExistingPhotoToView(String imageUrl, int existingIndex) {
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        LinearLayout.LayoutParams containerLp = new LinearLayout.LayoutParams(dp(80), dp(80));
        containerLp.rightMargin = dp(8);
        container.setLayoutParams(containerLp);

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setLayoutParams(new android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        iv.setBackgroundResource(R.drawable.bg_card_16);
        try {
            com.bumptech.glide.Glide.with(this).load(imageUrl).centerCrop().into(iv);
        } catch (Exception ignored) {}
        container.addView(iv);

        // 删除按钮
        TextView btnDelete = new TextView(this);
        btnDelete.setText("✕");
        btnDelete.setTextSize(10);
        btnDelete.setTextColor(Color.WHITE);
        btnDelete.setGravity(android.view.Gravity.CENTER);
        android.graphics.drawable.GradientDrawable deleteBg = new android.graphics.drawable.GradientDrawable();
        deleteBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        deleteBg.setColor(0xCC000000);
        btnDelete.setBackground(deleteBg);
        android.widget.FrameLayout.LayoutParams deleteLp = new android.widget.FrameLayout.LayoutParams(dp(20), dp(20));
        deleteLp.gravity = android.view.Gravity.TOP | android.view.Gravity.END;
        deleteLp.topMargin = dp(2);
        deleteLp.rightMargin = dp(2);
        btnDelete.setLayoutParams(deleteLp);
        btnDelete.setOnClickListener(v -> {
            int idx = llPhotos.indexOfChild(container);
            if (idx >= 0 && idx < existingImagePaths.size()) {
                existingImagePaths.remove(idx);
            }
            llPhotos.removeView(container);
        });
        container.addView(btnDelete);
        llPhotos.addView(container);
    }

    private void addPhotoToList(Bitmap bitmap) {
        photos.add(bitmap);
        // 添加照片预览容器
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        LinearLayout.LayoutParams containerLp = new LinearLayout.LayoutParams(dp(80), dp(80));
        containerLp.rightMargin = dp(8);
        container.setLayoutParams(containerLp);

        ImageView iv = new ImageView(this);
        iv.setImageBitmap(bitmap);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setLayoutParams(new android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        iv.setBackgroundResource(R.drawable.bg_card_16);
        container.addView(iv);

        // 右上角X删除按钮
        TextView btnDelete = new TextView(this);
        btnDelete.setText("✕");
        btnDelete.setTextSize(10);
        btnDelete.setTextColor(Color.WHITE);
        btnDelete.setGravity(android.view.Gravity.CENTER);
        android.graphics.drawable.GradientDrawable deleteBg = new android.graphics.drawable.GradientDrawable();
        deleteBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        deleteBg.setColor(0xCC000000);
        btnDelete.setBackground(deleteBg);
        android.widget.FrameLayout.LayoutParams deleteLp = new android.widget.FrameLayout.LayoutParams(dp(20), dp(20));
        deleteLp.gravity = android.view.Gravity.TOP | android.view.Gravity.END;
        deleteLp.topMargin = dp(2);
        deleteLp.rightMargin = dp(2);
        btnDelete.setLayoutParams(deleteLp);
        btnDelete.setOnClickListener(v -> {
            int idx = llPhotos.indexOfChild(container);
            if (idx >= 0 && idx < photos.size()) {
                photos.remove(idx);
            }
            llPhotos.removeView(container);
        });
        container.addView(btnDelete);

        llPhotos.addView(container);
        // 添加照片不自动调用识别
    }

    private void recognizeImage(Bitmap bitmap) {
        // 将Bitmap转为字节流上传
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos);
        byte[] imageBytes = baos.toByteArray();

        // 构建multipart请求
        okhttp3.MultipartBody.Builder builder = new okhttp3.MultipartBody.Builder()
            .setType(okhttp3.MultipartBody.FORM)
            .addFormDataPart("image", "photo.jpg",
                okhttp3.RequestBody.create(okhttp3.MediaType.parse("image/jpeg"), imageBytes));

        String url = App.BASE_URL + "image-recognize.php?action=recognize";
        okhttp3.Request.Builder reqBuilder = new okhttp3.Request.Builder()
            .url(url)
            .post(builder.build());

        String token = App.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            reqBuilder.addHeader("Authorization", "Bearer " + token);
        }

        new okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .build()
            .newCall(reqBuilder.build())
            .enqueue(new okhttp3.Callback() {
                @Override public void onFailure(okhttp3.Call call, java.io.IOException e) {
                    runOnUiThread(() -> Toast.makeText(AddItemActivity.this,
                        "识别请求失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }

                @Override public void onResponse(okhttp3.Call call, okhttp3.Response response) throws java.io.IOException {
                    String body = response.body() != null ? response.body().string() : "";
                    runOnUiThread(() -> handleRecognizeResult(body));
                }
            });
    }

    private void handleRecognizeResult(String responseBody) {
        try {
            JsonObject json = com.google.gson.JsonParser.parseString(responseBody).getAsJsonObject();
            int respCode = json.has("code") && !json.get("code").isJsonNull() ? json.get("code").getAsInt() : -1;
            if (respCode != 0) {
                String errMsg = json.has("msg") && !json.get("msg").isJsonNull() ? json.get("msg").getAsString() : "识别失败";
                Toast.makeText(this, "识别失败: " + errMsg, Toast.LENGTH_SHORT).show();
                return;
            }

            if (!json.has("data") || json.get("data").isJsonNull()) {
                Toast.makeText(this, "识别失败: 返回数据为空", Toast.LENGTH_SHORT).show();
                return;
            }
            JsonObject data = json.getAsJsonObject("data");
            if (data == null) {
                Toast.makeText(this, "识别失败: 返回数据为空", Toast.LENGTH_SHORT).show();
                return;
            }
            boolean recognized = data.has("recognized") && !data.get("recognized").isJsonNull() && data.get("recognized").getAsBoolean();
            // 记录服务器图片路径，用于取消时清理
            lastAiImagePath = safeGetString(data, "image_path");

            if (recognized) {
                String name = safeGetString(data, "suggested_name");
                String category = safeGetString(data, "suggested_category");
                String brand = safeGetString(data, "suggested_brand");
                String barcode = safeGetString(data, "barcode");
                String spec = safeGetString(data, "spec");
                String expireDate = safeGetString(data, "expire_date");
                String storageTip = safeGetString(data, "storage_tip");

                // 根据物品名称识别功能/用途
                String itemFunc = identifyItemFunction(name, category);
                String combinedStorageTip = "";
                if (!storageTip.isEmpty()) combinedStorageTip += storageTip;
                if (!itemFunc.isEmpty()) {
                    if (!combinedStorageTip.isEmpty()) combinedStorageTip += "\n";
                    combinedStorageTip += "功能: " + itemFunc;
                }
                final String finalStorageTip = combinedStorageTip.isEmpty() ? storageTip : combinedStorageTip;

                // 处理保质期
                if (!expireDate.isEmpty()) {
                    try {
                        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        java.util.Date expiry = sdf.parse(expireDate);
                        if (expiry != null) {
                            int days = (int) ((expiry.getTime() - System.currentTimeMillis()) / 86400000L);
                            if (days > 0) etExpiryDays.setText(String.valueOf(days));
                        }
                    } catch (Exception ignored) {}
                }

                // 显示识别结果确认对话框
                StringBuilder msg = new StringBuilder();
                if (!name.isEmpty()) msg.append("名称: ").append(name).append("\n");
                if (!category.isEmpty()) msg.append("分类: ").append(category).append("\n");
                if (!brand.isEmpty()) msg.append("品牌: ").append(brand).append("\n");
                if (!spec.isEmpty()) msg.append("规格: ").append(spec).append("\n");
                if (!barcode.isEmpty()) msg.append("条码: ").append(barcode).append("\n");
                if (!storageTip.isEmpty()) msg.append("存放建议: ").append(storageTip).append("\n");

                if (msg.length() == 0) {
                    Toast.makeText(this, "未能识别物品,请手动输入", Toast.LENGTH_SHORT).show();
                    return;
                }

                // 自动填入识别到的标签
                if (data.has("suggested_tags") && !data.get("suggested_tags").isJsonNull()) {
                    com.google.gson.JsonArray suggestedTags = data.getAsJsonArray("suggested_tags");
                    for (int i = 0; i < suggestedTags.size(); i++) {
                        String tagName = suggestedTags.get(i).getAsString();
                        if (!selectedTagNames.contains(tagName)) {
                            selectedTagNames.add(tagName);
                        }
                    }
                }

                // 根据名称关键词自动生成标签
                autoGenerateTags(name, category);
                updateTagDisplay();

                final int catPos = getCategoryPosition(category);

                // 构建可选择性填入的对话框
                LinearLayout dialogLayout2 = new LinearLayout(this);
                dialogLayout2.setOrientation(LinearLayout.VERTICAL);
                dialogLayout2.setPadding(dp(24), dp(16), dp(24), dp(8));

                java.util.List<android.widget.CheckBox> cbs = new java.util.ArrayList<>();

                if (!name.isEmpty()) { android.widget.CheckBox c = new android.widget.CheckBox(this); c.setText("名称: " + name); c.setChecked(true); c.setTextSize(14); dialogLayout2.addView(c); cbs.add(c); }
                if (!brand.isEmpty()) { android.widget.CheckBox c = new android.widget.CheckBox(this); c.setText("品牌: " + brand); c.setChecked(true); c.setTextSize(14); dialogLayout2.addView(c); cbs.add(c); }
                if (!spec.isEmpty()) { android.widget.CheckBox c = new android.widget.CheckBox(this); c.setText("规格: " + spec); c.setChecked(true); c.setTextSize(14); dialogLayout2.addView(c); cbs.add(c); }
                if (!barcode.isEmpty()) { android.widget.CheckBox c = new android.widget.CheckBox(this); c.setText("条码: " + barcode); c.setChecked(true); c.setTextSize(14); dialogLayout2.addView(c); cbs.add(c); }
                if (!category.isEmpty()) { android.widget.CheckBox c = new android.widget.CheckBox(this); c.setText("分类: " + category); c.setChecked(true); c.setTextSize(14); dialogLayout2.addView(c); cbs.add(c); }
                if (!storageTip.isEmpty()) { android.widget.CheckBox c = new android.widget.CheckBox(this); c.setText("存放建议: " + finalStorageTip); c.setChecked(etNote.getText().toString().trim().isEmpty()); c.setTextSize(14); dialogLayout2.addView(c); cbs.add(c); } else if (!itemFunc.isEmpty()) { android.widget.CheckBox c = new android.widget.CheckBox(this); c.setText("功能: " + itemFunc); c.setChecked(etNote.getText().toString().trim().isEmpty()); c.setTextSize(14); dialogLayout2.addView(c); cbs.add(c); }

                android.widget.CheckBox cbAll2 = new android.widget.CheckBox(this);
                cbAll2.setText("全选"); cbAll2.setChecked(true); cbAll2.setTextSize(13); cbAll2.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
                cbAll2.setOnCheckedChangeListener((btn, checked) -> { for (android.widget.CheckBox c : cbs) c.setChecked(checked); });
                dialogLayout2.addView(cbAll2, 1);

                final String rName = name, rBrand = brand, rSpec = spec, rBarcode = barcode, rCategory = category, rStorageTip = finalStorageTip;

                new AlertDialog.Builder(this)
                    .setTitle("✅ 识别结果")
                    .setView(dialogLayout2)
                    .setPositiveButton("填入选中项", (d, w) -> {
                        for (android.widget.CheckBox c : cbs) {
                            if (!c.isChecked()) continue;
                            String t = c.getText().toString();
                            if (t.startsWith("名称:")) etName.setText(rName);
                            else if (t.startsWith("品牌:")) etBrand.setText(rBrand);
                            else if (t.startsWith("规格:")) etSpec.setText(rSpec);
                            else if (t.startsWith("条码:")) etBarcode.setText(rBarcode);
                            else if (t.startsWith("分类:") && catPos >= 0) spCategory.setSelection(catPos);
                            else if (t.startsWith("存放建议:")) etNote.setText(rStorageTip);
                            else if (t.startsWith("功能:")) etNote.setText(rStorageTip);
                        }
                        Toast.makeText(this, "✅ 已填入选中项", Toast.LENGTH_SHORT).show();
                        checkDuplicateImmediate(rBarcode, rName, rBrand, rSpec);
                        lastAiImagePath = ""; // 已使用，不清理
                    })
                    .setNeutralButton("全部填入", (d, w) -> {
                        if (!rName.isEmpty()) etName.setText(rName);
                        if (!rBarcode.isEmpty()) etBarcode.setText(rBarcode);
                        if (!rBrand.isEmpty()) etBrand.setText(rBrand);
                        if (!rSpec.isEmpty()) etSpec.setText(rSpec);
                        if (!rStorageTip.isEmpty() && etNote.getText().toString().trim().isEmpty()) etNote.setText(rStorageTip);
                        if (catPos >= 0) spCategory.setSelection(catPos);
                        Toast.makeText(this, "✅ 已填入全部", Toast.LENGTH_SHORT).show();
                        checkDuplicateImmediate(rBarcode, rName, rBrand, rSpec);
                        lastAiImagePath = ""; // 已使用，不清理
                    })
                    .setNegativeButton("重新识别", (d, w) -> {
                        // 删除已上传的服务器图片
                        deleteServerImage(lastAiImagePath);
                        lastAiImagePath = "";
                        if (photos.size() > 0) recognizeImage(photos.get(photos.size() - 1));
                    })
                    .show();
            } else {
                String message = data.has("message") ? data.get("message").getAsString() : "未能识别物品";
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "识别结果解析失败", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 扫描到空间二维码时，跳转到空间详情页
     */
    private void lookupSpaceCode(String spaceCode) {
        HashMap<String, String> params = new HashMap<>();
        params.put("code", spaceCode);
        ApiClient.get("space.php?action=lookup_code", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        JsonObject space = data.getAsJsonObject("space");
                        int id = space.get("id").getAsInt();
                        String name = space.has("name") ? space.get("name").getAsString() : "";
                        int houseId = space.has("house_id") ? space.get("house_id").getAsInt() : 0;
                        Intent intent = new Intent(AddItemActivity.this, SpaceDetailActivity.class);
                        intent.putExtra("space_id", id);
                        intent.putExtra("space_name", name);
                        intent.putExtra("house_id", houseId);
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(AddItemActivity.this, "解析空间信息失败", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "空间查找失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    /**
     * 根据物品名称和分类自动生成标签
     * 从名称中提取关键词，匹配标签库中已有标签
     */
    private void autoGenerateTags(String name, String category) {
        if (name == null || name.isEmpty()) return;

        // 关键词到标签的映射
        String[][] keywordTagMap = {
            {"调料", "酱", "醋", "盐", "糖", "味精", "鸡精", "辣椒", "花椒", "八角", "桂皮", "胡椒"},
            {"药", "胶囊", "片剂", "颗粒", "口服液", "滴丸", "软膏", "创可贴"},
            {"饮料", "可乐", "雪碧", "果汁", "奶茶", "咖啡", "茶", "矿泉水"},
            {"零食", "饼干", "薯片", "巧克力", "糖果", "坚果", "果脯", "肉干"},
            {"数据线", "充电线", "充电器", "适配器"},
            {"电池", "干电池", "充电电池"},
            {"洗涤", "洗衣液", "洗洁精", "洗衣粉", "柔顺剂"},
            {"纸巾", "抽纸", "卷纸", "湿巾"},
            {"文具", "笔", "本子", "胶带", "剪刀", "尺子"},
            {"工具", "螺丝刀", "扳手", "钳子", "锤子"},
            {"化妆品", "口红", "粉底", "眼影", "腮红", "面膜"},
            {"护肤", "乳液", "面霜", "精华", "防晒", "洗面奶"},
        };

        for (String[] group : keywordTagMap) {
            String tagName = group[0];
            for (int i = 1; i < group.length; i++) {
                if (name.contains(group[i])) {
                    if (!selectedTagNames.contains(tagName)) {
                        selectedTagNames.add(tagName);
                    }
                    break;
                }
            }
        }

        // 根据分类生成标签
        if (category != null && !category.isEmpty()) {
            String[] catTagMap = {"食品", "药品", "数码", "化妆品", "服装", "鞋帽"};
            for (String catTag : catTagMap) {
                if (category.contains(catTag) && !selectedTagNames.contains(catTag)) {
                    selectedTagNames.add(catTag);
                }
            }
        }

        // 匹配标签库中已有的标签
        for (int i = 0; i < tagList.size(); i++) {
            JsonObject tag = tagList.get(i).getAsJsonObject();
            String existingTag = tag.has("name") ? tag.get("name").getAsString() : "";
            if (!existingTag.isEmpty() && name.contains(existingTag) && !selectedTagNames.contains(existingTag)) {
                selectedTagNames.add(existingTag);
            }
        }
    }

    /**
     * 扫码后立即检查库中是否有相同条形码的物品
     * 条形码匹配是最可靠的重复判定方式
     */
    private boolean duplicateChecked = false; // 避免同一次录入重复弹窗

    /**
     * 即时检查重复物品 - 供扫码和AI识别后调用
     * @param barcode 条形码（可为空）
     * @param name 物品名称（可为空）
     * @param brand 品牌（可为空）
     * @param spec 规格（可为空）
     */
    private void checkDuplicateImmediate(String barcode, String name, String brand, String spec) {
        if (duplicateChecked) return; // 已经弹过窗，不再重复检查
        int houseId = App.getInstance().getCurrentHouseId();
        if (houseId <= 0) return;

        HashMap<String, String> params = new HashMap<>();
        params.put("house_id", String.valueOf(houseId));

        // 优先条形码匹配
        if (barcode != null && !barcode.isEmpty()) {
            params.put("barcode", barcode);
        } else if (name != null && !name.isEmpty()) {
            params.put("name", name);
            if (brand != null && !brand.isEmpty()) params.put("brand", brand);
            if (spec != null && !spec.isEmpty()) params.put("spec", spec);
        } else {
            return;
        }

        ApiClient.get("goods.php?action=check_duplicate", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        int count = data.has("count") ? data.get("count").getAsInt() : 0;
                        if (count > 0) {
                            duplicateChecked = true;
                            JsonArray duplicates = data.getAsJsonArray("duplicates");
                            showDuplicateDialog(duplicates, false);
                        }
                    } catch (Exception ignored) {}
                });
            }
            @Override public void onError(String msg) {}
        });
    }

    private void lookupBarcode(String barcode) {
        HashMap<String, String> params = new HashMap<>();
        params.put("action", "lookup");
        params.put("barcode", barcode);
        ApiClient.get("barcode.php?action=lookup", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        if (data.has("found") && data.get("found").getAsBoolean()) {
                            // 条码直接来自扫描
                            if (etBarcode.getText().toString().trim().isEmpty()) {
                                etBarcode.setText(barcode);
                            }
                            boolean hasData = false;
                            // name、brand、spec、price、manufacturer等字段直接在data根层级
                            if (data.has("name") && !data.get("name").isJsonNull()) {
                                String name = data.get("name").getAsString();
                                if (!name.isEmpty()) { etName.setText(name); hasData = true; }
                            }
                            if (data.has("brand") && !data.get("brand").isJsonNull()) {
                                String brand = data.get("brand").getAsString();
                                if (!brand.isEmpty()) { etBrand.setText(brand); hasData = true; }
                            }
                            if (data.has("spec") && !data.get("spec").isJsonNull()) {
                                String spec = data.get("spec").getAsString();
                                if (!spec.isEmpty() && etSpec != null) { etSpec.setText(spec); hasData = true; }
                            }
                            if (data.has("manufacturer") && !data.get("manufacturer").isJsonNull()) {
                                String mfr = data.get("manufacturer").getAsString();
                                if (!mfr.isEmpty() && etManufacturer != null) { etManufacturer.setText(mfr); hasData = true; }
                            }
                            if (data.has("price") && !data.get("price").isJsonNull()) {
                                String price = data.get("price").getAsString();
                                if (!price.isEmpty()) {
                                    try {
                                        String cleanPrice = price.replaceAll("[^0-9.]", "");
                                        if (!cleanPrice.isEmpty()) { etPrice.setText(cleanPrice); hasData = true; }
                                    } catch (Exception ignored) {}
                                }
                            }
                            if (hasData) {
                                // 自动选择分类
                                if (data.has("category") && !data.get("category").isJsonNull()) {
                                    String apiCategory = data.get("category").getAsString();
                                    if (!apiCategory.isEmpty()) {
                                        // 映射API分类到APP分类
                                        String mapped = mapCategoryToSpinner(apiCategory);
                                        for (int i = 0; i < spCategory.getCount(); i++) {
                                            if (spCategory.getItemAtPosition(i).toString().equals(mapped)) {
                                                spCategory.setSelection(i);
                                                break;
                                            }
                                        }
                                    }
                                }
                                // 根据识别结果自动生成标签
                                String scannedName = etName.getText().toString().trim();
                                String scannedCategory = spCategory.getSelectedItem() != null ? spCategory.getSelectedItem().toString() : "";
                                autoGenerateTags(scannedName, scannedCategory);
                                if (!selectedTagNames.isEmpty()) updateTagDisplay();

                                // 药品识别：根据名称自动识别药品类型并写入备注
                                String scannedNote = etNote.getText().toString().trim();
                                if (scannedNote.isEmpty()) {
                                    String medicineType = identifyItemFunction(scannedName, scannedCategory);
                                    if (!medicineType.isEmpty() && !medicineType.equals("药品")) {
                                        etNote.setText(medicineType);
                                    }
                                }

                                Toast.makeText(AddItemActivity.this, "✅ 已识别商品", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(AddItemActivity.this, "条码已录入,但商品详情未查到,请手动补充", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            String msg = data.has("msg") ? data.get("msg").getAsString() : "未找到该条码对应的商品";
                            // 友好化处理原始错误信息
                            if (msg.contains("HTTP 404") || msg.contains("未找到")) {
                                msg = "该条码在数据库中未找到,可手动输入物品信息";
                            } else if (msg.contains("HTTP 500") || msg.contains("服务")) {
                                msg = "条码查询服务暂时不可用,请稍后再试";
                            } else if (msg.contains("连接失败") || msg.contains("timeout")) {
                                msg = "网络连接超时,请检查网络后重试";
                            }
                            Toast.makeText(AddItemActivity.this, msg, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(AddItemActivity.this, "查询成功但解析失败", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "条码查询失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void loadSpaces() {
        int houseId = App.getInstance().getCurrentHouseId();
        if (houseId <= 0) return;

        HashMap<String, String> params = new HashMap<>();
        params.put("house_id", String.valueOf(houseId));
        ApiClient.get("space.php?action=tree", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        if (data.has("tree") && !data.get("tree").isJsonNull()) {
                            spaceList = flattenTree(data.getAsJsonArray("tree"));
                        }
                    } catch (Exception ignored) {}
                });
            }
            @Override public void onError(String msg) {}
        });
    }

    private void loadTags() {
        int houseId = App.getInstance().getCurrentHouseId();
        if (houseId <= 0) return;

        HashMap<String, String> params = new HashMap<>();
        params.put("house_id", String.valueOf(houseId));
        ApiClient.get("tag.php?action=list", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        if (data.has("list") && !data.get("list").isJsonNull()) {
                            tagList = data.getAsJsonArray("list");
                        }
                    } catch (Exception ignored) {}
                });
            }
            @Override public void onError(String msg) {}
        });
    }

    private void showTagDialog() {
        if (tagList.size() == 0) {
            // 没有标签,提示创建
            EditText input = new EditText(this);
            input.setHint("输入标签名称");
            new AlertDialog.Builder(this)
                .setTitle("创建标签")
                .setView(input)
                .setPositiveButton("创建", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) createTag(name);
                })
                .setNegativeButton("取消", null)
                .show();
            return;
        }

        String[] names = new String[tagList.size()];
        boolean[] checked = new boolean[tagList.size()];
        for (int i = 0; i < tagList.size(); i++) {
            JsonObject tag = tagList.get(i).getAsJsonObject();
            names[i] = tag.has("name") ? tag.get("name").getAsString() : "";
            int tagId = tag.has("id") ? tag.get("id").getAsInt() : 0;
            checked[i] = selectedTagIds.contains(tagId);
        }

        new AlertDialog.Builder(this)
            .setTitle("选择标签")
            .setMultiChoiceItems(names, checked, (d, which, isChecked) -> {
                JsonObject tag = tagList.get(which).getAsJsonObject();
                int tagId = tag.has("id") ? tag.get("id").getAsInt() : 0;
                String tagName = tag.has("name") ? tag.get("name").getAsString() : "";
                if (isChecked) {
                    if (!selectedTagIds.contains(tagId)) {
                        selectedTagIds.add(tagId);
                        selectedTagNames.add(tagName);
                    }
                } else {
                    selectedTagIds.remove(Integer.valueOf(tagId));
                    selectedTagNames.remove(tagName);
                }
            })
            .setPositiveButton("确定", (d, w) -> updateTagDisplay())
            .setNeutralButton("+ 新建", (d, w) -> {
                EditText input = new EditText(this);
                input.setHint("输入标签名称");
                new AlertDialog.Builder(this)
                    .setTitle("创建标签")
                    .setView(input)
                    .setPositiveButton("创建", (d2, w2) -> {
                        String name = input.getText().toString().trim();
                        if (!name.isEmpty()) createTag(name);
                    })
                    .setNegativeButton("取消", null)
                    .show();
            })
            .show();
    }

    private void createTag(String name) {
        JsonObject body = new JsonObject();
        body.addProperty("house_id", App.getInstance().getCurrentHouseId());
        body.addProperty("name", name);
        ApiClient.post("tag.php?action=create", body, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    Toast.makeText(AddItemActivity.this, "标签已创建", Toast.LENGTH_SHORT).show();
                    int newTagId = data.has("id") ? data.get("id").getAsInt() : 0;
                    if (newTagId > 0 && !selectedTagIds.contains(newTagId)) {
                        selectedTagIds.add(newTagId);
                        selectedTagNames.add(name);
                    }
                    loadTags();
                    updateTagDisplay();
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "创建失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void updateTagDisplay() {
        llTags.removeAllViews();
        for (int i = 0; i < selectedTagNames.size(); i++) {
            String tag = selectedTagNames.get(i);
            int tagIndex = i;
            TextView tv = new TextView(this);
            tv.setText(tag + " ✕");
            tv.setTextSize(12);
            tv.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
            tv.setBackgroundResource(R.drawable.bg_tag_blue);
            tv.setPadding(dp(12), dp(4), dp(12), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            lp.bottomMargin = dp(4);
            tv.setLayoutParams(lp);
            // 问题8: 点击删除标签
            tv.setOnClickListener(v -> {
                if (tagIndex < selectedTagIds.size()) {
                    selectedTagIds.remove(tagIndex);
                }
                if (tagIndex < selectedTagNames.size()) {
                    selectedTagNames.remove(tagIndex);
                }
                updateTagDisplay();
            });
            llTags.addView(tv);
        }
        // 标签变化时重新加载推荐位置
        loadRecommendations();
    }

    private JsonArray flattenTree(JsonArray tree) {
        JsonArray result = new JsonArray();
        flattenRecursive(tree, "", result);
        return result;
    }

    private void flattenRecursive(JsonArray items, String prefix, JsonArray result) {
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            String name = item.has("name") ? item.get("name").getAsString() : "";
            item.addProperty("display_name", prefix + name);
            result.add(item);
            if (item.has("children") && !item.get("children").isJsonNull()) {
                JsonArray children = item.getAsJsonArray("children");
                if (children.size() > 0) flattenRecursive(children, prefix + name + " > ", result);
            }
        }
    }

    /**
     * 加载推荐存放位置
     * 根据标签和相似物品名查询同类物品的存放位置
     */
    private void loadRecommendations() {
        int houseId = App.getInstance().getCurrentHouseId();
        if (houseId <= 0) return;

        String itemName = etName.getText().toString().trim();
        String tags = String.join(",", selectedTagNames);

        if (itemName.length() < 2 && tags.isEmpty()) {
            runOnUiThread(() -> {
                if (layoutRecommend != null) layoutRecommend.setVisibility(View.GONE);
            });
            return;
        }

        HashMap<String, String> params = new HashMap<>();
        params.put("house_id", String.valueOf(houseId));
        if (!tags.isEmpty()) params.put("tags", tags);
        if (itemName.length() >= 2) params.put("name", itemName);

        ApiClient.get("space.php?action=recommend_location", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        com.google.gson.JsonArray recs = data.has("recommendations") ? data.getAsJsonArray("recommendations") : new com.google.gson.JsonArray();
                        if (layoutRecommend == null) return;
                        layoutRecommend.removeAllViews();

                        if (recs.size() == 0) {
                            layoutRecommend.setVisibility(View.GONE);
                            return;
                        }

                        // 标题
                        TextView tvTitle = new TextView(AddItemActivity.this);
                        tvTitle.setText("💡 推荐存放位置");
                        tvTitle.setTextSize(11);
                        tvTitle.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
                        tvTitle.setPadding(0, dp(4), 0, dp(4));
                        layoutRecommend.addView(tvTitle);

                        for (int i = 0; i < recs.size(); i++) {
                            JsonObject rec = recs.get(i).getAsJsonObject();
                            int spaceId = rec.has("space_id") ? rec.get("space_id").getAsInt() : 0;
                            String spaceName = rec.has("space_name") ? rec.get("space_name").getAsString() : "";
                            String reason = rec.has("reason") ? rec.get("reason").getAsString() : "";
                            int count = rec.has("count") ? rec.get("count").getAsInt() : 0;

                            if (spaceId <= 0 || spaceName.isEmpty()) continue;

                            LinearLayout row = new LinearLayout(AddItemActivity.this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(dp(10), dp(8), dp(10), dp(8));
                            android.graphics.drawable.GradientDrawable rowBg = new android.graphics.drawable.GradientDrawable();
                            rowBg.setCornerRadius(dp(8));
                            rowBg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiAmberSoft, 0xFFFCF3E7));
                            rowBg.setStroke(dp(1), com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiClaySoft, 0xFFFBEDE6));
                            row.setBackground(rowBg);
                            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            rowLp.topMargin = dp(4);
                            row.setLayoutParams(rowLp);

                            // 信息
                            LinearLayout info = new LinearLayout(AddItemActivity.this);
                            info.setOrientation(LinearLayout.VERTICAL);
                            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
                            info.setLayoutParams(infoLp);

                            TextView tvName = new TextView(AddItemActivity.this);
                            tvName.setText("📍 " + spaceName);
                            tvName.setTextSize(13);
                            tvName.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk, 0xFF22262B));
                            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
                            info.addView(tvName);

                            TextView tvReason = new TextView(AddItemActivity.this);
                            tvReason.setText(reason + " (" + count + "件)");
                            tvReason.setTextSize(11);
                            tvReason.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk3, 0xFF6E746E));
                            info.addView(tvReason);

                            row.addView(info);

                            // 使用按钮
                            TextView btnUse = new TextView(AddItemActivity.this);
                            btnUse.setText("使用");
                            btnUse.setTextSize(12);
                            btnUse.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
                            btnUse.setTypeface(null, android.graphics.Typeface.BOLD);
                            btnUse.setPadding(dp(12), dp(6), dp(12), dp(6));
                            row.addView(btnUse);

                            final int finalSpaceId = spaceId;
                            final String finalSpaceName = spaceName;
                            btnUse.setOnClickListener(v -> {
                                selectedSpaceId = finalSpaceId;
                                tvSpaceName.setText("🏠 " + finalSpaceName);
                                tvSpacePath.setText("");
                                layoutRecommend.setVisibility(View.GONE);
                                Toast.makeText(AddItemActivity.this, "✅ 已使用推荐位置", Toast.LENGTH_SHORT).show();
                            });

                            layoutRecommend.addView(row);
                        }

                        layoutRecommend.setVisibility(View.VISIBLE);
                    } catch (Exception ignored) {}
                });
            }
            @Override public void onError(String msg) {}
        });
    }

    private void showSpacePickerDialog() {
        if (spaceList.size() == 0) {
            Toast.makeText(this, "暂无空间,请先创建收纳空间", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[spaceList.size()];
        for (int i = 0; i < spaceList.size(); i++) {
            JsonObject item = spaceList.get(i).getAsJsonObject();
            names[i] = item.has("display_name") ? item.get("display_name").getAsString() : item.get("name").getAsString();
        }

        new AlertDialog.Builder(this)
            .setTitle("选择存放位置")
            .setItems(names, (dialog, which) -> {
                JsonObject selected = spaceList.get(which).getAsJsonObject();
                selectedSpaceId = selected.get("id").getAsInt();
                String icon = selected.has("icon") && !selected.get("icon").isJsonNull() ? selected.get("icon").getAsString() : "🏠";
                tvSpaceName.setText(icon + " " + selected.get("name").getAsString());
                tvSpacePath.setText(selected.has("display_name") ? selected.get("display_name").getAsString() : "");
            })
            .setNegativeButton("取消", null)
            .show();
    }

    /**
     * 将用户输入的保质期值和单位换算成天数
     */
    /**
     * 年月日快速选择器(先选年,再选月日)
     */
    private void showDatePicker() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int year = cal.get(java.util.Calendar.YEAR);
        int month = cal.get(java.util.Calendar.MONTH);
        int day = cal.get(java.util.Calendar.DAY_OF_MONTH);

        if (!selectedPurchaseDate.isEmpty()) {
            try {
                String[] parts = selectedPurchaseDate.split("-");
                year = Integer.parseInt(parts[0]);
                month = Integer.parseInt(parts[1]) - 1;
                day = Integer.parseInt(parts[2]);
            } catch (Exception ignored) {}
        }

        final int fYear = year, fMonth = month, fDay = day;
        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            selectedPurchaseDate = String.format("%04d-%02d-%02d", y, m + 1, d);
            etPurchaseDate.setText(selectedPurchaseDate);
            calcExpiryDate();
        }, fYear, fMonth, fDay);

        // 日期范围：10年前到今天
        java.util.Calendar minDate = java.util.Calendar.getInstance();
        minDate.add(java.util.Calendar.YEAR, -10);
        java.util.Calendar maxDate = java.util.Calendar.getInstance();
        dialog.getDatePicker().setMinDate(minDate.getTimeInMillis());
        dialog.getDatePicker().setMaxDate(maxDate.getTimeInMillis());

        dialog.setTitle("选择生产日期（点击年份可快速切换）");
        dialog.show();
    }

    private int convertToDays(int value, String unit) {
        switch (unit) {
            case "月": return value * 30;
            case "年": return value * 365;
            default: return value; // 天
        }
    }

    private void calcExpiryDate() {
        String purchaseStr = etPurchaseDate.getText().toString().trim();
        String daysStr = etExpiryDays.getText().toString().trim();

        if (purchaseStr.isEmpty() || daysStr.isEmpty()) {
            tvExpiryDateAuto.setText("");
            tvExpiryDateAuto.setHint("输入生产日期和保质期后自动计算");
            return;
        }

        try {
            int inputValue = Integer.parseInt(daysStr);
            String unit = "天";
            if (spExpiryUnit != null && spExpiryUnit.getSelectedItem() != null) {
                unit = spExpiryUnit.getSelectedItem().toString();
            }
            int days = convertToDays(inputValue, unit);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            java.util.Date purchaseDate = sdf.parse(purchaseStr);
            if (purchaseDate != null) {
                long expiryMillis = purchaseDate.getTime() + (long) days * 24 * 60 * 60 * 1000;
                String expiryStr = sdf.format(new java.util.Date(expiryMillis));
                tvExpiryDateAuto.setText(expiryStr);

                // 检查是否已过期或即将过期
                long daysLeft = (expiryMillis - System.currentTimeMillis()) / (24 * 60 * 60 * 1000);
                if (daysLeft < 0) {
                    tvExpiryDateAuto.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiClay, 0xFF9E4A32));
                    tvExpiryDateAuto.setText(expiryStr + " (已过期" + Math.abs(daysLeft) + "天)");
                } else if (daysLeft <= 7) {
                    tvExpiryDateAuto.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiAmber, 0xFF8A5A2B));
                    tvExpiryDateAuto.setText(expiryStr + " (还剩" + daysLeft + "天)");
                } else {
                    tvExpiryDateAuto.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk, 0xFF22262B));
                }
            }
        } catch (Exception e) {
            tvExpiryDateAuto.setText("");
            tvExpiryDateAuto.setHint("日期格式错误");
        }
    }

    /**
     * 问题5: 编辑模式加载物品数据
     */
    private void loadItemForEdit(int goodsId) {
        HashMap<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(goodsId));
        ApiClient.get("goods.php?action=detail", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        // ApiClient已提取data层,后端返回goods包裹
                        JsonObject item = null;
                        if (data.has("goods") && !data.get("goods").isJsonNull()) {
                            item = data.getAsJsonObject("goods");
                        } else if (data.has("name")) {
                            item = data; // 兼容直接返回物品数据
                        }
                        if (item == null) {
                            Toast.makeText(AddItemActivity.this, "物品数据为空", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (item.has("name") && !item.get("name").isJsonNull()) etName.setText(item.get("name").getAsString());
                        if (item.has("barcode") && !item.get("barcode").isJsonNull()) etBarcode.setText(item.get("barcode").getAsString());
                        if (item.has("brand") && !item.get("brand").isJsonNull()) {
                            String brand = item.get("brand").getAsString();
                            if (!brand.isEmpty()) etBrand.setText(brand);
                        }
                        if (item.has("spec") && !item.get("spec").isJsonNull()) {
                            String spec = item.get("spec").getAsString();
                            if (!spec.isEmpty() && etSpec != null) etSpec.setText(spec);
                        }
                        if (item.has("manufacturer") && !item.get("manufacturer").isJsonNull()) {
                            String mfr = item.get("manufacturer").getAsString();
                            if (!mfr.isEmpty() && etManufacturer != null) etManufacturer.setText(mfr);
                        }
                        if (item.has("quantity")) {
                            try { etQuantity.setText(String.valueOf((int) item.get("quantity").getAsDouble())); } catch (Exception ignored) {}
                        }
                        if (item.has("unit") && !item.get("unit").isJsonNull()) {
                            String unit = item.get("unit").getAsString();
                            android.widget.ArrayAdapter<String> adapter = (android.widget.ArrayAdapter<String>) etUnit.getAdapter();
                            if (adapter != null) {
                                int pos = adapter.getPosition(unit);
                                if (pos >= 0) etUnit.setSelection(pos);
                            }
                        }
                        if (item.has("purchase_date") && !item.get("purchase_date").isJsonNull()) {
                            selectedPurchaseDate = item.get("purchase_date").getAsString();
                            etPurchaseDate.setText(selectedPurchaseDate);
                        }
                        if (item.has("expiry_date") && !item.get("expiry_date").isJsonNull()) {
                            try {
                                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                                java.util.Date expiry = sdf.parse(item.get("expiry_date").getAsString());
                                if (expiry != null && !selectedPurchaseDate.isEmpty()) {
                                    java.util.Date purchase = sdf.parse(selectedPurchaseDate);
                                    if (purchase != null) {
                                        int days = (int) ((expiry.getTime() - purchase.getTime()) / 86400000L);
                                        if (days > 0) etExpiryDays.setText(String.valueOf(days));
                                    }
                                }
                            } catch (Exception ignored) {}
                        }
                        if (item.has("purchase_price") && !item.get("purchase_price").isJsonNull()) {
                            try { etPrice.setText(String.valueOf(item.get("purchase_price").getAsDouble())); } catch (Exception ignored) {}
                        }
                        if (item.has("note") && !item.get("note").isJsonNull()) etNote.setText(item.get("note").getAsString());
                        if (item.has("is_private")) swPrivate.setChecked(item.get("is_private").getAsInt() == 1);
                        if (item.has("space_id") && !item.get("space_id").isJsonNull()) {
                            selectedSpaceId = item.get("space_id").getAsInt();
                        }
                        if (item.has("space_name") && !item.get("space_name").isJsonNull()) {
                            tvSpaceName.setText(item.get("space_name").getAsString());
                        }

                        // 加载分类
                        if (item.has("category") && !item.get("category").isJsonNull()) {
                            String cat = item.get("category").getAsString();
                            int catPos = getCategoryPosition(cat);
                            if (catPos >= 0 && spCategory != null) {
                                spCategory.setSelection(catPos);
                            }
                        }

                        // 加载库存阈值
                        if (item.has("stock_threshold") && !item.get("stock_threshold").isJsonNull()) {
                            try { etThreshold.setText(String.valueOf((int) item.get("stock_threshold").getAsDouble())); } catch (Exception ignored) {}
                        }

                        // 加载过期提醒
                        if (item.has("expiry_reminder") && !item.get("expiry_reminder").isJsonNull() && spExpiryReminder != null) {
                            String reminder = item.get("expiry_reminder").getAsString();
                            ArrayAdapter<String> adapter = (ArrayAdapter<String>) spExpiryReminder.getAdapter();
                            if (adapter != null) {
                                int pos = adapter.getPosition(reminder);
                                if (pos >= 0) spExpiryReminder.setSelection(pos);
                            }
                        }

                        // 加载分类扩展字段
                        if (item.has("size") && !item.get("size").isJsonNull() && etSize != null) {
                            etSize.setText(item.get("size").getAsString());
                        }
                        if (item.has("color") && !item.get("color").isJsonNull() && etColor != null) {
                            etColor.setText(item.get("color").getAsString());
                        }
                        if (item.has("material") && !item.get("material").isJsonNull() && etMaterial != null) {
                            etMaterial.setText(item.get("material").getAsString());
                        }
                        if (item.has("shoe_size") && !item.get("shoe_size").isJsonNull() && etShoeSize != null) {
                            etShoeSize.setText(item.get("shoe_size").getAsString());
                        }
                        if (item.has("model") && !item.get("model").isJsonNull() && etModel != null) {
                            etModel.setText(item.get("model").getAsString());
                        }
                        if (item.has("serial_number") && !item.get("serial_number").isJsonNull() && etSerialNumber != null) {
                            etSerialNumber.setText(item.get("serial_number").getAsString());
                        }
                        if (item.has("warranty") && !item.get("warranty").isJsonNull() && etWarranty != null) {
                            etWarranty.setText(item.get("warranty").getAsString());
                        }
                        if (item.has("effect") && !item.get("effect").isJsonNull() && etEffect != null) {
                            etEffect.setText(item.get("effect").getAsString());
                        }
                        if (item.has("skin_type") && !item.get("skin_type").isJsonNull() && etSkinType != null) {
                            etSkinType.setText(item.get("skin_type").getAsString());
                        }

                        // 加载已有标签
                        if (item.has("tags") && !item.get("tags").isJsonNull()) {
                            JsonArray tags = item.getAsJsonArray("tags");
                            for (int i = 0; i < tags.size(); i++) {
                                JsonObject tag = tags.get(i).getAsJsonObject();
                                int tid = tag.has("id") ? tag.get("id").getAsInt() : 0;
                                String tname = tag.has("name") && !tag.get("name").isJsonNull() ? tag.get("name").getAsString() : "";
                                if (tid > 0 && !selectedTagIds.contains(tid)) {
                                    selectedTagIds.add(tid);
                                    selectedTagNames.add(tname);
                                }
                            }
                            updateTagDisplay();
                        }

                        // 加载已有图片
                        if (item.has("images") && !item.get("images").isJsonNull()) {
                            JsonArray images = item.getAsJsonArray("images");
                            for (int i = 0; i < images.size(); i++) {
                                JsonObject img = images.get(i).getAsJsonObject();
                                String imgUrl = img.has("image_path") && !img.get("image_path").isJsonNull() ? img.get("image_path").getAsString() : "";
                                if (!imgUrl.isEmpty()) {
                                    existingImagePaths.add(imgUrl);
                                    addExistingPhotoToView(imgUrl, existingImagePaths.size() - 1);
                                }
                            }
                        }

                        setTitle("编辑物品");
                        btnSave.setText("保存修改");
                    } catch (Exception e) {
                        android.util.Log.e("AddItem", "loadItemForEdit error: " + e.getMessage(), e);
                        Toast.makeText(AddItemActivity.this, "加载物品数据失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "加载失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void saveItem() {
        saveItem(false);
    }

    private void saveItem(boolean continueAfterSave) {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            etName.setError("请输入物品名称");
            etName.requestFocus();
            return;
        }

        int houseId = App.getInstance().getCurrentHouseId();
        if (houseId <= 0) {
            Toast.makeText(this, "请先创建或加入一个家庭", Toast.LENGTH_SHORT).show();
            return;
        }

        // 编辑模式跳过重复检查
        if (isEditMode) {
            if (selectedSpaceId <= 0) {
                new AlertDialog.Builder(this)
                    .setTitle("未选择存放位置")
                    .setMessage("该物品还没有指定存放位置，你希望？")
                    .setPositiveButton("选择位置", (d, w) -> showSpacePickerDialog())
                    .setNegativeButton("暂不归位", (d, w) -> doSave(continueAfterSave))
                    .show();
                return;
            }
            doSave(continueAfterSave);
            return;
        }

        // 新增模式：检查重复物品
        checkDuplicateBeforeSave(continueAfterSave);
    }

    /**
     * 保存前的最终重复检查（安全网）
     * 如果扫码/AI已触发过检查则跳过
     */
    private void checkDuplicateBeforeSave(boolean continueAfterSave) {
        if (duplicateChecked) {
            // 已经检查过，直接保存
            proceedWithSave(continueAfterSave);
            return;
        }

        int houseId = App.getInstance().getCurrentHouseId();
        String name = etName.getText().toString().trim();
        String brand = etBrand.getText().toString().trim();
        String spec = etSpec != null ? etSpec.getText().toString().trim() : "";
        String barcode = etBarcode.getText().toString().trim();

        HashMap<String, String> params = new HashMap<>();
        params.put("house_id", String.valueOf(houseId));
        // 优先发送条形码（后端会优先按条形码匹配）
        if (!barcode.isEmpty()) {
            params.put("barcode", barcode);
        } else {
            params.put("name", name);
            if (!brand.isEmpty()) params.put("brand", brand);
            if (!spec.isEmpty()) params.put("spec", spec);
        }

        ApiClient.get("goods.php?action=check_duplicate", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        int count = data.has("count") ? data.get("count").getAsInt() : 0;
                        if (count > 0) {
                            duplicateChecked = true;
                            JsonArray duplicates = data.getAsJsonArray("duplicates");
                            showDuplicateDialog(duplicates, continueAfterSave);
                        } else {
                            // 没有重复，继续正常保存流程
                            proceedWithSave(continueAfterSave);
                        }
                    } catch (Exception e) {
                        proceedWithSave(continueAfterSave);
                    }
                });
            }
            @Override public void onError(String msg) {
                // 检查失败，继续保存
                runOnUiThread(() -> proceedWithSave(continueAfterSave));
            }
        });
    }

    /**
     * 显示重复物品对话框
     */
    private void showDuplicateDialog(JsonArray duplicates, boolean continueAfterSave) {
        LinearLayout dialogLayout = new LinearLayout(this);
        dialogLayout.setOrientation(LinearLayout.VERTICAL);
        dialogLayout.setPadding(dp(24), dp(16), dp(24), dp(8));

        TextView tvHint = new TextView(this);
        tvHint.setText("已发现库中存在相同物品：");
        tvHint.setTextSize(14);
        tvHint.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk, 0xFF22262B));
        tvHint.setPadding(0, 0, 0, dp(12));
        dialogLayout.addView(tvHint);

        // 列出重复物品
        for (int i = 0; i < duplicates.size(); i++) {
            JsonObject dup = duplicates.get(i).getAsJsonObject();
            String dupName = dup.has("name") ? dup.get("name").getAsString() : "";
            String dupBrand = dup.has("brand") && !dup.get("brand").isJsonNull() ? dup.get("brand").getAsString() : "";
            String dupSpec = dup.has("spec") && !dup.get("spec").isJsonNull() ? dup.get("spec").getAsString() : "";
            double qty = dup.has("quantity") ? dup.get("quantity").getAsDouble() : 0;
            String unit = dup.has("unit") && !dup.get("unit").isJsonNull() ? dup.get("unit").getAsString() : "个";
            String spaceDisplay = dup.has("space_display") ? dup.get("space_display").getAsString() : "";

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            android.graphics.drawable.GradientDrawable rowBg = new android.graphics.drawable.GradientDrawable();
            rowBg.setCornerRadius(dp(8));
            rowBg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiAmberSoft, 0xFFFCF3E7));
            rowBg.setStroke(dp(1), com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiClaySoft, 0xFFFBEDE6));
            row.setBackground(rowBg);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = dp(6);
            row.setLayoutParams(rowLp);

            String info = dupName;
            if (!dupBrand.isEmpty()) info += " | " + dupBrand;
            if (!dupSpec.isEmpty()) info += " | " + dupSpec;
            TextView tvInfo = new TextView(this);
            tvInfo.setText(info);
            tvInfo.setTextSize(13);
            tvInfo.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk, 0xFF22262B));
            tvInfo.setTypeface(null, android.graphics.Typeface.BOLD);
            row.addView(tvInfo);

            TextView tvDetail = new TextView(this);
            tvDetail.setText("库存: " + (int) qty + " " + unit + "  \u2502  位置: " + spaceDisplay);
            tvDetail.setTextSize(12);
            tvDetail.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
            LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            detailLp.topMargin = dp(4);
            tvDetail.setLayoutParams(detailLp);
            row.addView(tvDetail);

            dialogLayout.addView(row);
        }

        // 选项说明
        TextView tvOptions = new TextView(this);
        tvOptions.setText("\n请选择处理方式：");
        tvOptions.setTextSize(13);
        tvOptions.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
        tvOptions.setPadding(0, dp(8), 0, 0);
        dialogLayout.addView(tvOptions);

        // 获取第一个重复物品的信息（用于"添加到已有"选项）
        final JsonObject firstDup = duplicates.get(0).getAsJsonObject();
        final int dupGoodsId = firstDup.has("id") ? firstDup.get("id").getAsInt() : 0;
        final String dupSpaceDisplay = firstDup.has("space_display") ? firstDup.get("space_display").getAsString() : "";

        new AlertDialog.Builder(this)
            .setTitle("发现重复物品")
            .setView(dialogLayout)
            .setPositiveButton("添加到已有位置（增加数量）", (d, w) -> {
                if (dupGoodsId > 0) {
                    addToExistingItem(dupGoodsId, continueAfterSave);
                } else {
                    Toast.makeText(this, "物品ID异常", Toast.LENGTH_SHORT).show();
                }
            })
            .setNeutralButton("保存到新位置", (d, w) -> {
                // 复制原物品信息，让用户选新位置
                if (dupGoodsId > 0) {
                    copyFromExistingAndSelectSpace(dupGoodsId, continueAfterSave);
                } else {
                    proceedWithSave(continueAfterSave);
                }
            })
            .setNegativeButton("取消", null)
            .show();
    }

    /**
     * 添加数量到已有物品
     */
    private void addToExistingItem(int existingGoodsId, boolean continueAfterSave) {
        String qtyStr = etQuantity.getText().toString().trim();
        double addQty = qtyStr.isEmpty() ? 1 : Double.parseDouble(qtyStr);

        JsonObject body = new JsonObject();
        body.addProperty("id", existingGoodsId);
        body.addProperty("quantity", addQty);

        ApiClient.post("goods.php?action=add_quantity", body, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    double newQty = data.has("new_quantity") ? data.get("new_quantity").getAsDouble() : 0;
                    Toast.makeText(AddItemActivity.this, "✅ 已添加数量，当前库存: " + (int) newQty, Toast.LENGTH_SHORT).show();
                    if (continueAfterSave) {
                        resetForm();
                    } else {
                        finish();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "操作失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    /**
     * 从已有物品复制信息，然后让用户选择新位置保存
     */
    private void copyFromExistingAndSelectSpace(int existingGoodsId, boolean continueAfterSave) {
        // 先获取已有物品的详情
        HashMap<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(existingGoodsId));
        ApiClient.get("goods.php?action=detail", params, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        JsonObject goods = data.has("goods") ? data.getAsJsonObject("goods") : data;
                        // 复制品牌、规格、分类等信息到当前表单
                        if (goods.has("brand") && !goods.get("brand").isJsonNull()) {
                            String b = goods.get("brand").getAsString();
                            if (!b.isEmpty()) etBrand.setText(b);
                        }
                        if (goods.has("spec") && !goods.get("spec").isJsonNull() && etSpec != null) {
                            String s = goods.get("spec").getAsString();
                            if (!s.isEmpty()) etSpec.setText(s);
                        }
                        if (goods.has("category") && !goods.get("category").isJsonNull()) {
                            String cat = goods.get("category").getAsString();
                            int catPos = getCategoryPosition(cat);
                            if (catPos >= 0 && spCategory != null) spCategory.setSelection(catPos);
                        }
                        if (goods.has("manufacturer") && !goods.get("manufacturer").isJsonNull() && etManufacturer != null) {
                            etManufacturer.setText(goods.get("manufacturer").getAsString());
                        }
                        if (goods.has("barcode") && !goods.get("barcode").isJsonNull()) {
                            etBarcode.setText(goods.get("barcode").getAsString());
                        }

                        // 提示用户选择新位置
                        Toast.makeText(AddItemActivity.this, "已复制物品信息，请选择新位置", Toast.LENGTH_SHORT).show();
                        showSpacePickerDialog();
                    } catch (Exception e) {
                        Toast.makeText(AddItemActivity.this, "复制信息失败", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "获取物品信息失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    /**
     * 正常保存流程（选择位置检查）
     */
    private void proceedWithSave(boolean continueAfterSave) {
        if (selectedSpaceId <= 0) {
            new AlertDialog.Builder(this)
                .setTitle("未选择存放位置")
                .setMessage("该物品还没有指定存放位置，你希望？")
                .setPositiveButton("选择位置", (d, w) -> showSpacePickerDialog())
                .setNegativeButton("暂不归位", (d, w) -> doSave(continueAfterSave))
                .show();
            return;
        }
        doSave(continueAfterSave);
    }

    private void doSave(boolean continueAfterSave) {
        int houseId = App.getInstance().getCurrentHouseId();
        String name = etName.getText().toString().trim();

        // 保存上次选择的空间
        if (selectedSpaceId > 0) {
            getSharedPreferences("add_item_prefs", MODE_PRIVATE).edit()
                .putInt("last_space_id", selectedSpaceId)
                .putString("last_space_name", tvSpaceName.getText().toString())
                .putString("last_space_path", tvSpacePath.getText().toString())
                .apply();
        }

        // 先上传照片,再创建物品
        if (!photos.isEmpty() && NetworkUtils.isNetworkAvailable(this)) {
            btnSave.setEnabled(false);
            btnSave.setText("上传照片中...");
            btnSaveContinue.setEnabled(false);
            uploadPhotosThenCreate(continueAfterSave);
            return;
        }

        // 没有照片,直接创建
        Goods goods = new Goods();
        goods.houseId = houseId;
        goods.spaceId = selectedSpaceId;
        goods.name = name;
        goods.barcode = etBarcode.getText().toString().trim();
        goods.category = "";
        String qtyStr = etQuantity.getText().toString().trim();
        goods.quantity = qtyStr.isEmpty() ? 1 : Double.parseDouble(qtyStr);
        goods.unit = etUnit.getSelectedItem() != null ? etUnit.getSelectedItem().toString() : "个";
        // 过期日期:使用自动计算的日期
        String autoExpiry = tvExpiryDateAuto.getText().toString().trim();
        if (!autoExpiry.isEmpty() && !autoExpiry.contains("输入")) {
            // 提取日期部分(去掉可能的提示文字)
            goods.expiryDate = autoExpiry.length() >= 10 ? autoExpiry.substring(0, 10) : autoExpiry;
        } else {
            // 回退:从保质期值和单位计算
            String daysStr = etExpiryDays.getText().toString().trim();
            if (!daysStr.isEmpty()) {
                try {
                    int inputValue = Integer.parseInt(daysStr);
                    String unit = "天";
                    if (spExpiryUnit != null && spExpiryUnit.getSelectedItem() != null) {
                        unit = spExpiryUnit.getSelectedItem().toString();
                    }
                    int days = convertToDays(inputValue, unit);
                    long expiryMillis = System.currentTimeMillis() + (long) days * 24 * 60 * 60 * 1000;
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    goods.expiryDate = sdf.format(new java.util.Date(expiryMillis));
                } catch (Exception e) {
                    goods.expiryDate = "";
                }
            }
        }
        goods.note = etNote.getText().toString().trim();
        goods.isPrivate = swPrivate.isChecked() ? 1 : 0;
        String priceStr = etPrice.getText().toString().trim();
        goods.purchasePrice = priceStr.isEmpty() ? 0 : Double.parseDouble(priceStr);

        // 获取选中的分类
        String selectedCategory = "";
        if (spCategory != null && spCategory.getSelectedItem() != null) {
            selectedCategory = spCategory.getSelectedItem().toString();
        }

        // 获取阈值
        String thresholdStr = etThreshold.getText().toString().trim();
        double threshold = thresholdStr.isEmpty() ? 0 : Double.parseDouble(thresholdStr);

        // 获取过期提醒
        String expiryReminder = "";
        if (spExpiryReminder != null && spExpiryReminder.getSelectedItem() != null) {
            expiryReminder = spExpiryReminder.getSelectedItem().toString();
        }

        btnSave.setEnabled(false);
        btnSave.setText("保存中...");
        btnSaveContinue.setEnabled(false);
        btnSaveContinue.setText("保存中...");

        if (NetworkUtils.isNetworkAvailable(this)) {
            JsonObject body = new JsonObject();
            body.addProperty("house_id", goods.houseId);
            body.addProperty("space_id", goods.spaceId);
            body.addProperty("name", goods.name);
            body.addProperty("barcode", goods.barcode);
            body.addProperty("category", selectedCategory);
            body.addProperty("brand", etBrand.getText().toString().trim());
            body.addProperty("manufacturer", etManufacturer != null ? etManufacturer.getText().toString().trim() : "");
            body.addProperty("spec", etSpec != null ? etSpec.getText().toString().trim() : "");
            body.addProperty("quantity", goods.quantity);
            body.addProperty("unit", goods.unit);
            body.addProperty("purchase_date", selectedPurchaseDate);
            body.addProperty("expiry_date", goods.expiryDate);
            body.addProperty("purchase_price", goods.purchasePrice);
            body.addProperty("stock_threshold", threshold);
            body.addProperty("note", goods.note);
            body.addProperty("is_private", goods.isPrivate);

            // 分类特有字段
            if (spExpiryReminder != null) {
                body.addProperty("expiry_reminder", expiryReminder);
            }
            // 服装/鞋帽字段
            if (etSize != null) body.addProperty("size", etSize.getText().toString().trim());
            if (etColor != null) body.addProperty("color", etColor.getText().toString().trim());
            if (etMaterial != null) body.addProperty("material", etMaterial.getText().toString().trim());
            if (etShoeSize != null) body.addProperty("shoe_size", etShoeSize.getText().toString().trim());
            if (spSeason != null && spSeason.getSelectedItemPosition() > 0) body.addProperty("season", spSeason.getSelectedItem().toString());
            // 数码字段
            if (etModel != null) body.addProperty("model", etModel.getText().toString().trim());
            if (etSerialNumber != null) body.addProperty("serial_number", etSerialNumber.getText().toString().trim());
            if (etWarranty != null) body.addProperty("warranty", etWarranty.getText().toString().trim());
            // 化妆品字段
            if (etEffect != null) body.addProperty("effect", etEffect.getText().toString().trim());
            if (etSkinType != null) body.addProperty("skin_type", etSkinType.getText().toString().trim());

            // 添加标签
            if (!selectedTagIds.isEmpty()) {
                com.google.gson.JsonArray tagsArray = new com.google.gson.JsonArray();
                for (int tagId : selectedTagIds) {
                    tagsArray.add(tagId);
                }
                body.add("tags", tagsArray);
            }

            // 编辑模式:附带已有图片路径
            if (isEditMode && !existingImagePaths.isEmpty()) {
                JsonArray imagesArray = new JsonArray();
                for (String path : existingImagePaths) imagesArray.add(path);
                body.add("images", imagesArray);
            }

            String endpoint = isEditMode ? "goods.php?action=update" : "goods.php?action=create";
            if (isEditMode) body.addProperty("id", editGoodsId);

            ApiClient.post(endpoint, body, new ApiClient.ApiCallback() {
                @Override public void onSuccess(JsonObject data) {
                    runOnUiThread(() -> {
                        // 如果有待关联的套装，把物品加入
                        if (pendingOutfitId > 0 && !isEditMode) {
                            int goodsId = 0;
                            try {
                                if (data.has("id")) goodsId = data.get("id").getAsInt();
                            } catch (Exception ignored) {}
                            if (goodsId > 0) {
                                addItemToOutfit(pendingOutfitId, goodsId);
                            }
                        }
                        Toast.makeText(AddItemActivity.this, "✅ 保存成功", Toast.LENGTH_SHORT).show();
                        if (continueAfterSave) {
                            resetForm();
                        } else {
                            finish();
                        }
                    });
                }
                @Override public void onError(String msg) {
                    runOnUiThread(() -> {
                        btnSave.setEnabled(true);
                        btnSave.setText("保存返回");
                        btnSaveContinue.setEnabled(true);
                        btnSaveContinue.setText("保存继续");
                        Toast.makeText(AddItemActivity.this, "保存失败: " + msg, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            localDb.saveOfflineGoods(goods);
            Toast.makeText(this, "已保存到本地,联网后自动同步", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void resetForm() {
        // 重置表单字段,保留空间选择和模式
        etName.setText("");
        etBarcode.setText("");
        etBrand.setText("");
        etQuantity.setText("1");
        etUnit.setSelection(0);
        etExpiryDays.setText("");
        etPrice.setText("");
        etThreshold.setText("");
        if (etSpec != null) etSpec.setText("");
        if (etManufacturer != null) etManufacturer.setText("");
        etPurchaseDate.setText("");
        selectedPurchaseDate = "";
        etNote.setText("");
        tvExpiryDateAuto.setText("");
        tvExpiryDateAuto.setHint("输入生产日期和保质期后自动计算");
        tvExpiryDateAuto.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk, 0xFF22262B));
        swPrivate.setChecked(false);
        duplicateChecked = false; // 重置重复检查标记

        // 重置分类
        if (spCategory != null) spCategory.setSelection(0);
        if (spExpiryReminder != null) spExpiryReminder.setSelection(0);

        // 重置分类扩展字段
        if (etSize != null) etSize.setText("");
        if (etColor != null) etColor.setText("");
        if (etMaterial != null) etMaterial.setText("");
        if (etShoeSize != null) etShoeSize.setText("");
        if (etModel != null) etModel.setText("");
        if (etSerialNumber != null) etSerialNumber.setText("");
        if (etWarranty != null) etWarranty.setText("");
        if (etEffect != null) etEffect.setText("");
        if (etSkinType != null) etSkinType.setText("");

        // 清空照片和标签
        photos.clear();
        existingImagePaths.clear();
        selectedTagIds.clear();
        selectedTagNames.clear();
        llPhotos.removeAllViews();
        llTags.removeAllViews();

        // 恢复按钮状态
        btnSave.setEnabled(true);
        btnSave.setText("保存返回");
        btnSaveContinue.setEnabled(true);
        btnSaveContinue.setText("保存继续");

        // 滚动到顶部
        ScrollView sv = findViewById(R.id.scroll_view);
        if (sv != null) sv.scrollTo(0, 0);

        // 聚焦到名称输入框
        etName.requestFocus();
    }

    /**
     * 先上传所有照片,获取路径后创建物品
     */
    private void createGoodsWithImages(List<String> imagePaths, boolean continueAfterSave) {
        int houseId = App.getInstance().getCurrentHouseId();

        Goods goods = new Goods();
        goods.houseId = houseId;
        goods.spaceId = selectedSpaceId;
        goods.name = etName.getText().toString().trim();
        goods.barcode = etBarcode.getText().toString().trim();
        goods.category = "";
        String qtyStr = etQuantity.getText().toString().trim();
        goods.quantity = qtyStr.isEmpty() ? 1 : Double.parseDouble(qtyStr);
        goods.unit = etUnit.getSelectedItem() != null ? etUnit.getSelectedItem().toString() : "个";

        String autoExpiry = tvExpiryDateAuto.getText().toString().trim();
        if (!autoExpiry.isEmpty() && !autoExpiry.contains("输入")) {
            goods.expiryDate = autoExpiry.length() >= 10 ? autoExpiry.substring(0, 10) : autoExpiry;
        } else {
            String daysStr = etExpiryDays.getText().toString().trim();
            if (!daysStr.isEmpty()) {
                try {
                    int inputValue = Integer.parseInt(daysStr);
                    String unit = "天";
                    if (spExpiryUnit != null && spExpiryUnit.getSelectedItem() != null) {
                        unit = spExpiryUnit.getSelectedItem().toString();
                    }
                    int days = convertToDays(inputValue, unit);
                    long expiryMillis = System.currentTimeMillis() + (long) days * 24 * 60 * 60 * 1000;
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    goods.expiryDate = sdf.format(new java.util.Date(expiryMillis));
                } catch (Exception e) { goods.expiryDate = ""; }
            }
        }

        goods.note = etNote.getText().toString().trim();
        goods.isPrivate = swPrivate.isChecked() ? 1 : 0;
        String priceStr = etPrice.getText().toString().trim();
        goods.purchasePrice = priceStr.isEmpty() ? 0 : Double.parseDouble(priceStr);

        // 获取选中的分类
        String selectedCategory = "";
        if (spCategory != null && spCategory.getSelectedItem() != null) {
            selectedCategory = spCategory.getSelectedItem().toString();
        }

        String thresholdStr = etThreshold.getText().toString().trim();
        double threshold = thresholdStr.isEmpty() ? 0 : Double.parseDouble(thresholdStr);

        String expiryReminder = "";
        if (spExpiryReminder != null && spExpiryReminder.getSelectedItem() != null) {
            expiryReminder = spExpiryReminder.getSelectedItem().toString();
        }

        JsonObject body = new JsonObject();
        body.addProperty("house_id", goods.houseId);
        body.addProperty("space_id", goods.spaceId);
        body.addProperty("name", goods.name);
        body.addProperty("barcode", goods.barcode);
        body.addProperty("category", selectedCategory);
        body.addProperty("brand", etBrand.getText().toString().trim());
        body.addProperty("manufacturer", etManufacturer != null ? etManufacturer.getText().toString().trim() : "");
        body.addProperty("spec", etSpec != null ? etSpec.getText().toString().trim() : "");
        body.addProperty("quantity", goods.quantity);
        body.addProperty("unit", goods.unit);
        body.addProperty("purchase_date", selectedPurchaseDate);
        body.addProperty("expiry_date", goods.expiryDate);
        body.addProperty("purchase_price", goods.purchasePrice);
        body.addProperty("stock_threshold", threshold);
        body.addProperty("note", goods.note);
        body.addProperty("is_private", goods.isPrivate);

        // 分类特有字段
        if (spExpiryReminder != null) body.addProperty("expiry_reminder", expiryReminder);
        if (etSize != null) body.addProperty("size", etSize.getText().toString().trim());
        if (etColor != null) body.addProperty("color", etColor.getText().toString().trim());
        if (etMaterial != null) body.addProperty("material", etMaterial.getText().toString().trim());
        if (etShoeSize != null) body.addProperty("shoe_size", etShoeSize.getText().toString().trim());
        if (spSeason != null && spSeason.getSelectedItemPosition() > 0) body.addProperty("season", spSeason.getSelectedItem().toString());
        if (etModel != null) body.addProperty("model", etModel.getText().toString().trim());
        if (etSerialNumber != null) body.addProperty("serial_number", etSerialNumber.getText().toString().trim());
        if (etWarranty != null) body.addProperty("warranty", etWarranty.getText().toString().trim());
        if (etEffect != null) body.addProperty("effect", etEffect.getText().toString().trim());
        if (etSkinType != null) body.addProperty("skin_type", etSkinType.getText().toString().trim());

        if (!selectedTagIds.isEmpty()) {
            JsonArray tagsArray = new JsonArray();
            for (int tagId : selectedTagIds) tagsArray.add(tagId);
            body.add("tags", tagsArray);
        }

        // 附带已上传的图片路径
        if (!imagePaths.isEmpty()) {
            JsonArray imagesArray = new JsonArray();
            for (String path : imagePaths) imagesArray.add(path);
            body.add("images", imagesArray);
        }

        // 编辑模式:使用update接口并附带物品ID
        String endpoint = isEditMode ? "goods.php?action=update" : "goods.php?action=create";
        if (isEditMode) body.addProperty("id", editGoodsId);

        ApiClient.post(endpoint, body, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    // 如果有待关联的套装，把物品加入
                    if (pendingOutfitId > 0 && !isEditMode) {
                        int goodsId = 0;
                        try {
                            if (data.has("id")) goodsId = data.get("id").getAsInt();
                        } catch (Exception ignored) {}
                        if (goodsId > 0) {
                            addItemToOutfit(pendingOutfitId, goodsId);
                        }
                    }
                    Toast.makeText(AddItemActivity.this, "✅ 保存成功", Toast.LENGTH_SHORT).show();
                    if (continueAfterSave) {
                        resetForm();
                    } else {
                        finish();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> {
                    btnSave.setEnabled(true);
                    btnSave.setText("保存返回");
                    btnSaveContinue.setEnabled(true);
                    btnSaveContinue.setText("保存继续");
                    Toast.makeText(AddItemActivity.this, "保存失败: " + msg, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void uploadPhotosThenCreate(boolean continueAfterSave) {
        new Thread(() -> {
            List<String> imagePaths = new ArrayList<>();
            for (Bitmap photo : photos) {
                try {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    photo.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                    byte[] imageBytes = baos.toByteArray();

                    okhttp3.MultipartBody.Builder builder = new okhttp3.MultipartBody.Builder()
                        .setType(okhttp3.MultipartBody.FORM)
                        .addFormDataPart("file", "photo_" + System.currentTimeMillis() + ".jpg",
                            okhttp3.RequestBody.create(okhttp3.MediaType.parse("image/jpeg"), imageBytes));

                    String uploadUrl = App.BASE_URL + "upload.php?action=image";
                    okhttp3.Request.Builder reqBuilder = new okhttp3.Request.Builder()
                        .url(uploadUrl)
                        .post(builder.build());

                    String token = App.getInstance().getToken();
                    if (token != null && !token.isEmpty()) {
                        reqBuilder.addHeader("Authorization", "Bearer " + token);
                    }

                    okhttp3.Response response = new okhttp3.OkHttpClient.Builder()
                        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                        .build()
                        .newCall(reqBuilder.build())
                        .execute();

                    if (response.body() != null) {
                        String body = response.body().string();
                        int jsonStart = body.indexOf('{');
                        if (jsonStart >= 0) body = body.substring(jsonStart);
                        com.google.gson.stream.JsonReader reader = new com.google.gson.stream.JsonReader(new java.io.StringReader(body));
                        reader.setLenient(true);
                        JsonObject json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                        if (json.has("code") && json.get("code").getAsInt() == 0) {
                            JsonObject data = json.getAsJsonObject("data");
                            if (data.has("image_path")) {
                                imagePaths.add(data.get("image_path").getAsString());
                            }
                        }
                    }
                } catch (Exception e) {
                    android.util.Log.e("AddItem", "Photo upload failed: " + e.getMessage());
                }
            }

            // 所有照片上传完毕,创建物品(附带图片路径)
            final List<String> finalPaths = imagePaths;
            runOnUiThread(() -> createGoodsWithImages(finalPaths, continueAfterSave));
        }).start();
    }

    private void uploadPhotos(int goodsId) {
        // 异步上传照片,不阻塞UI
        new Thread(() -> {
            List<String> imagePaths = new java.util.ArrayList<>();
            for (Bitmap photo : photos) {
                try {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    photo.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                    byte[] imageBytes = baos.toByteArray();

                    // 使用multipart上传到 upload.php?action=image
                    okhttp3.MultipartBody.Builder builder = new okhttp3.MultipartBody.Builder()
                        .setType(okhttp3.MultipartBody.FORM)
                        .addFormDataPart("file", "photo_" + System.currentTimeMillis() + ".jpg",
                            okhttp3.RequestBody.create(okhttp3.MediaType.parse("image/jpeg"), imageBytes));

                    String uploadUrl = App.BASE_URL + "upload.php?action=image";
                    okhttp3.Request.Builder reqBuilder = new okhttp3.Request.Builder()
                        .url(uploadUrl)
                        .post(builder.build());

                    String token = App.getInstance().getToken();
                    if (token != null && !token.isEmpty()) {
                        reqBuilder.addHeader("Authorization", "Bearer " + token);
                    }

                    okhttp3.Response response = new okhttp3.OkHttpClient.Builder()
                        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                        .build()
                        .newCall(reqBuilder.build())
                        .execute();

                    if (response.body() != null) {
                        String body = response.body().string();
                        // 提取JSON部分
                        int jsonStart = body.indexOf('{');
                        if (jsonStart >= 0) body = body.substring(jsonStart);
                        try {
                            com.google.gson.stream.JsonReader reader = new com.google.gson.stream.JsonReader(new java.io.StringReader(body));
                            reader.setLenient(true);
                            JsonObject json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                            if (json.has("code") && json.get("code").getAsInt() == 0) {
                                JsonObject data = json.getAsJsonObject("data");
                                if (data.has("image_path")) {
                                    imagePaths.add(data.get("image_path").getAsString());
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                } catch (Exception ignored) {}
            }

            // 将图片路径关联到物品
            if (!imagePaths.isEmpty()) {
                try {
                    JsonObject body = new JsonObject();
                    body.addProperty("id", goodsId);
                    com.google.gson.JsonArray imagesArray = new com.google.gson.JsonArray();
                    for (String path : imagePaths) {
                        imagesArray.add(path);
                    }
                    body.add("images", imagesArray);
                    // 同步调用更新接口,添加图片
                    okhttp3.RequestBody reqBody = okhttp3.RequestBody.create(
                        okhttp3.MediaType.parse("application/json"), body.toString());
                    String updateUrl = App.BASE_URL + "goods.php?action=update";
                    okhttp3.Request.Builder reqBuilder = new okhttp3.Request.Builder()
                        .url(updateUrl)
                        .post(reqBody);
                    String token = App.getInstance().getToken();
                    if (token != null && !token.isEmpty()) {
                        reqBuilder.addHeader("Authorization", "Bearer " + token);
                    }
                    new okhttp3.OkHttpClient()
                        .newCall(reqBuilder.build())
                        .execute();
                } catch (Exception ignored) {}
            }
        }).start();
    }

    /**
     * 加入套装对话框 - 新建或加入已有套装
     */
    private void showOutfitDialog() {
        String goodsName = etName.getText().toString().trim();
        String goodsColor = etColor != null ? etColor.getText().toString().trim() : "";
        String season = spSeason != null && spSeason.getSelectedItemPosition() > 0 ? spSeason.getSelectedItem().toString() : "";
        String category = spCategory != null ? spCategory.getSelectedItem().toString() : "";

        // 弹出选择：新建套装 / 加入已有套装
        String[] options = {"🏷 新建套装", "📋 加入已有套装"};
        new AlertDialog.Builder(this)
            .setTitle("加入套装")
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    showCreateOutfitDialog(goodsName, goodsColor, season, category);
                } else {
                    showJoinOutfitDialog(season);
                }
            })
            .show();
    }

    /**
     * 新建套装 - 推荐名称
     */
    private void showCreateOutfitDialog(String goodsName, String goodsColor, String season, String category) {
        // 系统推荐名称
        final String suggestedName;
        if (!season.isEmpty() && !goodsColor.isEmpty()) {
            suggestedName = season + "季" + goodsColor + "搭配";
        } else if (!season.isEmpty() && !goodsName.isEmpty()) {
            suggestedName = season + "季" + goodsName + "搭配";
        } else if (!goodsName.isEmpty()) {
            suggestedName = goodsName + "套装";
        } else {
            suggestedName = "我的套装";
        }

        EditText input = new EditText(this);
        input.setText(suggestedName);
        input.setHint("输入套装名称");
        input.setPadding(dp(16), dp(12), dp(16), dp(12));
        input.setTextSize(14);
        // 全选方便用户修改
        input.selectAll();

        new AlertDialog.Builder(this)
            .setTitle("🏷 新建套装")
            .setMessage("系统推荐名称（可修改）：")
            .setView(input)
            .setPositiveButton("创建", (d, w) -> {
                String inputName = input.getText().toString().trim();
                createOutfitAndAddItem(inputName.isEmpty() ? suggestedName : inputName, season);
            })
            .setNegativeButton("取消", null)
            .show();
    }

    /**
     * 创建套装并把当前物品加入
     */
    private void createOutfitAndAddItem(String name, String season) {
        int houseId = App.getInstance().getCurrentHouseId();
        JsonObject body = new JsonObject();
        body.addProperty("house_id", houseId);
        body.addProperty("name", name);
        body.addProperty("season", season);
        // 暂不关联物品，等物品保存后再关联
        body.add("items", new com.google.gson.JsonArray());

        Toast.makeText(this, "正在创建套装...", Toast.LENGTH_SHORT).show();
        ApiClient.post("outfit.php?action=create", body, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        int outfitId = data.has("id") ? data.get("id").getAsInt() : 0;
                        if (outfitId > 0) {
                            Toast.makeText(AddItemActivity.this, "✅ 套装已创建，保存物品后自动加入", Toast.LENGTH_SHORT).show();
                            // 保存 outfitId，等物品保存后关联
                            pendingOutfitId = outfitId;
                        }
                    } catch (Exception ignored) {}
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "创建失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    /**
     * 加入已有套装 - 按季节匹配
     */
    private void showJoinOutfitDialog(String season) {
        int houseId = App.getInstance().getCurrentHouseId();
        String url = "outfit.php?action=list&house_id=" + houseId;
        if (!season.isEmpty()) url += "&season=" + season;

        Toast.makeText(this, "加载套装列表...", Toast.LENGTH_SHORT).show();
        ApiClient.get(url, null, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    try {
                        JsonArray list = data.has("list") ? data.getAsJsonArray("list") : new JsonArray();
                        if (list.size() == 0) {
                            String msg = season.isEmpty() ? "还没有套装" : "没有匹配 " + season + " 的套装";
                            new AlertDialog.Builder(AddItemActivity.this)
                                .setTitle("加入套装")
                                .setMessage(msg + "，是否新建一个？")
                                .setPositiveButton("新建", (d, w) -> showCreateOutfitDialog(
                                    etName.getText().toString().trim(),
                                    etColor != null ? etColor.getText().toString().trim() : "",
                                    season, ""))
                                .setNegativeButton("取消", null)
                                .show();
                            return;
                        }
                        showOutfitPickerDialog(list);
                    } catch (Exception e) {
                        Toast.makeText(AddItemActivity.this, "加载失败", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            @Override public void onError(String msg) {
                runOnUiThread(() -> Toast.makeText(AddItemActivity.this, "加载失败: " + msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    /**
     * 套装选择列表 - 两列大封面图网格，封面图下方显示标题
     */
    private void showOutfitPickerDialog(JsonArray outfits) {
        // 选中状态跟踪
        final int[] selectedOutfitId = {0};
        final String[] selectedOutfitName = {""};
        final List<LinearLayout> cardViews = new java.util.ArrayList<>();
        final List<int[]> outfitIds = new java.util.ArrayList<>();
        final List<String> outfitNames = new java.util.ArrayList<>();

        // 主容器
        LinearLayout dialogRoot = new LinearLayout(this);
        dialogRoot.setOrientation(LinearLayout.VERTICAL);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        scrollView.setLayoutParams(scrollLp);

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int itemWidth = (screenWidth - dp(16) * 2 - dp(12)) / 2;
        int coverHeight = (int) (itemWidth * 1.2f);

        android.widget.GridLayout grid = new android.widget.GridLayout(this);
        grid.setColumnCount(2);
        grid.setRowCount((outfits.size() + 1) / 2);
        grid.setPadding(dp(16), dp(12), dp(16), dp(8));
        scrollView.addView(grid);

        for (int i = 0; i < outfits.size(); i++) {
            JsonObject outfit = outfits.get(i).getAsJsonObject();
            int outfitId = outfit.get("id").getAsInt();
            String name = outfit.has("name") ? outfit.get("name").getAsString() : "";
            String season = outfit.has("season") && !outfit.get("season").isJsonNull() ? outfit.get("season").getAsString() : "";
            JsonArray items = outfit.has("items") && !outfit.get("items").isJsonNull() ? outfit.getAsJsonArray("items") : new JsonArray();
            outfitIds.add(new int[]{outfitId});
            outfitNames.add(name);

            // 卡片
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            android.graphics.drawable.GradientDrawable cardBg = new android.graphics.drawable.GradientDrawable();
            cardBg.setCornerRadius(dp(12));
            cardBg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurfaceSoft, 0xFFF1EFE9));
            cardBg.setStroke(dp(2), com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiLine, 0xFFE8E5DE));
            card.setBackground(cardBg);
            card.setClipToOutline(true);

            android.widget.GridLayout.LayoutParams gridLp = new android.widget.GridLayout.LayoutParams();
            gridLp.width = itemWidth;
            gridLp.height = android.widget.GridLayout.LayoutParams.WRAP_CONTENT;
            gridLp.bottomMargin = dp(12);
            if (i % 2 == 1) gridLp.leftMargin = dp(12);
            gridLp.rowSpec = android.widget.GridLayout.spec(i / 2);
            gridLp.columnSpec = android.widget.GridLayout.spec(i % 2);
            card.setLayoutParams(gridLp);

            // 封面图
            android.widget.FrameLayout coverContainer = new android.widget.FrameLayout(this);
            coverContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, coverHeight));

            String coverImage = outfit.has("cover_image") && !outfit.get("cover_image").isJsonNull()
                ? outfit.get("cover_image").getAsString() : "";

            if (!coverImage.isEmpty()) {
                android.widget.ImageView coverImg = new android.widget.ImageView(this);
                coverImg.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                coverImg.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
                try { com.bumptech.glide.Glide.with(this).load(coverImage).centerCrop().into(coverImg); } catch (Exception ignored) {}
                coverContainer.addView(coverImg);
            } else if (items.size() > 0) {
                LinearLayout gridInner = new LinearLayout(this);
                gridInner.setOrientation(LinearLayout.VERTICAL);
                gridInner.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
                for (int row = 0; row < 2; row++) {
                    LinearLayout gridRow = new LinearLayout(this);
                    gridRow.setOrientation(LinearLayout.HORIZONTAL);
                    gridRow.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
                    for (int col = 0; col < 2; col++) {
                        int idx = row * 2 + col;
                        android.widget.ImageView img = new android.widget.ImageView(this);
                        img.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                        img.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
                        if (idx < items.size()) {
                            JsonObject item = items.get(idx).getAsJsonObject();
                            String cover = item.has("cover_image") && !item.get("cover_image").isJsonNull() ? item.get("cover_image").getAsString() : "";
                            if (!cover.isEmpty()) {
                                try { com.bumptech.glide.Glide.with(this).load(cover).centerCrop().into(img); } catch (Exception ignored) {}
                            } else { img.setBackgroundColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurfaceSoft, 0xFFF1EFE9)); }
                        } else { img.setBackgroundColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurfaceSoft, 0xFFF1EFE9)); }
                        if (col == 0) ((LinearLayout.LayoutParams) img.getLayoutParams()).rightMargin = dp(1);
                        if (row == 0) ((LinearLayout.LayoutParams) img.getLayoutParams()).bottomMargin = dp(1);
                        gridRow.addView(img);
                    }
                    gridInner.addView(gridRow);
                }
                coverContainer.addView(gridInner);
            } else {
                android.widget.ImageView ph = new android.widget.ImageView(this);
                ph.setScaleType(android.widget.ImageView.ScaleType.CENTER);
                ph.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
                ph.setBackgroundColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurfaceSoft, 0xFFF1EFE9));
                coverContainer.addView(ph);
            }

            // 物品数量标签
            TextView tvCount = new TextView(this);
            tvCount.setText(items.size() + "件");
            tvCount.setTextSize(11);
            tvCount.setTextColor(Color.WHITE);
            tvCount.setPadding(dp(8), dp(3), dp(8), dp(3));
            android.graphics.drawable.GradientDrawable countBg = new android.graphics.drawable.GradientDrawable();
            countBg.setCornerRadius(dp(10));
            countBg.setColor(0x99000000);
            tvCount.setBackground(countBg);
            android.widget.FrameLayout.LayoutParams countLp = new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT);
            countLp.gravity = Gravity.BOTTOM | Gravity.END;
            countLp.bottomMargin = dp(6);
            countLp.rightMargin = dp(6);
            tvCount.setLayoutParams(countLp);
            coverContainer.addView(tvCount);

            // 选中对勾（绿色圆圈 ✓），默认隐藏
            TextView tvCheck = new TextView(this);
            tvCheck.setText("✓");
            tvCheck.setTextSize(16);
            tvCheck.setTextColor(Color.WHITE);
            tvCheck.setGravity(Gravity.CENTER);
            android.graphics.drawable.GradientDrawable checkBg = new android.graphics.drawable.GradientDrawable();
            checkBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            checkBg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
            tvCheck.setBackground(checkBg);
            android.widget.FrameLayout.LayoutParams checkLp = new android.widget.FrameLayout.LayoutParams(dp(28), dp(28));
            checkLp.gravity = Gravity.TOP | Gravity.END;
            checkLp.topMargin = dp(8);
            checkLp.rightMargin = dp(8);
            tvCheck.setLayoutParams(checkLp);
            tvCheck.setVisibility(View.GONE);
            coverContainer.addView(tvCheck);

            card.addView(coverContainer);

            // 标题
            LinearLayout titleArea = new LinearLayout(this);
            titleArea.setOrientation(LinearLayout.VERTICAL);
            titleArea.setPadding(dp(10), dp(8), dp(10), dp(10));
            TextView tvName = new TextView(this);
            tvName.setText(name);
            tvName.setTextSize(13);
            tvName.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk, 0xFF22262B));
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setMaxLines(1);
            tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);
            titleArea.addView(tvName);
            if (!season.isEmpty()) {
                TextView tvSeason = new TextView(this);
                tvSeason.setText(season);
                tvSeason.setTextSize(11);
                tvSeason.setTextColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk2, 0xFF66706A));
                LinearLayout.LayoutParams seasonLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                seasonLp.topMargin = dp(2);
                tvSeason.setLayoutParams(seasonLp);
                titleArea.addView(tvSeason);
            }
            card.addView(titleArea);
            grid.addView(card);
            cardViews.add(card);
        }

        dialogRoot.addView(scrollView);

        // 底部确认按钮
        LinearLayout btnBar = new LinearLayout(this);
        btnBar.setOrientation(LinearLayout.HORIZONTAL);
        btnBar.setGravity(Gravity.CENTER);
        btnBar.setPadding(dp(16), dp(8), dp(16), dp(12));

        Button btnConfirm = new Button(this);
        btnConfirm.setText("确认选择");
        btnConfirm.setTextSize(15);
        btnConfirm.setTextColor(Color.WHITE);
        btnConfirm.setEnabled(false);
        android.graphics.drawable.GradientDrawable confirmBg = new android.graphics.drawable.GradientDrawable();
        confirmBg.setCornerRadius(dp(24));
        confirmBg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiInk3, 0xFF6E746E));
        btnConfirm.setBackground(confirmBg);
        btnConfirm.setPadding(dp(32), dp(10), dp(32), dp(10));
        btnBar.addView(btnConfirm);
        dialogRoot.addView(btnBar);

        // 创建对话框
        final AlertDialog[] dialogRef = {null};
        dialogRef[0] = new AlertDialog.Builder(this)
            .setTitle("选择套装")
            .setView(dialogRoot)
            .setNegativeButton("取消", null)
            .create();

        // 设置所有卡片的点击事件
        for (int i = 0; i < cardViews.size(); i++) {
            final int idx = i;
            cardViews.get(i).setOnClickListener(v -> {
                // 清除所有选中状态
                for (LinearLayout c : cardViews) {
                    android.graphics.drawable.GradientDrawable bg = (android.graphics.drawable.GradientDrawable) c.getBackground();
                    bg.setStroke(dp(2), com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiLine, 0xFFE8E5DE));
                    bg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiSurfaceSoft, 0xFFF1EFE9));
                    android.widget.FrameLayout cover = (android.widget.FrameLayout) c.getChildAt(0);
                    for (int k = 0; k < cover.getChildCount(); k++) {
                        View child = cover.getChildAt(k);
                        if (child instanceof TextView && ((TextView) child).getText().equals("✓")) {
                            child.setVisibility(View.GONE);
                        }
                    }
                }
                // 设置当前卡片为选中
                android.graphics.drawable.GradientDrawable bg = (android.graphics.drawable.GradientDrawable) v.getBackground();
                bg.setStroke(dp(3), com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
                bg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimarySoft, 0xFFE7F0EA));
                android.widget.FrameLayout cover = (android.widget.FrameLayout) ((LinearLayout) v).getChildAt(0);
                for (int k = 0; k < cover.getChildCount(); k++) {
                    View child = cover.getChildAt(k);
                    if (child instanceof TextView && ((TextView) child).getText().equals("✓")) {
                        child.setVisibility(View.VISIBLE);
                    }
                }
                selectedOutfitId[0] = outfitIds.get(idx)[0];
                selectedOutfitName[0] = outfitNames.get(idx);
                // 启用确认按钮
                btnConfirm.setEnabled(true);
                confirmBg.setColor(com.jiashouna.app.utils.ThemeManager.color(AddItemActivity.this, R.attr.uiPrimary, 0xFF2F6B5F));
            });
        }

        // 确认按钮
        btnConfirm.setOnClickListener(v -> {
            if (selectedOutfitId[0] > 0) {
                pendingOutfitId = selectedOutfitId[0];
                Toast.makeText(this, "✅ 物品保存后将加入「" + selectedOutfitName[0] + "」", Toast.LENGTH_SHORT).show();
                dialogRef[0].dismiss();
            }
        });

        dialogRef[0].show();
    }

    /**
     * 将物品加入套装
     */
    private void addItemToOutfit(int outfitId, int goodsId) {
        // 先获取套装详情，然后更新添加物品
        ApiClient.get("outfit.php?action=detail&id=" + outfitId, null, new ApiClient.ApiCallback() {
            @Override public void onSuccess(JsonObject data) {
                try {
                    JsonObject outfit = data.getAsJsonObject("outfit");
                    JsonArray existingItems = outfit.has("items") && !outfit.get("items").isJsonNull()
                        ? outfit.getAsJsonArray("items") : new JsonArray();

                    // 构建新的items列表
                    com.google.gson.JsonArray newItems = new com.google.gson.JsonArray();
                    for (int i = 0; i < existingItems.size(); i++) {
                        JsonObject it = existingItems.get(i).getAsJsonObject();
                        JsonObject item = new JsonObject();
                        item.addProperty("goods_id", it.get("goods_id").getAsInt());
                        item.addProperty("slot", it.has("slot") && !it.get("slot").isJsonNull() ? it.get("slot").getAsString() : "");
                        newItems.add(item);
                    }
                    // 添加新物品
                    JsonObject newItem = new JsonObject();
                    newItem.addProperty("goods_id", goodsId);
                    newItem.addProperty("slot", guessSlot(etName.getText().toString().trim(),
                        spCategory != null ? spCategory.getSelectedItem().toString() : ""));
                    newItems.add(newItem);

                    // 更新套装
                    JsonObject body = new JsonObject();
                    body.addProperty("id", outfitId);
                    body.add("items", newItems);
                    ApiClient.post("outfit.php?action=update", body, new ApiClient.ApiCallback() {
                        @Override public void onSuccess(JsonObject data) {}
                        @Override public void onError(String msg) {}
                    });
                } catch (Exception ignored) {}
            }
            @Override public void onError(String msg) {}
        });
    }

    private String guessSlot(String name, String category) {
        if (category.equals("鞋帽") || name.contains("鞋") || name.contains("靴")) return "shoes";
        if (name.contains("帽")) return "hat";
        if (name.contains("裤") || name.contains("裙")) return "bottom";
        if (name.contains("外套") || name.contains("夹克") || name.contains("大衣") || name.contains("羽绒")) return "outer";
        if (name.contains("包") || name.contains("袋") || name.contains("项链") || name.contains("手表")) return "accessory";
        return "top";
    }

    /**
     * 缩放Bitmap到指定最大尺寸，保持宽高比
     */
    /**
     * 读取EXIF方向信息，自动修正照片旋转
     * 支持所有8种EXIF方向值，确保照片正面朝上显示
     * 手机拍照时传感器可能以横向拍摄，EXIF记录了正确显示的旋转角度
     */
    private Bitmap fixPhotoOrientation(Uri uri, Bitmap bitmap) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            if (is == null) return bitmap;
            androidx.exifinterface.media.ExifInterface exif = new androidx.exifinterface.media.ExifInterface(is);
            int orientation = exif.getAttributeInt(
                androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL);
            is.close();

            android.graphics.Matrix matrix = new android.graphics.Matrix();
            boolean needsTransform = false;

            switch (orientation) {
                case androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    needsTransform = true;
                    break;
                case androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    needsTransform = true;
                    break;
                case androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    needsTransform = true;
                    break;
                case androidx.exifinterface.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.preScale(-1, 1);
                    needsTransform = true;
                    break;
                case androidx.exifinterface.media.ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.preScale(1, -1);
                    needsTransform = true;
                    break;
                case androidx.exifinterface.media.ExifInterface.ORIENTATION_TRANSPOSE:
                    // 先旋转90°再水平翻转
                    matrix.postRotate(90);
                    matrix.preScale(-1, 1);
                    needsTransform = true;
                    break;
                case androidx.exifinterface.media.ExifInterface.ORIENTATION_TRANSVERSE:
                    // 先旋转270°再水平翻转
                    matrix.postRotate(270);
                    matrix.preScale(-1, 1);
                    needsTransform = true;
                    break;
                default:
                    // ORIENTATION_NORMAL or unknown - no transform needed
                    break;
            }

            if (needsTransform) {
                Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                if (rotated != bitmap) bitmap.recycle();
                return rotated;
            }

            // 没有EXIF旋转信息时，检查宽高比
            // 如果照片是横向的（宽>高），且宽高比接近4:3或16:9（典型拍照比例），
            // 可能是横向拍摄未带EXIF信息，自动旋转为纵向
            int w = bitmap.getWidth();
            int h = bitmap.getHeight();
            if (w > h) {
                float ratio = (float) w / h;
                // 典型手机拍照比例: 4:3=1.33, 16:9=1.78, 3:2=1.5
                if (ratio >= 1.2f && ratio <= 2.0f) {
                    // 这很可能是横向拍摄的照片，旋转90°使其纵向显示
                    android.graphics.Matrix rotateMatrix = new android.graphics.Matrix();
                    rotateMatrix.postRotate(90);
                    Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, w, h, rotateMatrix, true);
                    if (rotated != bitmap) bitmap.recycle();
                    return rotated;
                }
            }

            return bitmap;
        } catch (Exception e) {
            android.util.Log.w("AddItem", "fixPhotoOrientation failed: " + e.getMessage());
            return bitmap;
        }
    }

    private Bitmap resizeBitmap(Bitmap bitmap, int maxDimension) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        if (w <= maxDimension && h <= maxDimension) return bitmap;
        float scale = Math.min((float) maxDimension / w, (float) maxDimension / h);
        int newW = Math.round(w * scale);
        int newH = Math.round(h * scale);
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true);
    }

    /**
     * 删除服务器上的临时图片（AI识别后未保存物品时清理）
     */
    private void deleteServerImage(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) return;
        try {
            okhttp3.FormBody formBody = new okhttp3.FormBody.Builder()
                .add("image_path", imagePath)
                .build();
            okhttp3.Request request = new okhttp3.Request.Builder()
                .url(App.BASE_URL + "upload.php?action=delete_image")
                .post(formBody)
                .build();
            String token = App.getInstance().getToken();
            if (token != null && !token.isEmpty()) {
                request = request.newBuilder().addHeader("Authorization", "Bearer " + token).build();
            }
            new okhttp3.OkHttpClient.Builder()
                .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .build()
                .newCall(request)
                .enqueue(new okhttp3.Callback() {
                    @Override public void onFailure(okhttp3.Call call, java.io.IOException e) {}
                    @Override public void onResponse(okhttp3.Call call, okhttp3.Response response) {
                        android.util.Log.d("AddItem", "Cleanup image: " + imagePath);
                    }
                });
        } catch (Exception ignored) {}
    }

    private int dp(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    /**
     * 根据规格和名称自动判断单位
     * 规格包含"盒"→盒, "瓶"→瓶, "包"→包, "袋"→袋, "罐"→罐, "箱"→箱, "套"→套, "件"→件
     * 名称包含"药"→盒, "饮料"/"水"→瓶, "零食"/"饼"→包
     * 默认不自动切换，让用户手动选择
     */
    private void autoDetectUnit() {
        if (etSpec == null || etUnit == null) return;
        String spec = etSpec.getText().toString().trim();
        String name = etName.getText().toString().trim();
        String combined = spec + " " + name;

        // 只在规格字段有内容时才自动判断
        if (spec.isEmpty()) return;

        String detectedUnit = null;

        // 优先从规格中匹配
        if (spec.contains("盒") || spec.contains("盒装")) detectedUnit = "盒";
        else if (spec.contains("瓶") || spec.contains("瓶装")) detectedUnit = "瓶";
        else if (spec.contains("包") || spec.contains("包裝") || spec.contains("袋") || spec.contains("袋装")) detectedUnit = "包";
        else if (spec.contains("罐") || spec.contains("罐装")) detectedUnit = "罐";
        else if (spec.contains("箱") || spec.contains("箱装")) detectedUnit = "箱";
        else if (spec.contains("套") || spec.contains("套装")) detectedUnit = "套";
        else if (spec.contains("件")) detectedUnit = "件";
        else if (spec.contains("支") || spec.contains("管")) detectedUnit = "个";

        // 从名称中匹配（当规格没有匹配到时）
        if (detectedUnit == null) {
            if (name.contains("药") || name.contains("胶囊") || name.contains("片剂")) detectedUnit = "盒";
            else if (name.contains("饮料") || name.contains("水") || name.contains("果汁") || name.contains("可乐")) detectedUnit = "瓶";
            else if (name.contains("饼干") || name.contains("薯片") || name.contains("巧克力")) detectedUnit = "包";
            else if (name.contains("洗衣液") || name.contains("洗发水") || name.contains("沐浴露")) detectedUnit = "瓶";
        }

        if (detectedUnit != null) {
            android.widget.ArrayAdapter<String> adapter = (android.widget.ArrayAdapter<String>) etUnit.getAdapter();
            if (adapter != null) {
                int pos = adapter.getPosition(detectedUnit);
                if (pos >= 0) {
                    etUnit.setSelection(pos);
                }
            }
        }
    }
}
