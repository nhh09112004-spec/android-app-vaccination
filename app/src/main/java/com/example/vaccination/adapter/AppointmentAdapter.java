package com.example.vaccination.adapter;
//nguyen huu hiep
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.vaccination.R;
import com.example.vaccination.model.Appointment;

import java.util.List;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.ViewHolder> {

    private final Context context;
    private List<Appointment> appointmentList;
    private final OnEditClickListener editListener;
    private final OnCancelClickListener cancelListener;
    private final OnItemClickListener itemListener;

    private static final String STATUS_BOOKED = "booked";
    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_CONFIRMED = "confirmed";
    private static final String STATUS_CANCELED = "canceled";
    private static final String STATUS_EXPIRED = "expired";


    public interface OnItemClickListener {
        void onItemClick(Appointment appointment);
    }

    public interface OnEditClickListener {
        void onEditClick(Appointment appointment);
    }

    public interface OnCancelClickListener {
        void onCancelClick(Appointment appointment);
    }

    public AppointmentAdapter(Context context,
                              List<Appointment> appointmentList,
                              OnItemClickListener itemListener,
                              OnEditClickListener editListener,
                              OnCancelClickListener cancelListener) {
        this.context = context;
        this.appointmentList = appointmentList;
        this.itemListener = itemListener;
        this.editListener = editListener;
        this.cancelListener = cancelListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_appointment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Appointment appointment = appointmentList.get(position);

        String dateText = appointment.getAppointmentDateString();
        String timeText = appointment.getAppointmentTimeString();

        // Thiết lập các TextView
        holder.tvClinic.setText("Clinic: " + appointment.getClinicName());
        holder.tvVaccine.setText("Vaccine: " + appointment.getVaccineName());
        holder.tvDate.setText("Time: " + dateText + " At " + timeText + " (" + appointment.getShift() + ")");
        holder.tvslotNumber.setText("Slot Number: " + appointment.getSlotNumber());

        String status = appointment.getStatus();

        // Thiết lập TextView Status
        holder.tvStatus.setText(status.toUpperCase());

        int backgroundColor;
        int textColor = Color.WHITE;

        // Logic thiết lập màu nền cho trạng thái
        switch (status.toLowerCase()) {
            case STATUS_BOOKED:
            case STATUS_PENDING:
                backgroundColor = Color.parseColor("#FFA726"); // Màu Cam
                break;
            case STATUS_CONFIRMED:
                backgroundColor = Color.parseColor("#66BB6A"); // Màu Xanh Lá
                break;
            case STATUS_CANCELED:
            case STATUS_EXPIRED:
                backgroundColor = Color.parseColor("#EF5350"); // Màu Đỏ
                break;
            default:
                backgroundColor = Color.parseColor("#9E9E9E"); // Màu Xám
                break;
        }

        GradientDrawable statusBackground = createRoundedBackground(backgroundColor, 8);
        holder.tvStatus.setBackground(statusBackground);
        holder.tvStatus.setTextColor(textColor);


        // ⭐ LOGIC CHÍNH: Kiểm tra tính chỉnh sửa/hủy
        boolean isEditable = STATUS_BOOKED.equals(status.toLowerCase()) || STATUS_PENDING.equals(status.toLowerCase());

        // Hiển thị/Ẩn nút dựa trên trạng thái
        holder.btnEdit.setVisibility(isEditable ? View.VISIBLE : View.GONE);
        holder.btnCancel.setVisibility(isEditable ? View.VISIBLE : View.GONE);

        // --- LOGIC THIẾT LẬP LISTENERS ĐÃ ĐƯỢC CHỈNH SỬA ---

        if (isEditable) {
            // TRẠNG THÁI PENDING/BOOKED (CÓ NÚT EDIT/CANCEL)

            // 1. Đặt Listener cho NÚT (Nếu có truyền Listener)
            if (editListener != null) {
                holder.btnEdit.setOnClickListener(v -> editListener.onEditClick(appointment));
            } else {
                holder.btnEdit.setOnClickListener(null);
            }

            if (cancelListener != null) {
                holder.btnCancel.setOnClickListener(v -> cancelListener.onCancelClick(appointment));
            } else {
                holder.btnCancel.setOnClickListener(null);
            }

            // 2. KÍCH HOẠT ITEM CLICK: Cho phép Item Click hoạt động
            //    (Các nút sẽ được ưu tiên nếu click trúng chúng)
            if (itemListener != null) {
                // XÓA BỎ DÒNG holder.itemView.setOnClickListener(null);
                holder.itemView.setOnClickListener(v -> itemListener.onItemClick(appointment));
            }

        } else {
            // TRẠNG THÁI KHÔNG CHỈNH SỬA (CANCELED/INJECTED/EXPIRED)

            // 1. Vô hiệu hóa nút
            holder.btnEdit.setOnClickListener(null);
            holder.btnCancel.setOnClickListener(null);

            // 2. KÍCH HOẠT ITEM CLICK: Cho phép xem chi tiết
            if (itemListener != null) {
                holder.itemView.setOnClickListener(v -> itemListener.onItemClick(appointment));
            } else {
                holder.itemView.setOnClickListener(null);
            }
        }
    }


    private GradientDrawable createRoundedBackground(int color, float cornerDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(color);

        float density = context.getResources().getDisplayMetrics().density;
        float radiusPx = cornerDp * density;

        drawable.setCornerRadius(radiusPx);
        return drawable;
    }

    @Override
    public int getItemCount() {
        return appointmentList.size();
    }

    public void updateData(List<Appointment> newAppointments) {
        this.appointmentList = newAppointments;
        notifyDataSetChanged();
    }


    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvClinic;
        TextView tvVaccine, tvDate, tvStatus, tvslotNumber;
        Button btnEdit, btnCancel;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvClinic = itemView.findViewById(R.id.tvClinic);
            tvVaccine = itemView.findViewById(R.id.tvVaccine);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvslotNumber = itemView.findViewById(R.id.tvslotNumber);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnCancel = itemView.findViewById(R.id.btnCancel);
        }
    }

    public void updateList(List<Appointment> newList) {
        this.appointmentList = newList;
        notifyDataSetChanged();
    }
}