package com.example.vaccination.dialog;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import com.example.vaccination.R;
import com.example.vaccination.model.Appointment;
import com.example.vaccination.model.Citizen;
import com.example.vaccination.model.Clinic;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ConfirmationDialogFragment extends DialogFragment {

    private static final String ARG_APPOINTMENT = "appointment";
    private static final String ARG_CITIZEN = "citizen";
    private static final String ARG_CLINIC = "clinic";
    private static final String ARG_RECORD_ID = "record_id";
    // Định dạng ngày giờ chuẩn để truyền (dd/MM/yyyy HH:mm:ss)
    private static final SimpleDateFormat DATE_FORMATTER =
            new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());


    /**
     * Interface mới để xử lý nghiệp vụ kiểm tra và đặt lịch tự động.
     */
    public interface ConfirmationListener {
        /**
         * @param appointment Dữ liệu lịch tiêm (chứa doseNumber, totalDoses)
         * @param citizen Dữ liệu công dân
         * @param clinic Dữ liệu cơ sở tiêm
         * @param recordID ID hồ sơ tiêm chủng mới
         * @param actualInjectionDate Ngày giờ tiêm thực tế
         */
        void onConfirmed(Appointment appointment, Citizen citizen, Clinic clinic, String recordID, Date actualInjectionDate);
    }

    private ConfirmationListener listener;
    private Appointment appointment;
    private Citizen citizen;
    private Clinic clinic;
    private String recordID;
    private Date actualInjectionDate; // Ngày tiêm thực tế


    // Factory method để tạo instance với dữ liệu được truyền vào
    public static ConfirmationDialogFragment newInstance(Appointment appointment, Citizen citizen, Clinic clinic, String recordID) {
        ConfirmationDialogFragment fragment = new ConfirmationDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_APPOINTMENT, appointment);
        args.putSerializable(ARG_CITIZEN, citizen);
        args.putSerializable(ARG_CLINIC, clinic);
        args.putString(ARG_RECORD_ID, recordID);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            // Lấy dữ liệu từ Bundle
            appointment = (Appointment) getArguments().getSerializable(ARG_APPOINTMENT);
            citizen = (Citizen) getArguments().getSerializable(ARG_CITIZEN);
            clinic = (Clinic) getArguments().getSerializable(ARG_CLINIC);
            recordID = getArguments().getString(ARG_RECORD_ID);
        }
        // Gán ngày giờ tiêm thực tế là thời điểm Dialog được tạo
        actualInjectionDate = new Date();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.fragment_confirmation_dialog, null);

        // Khởi tạo và điền dữ liệu vào TextViews
        setupViews(view);

        builder.setView(view)
                .setTitle("Confirm Vaccination Record")
                // Nút Xác nhận: Gọi callback khi nhấn, truyền thêm ngày tiêm thực tế
                .setPositiveButton("Confirm & Save", (dialog, id) -> {
                    if (listener != null) {
                        listener.onConfirmed(appointment, citizen, clinic, recordID, actualInjectionDate);
                    }
                })
                // Nút Hủy bỏ: Đóng Dialog
                .setNegativeButton("Cancel", (dialog, id) -> {
                    dialog.cancel();
                });
        return builder.create();
    }

    private void setupViews(View view) {
        // Định dạng ngày giờ tiêm thực tế
        String currentDateTime = DATE_FORMATTER.format(actualInjectionDate);

        // Điền thông tin Công dân
        ((TextView) view.findViewById(R.id.tvCitizenName)).setText(citizen.getName());
        ((TextView) view.findViewById(R.id.tvCitizenID)).setText(citizen.getCitizenId());
        ((TextView) view.findViewById(R.id.tvCitizenPhone)).setText(citizen.getPhoneNumber());

        // Điền thông tin Tiêm chủng
        ((TextView) view.findViewById(R.id.tvVaccineName)).setText(appointment.getVaccineName());
        ((TextView) view.findViewById(R.id.tvClinicName)).setText(clinic.getClinicName());
        // Hiển thị ngày tiêm thực tế
        ((TextView) view.findViewById(R.id.tvVaccinationDate)).setText(currentDateTime);
        ((TextView) view.findViewById(R.id.tvRecordID)).setText(recordID);
        // Hiển thị rõ số mũi/tổng số mũi để xác nhận
        String doseInfo = String.format(Locale.getDefault(), "Dose %d/%d (Will save)",
                appointment.getDoseNumber(), appointment.getTotalDoses());
        ((TextView) view.findViewById(R.id.tvStatus)).setText(doseInfo);
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        // Gán listener
        try {
            listener = (ConfirmationListener) getTargetFragment();
            if (listener == null) {
                listener = (ConfirmationListener) context;
            }
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " must implement ConfirmationListener");
        }
    }

    // Phương thức công khai để thiết lập Listener từ ClinicFragment
    public void setConfirmationListener(ConfirmationListener listener) {
        this.listener = listener;
    }
}