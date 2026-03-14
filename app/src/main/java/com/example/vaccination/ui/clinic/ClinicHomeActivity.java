package com.example.vaccination.ui.clinic;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.vaccination.MainActivity;
import com.example.vaccination.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

// ⭐ IMPORTS CẦN THIẾT CHO CHỨC NĂNG MỚI
import com.example.vaccination.dialog.ConfirmationDialogFragment;
import com.example.vaccination.model.Appointment;
import com.example.vaccination.model.Citizen;
import com.example.vaccination.model.Clinic;

import java.util.Date;

public class ClinicHomeActivity extends AppCompatActivity
        implements ClinicCheckinManager.CheckinDataCallback,
        ConfirmationDialogFragment.ConfirmationListener { // Đã implement ConfirmationListener

    private static final String TAG = "ClinicHomeActivity";
    private static final String PREF_NAME = "UserSession";
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;

    private BottomNavigationView bottomNavigationView;
    private ClinicCheckinManager checkinManager;

    private final Fragment clinicHomeFragment = new ClinicHomeFragment();
    private final Fragment clinicAccountFragment = new ClinicAccountFragment();
    private final Fragment ClinicCampaignFragment = new ClinicCampaignFragment();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main_menu_clinic);

        // Khởi tạo CheckinManager
        // Đảm bảo ClinicCheckinManager có tham số context
        checkinManager = new ClinicCheckinManager(this);

        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String role = prefs.getString("Role", "");
        String fullName = prefs.getString("FullName", "Staff");

        if (!role.equals("Staff")) {
            Toast.makeText(this, "Access Denied! Please log in again.", Toast.LENGTH_LONG).show();
            logoutUser();
            return;
        }

        // -----------------------------------------------------------------
        // LOGIC BOTTOM NAVIGATION & FRAGMENT
        // -----------------------------------------------------------------

        bottomNavigationView = findViewById(R.id.bottom_navigation);

        bottomNavigationView.setOnItemSelectedListener(this::onNavigationItemSelected);

        if (savedInstanceState == null) {

            loadFragment(clinicHomeFragment);

            bottomNavigationView.setSelectedItemId(R.id.nav_home_admin);
        }
    }

    private boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.nav_home_admin) {
            loadFragment(clinicHomeFragment);
            return true;
        }


        if (itemId == R.id.nav_home_admin) {
            // Trường hợp này đã được xử lý ở trên, có thể xóa dòng này nếu không cần
            return true;
        }

        else if (itemId == R.id.nav_chekin) {
            checkCameraPermissionAndLaunch();
            return false; // Trả về false để không thay đổi trạng thái chọn của Bottom Bar
        }


        else if (itemId == R.id.nav_accountClinic) {
            loadFragment(clinicAccountFragment);
            return true;
        }
        if (itemId == R.id.nav_Campaign) {
            loadFragment(ClinicCampaignFragment);
            return true;
        }

        return false;
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }



    private void checkCameraPermissionAndLaunch() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.CAMERA},
                        CAMERA_PERMISSION_REQUEST_CODE);
            } else {
                startQrScanner();
            }
        } else {
            startQrScanner();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startQrScanner();
            } else {
                Toast.makeText(this, "The application requires Camera permission for Check-in.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // -----------------------------------------------------------------
    // LOGIC QR SCANNER
    // -----------------------------------------------------------------

    public void startQrScanner() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setPrompt("Scan Appointment QR Code");
        integrator.setBeepEnabled(false);
        integrator.setOrientationLocked(true);
        integrator.initiateScan();
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);

        if (result != null) {
            if (result.getContents() == null) {
                Toast.makeText(this, "Scan Cancelled", Toast.LENGTH_LONG).show();
            } else {
                String scannedAppointmentID = result.getContents();
                Toast.makeText(this, "QR Scanned: " + scannedAppointmentID, Toast.LENGTH_SHORT).show();

                // Gọi phương thức xử lý check-in với tham số callback (this)
                if (checkinManager != null) {
                    checkinManager.processVaccinationCheckin(scannedAppointmentID, this);
                } else {
                    Toast.makeText(this, "Error initializing Check-in system.", Toast.LENGTH_LONG).show();
                }
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    // -----------------------------------------------------------------
    // LOGIC CALLBACK TỪ MANAGER (ClinicCheckinManager.CheckinDataCallback)
    // -----------------------------------------------------------------

    @Override
    public void onSuccess(Appointment appointment, Citizen citizen, Clinic clinic, String recordID) {
        // Dữ liệu truy vấn thành công. Hiển thị Dialog xác nhận.

        if (isFinishing() || isDestroyed()) return;

        ConfirmationDialogFragment dialog =
                ConfirmationDialogFragment.newInstance(appointment, citizen, clinic, recordID);

        dialog.setConfirmationListener(this);

        dialog.show(getSupportFragmentManager(), "ConfirmationDialog");
    }

    @Override
    public void onFailure(String message) {
        // Hiển thị thông báo lỗi nếu truy vấn thất bại
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // -----------------------------------------------------------------
    // LOGIC CALLBACK TỪ DIALOG (ConfirmationDialogFragment.ConfirmationListener)
    // ⭐ ĐÃ SỬA: Triển khai đúng interface mới với 5 tham số.
    // -----------------------------------------------------------------

    @Override
    public void onConfirmed(Appointment appointment, Citizen citizen, Clinic clinic, String recordID, Date actualInjectionDate) {

        Log.d(TAG, "Confirmation received. Actual Injection Date: " + actualInjectionDate);

        if (checkinManager != null) {
            // Thay thế performBatchWrite cũ bằng phương thức xử lý nghiệp vụ mới
            // Phương thức này sẽ kiểm tra số mũi, lưu records, và tự động đặt lịch.
            checkinManager.performFinalVaccinationProcess(
                    appointment,
                    citizen,
                    clinic,
                    recordID,
                    actualInjectionDate
            );
            Toast.makeText(this, "Processing files, please wait...", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Check-in System Error", Toast.LENGTH_LONG).show();
        }
    }

    public void logoutUser() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        prefs.edit().clear().apply();

        Intent intent = new Intent(ClinicHomeActivity.this, MainActivity.class);

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}