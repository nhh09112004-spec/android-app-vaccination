package com.example.vaccination.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.vaccination.R;
import com.example.vaccination.model.ClinicAccount;
import java.util.List;

public class ClinicAdapter extends RecyclerView.Adapter<ClinicAdapter.DoctorViewHolder> {

    private final List<ClinicAccount> doctorList;
    private final OnDoctorClickListener listener;

    // Interface để xử lý sự kiện click
    public interface OnDoctorClickListener {
        void onDoctorClick(ClinicAccount doctor);
    }

    // Constructor nhận danh sách Bác sĩ/Phòng khám và Listener
    public ClinicAdapter(List<ClinicAccount> doctorList, OnDoctorClickListener listener) {
        this.doctorList = doctorList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DoctorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = new View(parent.getContext());
        return new DoctorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DoctorViewHolder holder, int position) {
        ClinicAccount doctor = doctorList.get(position);

        // Gán dữ liệu
        holder.tvDoctorName.setText(doctor.getFullName());
        holder.tvDoctorPosition.setText(doctor.getPosition());

        // Gán sự kiện click: Khi người dùng click vào item, gọi hàm onDoctorClick trong Activity
        holder.itemView.setOnClickListener(v -> {
            listener.onDoctorClick(doctor);
        });
    }

    @Override
    public int getItemCount() {
        return doctorList.size();
    }

    // ViewHolder: Giữ các View cần thiết cho mỗi item
    public static class DoctorViewHolder extends RecyclerView.ViewHolder {
        TextView tvDoctorName;
        TextView tvDoctorPosition;

        public DoctorViewHolder(@NonNull View itemView) {
            super(itemView);
            // Ánh xạ View từ item_doctor.xml


        }
    }
}