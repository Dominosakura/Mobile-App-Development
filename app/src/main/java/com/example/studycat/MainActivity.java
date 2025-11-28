package com.example.studycat;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ViewPager mViewPager;
    private BottomNavigationView mBottomNavigationView;

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences prefs = newBase.getSharedPreferences("AppSettings", MODE_PRIVATE);
        String lang = prefs.getString("language", "en");

        Context context = LocaleHelper.setLocale(newBase, lang);
        super.attachBaseContext(context);
    }



    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // 🔸 1️⃣ Xin quyền thông báo (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 100);
            }
        }


        setContentView(R.layout.activity_main);

        mViewPager = findViewById(R.id.view_pager);
        mBottomNavigationView = findViewById(R.id.bottom_navigation);

        // 🔹 Adapter quản lý các Fragment
        ViewPagerAdapter adapter = new ViewPagerAdapter(
                getSupportFragmentManager(),
                FragmentStatePagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT
        );
        mViewPager.setAdapter(adapter);
        mViewPager.setOffscreenPageLimit(4);

        // 🔹 Khi vuốt trang
        mViewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) { }
            @Override public void onPageScrollStateChanged(int state) { }

            @Override
            public void onPageSelected(int position) {
                switch (position) {
                    case 0: mBottomNavigationView.getMenu().findItem(R.id.menu_tab_1).setChecked(true); break;
                    case 1: mBottomNavigationView.getMenu().findItem(R.id.menu_tab_2).setChecked(true); break;
                    case 2: mBottomNavigationView.getMenu().findItem(R.id.menu_tab_3).setChecked(true); break;
                    case 3: mBottomNavigationView.getMenu().findItem(R.id.menu_tab_4).setChecked(true); break;
                }
            }
        });

        // 🔹 Khi chọn tab ở BottomNavigation
        mBottomNavigationView.setOnNavigationItemSelectedListener(
                new BottomNavigationView.OnNavigationItemSelectedListener() {
                    @Override
                    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                        int id = item.getItemId();

                        if (id == R.id.menu_tab_1) {
                            mViewPager.setCurrentItem(0);
                            reloadFragment(0);
                        } else if (id == R.id.menu_tab_2) {
                            mViewPager.setCurrentItem(1);
                        } else if (id == R.id.menu_tab_3) {
                            mViewPager.setCurrentItem(2);
                        } else if (id == R.id.menu_tab_4) {
                            mViewPager.setCurrentItem(3);
                        }

                        return true;
                    }
                });
    }

    // 🔄 Hàm reload Fragment (dùng khi bấm lại tab 1)
    private void reloadFragment(int index) {
        Fragment fragment = getSupportFragmentManager()
                .findFragmentByTag("android:switcher:" + R.id.view_pager + ":" + index);

        if (fragment != null && fragment instanceof Tab1Fragment) {
            ((Tab1Fragment) fragment).reloadData(); // Gọi hàm trong Tab1Fragment
        }
    }


}
