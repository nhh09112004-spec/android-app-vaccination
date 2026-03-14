package com.example.vaccination.ui.citizen;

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

import com.example.vaccination.ChangePasswordActivity;
import com.example.vaccination.MainActivity;
import com.example.vaccination.R;
import com.example.vaccination.model.Citizen;
import com.google.android.material.button.MaterialButton; // Import cho MaterialButton
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AccountFragment extends Fragment {
    private static final String TAG = "AccountFragment";
    private static final String PREF_NAME = "UserSession";
    private static final String SESSION_KEY_ID = "UserID";
    private static final String FIRESTORE_COLLECTION = "Citizen";
    private static final String DATE_FORMAT = "dd/MM/yyyy";

    private TextView tvAccountDetails;
    private MaterialButton btnAccountLogout;
    private MaterialButton btnChangePassword; // Khai báo theo loại MaterialButton trong XML
    private ProgressBar progressBar;

    private FirebaseFirestore db;
    private SharedPreferences prefs;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
        prefs = requireActivity().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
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

        // 1. Ánh xạ nút CHANGE PASSWORD
        // SỬ DỤNG ID ĐÚNG NHƯ TRONG XML: btnchangepassword
        btnChangePassword = view.findViewById(R.id.btnChangePassword);

        // Hiển thị thông tin cơ bản trước khi tải từ Firestore
        displayLocalCitizenInfo();

        // Tải dữ liệu chi tiết từ Firestore
        loadCitizenDataFromFirestore();

        // --- Xử lý sự kiện click ---

        // Xử lý sự kiện Đăng xuất
        btnAccountLogout.setOnClickListener(v -> handleLogout());

        // 2. KẾT NỐI NÚT ĐỔI MẬT KHẨU
        if (btnChangePassword != null) {
            btnChangePassword.setOnClickListener(v -> handlechangepassword());
        } else {
            Log.e(TAG, "Lỗi: Không tìm thấy nút btnchangepassword. Kiểm tra XML.");
        }
    }

    //---------------------------------------------------------

    private void displayLocalCitizenInfo() {
        String name = prefs.getString("FullName", "Citizen");
        String info = "Loading detailed information...\n"
                + "👤 Full Name: " + name + "\n"
                + "📧 Email: " + prefs.getString("Email", "N/A") + "\n"
                + "📞 Phone Number: " + prefs.getString("Phone", "N/A");
        tvAccountDetails.setText(info);
    }

    /**
     * Tải dữ liệu chi tiết từ Firestore và cập nhật UI.
     */
    private void loadCitizenDataFromFirestore() {
        String citizenId = prefs.getString(SESSION_KEY_ID, null);
        if (citizenId == null) {
            tvAccountDetails.setText("Error: Citizen ID not found.");
            return;
        }

        showLoading(true);

        db.collection(FIRESTORE_COLLECTION)
                .whereEqualTo("CitizenID", citizenId)
                .get()
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;

                    showLoading(false);
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        QueryDocumentSnapshot doc = (QueryDocumentSnapshot) task.getResult().getDocuments().get(0);
                        Citizen citizen = doc.toObject(Citizen.class);
                        if (citizen != null) {
                            updateCitizenUI(citizen);
                        } else {
                            Log.e(TAG, "Citizen object is null after Firestore mapping.");
                            tvAccountDetails.setText("Lỗi tải dữ liệu chi tiết.");
                        }
                    } else {
                        Toast.makeText(requireContext(), "Citizen data not found!", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Firestore result empty or failed for ID: " + citizenId, task.getException());
                        tvAccountDetails.setText("Error: Cannot connect or find data.");
                    }
                });
    }

    private void updateCitizenUI(@NonNull Citizen citizen) {
        String dobString = formatBirthDate(citizen.getDateOfBirth());

        // Hiển thị tất cả các thuộc tính của Model Citizen
        String info = "🆔 Citizen ID: " + citizen.getCitizenId() + "\n"
                + "👤 Full Name: " + citizen.getName() + "\n"
                + "📧 Email: " + citizen.getEmail() + "\n"
                + "📞 Phone Number: " + citizen.getPhoneNumber() + "\n"
                + "🏠 Address: " + citizen.getAddress() + "\n"
                + "🚻 Gender: " + citizen.getGender() + "\n"
                + "📅 Date: " + dobString + "\n"
                + "🔐 Account Status: " + citizen.getAccountStatus() + "\n"
                + "Role: " + citizen.getRole();

        tvAccountDetails.setText(info);
    }

    private String formatBirthDate(Date date) {
        if (date == null) return "N/A";
        try {
            SimpleDateFormat formatter = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
            return formatter.format(date);
        } catch (Exception e) {
            Log.e(TAG, "Lỗi định dạng ngày sinh: ", e);
            return "Corrupted data";
        }
    }

    private void showLoading(boolean isLoading) {
        if (progressBar != null) {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        // Vô hiệu hóa nút khi đang tải
        if (btnAccountLogout != null) {
            btnAccountLogout.setEnabled(!isLoading);
        }
        if (btnChangePassword != null) {
            btnChangePassword.setEnabled(!isLoading);
        }
    }

    private void handleLogout() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();

        Toast.makeText(requireContext(), "Logged out!", Toast.LENGTH_SHORT).show();
        // Chuyển về MainActivity và xóa các Activity cũ
        Intent intent = new Intent(requireActivity(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    /**
     * Khởi chạy ChangePasswordActivity và truyền CitizenID.
     */
    private void handlechangepassword(){
        // Lấy ID người dùng (CitizenID) đã lưu trong session
        String currentUserId = prefs.getString(SESSION_KEY_ID, null);

        if (currentUserId == null || currentUserId.isEmpty()) {
            Toast.makeText(requireContext(), "Error: User ID not found for password change.", Toast.LENGTH_LONG).show();
            return;
        }

        // Tạo Intent để gọi ChangePasswordActivity
        Intent intent = new Intent(requireActivity(), ChangePasswordActivity.class);

        // Truyền ID người dùng để Activity đổi mật khẩu có thể fetch và cập nhật đúng tài liệu
        intent.putExtra(ChangePasswordActivity.EXTRA_DOCUMENT_ID, currentUserId);

        startActivity(intent);
    }
}