package com.example.vaccination.ui.admin;

import android.content.Context;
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

import com.example.vaccination.R;
import com.example.vaccination.model.AdminData;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class AdminAccountFragment extends Fragment {
    private static final String TAG = "AdminAccountFragment";
    private static final String PREF_NAME = "UserSession";
    private static final String SESSION_KEY_ID = "UserID";
    private static final String FIRESTORE_COLLECTION = "Admin";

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
        // Sử dụng layout fragment_account
        return inflater.inflate(R.layout.fragment_account, container, false);


    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ views - đảm bảo ID trong layout fragment_account.xml khớp
        tvAccountDetails = view.findViewById(R.id.tvAccountDetails);
        btnAccountLogout = view.findViewById(R.id.btnAccountLogout);
        progressBar = view.findViewById(R.id.progressBarAccount);
        btnChangePassword = view.findViewById(R.id.btnChangePassword);
        btnChangePassword.setVisibility(View.GONE);

        // Hiển thị thông tin cơ bản từ SharedPreferences trước
        displayLocalAdminInfo();

        // Tải dữ liệu chi tiết từ Firestore
        loadAdminDataFromFirestore();

        // Xử lý sự kiện đăng xuất
        btnAccountLogout.setOnClickListener(v -> handleLogout());
    }

    /**
     * Hiển thị thông tin cơ bản từ SharedPreferences
     */
    private void displayLocalAdminInfo() {
        String email = prefs.getString("Email", "N/A");
        String name = prefs.getString("FullName", "Administrator");

        String info = "Loading details...\n\n"
                + "👑ROLE: Administrator\n"
                + "👤 FULL NAME: " + name + "\n"
                + "📧 EMAIL: " + email + "\n"
                + "⏳ Updating data...";

        tvAccountDetails.setText(info);
    }

    /**
     * Tải dữ liệu chi tiết từ Firestore dựa trên Admin_ID
     */
    private void loadAdminDataFromFirestore() {
        String adminId = prefs.getString(SESSION_KEY_ID, null);
        if (adminId == null) {
            showErrorInfo("Error: Admin ID not found in session.");
            return;
        }

        showLoading(true);

        Log.d(TAG, "Loading admin data for ID: " + adminId);

        db.collection(FIRESTORE_COLLECTION)
                .whereEqualTo("Admin_ID", adminId)
                .get()
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;

                    showLoading(false);

                    if (task.isSuccessful() && task.getResult() != null) {
                        if (!task.getResult().isEmpty()) {
                            // Lấy document đầu tiên phù hợp
                            QueryDocumentSnapshot doc = (QueryDocumentSnapshot) task.getResult().getDocuments().get(0);
                            AdminData admin = doc.toObject(AdminData.class);
                            if (admin != null) {
                                Log.d(TAG, "Admin data loaded successfully: " + admin.getEmail());
                                updateAdminUI(admin);
                                updateSharedPreferences(admin);
                            } else {
                                Log.e(TAG, "Failed to convert document to AdminData object");
                                showErrorInfo("Error: Cannot read admin data.");
                            }
                        } else {
                            Log.e(TAG, "No admin found with ID: " + adminId);
                            showErrorInfo("Administrator information not found in the database.");
                        }
                    } else {
                        Exception exception = task.getException();
                        Log.e(TAG, "Error loading admin data: ", exception);
                        showErrorInfo("Database connection error:" +
                                (exception != null ? exception.getMessage() : "Unknown error"));
                    }
                });
    }

    /**
     * Cập nhật UI với thông tin từ AdminData
     */
    private void updateAdminUI(@NonNull AdminData admin) {
        String info = "👑 ROLE: " + getRoleDisplayText(admin.getRole()) + "\n"
                + "🆔 ADMIN ID: " + (admin.getAdminId() != null ? admin.getAdminId() : "N/A") + "\n"
                + "📧 EMAIL: " + (admin.getEmail() != null ? admin.getEmail() : "N/A") + "\n"
                + "📞 PHONE NUMBER: " + (admin.phone_number() != null ? admin.phone_number() : "Chưa cập nhật") + "\n"
                + "🔐 STATUS: " + getAccountStatusText(admin.getAccountStatus()) + "\n\n"
                + "💡 Information is retrieved from the system database.";

        tvAccountDetails.setText(info);
    }

    /**
     * Cập nhật SharedPreferences với thông tin mới nhất từ Firestore
     */
    private void updateSharedPreferences(@NonNull AdminData admin) {
        try {
            SharedPreferences.Editor editor = prefs.edit();
            if (admin.getEmail() != null) {
                editor.putString("Email", admin.getEmail());
            }
            if (admin.getRole() != null) {
                editor.putString("Role", admin.getRole());
            }
            if (admin.phone_number() != null) {
                editor.putString("Phone", admin.phone_number());
            }
            editor.apply();
            Log.d(TAG, "SharedPreferences updated successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error updating SharedPreferences: ", e);
        }
    }

    /**
     * Chuyển đổi role thành text hiển thị
     */
    private String getRoleDisplayText(String role) {
        if (role == null) return "Administrator\n";

        switch (role) {
            case "Admin":
                return "Administrator\n";
            case "SuperAdmin":
                return "SuperAdmin";
            case "Moderator":
                return "Moderator";
            default:
                return role;
        }
    }

    /**
     * Chuyển đổi trạng thái tài khoản thành text hiển thị
     */
    private String getAccountStatusText(String status) {
        if (status == null) return "Unknown";

        switch (status) {
            case "Active":
                return "✅ Active";
            case "Inactive":
                return "❌ Inactive";
            case "Pending":
                return "⏳ Pending approval";
            case "Suspended":
                return "🚫 Temporarily locked";
            case "Blocked":
                return "🔒Locked";
            default:
                return status;
        }
    }

    /**
     * Hiển thị thông tin lỗi
     */
    private void showErrorInfo(String errorMessage) {
        String email = prefs.getString("Email", "N/A");
        String name = prefs.getString("FullName", "Administrator\n");

        String info = "👑 ROLE: Administrator\n"
                + "👤 ID: " + name + "\n"
                + "📧 EMAIL: " + email + "\n";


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
        try {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).logoutUser();
            } else {
                Toast.makeText(requireContext(), "Error: AdminMainActivity not found.", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error during logout: ", e);
            Toast.makeText(requireContext(), "Error while logging out: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}