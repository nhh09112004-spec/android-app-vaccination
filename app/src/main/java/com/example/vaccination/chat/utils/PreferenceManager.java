package com.example.vaccination.chat.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceManager {

    private static final String KEY_USER_ID = "UserID";
    private static final String KEY_USER_ROLE = "Role";

    private static final String PREFERENCE_NAME = "UserSession";

    private final SharedPreferences sharedPreferences;

    public PreferenceManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREFERENCE_NAME, Context.MODE_PRIVATE);
    }

    public void putUserId(String userId) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(KEY_USER_ID, userId);
        editor.apply();
    }

    public String getCurrentUserRole() {
        return sharedPreferences.getString(KEY_USER_ROLE, null);
    }

    public String getCurrentUserId() {
        return sharedPreferences.getString(KEY_USER_ID, null);
    }

    /**
     * Hàm dùng để lưu Role (có thể gọi từ MainActivity nếu cần)
     */
    public void putUserRole(String role) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(KEY_USER_ROLE, role);
        editor.apply();
    }
}