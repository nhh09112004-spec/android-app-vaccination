package com.example.vaccination;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.example.vaccination.model.AdminData;
import com.example.vaccination.model.Citizen;
import com.example.vaccination.model.ClinicAccount;
import com.example.vaccination.ui.admin.AdminMainActivity;
import com.example.vaccination.ui.citizen.MainMenuActivity;
import com.example.vaccination.ui.clinic.ClinicHomeActivity;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String PREF_NAME = "UserSession";
    private static final String DATE_FORMAT = "dd/MM/yyyy";
    private static final String COL_ADMIN = "admin_data";
    private static final String FIELD_ADMIN_EMAIL = "Email";
    private static final String COL_CLINIC = "clinic_accounts";
    private static final String FIELD_CLINIC_USERNAME = "User_Name";
    private static final String COL_CITIZEN = "Citizen";
    private static final String FIELD_CITIZEN_EMAIL = "Email";


    private final int[] imageResources = {
            R.drawable.vaccine_banner_1,
            R.drawable.vaccine_banner_2,
            R.drawable.vaccine_banner_3
    };

    private EditText edtEmail;
    private EditText edtPassword;
    private Button btnLogin;
    private TextView tvRegisterLink;

    private ProgressBar progressBar;
    private LinearLayout imageContainerLayout;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();
        setupViews();
        setupHorizontalImageScroll();

        String loggedInRole = getLoggedInRole();
        if (!loggedInRole.isEmpty()) {
            redirectToHome(loggedInRole);
            return;
        }

        // 2. Thiết lập Listener cho nút Login
        btnLogin.setOnClickListener(v -> handleLogin());

        // NEW: Thiết lập Listener cho liên kết Đăng ký
        if (tvRegisterLink != null) {
            tvRegisterLink.setOnClickListener(v -> {
                // Chuyển sang RegisterActivity
                Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
                startActivity(intent);
            });
        }
    }

    private void setupViews() {

        edtEmail = findViewById(R.id.edt_email);
        edtPassword = findViewById(R.id.edt_password);
        btnLogin = findViewById(R.id.btn_login);
        tvRegisterLink = findViewById(R.id.btn_register);
        progressBar = findViewById(R.id.loading_indicator);
        imageContainerLayout = findViewById(R.id.image_container_layout);


    }

    /**
     * Thêm các ImageView vào LinearLayout bên trong HorizontalScrollView.
     */
    private void setupHorizontalImageScroll() {
        imageContainerLayout.removeAllViews();

        for (int resId : imageResources) {
            ImageView imageView = new ImageView(this);

            // Thiết lập LayoutParams: Rộng 300dp, Cao MATCH_PARENT
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    dpToPx(300),
                    LinearLayout.LayoutParams.MATCH_PARENT
            );
            params.setMargins(dpToPx(8), 0, dpToPx(8), 0);
            imageView.setLayoutParams(params);

            // Thiết lập ảnh và kiểu hiển thị
            imageView.setImageResource(resId);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setAdjustViewBounds(true);

            imageContainerLayout.addView(imageView);
        }
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    private String getLoggedInRole() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        return prefs.getString("Role", "");
    }

    private void handleLogin() {
        String inputId = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString().trim();

        if (inputId.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter ID/Email and Password", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true, null);


        checkAdminAccount(inputId, password);
    }

    private void checkAdminAccount(@NonNull String email, @NonNull String password) {
        db.collection(COL_ADMIN)
                .whereEqualTo(FIELD_ADMIN_EMAIL, email)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && !task.getResult().isEmpty()) {
                        DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                        AdminData admin = doc.toObject(AdminData.class);

                        if (admin != null && password.equals(admin.getPassword())) {
                            processSuccessfulLogin(admin.getAdminId(), "Admin", admin.getAdminId());
                            return;
                        }
                    }

                    checkClinicAccount(email, password);
                });
    }

    private void checkClinicAccount(@NonNull String username, @NonNull String password) {

        db.collection(COL_CLINIC)
                .whereEqualTo(FIELD_CLINIC_USERNAME, username)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && !task.getResult().isEmpty()) {
                        DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                        ClinicAccount clinic = doc.toObject(ClinicAccount.class);

                        if (clinic != null && password.equals(clinic.getPassword())) {

                            processSuccessfulLogin(clinic.getAccountId(), "Staff", clinic.getFullName());
                            return;
                        }
                    }

                    checkCitizenAccount(username, password);
                });
    }

    private void checkCitizenAccount(@NonNull String email, @NonNull String password) {
        db.collection(COL_CITIZEN)
                .whereEqualTo(FIELD_CITIZEN_EMAIL, email)
                .get()
                .addOnCompleteListener(task -> {
                    showLoading(false, null);
                    if (task.isSuccessful() && !task.getResult().isEmpty()) {
                        DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                        Citizen citizen = doc.toObject(Citizen.class);

                        if (citizen == null) {
                            handleLoginFailure("❌No account found with this ID/Email.");
                            return;
                        }

                        // 🧱 Kiểm tra nếu tài khoản bị khóa
                        String status = doc.getString("Account_Status");
                        if (status != null && status.equalsIgnoreCase("Banned")) {
                            handleLoginFailure("🚫 This account has been banned. Please contact support.");
                            return;
                        }

                        // ✅ Kiểm tra mật khẩu đúng
                        if (password.equals(citizen.getPassword())) {
                            processSuccessfulLogin(citizen.getCitizenId(), "Citizen", citizen.getName());
                        } else {
                            handleLoginFailure("❌Incorrect Username/Email or Password.");
                        }

                    } else {
                        handleLoginFailure("❌No account found with this ID/Email.");
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false, null);
                    handleLoginFailure("⚠️ Firestore connection error: " + e.getMessage());
                    Log.e(TAG, "Lỗi Firestore", e);
                });
    }

    private void processSuccessfulLogin(@NonNull String userId, @NonNull String role, @NonNull String fullName) {
        // Thông báo thành công qua Toast
        Toast.makeText(this, "✅" + role, Toast.LENGTH_SHORT).show();
        saveUserToLocal(userId, role, fullName);
        redirectToHome(role);
    }

    private void saveUserToLocal(@NonNull String userId, @NonNull String role, @NonNull String fullName) {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("UserID", userId);
        editor.putString("Role", role);
        editor.putString("FullName", fullName);
        editor.apply();
        Log.d(TAG, "Thông tin người dùng (" + role + ") đã được lưu cục bộ.");
    }

    private void redirectToHome(String role) {
        Class<?> destinationActivity;
        if (role.equals("Admin")) {
            destinationActivity = AdminMainActivity.class;
        } else if (role.equals("Staff")) {
            destinationActivity = ClinicHomeActivity.class;
        } else {
            destinationActivity = MainMenuActivity.class;
        }

        Intent intent = new Intent(MainActivity.this, destinationActivity);
        startActivity(intent);
        finish();
    }


    private void handleLoginFailure(String message) {
        // Chỉ hiển thị thông báo lỗi qua Toast
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        Log.d(TAG, message);
    }

    private void showLoading(boolean isLoading, String message) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!isLoading);
        edtEmail.setEnabled(!isLoading);
        edtPassword.setEnabled(!isLoading);
    }
}
