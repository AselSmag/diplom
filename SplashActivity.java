package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY = 2000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.splash);

        new Handler().postDelayed(() -> {
            SessionManager session = new SessionManager(this);
            Intent intent;

            if (session.isLoggedIn()) {
                int roleId = session.getRoleId();
                switch (roleId) {
                    case 1:
                        intent = new Intent(this, ClientActivity.class);
                        // Восстанавливаем активный заказ
                        String profileId = session.getProfileId();
                        if (profileId != null && !profileId.isEmpty()) {
                            new Thread(() -> {
                                try {
                                    okhttp3.Request request = new okhttp3.Request.Builder()
                                            .url(ApiConfig.API_URL + "Order/client/" + profileId)
                                            .build();
                                    okhttp3.Response response = ApiConfig.getClient()
                                            .newCall(request).execute();
                                    if (response.isSuccessful()) {
                                        String body = response.body().string();
                                        com.google.gson.JsonObject json =
                                                new com.google.gson.Gson()
                                                        .fromJson(body, com.google.gson.JsonObject.class);
                                        if (json != null && json.has("id"))
                                            session.saveOrderId(json.get("id").getAsInt());
                                    } else {
                                        // Заказа нет — сбрасываем orderId
                                        session.saveOrderId(-1);
                                    }
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }).start();
                        }
                        break;
                    case 3:
                        intent = new Intent(this, ChefActivity.class);
                        break;
                    case 4:
                        intent = new Intent(this, WaiterActivity.class);
                        break;
                    default:
                        // Роль 2 (администратор) — только WPF, на телефоне логин
                        session.clear();
                        intent = new Intent(this, LoginTelActivity.class);
                }
            } else {
                intent = new Intent(this, LoginTelActivity.class);
            }

            startActivity(intent);
            finish();
        }, SPLASH_DELAY);
    }
}