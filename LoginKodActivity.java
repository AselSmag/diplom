package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.json.JSONObject;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginKodActivity extends AppCompatActivity {

    private EditText codeInput;
    private Button verifyBtn;
    private String userPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login_kod);

        codeInput = findViewById(R.id.codeInput);
        verifyBtn = findViewById(R.id.getCodeBtn);
        userPhone = getIntent().getStringExtra("USER_PHONE");

        verifyBtn.setOnClickListener(v -> {
            String code = codeInput.getText().toString().trim();
            if (code.isEmpty()) {
                Toast.makeText(this, "Введите код", Toast.LENGTH_SHORT).show();
                return;
            }
            verifyCode(userPhone, code);
        });
    }

    private void verifyCode(String phone, String code) {
        new Thread(() -> {
            try {
                JSONObject json = new JSONObject();
                json.put("phone", phone);
                json.put("code", code);

                RequestBody body = RequestBody.create(
                        json.toString(),
                        MediaType.parse("application/json; charset=utf-8"));

                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Auth/verify-otp")
                        .addHeader("Content-Type", "application/json")
                        .post(body)
                        .build();

                Response response = ApiConfig.getClient().newCall(request).execute();
                String responseBody = response.body().string();

                JsonObject result = new Gson().fromJson(responseBody, JsonObject.class);
                String status = result.get("status").getAsString();

                runOnUiThread(() -> {
                    switch (status) {
                        case "client":
                            String profileId = "";
                            String fullName  = "";
                            String birthday  = "";

                            if (result.has("profile") && !result.get("profile").isJsonNull()) {
                                com.google.gson.JsonObject profileObj =
                                        result.getAsJsonObject("profile");
                                profileId = profileObj.has("id")
                                        ? profileObj.get("id").getAsString() : "";
                                fullName  = profileObj.has("full_name")
                                        && !profileObj.get("full_name").isJsonNull()
                                        ? profileObj.get("full_name").getAsString() : "";
                                birthday  = profileObj.has("birthday")
                                        && !profileObj.get("birthday").isJsonNull()
                                        ? profileObj.get("birthday").getAsString() : "";
                            }

                            new SessionManager(this).saveSession(profileId, phone, fullName, 1, birthday);

                            // Загружаем активный заказ в фоне
                            loadActiveOrder(profileId, new SessionManager(this));

                            Intent clientIntent = new Intent(this, ClientActivity.class);
                            clientIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(clientIntent);
                            break;

                        case "staff":
                            int roleId = result.get("role_id").getAsInt();
                            Intent staffIntent = new Intent(this, LoginPersonalActivity.class);
                            staffIntent.putExtra("USER_PHONE", phone);
                            staffIntent.putExtra("USER_ROLE",  roleId);
                            startActivity(staffIntent);
                            finish();
                            break;

                        case "new_user":
                            Intent registerIntent = new Intent(this, RegisterActivity.class);
                            registerIntent.putExtra("USER_PHONE", phone);
                            startActivity(registerIntent);
                            finish();
                            break;

                        default:
                            Toast.makeText(this, "Неверный код", Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Ошибка: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
            }
        }).start();
    }
    private void loadActiveOrder(String profileId, SessionManager session) {
        if (profileId == null || profileId.isEmpty()) return;

        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Order/client/"
                                + profileId.replace("+", "%2B"))
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();

                if (response.isSuccessful()) {
                    String body = response.body().string();
                    com.google.gson.JsonObject json =
                            new com.google.gson.Gson()
                                    .fromJson(body, com.google.gson.JsonObject.class);
                    if (json != null && json.has("id")) {
                        int orderId = json.get("id").getAsInt();
                        session.saveOrderId(orderId);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}