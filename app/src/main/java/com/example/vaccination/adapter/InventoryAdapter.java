package com.example.vaccination.adapter;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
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
import com.example.vaccination.model.VaccineInventory;
import com.example.vaccination.ui.admin.EditInventoryActivity;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.InventoryViewHolder> {

    private final ArrayList<VaccineInventory> inventoryList;
    private final FirebaseFirestore db;

    public InventoryAdapter(ArrayList<VaccineInventory> inventoryList) {
        this.inventoryList = inventoryList;
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public InventoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Tham chiếu layout item_inventory.xml
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_inventory, parent, false);
        return new InventoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InventoryViewHolder holder, int position) {
        VaccineInventory currentItem = inventoryList.get(position);

        // Lấy các giá trị cần thiết
        int initialQuantity = currentItem.getQuantity(); // Tồn kho ban đầu
        int used = currentItem.getUsed();
        int wasted = currentItem.getWasted();

        int actualRemaining = initialQuantity - used - wasted;

        // --- HIỂN THỊ DỮ LIỆU ---
        holder.tvVaccineName.setText("💉 " + (currentItem.getVaccineName() != null ? currentItem.getVaccineName() : "N/A"));
        holder.tvManufacturer.setText("🏭 Manufacturer: " + (currentItem.getManufacturer() != null ? currentItem.getManufacturer() : "N/A"));

        // Hiển thị thông tin tồn kho
        holder.tvDetails.setText("📦 Inventory: " + initialQuantity +
                " | Used: " + used +
                " | Broken: " + wasted +
                " | Remaining: " + actualRemaining);

        String expiryDate = currentItem.getExpiryDate();
        if (expiryDate == null || expiryDate.trim().isEmpty()) expiryDate = "No data";
        holder.tvExpiry.setText("🗓 Expiry Date: " + expiryDate);
// --- LOGIC TRẠNG THÁI (Sử dụng actualRemaining) ---
        if (actualRemaining <= 0) {
            holder.tvStatus.setText("Batch Status: Out of stock");
            holder.tvStatus.setTextColor(Color.RED);
        } else if (actualRemaining < 5) {
            holder.tvStatus.setText("Batch Status: Low stock");
            holder.tvStatus.setTextColor(Color.parseColor("#FFA500")); // Màu Vàng/Cam
        } else {
            String readableStatus = currentItem.getReadableStatus();
            if (readableStatus == null || readableStatus.isEmpty()) {
                readableStatus = "Còn hàng";
            }
            holder.tvStatus.setText("Batch Status: " + readableStatus);
            holder.tvStatus.setTextColor(Color.parseColor("#009688")); // Màu Xanh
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

            // Bắt lỗi khi người dùng nhập ký tự không phải số
            try {
                if (!TextUtils.isEmpty(usedStr)) {
                    addUsed = Integer.parseInt(usedStr);
                }
                if (!TextUtils.isEmpty(wastedStr)) {
                    addWasted = Integer.parseInt(wastedStr);
                }
            } catch (NumberFormatException e) {
                Toast.makeText(v.getContext(), "❌Please enter a valid integer!", Toast.LENGTH_SHORT).show();
                Log.e("INVENTORY_UPDATE", "Input format error", e);
                return;
            }

            // Kiểm tra giá trị âm
            if (addUsed < 0 || addWasted < 0) {
                Toast.makeText(v.getContext(), "❌Quantity cannot be negative!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Tồn kho CÒN LẠI THỰC TẾ TRƯỚC KHI CẬP NHẬT
            int currentRemainingStock = initialQuantity - currentItem.getUsed() - currentItem.getWasted();
            int totalDeduction = addUsed + addWasted;

            // Kiểm tra tồn kho
            if (currentRemainingStock < totalDeduction) {
                Toast.makeText(v.getContext(), "❌ Not enough vaccines in stock! (Remaining:\n " + currentRemainingStock + ")", Toast.LENGTH_LONG).show();
                return;
            }

            // --- Tính toán giá trị mới ---
            int updatedUsed = currentItem.getUsed() + addUsed;
            int updatedWasted = currentItem.getWasted() + addWasted;
            int updatedRemainingLocal = currentRemainingStock - totalDeduction;

            Map<String, Object> updates = new HashMap<>();
            updates.put("Used", updatedUsed);
            updates.put("Wasted", updatedWasted);
            updates.put("Remaining", updatedRemainingLocal);


            DocumentReference docRef = db.collection("vaccine inventory")
                    .document(currentItem.getVaccineInventoryId());

            docRef.update(updates)
                    .addOnSuccessListener(aVoid -> {
                        Log.d("INVENTORY_UPDATE", "✅ Firestore cập nhật thành công: Remaining=" + updatedRemainingLocal);
                        Toast.makeText(v.getContext(), "✅ Update successful!", Toast.LENGTH_SHORT).show();

                        // --- Cập nhật local object và UI ---
                        currentItem.setUsed(updatedUsed);
                        currentItem.setWasted(updatedWasted);
                        // Giả sử model có setter cho Remaining
                        currentItem.setRemaining(updatedRemainingLocal); // 🔥 Cần có setRemaining trong VaccineInventory

                        // Xóa nội dung EditText sau khi cập nhật thành công
                        holder.etUsed.setText("");
                        holder.etWasted.setText("");

                        // Làm mới item hiện tại trên RecyclerView
                        notifyItemChanged(holder.getBindingAdapterPosition());
                    })
                    .addOnFailureListener(e -> {
                        Log.e("INVENTORY_UPDATE", "❌ Lỗi cập nhật Firestore", e);
                        Toast.makeText(v.getContext(), "❌ Update error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });

        holder.btnEdit.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, EditInventoryActivity.class);
            intent.putExtra("inventoryId", currentItem.getVaccineInventoryId());
            intent.putExtra("vaccineName", currentItem.getVaccineName());
            intent.putExtra("vaccineId", currentItem.getVaccineId());
            intent.putExtra("manufacturer", currentItem.getManufacturer());
            intent.putExtra("productionDate", currentItem.getProductionDate());
            intent.putExtra("expiryDate", currentItem.getExpiryDate());
            intent.putExtra("receivedDate", currentItem.getReceivedDate());
            intent.putExtra("quantity", currentItem.getQuantity());
            intent.putExtra("remaining", currentItem.getRemaining());
            intent.putExtra("used", currentItem.getUsed());
            intent.putExtra("wasted", currentItem.getWasted());
            intent.putExtra("batchStatus", currentItem.getBatchStatus());
            context.startActivity(intent);
        });

        holder.btnDelete.setOnClickListener(v -> {
            Context context = v.getContext();
            new AlertDialog.Builder(context)
                    .setTitle("Confirm Deletion")
                    .setMessage("Are you sure you want to delete vaccine\"" + currentItem.getVaccineName() + "\" khỏi kho?")
                    .setPositiveButton("Xóa", (dialog, which) -> {
                        db.collection("vaccine inventory")
                                .document(currentItem.getVaccineInventoryId())
                                .delete()
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(context, "✅ Successfully deleted", Toast.LENGTH_SHORT).show();
                                    inventoryList.remove(holder.getBindingAdapterPosition());
                                    notifyItemRemoved(holder.getBindingAdapterPosition());
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(context, "❌ Lỗi xóa: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    .show();
        });


    }

    @Override
    public int getItemCount() {
        return inventoryList.size();
    }

    public static class InventoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvVaccineName, tvManufacturer, tvDetails, tvExpiry, tvStatus;
        EditText etUsed, etWasted;
        Button btnUpdate, btnEdit, btnDelete; // 🔥 thêm hai nút mới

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
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }

}