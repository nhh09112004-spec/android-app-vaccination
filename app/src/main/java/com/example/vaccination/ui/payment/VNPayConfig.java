package com.example.vaccination.ui.payment;

import android.util.Log;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class VNPayConfig {

    public static final String VNP_VERSION = "2.1.0";
    public static final String VNP_COMMAND = "pay";
    public static final String VNP_CURRCODE = "VND";
    public static final String VNP_ORDERTYPE = "other";
    public static final String VNP_LOCALE = "vn";
    private static final String IP_ADDRESS_DEFAULT = "127.0.0.1";

    /**
     * Hàm mã hóa HMACSHA512
     */
    public static String hmacSHA512(String key, String data) {
        try {
            Mac hmacSHA512 = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmacSHA512.init(secretKeySpec);
            byte[] hash = hmacSHA512.doFinal(data.getBytes(StandardCharsets.UTF_8));

            StringBuilder sb = new StringBuilder(2 * hash.length);
            for (byte b : hash) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            Log.e("VNPayConfig", "Error calculating HMACSHA512", e);
            return null;
        }
    }

    /**
     * Tạo URL thanh toán VNPay
     */
    public static String createPaymentUrl(String tmnCode, String hashSecret, String vnpUrl,
                                          long amount, String orderInfo, String returnUrl, String txnRef) {

        Map<String, String> vnp_Params = new HashMap<>();
        vnp_Params.put("vnp_Version", VNP_VERSION);
        vnp_Params.put("vnp_Command", VNP_COMMAND);
        vnp_Params.put("vnp_TmnCode", tmnCode);
        vnp_Params.put("vnp_Amount", String.valueOf(amount * 100)); // Số tiền phải nhân 100
        vnp_Params.put("vnp_CurrCode", VNP_CURRCODE);
        vnp_Params.put("vnp_TxnRef", txnRef);
        vnp_Params.put("vnp_OrderInfo", orderInfo);
        vnp_Params.put("vnp_OrderType", VNP_ORDERTYPE);
        vnp_Params.put("vnp_Locale", VNP_LOCALE);
        vnp_Params.put("vnp_ReturnUrl", returnUrl);
        vnp_Params.put("vnp_IpAddr", IP_ADDRESS_DEFAULT);

        // Thêm tham số bắt buộc theo cấu hình của bạn
        String vnp_CreateDate = new SimpleDateFormat("yyyyMMddHHmmss").format(new java.util.Date());
        vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

        // Thêm vnp_ExpireDate (Bắt buộc theo tài liệu VNPay)
        java.util.Calendar cld = java.util.Calendar.getInstance();
        cld.add(java.util.Calendar.MINUTE, 15); // Hết hạn sau 15 phút
        String vnp_ExpireDate = new SimpleDateFormat("yyyyMMddHHmmss").format(cld.getTime());
        vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

        // Sắp xếp các tham số theo thứ tự alphabet (không phân biệt chữ hoa/thường)
        List<String> fieldNames = new LinkedList<>(vnp_Params.keySet());
        Collections.sort(fieldNames, String.CASE_INSENSITIVE_ORDER);

        StringBuilder hashData = new StringBuilder(); // Chuỗi để tính Hash
        StringBuilder query = new StringBuilder();    // Chuỗi Query URL

        try {
            for (String fieldName : fieldNames) {
                String fieldValue = vnp_Params.get(fieldName);
                if (fieldValue != null && !fieldValue.isEmpty()) {

                    // QUAN TRỌNG: URL ENCODE giá trị cho cả chuỗi HashData và QueryString
                    String encodedValue = URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString());

                    // 1. Chuỗi Hash (signData): PHẢI URL ENCODE VALUE (theo ví dụ Java)
                    hashData.append(fieldName).append("=").append(encodedValue).append("&");

                    // 2. Chuỗi Query (gửi đi): CÓ URL ENCODE key và value
                    query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII.toString()))
                            .append("=")
                            .append(encodedValue) // Đã encoded ở trên
                            .append("&");
                }
            }
        } catch (UnsupportedEncodingException e) {
            Log.e("VNPayConfig", "Encoding Error in createPaymentUrl", e);
            return null;
        }

        // Loại bỏ ký tự '&' cuối cùng
        String signData = hashData.length() > 0 ? hashData.substring(0, hashData.length() - 1) : "";
        String queryString = query.length() > 0 ? query.substring(0, query.length() - 1) : "";

        // Tính toán Hash
        String secureHash = hmacSHA512(hashSecret, signData);

        if (secureHash == null) {
            Log.e("VNPayConfig", "Secure Hash calculation failed in createPaymentUrl.");
            return null;
        }

        // Ghép URL hoàn chỉnh
        return vnpUrl + "?" + queryString + "&vnp_SecureHash=" + secureHash;
    }


    public static boolean validateSignature(Map<String, String> vnp_Params, String hashSecret, String receivedHash) {
        if (receivedHash == null || receivedHash.isEmpty()) {
            return false;
        }

        // 1. Sắp xếp các tham số theo thứ tự alphabet (không phân biệt chữ hoa/thường)
        List<String> fieldNames = new LinkedList<>(vnp_Params.keySet());
        Collections.sort(fieldNames, String.CASE_INSENSITIVE_ORDER);

        StringBuilder signData = new StringBuilder();

        try {
            for (String fieldName : fieldNames) {
                // RẤT QUAN TRỌNG: Loại bỏ tham số vnp_SecureHash khỏi chuỗi SignData
                if (fieldName.equals("vnp_SecureHash") || fieldName.equals("vnp_SecureHashType")) {
                    continue;
                }

                String fieldValue = vnp_Params.get(fieldName);
                // Chỉ thêm các tham số có giá trị và không rỗng
                if (fieldValue != null && !fieldValue.isEmpty()) {


                    String reEncodedValue = URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString());

                    signData.append(fieldName).append("=").append(reEncodedValue).append("&");
                }
            }
        } catch (UnsupportedEncodingException e) {
            Log.e("VNPayConfig", "Encoding Error in validateSignature", e);
            return false;
        }


        // Loại bỏ ký tự '&' cuối cùng
        String finalSignData = signData.length() > 0 ? signData.substring(0, signData.length() - 1) : "";

        // 2. Tính toán Hash
        String calculatedHash = hmacSHA512(hashSecret, finalSignData);

        // 3. So sánh Hash tính toán với Hash nhận được
        boolean isValid = calculatedHash != null && calculatedHash.equalsIgnoreCase(receivedHash);

        if (!isValid) {
            Log.e("VNPayConfig", "Signature validation failed!");
            Log.d("VNPayConfig", "Calculated Hash: " + calculatedHash);
            Log.d("VNPayConfig", "Received Hash: " + receivedHash);
            Log.d("VNPayConfig", "Final SignData: " + finalSignData);
        }

        return isValid;
    }
}
