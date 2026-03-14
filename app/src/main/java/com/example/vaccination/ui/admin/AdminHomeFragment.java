package com.example.vaccination.ui.admin;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.vaccination.R;
// Import các thư viện Firebase và Model cần thiết
import com.example.vaccination.model.VaccinationReceipt;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.example.vaccination.MainActivity; // Giả định MainActivity là nơi đăng nhập/khởi đầu

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;

import static android.content.Context.MODE_PRIVATE;

// Giả định AdminMainActivity là Activity chứa Fragment này (dùng cho Logout)
// Nếu Activity của bạn tên khác, hãy đổi AdminMainActivity thành tên đó.
// class AdminMainActivity {}

public class AdminHomeFragment extends Fragment {

    private static final String TAG = "AdminHomeFragment";
    private static final String PREF_NAME = "UserSession";
    private static final String COLLECTION_CITIZEN = "Citizen";
    private static final String COLLECTION_RECEIPT = "Vaccination_Receipt";
    private static final String PAYMENT_STATUS_PAID = "Paid";


    // Khai báo cho thống kê
    private TextView tvUserCount;
    private TextView tvRevenueValue;
    private FirebaseFirestore db;


    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // ⭐ Giữ nguyên layout bạn đã định nghĩa ⭐
        View view = inflater.inflate(R.layout.activity_admin, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Lấy thông tin người dùng từ SharedPreferences
        SharedPreferences prefs = requireActivity().getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String fullName = prefs.getString("FullName", "Administrator");

        // --- ÁNH XẠ CÁC VIEW ---

        // 1. Cập nhật Text Chào mừng
        TextView tvWelcome = view.findViewById(R.id.tv_admin_welcome);
        tvWelcome.setText("Hello, Administrator , " + fullName + "!");

        // Ánh xạ các TextView thống kê
        tvUserCount = view.findViewById(R.id.tv_user_count);
        tvRevenueValue = view.findViewById(R.id.tv_revenue_value);

        // --- TẢI DỮ LIỆU THỐNG KÊ ---
        loadUserCount();
        loadTotalRevenue();

        // --- XỬ LÝ SỰ KIỆN BUTTON CŨ ---

        // 2. Thiết lập Button Quản lý kho
        Button btnInventory = view.findViewById(R.id.btn_open_inventory);
        btnInventory.setOnClickListener(v -> {
            // Giả định InventoryActivity tồn tại
             Intent intent = new Intent(requireActivity(), InventoryActivity.class);
             startActivity(intent);
        });

        // mở trang quản lý tài khoản
        Button btnmanageraccount = view.findViewById(R.id.btn_manager_account);
        btnmanageraccount.setOnClickListener(v -> {
            // Giả định UserManagementActivity tồn tại
             Intent intent = new Intent(requireActivity(), UserManagementActivity.class);
             startActivity(intent);

        });

        // mở trang thống kê hệ thống (vẫn giữ lại)
        Button btnthongke = view.findViewById(R.id.btn_thongke);
        btnthongke.setOnClickListener(v -> {

             Intent intent = new Intent(requireActivity(), AnalyticsActivity.class);
             startActivity(intent);

        });

        // 3. Thiết lập Button Thêm Vaccine
        Button btnAddVaccine = view.findViewById(R.id.btn_add_vaccine); // cần thêm id này trong layout
        btnAddVaccine.setOnClickListener(v -> {
            Intent intent = new Intent(requireActivity(), AddVaccineActivity.class);
            startActivity(intent);
        });

        Button btnAddClinic = view.findViewById(R.id.btn_add_clinic); // cần thêm id này trong layout
        btnAddClinic.setOnClickListener(v -> {
            Intent intent = new Intent(requireActivity(), AddClinicActivity.class);
            startActivity(intent);
        });


        // 3. Thiết lập Button Đăng Xuất
        Button btnLogout = view.findViewById(R.id.btn_admin_logout);
        btnLogout.setOnClickListener(v -> {
            // Gọi phương thức logout của Activity chứa Fragment (AdminMainActivity)
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).logoutUser();
            } else {
                // Xóa session và chuyển về màn hình chính nếu Activity không khớp
                SharedPreferences.Editor editor = prefs.edit();
                editor.clear();
                editor.apply();
                Intent intent = new Intent(requireActivity(), MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                requireActivity().finish();
            }
        });
    }

    //=========================================================
    // ⭐ PHƯƠNG THỨC TÍNH TOÁN VÀ HIỂN THỊ THỐNG KÊ ⭐
    //=========================================================

    /**
     * Tải tổng số người dùng từ collection Citizen.
     */
    private void loadUserCount() {
        db.collection(COLLECTION_CITIZEN)
                .get()
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;

                    if (task.isSuccessful() && task.getResult() != null) {
                        int count = task.getResult().size();
                        tvUserCount.setText(formatCount(count));
                    } else {
                        Log.e(TAG, "Lỗi khi đếm người dùng:", task.getException());
                        tvUserCount.setText("Eror!");
                    }
                });
    }

    /**
     * Tải và tính toán tổng doanh thu từ collection Vaccination_Receipt.
     * Chỉ tính những hóa đơn có Payment Status là "Paid".
     */
    private void loadTotalRevenue() {
        db.collection(COLLECTION_RECEIPT)
                .whereEqualTo("Payment Status", PAYMENT_STATUS_PAID)
                .get()
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;

                    if (task.isSuccessful() && task.getResult() != null) {
                        long totalRevenue = 0;

                        for (QueryDocumentSnapshot document : task.getResult()) {
                            // Ánh xạ sang model hoặc lấy trực tiếp trường 'price'
                            // Dùng try-catch để an toàn nếu trường price không phải là long
                            try {
                                VaccinationReceipt receipt = document.toObject(VaccinationReceipt.class);
                                totalRevenue += receipt.getPrice();
                            } catch (Exception e) {
                                Log.w(TAG, "Lỗi mapping hoặc lấy giá từ hóa đơn: " + document.getId(), e);
                            }
                        }

                        tvRevenueValue.setText(formatCurrency(totalRevenue));
                    } else {
                        Log.e(TAG, "Lỗi khi tính doanh thu:", task.getException());
                        tvRevenueValue.setText("Error!");
                    }
                });
    }

    /**
     * Định dạng số lượng (ví dụ: 15452 -> 15,452).
     */
    private String formatCount(int count) {
        NumberFormat formatter = NumberFormat.getNumberInstance(Locale.US);
        return formatter.format(count);
    }

    /**
     * Định dạng tiền tệ sang dạng Việt Nam Đồng (VNĐ).
     */
    private String formatCurrency(long amount) {
        // Sử dụng Locale Việt Nam để định dạng dấu chấm/phẩy chính xác
        DecimalFormat formatter = (DecimalFormat) NumberFormat.getInstance(new Locale("vi", "VN"));

        // Nếu số quá lớn (từ 1 tỷ trở lên)
        if (amount >= 1_000_000_000L) {
            double billion = amount / 1_000_000_000.0;
            // Định dạng số tỷ với 2 chữ số thập phân, ví dụ: 1.25 Tỷ VNĐ
            return String.format(Locale.getDefault(), "%,.2f Tỷ VNĐ", billion);
        }

        // Nếu nhỏ hơn 1 tỷ, định dạng thông thường: 1.200.000 VNĐ
        formatter.applyPattern("#,###");
        return formatter.format(amount) + "";
    }
}