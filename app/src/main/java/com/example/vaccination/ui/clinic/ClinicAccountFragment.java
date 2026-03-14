package com.example.vaccination.ui.clinic;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.vaccination.MainActivity;
import com.example.vaccination.R;
import com.example.vaccination.model.Clinic; // ⭐ ĐÃ SỬ DỤNG MODEL CLINIC
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class ClinicAccountFragment extends Fragment {
    private static final String TAG = "ClinicAccountFragment";
    private static final String PREF_NAME = "UserSession";
    // ⭐ ĐÃ ĐỔI KEY DÀNH CHO ID PHÒNG KHÁM
    private static final String SESSION_KEY_CLINIC_ID = "ClinicID";
    // ⭐ ĐÃ ĐỔI COLLECTION THÀNH "Clinic"
    private static final String FIRESTORE_COLLECTION = "Clinic";

    private TextView tvAccountDetails;
    private Button btnAccountLogout;
    private MaterialButton btnChangePassword;
    private ProgressBar progressBar;

    private SharedPreferences prefs;
    private FirebaseFirestore db;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = requireActivity().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        db = FirebaseFirestore.getInstance();



    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_account, container, false);

    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvAccountDetails = view.findViewById(R.id.tvAccountDetails);
        btnAccountLogout = view.findViewById(R.id.btnAccountLogout);
        progressBar = view.findViewById(R.id.progressBarAccount);
        btnChangePassword = view.findViewById(R.id.btnChangePassword);
        btnChangePassword.setVisibility(View.GONE);

        // Hiển thị thông tin cơ bản từ SharedPreferences trước
        displayLocalClinicInfo();

        // Tải dữ liệu chi tiết từ Firestore
        loadClinicDataFromFirestore(); // ⭐ ĐỔI TÊN HÀM

        // Xử lý sự kiện đăng xuất
        btnAccountLogout.setOnClickListener(v -> handleLogout());
    }

    /**
     * Hiển thị thông tin cơ bản từ SharedPreferences
     */
    private void displayLocalClinicInfo() { // ⭐ ĐỔI TÊN HÀM
        String email = prefs.getString("Email", "N/A");
        String name = prefs.getString("FullName", "Phòng khám");
        String clinicId = prefs.getString("ClinicID", "N/A");

        String info = "Loading details...\n\n"
                + "👑 ROLE: Staff\n"
                + "🏥 CLINIC ID: " + clinicId + "\n"
                + "👤 FULL NAME: " + name + "\n"
                + "⏳ Updating data...";

        tvAccountDetails.setText(info);
    }

    /**
     * Tải dữ liệu chi tiết từ Firestore dựa trên ClinicID
     */
    private void loadClinicDataFromFirestore() { // ⭐ ĐỔI TÊN HÀM
        String clinicId = prefs.getString(SESSION_KEY_CLINIC_ID, null);
        if (clinicId == null) {
            showErrorInfo("Lỗi: Không tìm thấy ID phòng khám trong session.");
            return;
        }

        showLoading(true);

        Log.d(TAG, "Loading clinic data for ID: " + clinicId);

        // ⭐ TRUY VẤN TRỰC TIẾP DOCUMENT CÓ ID LÀ ClinicId
        db.collection(FIRESTORE_COLLECTION)
                .document(clinicId)
                .get()
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;

                    showLoading(false);

                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {

                        Clinic clinic = task.getResult().toObject(Clinic.class); // ⭐ SỬ DỤNG MODEL CLINIC

                        if (clinic != null) {
                            Log.d(TAG, "Clinic data loaded successfully: " + clinic.getClinicName());
                            updateClinicUI(clinic); // ⭐ GỌI HÀM CẬP NHẬT MỚI
                            updateSharedPreferences(clinic);
                        } else {
                            Log.e(TAG, "Failed to convert document to Clinic object");
                            showErrorInfo("Lỗi: Không thể đọc dữ liệu phòng khám.");
                        }
                    } else {
                        Exception exception = task.getException();
                        Log.e(TAG, "Error loading clinic data: ", exception);
                        showErrorInfo("Lỗi kết nối CSDL: " +
                                (exception != null ? exception.getMessage() : "Unknown error"));
                    }
                });
    }

    /**
     * Cập nhật UI với thông tin từ Clinic Model
     */
    private void updateClinicUI(@NonNull Clinic clinic) { // ⭐ ĐỔI TÊN VÀ THAM SỐ
        // Giả sử tên nhân viên (FullName) đã được lưu từ lúc đăng nhập,
        // ở đây chỉ hiển thị thông tin của phòng khám (cơ sở y tế)

        String staffName = prefs.getString("FullName", "Clinic staff");
        String status = "Active"; // Giả sử tài khoản nhân viên/clinic đang Active

        String info = "👑 ROLE: Staff\n"
                + "👤 STAFF NAME: " + staffName + "\n"
                + "🏥 CLINIC NAME: " + (clinic.getClinicName() != null ? clinic.getClinicName() : "N/A") + "\n"
                + "🆔 CLINIC ID: " + (clinic.getClinicID() != null ? clinic.getClinicID() : "N/A") + "\n"
                + "📍 ADDRESS: " + (clinic.getAddress() != null ? clinic.getAddress() : "Not updated yet") + "\n"
                + "📞 PHONE NUMBER: " + (clinic.getPhoneNumber() != null ? clinic.getPhoneNumber() : "Not updated yet") + "\n"
                + "🔐 STATUS: ✅ " + status + "\n\n"
                + "💡 Information is retrieved from the system database.";

        tvAccountDetails.setText(info);
    }

    /**
     * Cập nhật SharedPreferences với thông tin mới nhất từ Clinic Model
     */
    private void updateSharedPreferences(@NonNull Clinic clinic) {
        try {
            SharedPreferences.Editor editor = prefs.edit();
            if (clinic.getClinicEmail() != null) {
                editor.putString("Email", clinic.getClinicEmail());
            }
            if (clinic.getClinicName() != null) {
                editor.putString("ClinicName", clinic.getClinicName());
            }
            if (clinic.getPhoneNumber() != null) {
                editor.putString("Phone", clinic.getPhoneNumber());
            }
            editor.apply();
            Log.d(TAG, "SharedPreferences updated successfully with Clinic details");
        } catch (Exception e) {
            Log.e(TAG, "Error updating SharedPreferences: ", e);
        }
    }

    /**
     * Hiển thị thông tin lỗi
     */
    private void showErrorInfo(String errorMessage) {
        String email = prefs.getString("Email", "N/A");
        String name = prefs.getString("FullName", "Clinic");

        String info = "👑 ROLE: Staff\n"
                + "👤 FULL NAME: " + name + "\n";


        tvAccountDetails.setText(info);
    }

    /**
     * Hiển thị/ẩn loading
     */
    private void showLoading(boolean isLoading) {
        if (progressBar != null) {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        if (btnAccountLogout != null) {
            btnAccountLogout.setEnabled(!isLoading);
        }
    }

    /**
     * Xử lý đăng xuất - gọi phương thức từ Activity
     */
    private void handleLogout() {
        if (getActivity() instanceof ClinicHomeActivity) {
            ((ClinicHomeActivity) getActivity()).logoutUser();
        } else {
            Toast.makeText(requireContext(), "Logout failed. Try again later.", Toast.LENGTH_SHORT).show();
        }
    }
}