package com.example.vaccination.adapter;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.vaccination.R;
import com.example.vaccination.model.VaccinationRecord;
import com.google.firebase.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class VaccinationRecordAdapter extends ArrayAdapter<VaccinationRecord> {

    // Định dạng ngày tháng hiển thị
    private static final SimpleDateFormat DATE_FORMATTER =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    // Định dạng để parse chuỗi ISO 8601 (như dữ liệu mẫu của bạn: "2025-09-29T19:00:32.000Z")
    private static final SimpleDateFormat ISO_FORMATTER =
            new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);

    private static final String TAG = "RecordAdapter";

    public VaccinationRecordAdapter(@NonNull Context context, @NonNull List<VaccinationRecord> records) {
        super(context, 0, records);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        // 1. Lấy dữ liệu và sử dụng ViewHolder pattern
        VaccinationRecord record = getItem(position);
        ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_vaccination_record, parent, false);
            holder = new ViewHolder();
            holder.tvVaccineName = convertView.findViewById(R.id.tv_vaccine_name);
            holder.tvDate = convertView.findViewById(R.id.tv_date);
            holder.tvClinicName = convertView.findViewById(R.id.tv_clinic_name);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        if (record != null) {
            // 2. Hiển thị thông tin cơ bản
            String vaccineName = record.getVaccineName();
            String clinicName = record.getClinicName();

            String displayVaccine = (vaccineName != null && !vaccineName.isEmpty()) ? vaccineName : "Chưa có/Đang cập nhật";
            String displayClinic = (clinicName != null && !clinicName.isEmpty()) ? clinicName : "N/A";

            holder.tvVaccineName.setText("💉 Vaccine Name: " + displayVaccine);
            holder.tvClinicName.setText("🏥 clinic: " + displayClinic);

            String dateString = getFormattedVaccinationDate(record.getVaccinationDate());
            holder.tvDate.setText(dateString);
        }

        return convertView;
    }

    /**
     * ViewHolder pattern để cải thiện hiệu suất cuộn.
     */
    static class ViewHolder {
        TextView tvVaccineName;
        TextView tvDate;
        TextView tvClinicName;
    }


    private String getFormattedVaccinationDate(Map<String, Object> dateMap) {
        final String DEFAULT_DATE = "Vaccination Date: N/A";

        if (dateMap == null) {
            Log.w(TAG, "Vaccination Date là null.");
            return DEFAULT_DATE;
        }

        // Khởi tạo Date object
        Date date = null;

        // 1. Xử lý trường có key '__time__' (cho cả Timestamp và Chuỗi ISO)
        if (dateMap.containsKey("__time__")) {
            Object timeValue = dateMap.get("__time__");

            if (timeValue instanceof Timestamp) {
                // Trường hợp 1A: Dữ liệu là Timestamp chuẩn của Firebase
                date = ((Timestamp) timeValue).toDate();
            } else if (timeValue instanceof String) {
                // Trường hợp 1B: Dữ liệu là Chuỗi ISO (như dữ liệu mẫu của bạn)
                try {
                    // Phân tích chuỗi ISO thành Date
                    date = ISO_FORMATTER.parse((String) timeValue);
                } catch (Exception e) {
                    Log.e(TAG, "Lỗi khi parse chuỗi ISO ngày tháng: " + timeValue, e);
                    return "Vaccination Date: Format Error (String)";
                }
            } else {
                Log.w(TAG, "Giá trị của '__time__' không phải là Timestamp/String hợp lệ. Kiểu: " + timeValue.getClass().getSimpleName());
            }
        }

        // 2. Xử lý trường seconds/nanoseconds (Cấu trúc Map cũ của Firebase Timestamp)
        if (date == null && dateMap.containsKey("seconds") && dateMap.get("seconds") instanceof Long) {
            try {
                long seconds = (Long) dateMap.get("seconds");
                // Nanoseconds có thể là Long hoặc Integer tùy thuộc vào cách serialization
                int nanoseconds = 0;
                if (dateMap.containsKey("nanoseconds")) {
                    Object nanoObj = dateMap.get("nanoseconds");
                    if (nanoObj instanceof Long) {
                        nanoseconds = ((Long) nanoObj).intValue();
                    } else if (nanoObj instanceof Integer) {
                        nanoseconds = (Integer) nanoObj;
                    }
                }

                Timestamp timestamp = new Timestamp(seconds, nanoseconds);
                date = timestamp.toDate();
            } catch (Exception e) {
                Log.e(TAG, "Lỗi định dạng ngày tháng từ Map (seconds/nanoseconds).", e);
                return "Vaccination Date: Format Error";
            }
        }

        if (date != null) {
            // THÀNH CÔNG: Trả về ngày tháng đã định dạng
            return "Vaccination Date: " + DATE_FORMATTER.format(date);
        }

        Log.w(TAG, "Không tìm thấy cấu trúc ngày hợp lệ trong Vaccination Date.");
        return DEFAULT_DATE;
    }
}