package com.example.vaccination.dialog;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.vaccination.R;
import com.example.vaccination.model.Appointment;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.BarcodeEncoder;

public class QrCodeDialog extends Dialog {

    private String qrData;
    private Appointment appointment;

    public QrCodeDialog(Context context, Appointment appointment) {
        super(context);
        this.appointment = appointment;
        // Dữ liệu mã hóa: Chỉ cần ID lịch tiêm để Server tra cứu
        this.qrData = appointment.getAppointmentID();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_qr_code);

        ImageView qrImageView = findViewById(R.id.qrCodeImageView);
        TextView tvQrData = findViewById(R.id.tvQrData);

        // Hiển thị ID lịch tiêm dưới mã QR
        tvQrData.setText("ID Code: " + qrData);

        // 1. Tạo Bitmap từ dữ liệu QR
        Bitmap qrBitmap = generateQrCodeBitmap(qrData);

        // 2. Hiển thị Bitmap
        if (qrBitmap != null) {
            qrImageView.setImageBitmap(qrBitmap);
        } else {
            // Xử lý khi tạo QR thất bại
            tvQrData.setText("Lỗi tạo mã QR.");
        }
    }

    private Bitmap generateQrCodeBitmap(String data) {
        try {
            MultiFormatWriter multiFormatWriter = new MultiFormatWriter();
            int size = 500;

            // Mã hóa dữ liệu
            BitMatrix bitMatrix = multiFormatWriter.encode(
                    data,
                    BarcodeFormat.QR_CODE,
                    size,
                    size
            );

            // Chuyển BitMatrix sang Bitmap
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            return barcodeEncoder.createBitmap(bitMatrix);

        } catch (WriterException e) {
            e.printStackTrace();
            return null;
        }
    }
}
