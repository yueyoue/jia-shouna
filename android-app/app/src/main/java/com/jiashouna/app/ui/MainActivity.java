package com.jiashouna.app.ui;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.jiashouna.app.R;
import com.jiashouna.app.ui.fragment.HomeFragment;
import com.jiashouna.app.ui.fragment.SpacesFragment;
import com.jiashouna.app.ui.fragment.RemindersFragment;
import com.jiashouna.app.ui.fragment.ProfileFragment;
import com.jiashouna.app.ui.fragment.DressingRoomFragment;

public class MainActivity extends BaseActivity {
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottom_nav);

        // 默认显示首页；支持首页提醒入口指定 Tab
        if (savedInstanceState == null) {
            String openTab = getIntent().getStringExtra("open_tab");
            if ("reminders".equals(openTab)) {
                loadFragment(new RemindersFragment());
                bottomNav.setSelectedItemId(R.id.nav_reminders);
            } else if ("spaces".equals(openTab)) {
                loadFragment(new SpacesFragment());
                bottomNav.setSelectedItemId(R.id.nav_spaces);
            } else {
                loadFragment(new HomeFragment());
            }
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                loadFragment(new HomeFragment());
                return true;
            } else if (id == R.id.nav_spaces) {
                loadFragment(new SpacesFragment());
                return true;
            } else if (id == R.id.nav_outfit) {
                loadFragment(new DressingRoomFragment());
                return true;
            } else if (id == R.id.nav_reminders) {
                loadFragment(new RemindersFragment());
                return true;
            } else if (id == R.id.nav_profile) {
                loadFragment(new ProfileFragment());
                return true;
            }
            return false;
        });


    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}
