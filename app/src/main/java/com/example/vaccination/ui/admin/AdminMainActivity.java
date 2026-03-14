package com.example.vaccination.ui.admin;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.vaccination.MainActivity;
import com.example.vaccination.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public class AdminMainActivity extends AppCompatActivity {

    private static final String PREF_NAME = "UserSession";
    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ⭐ Sử dụng layout chứa FrameLayout và BottomNavigationView ⭐
        setContentView(R.layout.activity_main_menu_admin);

        // 1. Kiểm tra vai trò người dùng
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String role = prefs.getString("Role", "");

        if (!role.equals("Admin")) {
            Toast.makeText(this, "Access denied! Please log in again.", Toast.LENGTH_LONG).show();
            logoutUser();
            return;
        }

        // 2. Khởi tạo BottomNavigationView và thiết lập Listener
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Thiết lập sự kiện khi chọn menu item
        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();
                Fragment selectedFragment = null;

                if (itemId == R.id.nav_home_admin) {
                    selectedFragment = new AdminHomeFragment();
                } else if (itemId == R.id.nav_account) {

                    selectedFragment = new AdminAccountFragment();
                }

                else if (itemId == R.id.nav_vaccine) {

                    selectedFragment = new AdminVaccineFragment();
                }

                else if (itemId == R.id.nav_clinic) {

                    selectedFragment = new AdminClinicFragment();
                }

                if (selectedFragment != null) {
                    replaceFragment(selectedFragment);
                    return true;
                }
                return false;
            }
        });

        // 3. Tải Fragment mặc định (Trang Chủ) khi Activity khởi động
        if (savedInstanceState == null) {
            bottomNavigationView.setSelectedItemId(R.id.nav_home_admin);
        }
    }

    private void replaceFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
        // Thay thế nội dung trong FrameLayout bằng Fragment mới
        fragmentTransaction.replace(R.id.fragment_container, fragment);
        fragmentTransaction.commit();
    }

    // Phương thức logout giữ nguyên
    public void logoutUser() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        prefs.edit().clear().apply();

        Intent intent = new Intent(AdminMainActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // Fragment Tạm thời cho các tab chưa có nội dung
    public static class PlaceholderFragment extends Fragment {
        private final String title;
        public PlaceholderFragment(String title) {
            this.title = title;
        }

        @Override
        public android.view.View onCreateView(android.view.LayoutInflater inflater, android.view.ViewGroup container,
                                              Bundle savedInstanceState) {
            // Tạo một TextView đơn giản để hiển thị tên tab
            TextView textView = new TextView(getContext());
            textView.setText(title);
            textView.setGravity(android.view.Gravity.CENTER);
            textView.setLayoutParams(new android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT));
            return textView;
        }
    }
}
