package com.example.vaccination.ui.payment;

import android.os.Bundle;
import android.util.Log;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.example.vaccination.model.Appointment;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.vaccination.ui.payment.VNPayConfig;

import java.net.URLDecoder; // REQUIRED IMPORT
import java.io.UnsupportedEncodingException; // REQUIRED IMPORT
import java.util.HashMap;
import java.util.Map;

public class VNPayPaymentActivity extends AppCompatActivity {

    // --- CẤU HÌNH VNPAY SANDBOX (BẠN NÊN DÙNG HẰNG SỐ CỦA RIÊNG MÌNH) ---
    private static final String VNP_TMNCODE = "YAIJI2..."; // code vnpay sandboc  // HASHSECRET vnpay sandbox
    private static final String VNP_HASHSECRET = "T6Q4ST0IHWPLWYIKDP17H7VJ8QXS00..."; // HASHSECRET vnpay sandbox
    private static final String VNP_URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";

    // **QUAN TRỌNG:** URL này phải là Deep Link hoặc URL Back-end của bạn để bắt kết quả.
    // Đã cập nhật theo cấu hình bạn cung cấp.
    private static final String VNP_RETURNURL = "https://localhost:44357/VnPay/Return";

    // --- BIẾN THÀNH VIÊN ĐỂ KHẮC PHỤC LỖI "Cannot resolve symbol 'webView'" ---
    private WebView webView;
    private Appointment ap;
    private FirebaseFirestore db;
    // TODO: Thêm các biến khác nếu cần (ví dụ: ProgressBar)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vnpay_webview);

        // 1. Khởi tạo WebView từ layout (KHẮC PHỤC LỖI)
        webView = findViewById(R.id.webView);
        webView.getSettings().setJavaScriptEnabled(true); // Cần thiết cho trang web thanh toán

        // TODO: 2. Khởi tạo Appointment (Lấy từ Intent)
        // Ví dụ: ap = (Appointment) getIntent().getSerializableExtra("appointment_key");
        // Giả định dữ liệu Appointment có sẵn để lấy ID
        if (ap == null) {
            ap = new Appointment(); // Khởi tạo tạm nếu không lấy được
            ap.setAppointmentID("APPT" + System.currentTimeMillis());
        }

        // TODO: 3. Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // --- DỮ LIỆU GIAO DỊCH MOCK ---
        long amount = 500000L; // Số tiền (ví dụ: 500,000 VND)
        String orderInfo = "ThanhToanLichHen_" + ap.getAppointmentID();
        String txnRef = "TXN" + System.currentTimeMillis(); // Mã giao dịch duy nhất

        // 4. Tạo URL Thanh toán với chữ ký
        String url = VNPayConfig.createPaymentUrl(
                VNP_TMNCODE,
                VNP_HASHSECRET,
                VNP_URL,
                amount,
                orderInfo,
                VNP_RETURNURL,
                txnRef
        );

        if (url == null) {
            Toast.makeText(this, "Lỗi tạo URL thanh toán VNPay. Vui lòng kiểm tra Log.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Log.d("VNPay", "Payment URL: " + url);

        // 5. Cấu hình WebViewClient để bắt kết quả trả về
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                // Kiểm tra xem trang hiện tại có phải là trang trả về của VNPay không
                if (url.startsWith(VNP_RETURNURL) && url.contains("vnp_ResponseCode")) {

                    Map<String, String> vnp_Params = new HashMap<>();
                    String secureHash = null;
                    String responseCode = null;
                    String txnRefResult = null;

                    // --- BƯỚC 1: PHÂN TÍCH URL TRẢ VỀ ---
                    try {
                        String queryString = url.substring(url.indexOf('?') + 1);
                        String[] params = queryString.split("&");
                        for (String param : params) {
                            String[] pair = param.split("=");
                            if (pair.length > 1) {
                                // QUAN TRỌNG: Cần URL DECODE giá trị để sử dụng cho việc xác thực Hash
                                String decodedValue = URLDecoder.decode(pair[1], "UTF-8");
                                vnp_Params.put(pair[0], decodedValue);
                            } else {
                                // Xử lý tham số không có giá trị (hiếm)
                                vnp_Params.put(pair[0], "");
                            }
                        }

                        secureHash = vnp_Params.get("vnp_SecureHash");
                        responseCode = vnp_Params.get("vnp_ResponseCode");
                        txnRefResult = vnp_Params.get("vnp_TxnRef");

                    } catch (UnsupportedEncodingException e) {
                        Log.e("VNPay", "Lỗi Encoding khi phân tích URL: " + e.getMessage());
                        Toast.makeText(VNPayPaymentActivity.this, "Lỗi phân tích kết quả VNPay (Encoding).", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    } catch (Exception e) {
                        Log.e("VNPay", "Error parsing VNPAY result URL: " + e.getMessage());
                        Toast.makeText(VNPayPaymentActivity.this, "Lỗi phân tích kết quả VNPay.", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    // --- BƯỚC 2: XÁC THỰC CHỮ KÝ BẢO MẬT (CLIENT-SIDE HASH CHECK) ---
                    // Sử dụng vnp_Params đã được URL Decoded
                    if (secureHash != null && VNPayConfig.validateSignature(vnp_Params, VNP_HASHSECRET, secureHash)) {

                        // --- BƯỚC 3: KIỂM TRA MÃ PHẢN HỒI ---
                        if ("00".equals(responseCode)) {
                            // THANH TOÁN THÀNH CÔNG -> Cập nhật trạng thái
                            // TODO: Thêm logic kiểm tra vnp_Amount và cập nhật trạng thái đơn hàng trong Firebase
                            Toast.makeText(VNPayPaymentActivity.this, "✅ Thanh toán thành công. Mã GD: " + txnRefResult, Toast.LENGTH_LONG).show();
                            // saveVNPayReceipt();

                        } else {
                            // GIAO DỊCH THẤT BẠI
                            String message = (responseCode != null && responseCode.equals("24")) ? "Giao dịch bị hủy" : "Giao dịch thất bại";
                            Toast.makeText(VNPayPaymentActivity.this, "❌ " + message + ". Mã lỗi: " + responseCode, Toast.LENGTH_LONG).show();
                        }

                    } else {
                        // LỖI BẢO MẬT: CHỮ KÝ KHÔNG HỢP LỆ
                        Toast.makeText(VNPayPaymentActivity.this, "❌ Lỗi bảo mật: Chữ ký không hợp lệ. KHÔNG CẬP NHẬT ĐƠN HÀNG.", Toast.LENGTH_LONG).show();
                    }

                    finish();
                }
            }
        });

        // 6. Tải URL thanh toán
        webView.loadUrl(url);
    }

    // TODO: Định nghĩa hàm saveVNPayReceipt() tại đây nếu cần
}
