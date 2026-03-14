package com.example.vaccination.adapter;


import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vaccination.R;
import com.example.vaccination.model.Citizen;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;


public class CitizenAdapter extends RecyclerView.Adapter<CitizenAdapter.UserViewHolder> {

    private ArrayList<Citizen> userList;
    private FirebaseFirestore db;

    public CitizenAdapter(ArrayList<Citizen> userList) {
        this.userList = userList;
        // Khởi tạo FirebaseFirestore instance
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Sử dụng R.layout.item_user (Giả định layout này tồn tại)
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        Citizen user = userList.get(position);

        // --- Hiển thị thông tin cá nhân ---
        holder.tvName.setText("👤 " + safe(user.getName()));
        holder.tvEmail.setText("✉️ " + safe(user.getEmail()));
        holder.tvPhone.setText("📞 " + safe(user.getPhoneNumber()));
        holder.tvAddress.setText("🏠 " + safe(user.getAddress()));
        holder.tvGender.setText("⚧ " + safe(user.getGender()));
        holder.tvRole.setText("🎭 Role: " + safe(user.getRole()));
        // **Đã sửa:** Dùng getCitizenId() thay vì getCitizenID()
        holder.tvCitizenID.setText("🪪 Citizen ID: " + safe(user.getCitizenId()));

        // --- Ngày sinh ---
        String dob = "";
        Date dateOfBirth = user.getDateOfBirth();
        // **Đã sửa:** Dùng trực tiếp dateOfBirth vì nó là java.util.Date, không có .toDate()
        if (dateOfBirth != null) {
            dob = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    .format(dateOfBirth);
        }
        holder.tvDob.setText("🎂 DOB: " + (dob.isEmpty() ? "Valid" : dob));

        // --- Trạng thái tài khoản ---
        String status = safe(user.getAccountStatus());
        holder.tvStatus.setText("Status: " + status);
        // Kiểm tra trạng thái không phân biệt chữ hoa/thường
        boolean isValid = "Valid".equalsIgnoreCase(status);
        holder.tvStatus.setTextColor(isValid ? Color.parseColor("#4CAF50") : Color.parseColor("#F44336")); // GREEN hoặc RED
        holder.btnBan.setText(isValid ? "Ban account" : "✅ Unlock");

        // --- Xử lý khi bấm nút ---
        holder.btnBan.setOnClickListener(v -> {
            String newStatus = isValid ? "Banned" : "Valid";

            // **Đã sửa:** Dùng CitizenID (getCitizenId()) làm Document ID
            // vì không có @DocumentId và getDocumentId() trong lớp Citizen.
            String documentId = user.getCitizenId();

            if (documentId == null || documentId.isEmpty()) {
                Toast.makeText(v.getContext(), "❌ Lỗi: Thiếu Mã công dân (Document ID)!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Giả định collection tên là "Citizen"
            DocumentReference docRef = db.collection("Citizen").document(documentId);
            // Cập nhật trường "Account_Status"
            docRef.update("Account_Status", newStatus)
                    .addOnSuccessListener(aVoid -> {
                        // Cập nhật dữ liệu trong list và UI
                        user.setAccountStatus(newStatus);
                        // Cập nhật lại TextView và Button ngay lập tức (không cần notifyDataSetChanged)
                        boolean newIsValid = "Valid".equalsIgnoreCase(newStatus);
                        holder.tvStatus.setText("Status: " + newStatus);
                        holder.tvStatus.setTextColor(newIsValid ? Color.parseColor("#4CAF50") : Color.parseColor("#F44336"));
                        holder.btnBan.setText(newIsValid ? "🚫 Ban account" : "✅Unlock");
                        Toast.makeText(v.getContext(), "✅ Status updated: " + newStatus, Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(v.getContext(), "❌ Lỗi cập nhật Firestore: " + e.getMessage(), Toast.LENGTH_LONG).show());
        });
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    /**
     * Hàm tiện ích để hiển thị "Không rõ" nếu giá trị null hoặc rỗng.
     */
    private String safe(String value) {
        return value != null && !value.trim().isEmpty() ? value : "Không rõ";
    }


    public static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvPhone, tvAddress, tvGender, tvDob, tvRole, tvCitizenID, tvStatus;
        Button btnBan;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            // Ánh xạ các thành phần UI (Giả định ID này tồn tại trong R.layout.item_user)
            tvName = itemView.findViewById(R.id.tvUserName);
            tvEmail = itemView.findViewById(R.id.tvUserEmail);
            tvPhone = itemView.findViewById(R.id.tvUserPhone);
            tvAddress = itemView.findViewById(R.id.tvUserAddress);
            tvGender = itemView.findViewById(R.id.tvUserGender);
            tvDob = itemView.findViewById(R.id.tvUserDob);
            tvRole = itemView.findViewById(R.id.tvUserRole);
            tvCitizenID = itemView.findViewById(R.id.tvCitizenID);
            tvStatus = itemView.findViewById(R.id.tvUserStatus);
            btnBan = itemView.findViewById(R.id.btnBanUser);
        }
    }
}