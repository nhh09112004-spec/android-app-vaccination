package com.example.vaccination.adapter;


import android.graphics.Color;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vaccination.R;
// ✨ SỬ DỤNG MODEL ĐÃ SỬA LỖI
import com.example.vaccination.model.VaccineInventory1;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class InventoryAdapter1 extends RecyclerView.Adapter<InventoryAdapter1.InventoryViewHolder> {

    // ✨ KHAI BÁO SỬ DỤNG MODEL MỚI
    private final ArrayList<VaccineInventory1> inventoryList;
    private final FirebaseFirestore db;

    // ✨ SỬ DỤNG MODEL MỚI TRONG CONSTRUCTOR
    public InventoryAdapter1(ArrayList<VaccineInventory1> inventoryList) {
        this.inventoryList = inventoryList;
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public InventoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_inventory, parent, false);
        return new InventoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InventoryViewHolder holder, int position) {
        // ✨ SỬ DỤNG MODEL MỚI
        VaccineInventory1 currentItem = inventoryList.get(position);

        // Lấy các giá trị (Getter đã được bảo vệ khỏi Null và trả về int an toàn)
        int initialQuantity = currentItem.getQuantity();
        int used = currentItem.getUsed();
        int wasted = currentItem.getWasted();

        // LOGIC SỬ DỤNG TRƯỜNG REMAINING ĐÃ ĐƯỢC LƯU TRONG MODEL VÀ FIRESTORE
        // Dựa trên dữ liệu bạn cung cấp, trường Remaining được lưu trực tiếp, nên ta dùng nó.
        int actualRemaining = currentItem.getRemaining();

        // --- HIỂN THỊ DỮ LIỆU ---
        holder.tvVaccineName.setText("💉 " + (currentItem.getVaccineName() != null ? currentItem.getVaccineName() : "N/A"));
        holder.tvManufacturer.setText("🏭 Manufacturer: " + (currentItem.getManufacturer() != null ? currentItem.getManufacturer() : "N/A"));

        holder.tvDetails.setText("📦 Inventory: " + initialQuantity +
                " | Used: " + used +
                " | Broken: " + wasted +
                " | Remaining: " + actualRemaining);

        String expiryDate = currentItem.getExpiryDate();
        if (expiryDate == null || expiryDate.trim().isEmpty()) expiryDate = "No data";
        holder.tvExpiry.setText("🗓 Expiry Date: " + expiryDate);


        // --- LOGIC TRẠNG THÁI ---
        if (actualRemaining <= 0) {
            holder.tvStatus.setText("Batch Status: Out of stock");
            holder.tvStatus.setTextColor(Color.RED);
        } else if (actualRemaining < 5) {
            holder.tvStatus.setText("Batch Status: Low Stock");
            holder.tvStatus.setTextColor(Color.parseColor("#FFA500"));
        } else {
            String readableStatus = currentItem.getBatchStatus(); // Dùng BatchStatus từ DB
            if (readableStatus == null || readableStatus.isEmpty()) {
                readableStatus = "In Stock";
            }
            holder.tvStatus.setText("Batch Status: " + readableStatus);
            holder.tvStatus.setTextColor(Color.parseColor("#009688"));
        }


        // --- Logic Nút Cập nhật ---
        holder.btnUpdate.setOnClickListener(v -> {
            String usedStr = holder.etUsed.getText().toString().trim();
            String wastedStr = holder.etWasted.getText().toString().trim();

            if (TextUtils.isEmpty(usedStr) && TextUtils.isEmpty(wastedStr)) {
                Toast.makeText(v.getContext(), "⚠️ Please enter the used or broken quantities!", Toast.LENGTH_SHORT).show();
                return;
            }

            int addUsed = 0;
            int addWasted = 0;

            try {
                if (!TextUtils.isEmpty(usedStr)) {
                    addUsed = Integer.parseInt(usedStr);
                }
                if (!TextUtils.isEmpty(wastedStr)) {
                    addWasted = Integer.parseInt(wastedStr);
                }
            } catch (NumberFormatException e) {
                Toast.makeText(v.getContext(), "❌ Please enter a valid integer!", Toast.LENGTH_SHORT).show();
                Log.e("INVENTORY_UPDATE", "Input format error", e);
                return;
            }

            if (addUsed < 0 || addWasted < 0) {
                Toast.makeText(v.getContext(), "❌ Quantity cannot be negative!", Toast.LENGTH_SHORT).show();
                return;
            }

            int totalDeduction = addUsed + addWasted;

            // Kiểm tra tồn kho dựa trên giá trị Remaining hiện tại
            if (actualRemaining < totalDeduction) {
                Toast.makeText(v.getContext(), "❌ Not enough vaccines in stock! (Remaining:\n " + actualRemaining + ")", Toast.LENGTH_LONG).show();
                return;
            }

            // --- Tính toán giá trị mới ---
            int updatedUsed = currentItem.getUsed() + addUsed;
            int updatedWasted = currentItem.getWasted() + addWasted;
            int updatedRemainingLocal = actualRemaining - totalDeduction;

            // --- Cập nhật Firestore (Sửa lỗi kiểu dữ liệu và tên Collection) ---
            Map<String, Object> updates = new HashMap<>();

            // ✨ BẮT BUỘC CHUYỂN SANG LONG
            updates.put("Used", (long) updatedUsed);
            updates.put("Wasted", (long) updatedWasted);
            updates.put("Remaining", (long) updatedRemainingLocal);


            // ✨ SỬA LỖI TÊN COLLECTION: Phải khớp với tên trong DB ("VaccineInventory" hoặc "Vaccine Inventory")
            // Giả sử tên là "VaccineInventory" theo code BookingCitizen
            DocumentReference docRef = db.collection("VaccineInventory")
                    .document(currentItem.getVaccineInventoryId());

            docRef.update(updates)
                    .addOnSuccessListener(aVoid -> {
                        Log.d("INVENTORY_UPDATE", "✅ Firestore cập nhật thành công: Remaining=" + updatedRemainingLocal);
                        Toast.makeText(v.getContext(), "✅ Update successful!", Toast.LENGTH_SHORT).show();

                        // --- Cập nhật local object và UI ---
                        // ✨ SỬ DỤNG SETTER CHẤP NHẬN LONG CỦA MODEL V1
                        currentItem.setUsed((long) updatedUsed);
                        currentItem.setWasted((long) updatedWasted);
                        currentItem.setRemaining((long) updatedRemainingLocal);

                        holder.etUsed.setText("");
                        holder.etWasted.setText("");

                        notifyItemChanged(holder.getBindingAdapterPosition());
                    })
                    .addOnFailureListener(e -> {
                        Log.e("INVENTORY_UPDATE", "❌ Lỗi cập nhật Firestore", e);
                        Toast.makeText(v.getContext(), "❌ Update error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });
    }

    @Override
    public int getItemCount() {
        return inventoryList.size();
    }

    public static class InventoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvVaccineName, tvManufacturer, tvDetails, tvExpiry, tvStatus;
        EditText etUsed, etWasted;
        Button btnUpdate;

        public InventoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvVaccineName = itemView.findViewById(R.id.tvVaccineName);
            tvManufacturer = itemView.findViewById(R.id.tvManufacturer);
            tvDetails = itemView.findViewById(R.id.tvDetails);
            tvExpiry = itemView.findViewById(R.id.tvExpiry);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            etUsed = itemView.findViewById(R.id.etUsed);
            etWasted = itemView.findViewById(R.id.etWasted);
            btnUpdate = itemView.findViewById(R.id.btnUpdate);
        }
    }
}