package com.example.vaccination.chat.adapter;
//nguyen huu hiep
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vaccination.chat.model.UserLite;
import com.example.vaccination.R;

import java.util.List;

public class DoctorListAdapter extends RecyclerView.Adapter<DoctorListAdapter.DoctorViewHolder> {

    private final Context context;
    private final List<UserLite> doctorList;
    private final OnDoctorClickListener listener;

    public interface OnDoctorClickListener {
        void onDoctorClick(UserLite doctor);
    }

    public DoctorListAdapter(Context context, List<UserLite> doctorList, OnDoctorClickListener listener) {
        this.context = context;
        this.doctorList = doctorList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DoctorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_doctor_list, parent, false);
        return new DoctorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DoctorViewHolder holder, int position) {
        UserLite doctor = doctorList.get(position);
        holder.tvDoctorName.setText(doctor.getName());
        holder.tvDoctorPosition.setText("Role: " + doctor.getPosition());

        // Hiển thị chữ cái đầu tên trong avatar
        if (doctor.getName() != null && !doctor.getName().isEmpty()) {
            holder.tvDoctorAvatar.setText(String.valueOf(doctor.getName().charAt(0)).toUpperCase());
        } else {
            holder.tvDoctorAvatar.setText("?");
        }

        holder.itemView.setOnClickListener(v -> listener.onDoctorClick(doctor));
    }

    @Override
    public int getItemCount() {
        return doctorList.size();
    }

    static class DoctorViewHolder extends RecyclerView.ViewHolder {
        TextView tvDoctorAvatar, tvDoctorName, tvDoctorPosition;

        public DoctorViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDoctorAvatar = itemView.findViewById(R.id.tv_doctor_avatar);
            tvDoctorName = itemView.findViewById(R.id.tv_doctor_name);
            tvDoctorPosition = itemView.findViewById(R.id.tv_doctor_position);
        }
    }
}