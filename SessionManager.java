package com.example.bite;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "BiteSession";
    private static final String KEY_PROFILE_ID = "profile_id";
    private static final String KEY_PHONE      = "phone";
    private static final String KEY_FULL_NAME  = "full_name";
    private static final String KEY_ROLE_ID    = "role_id";

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs  = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    public void saveSession(String profileId, String phone, String fullName, int roleId) {
        editor.putString(KEY_PROFILE_ID, profileId);
        editor.putString(KEY_PHONE,      phone);
        editor.putString(KEY_FULL_NAME,  fullName);
        editor.putInt(KEY_ROLE_ID,       roleId);
        editor.apply();
    }

    public String getProfileId() { return prefs.getString(KEY_PROFILE_ID, null); }
    public String getPhone()     { return prefs.getString(KEY_PHONE,      null); }
    public String getFullName()  { return prefs.getString(KEY_FULL_NAME,  null); }
    public int    getRoleId()    { return prefs.getInt(KEY_ROLE_ID,       -1);   }

    public boolean isLoggedIn()  { return getProfileId() != null; }

    public void clear() { editor.clear().apply(); }

    private static final String KEY_ORDER_ID = "order_id";

    public void saveOrderId(int orderId) {
        editor.putInt(KEY_ORDER_ID, orderId).apply();
    }

    public int getOrderId() {
        return prefs.getInt(KEY_ORDER_ID, -1);
    }

    private static final String KEY_BIRTHDAY = "birthday";

    public void saveBirthday(String birthday) {
        editor.putString(KEY_BIRTHDAY, birthday).apply();
    }

    public String getBirthday() {
        return prefs.getString(KEY_BIRTHDAY, null);
    }

    public void saveSession(String profileId, String phone,
                            String fullName, int roleId, String birthday) {
        editor.putString(KEY_PROFILE_ID, profileId);
        editor.putString(KEY_PHONE,      phone);
        editor.putString(KEY_FULL_NAME,  fullName);
        editor.putInt(KEY_ROLE_ID,       roleId);
        editor.putString(KEY_BIRTHDAY,   birthday != null ? birthday : "");
        editor.apply();
    }
    private static final String KEY_TABLE_ID = "table_id";

    public void saveTableId(int tableId) {
        editor.putInt(KEY_TABLE_ID, tableId).apply();
    }

    public int getTableId() {
        return prefs.getInt(KEY_TABLE_ID, -1);
    }
}