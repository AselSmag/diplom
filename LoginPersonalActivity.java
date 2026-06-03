package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.json.JSONObject;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginPersonalActivity extends AppCompatActivity {

    private EditText loginInput, passwordInput;
    private Button signInBtn;
    private String userPhone;
    private int userRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login_personal);

        loginInput = findViewById(R.id.loginInput);
        passwordInput = findViewById(R.id.passwordInput);
        signInBtn = findViewById(R.id.signInBtn);
        TextView backToGuestLink = findViewById(R.id.backToGuestLink);

        userPhone = getIntent().getStringExtra("USER_PHONE");
        userRole = getIntent().getIntExtra("USER_ROLE", -1);

        signInBtn.setOnClickListener(v -> {
            String login = loginInput.getText().toString().trim();
            String password = passwordInput.getText().toString().trim();
            if (login.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
                return;
            }
            signInStaff(login, password);
        });

        backToGuestLink.setOnClickListener(v -> finish());
    }

    private void signInStaff(String login, String password) {
        new Thread(() -> {
            try {
                JSONObject json = new JSONObject();
                json.put("phone", userPhone);
                json.put("email", login);
                json.put("password", password);

                RequestBody body = RequestBody.create(
                        json.toString(),
                        MediaType.parse("application/json; charset=utf-8"));

                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Auth/login-staff")
                        .addHeader("Content-Type", "application/json")
                        .post(body)
                        .build();

                Response response = ApiConfig.getClient().newCall(request).execute();
                String responseBody = response.body().string();

                if (response.isSuccessful()) {
                    JsonObject result = new Gson().fromJson(responseBody, JsonObject.class);

                    // Сохраняем сессию персонала
                    String profileId = "";
                    String fullName  = "";
                    if (result.has("profile") && !result.get("profile").isJsonNull()) {
                        JsonObject profileObj = result.getAsJsonObject("profile");
                        profileId = profileObj.has("id")
                                ? profileObj.get("id").getAsString() : "";
                        fullName  = profileObj.has("full_name")
                                && !profileObj.get("full_name").isJsonNull()
                                ? profileObj.get("full_name").getAsString() : "";
                    }
                    new SessionManager(this).saveSession(
                            profileId, userPhone, fullName, userRole, "");

                    runOnUiThread(() -> {
                        Intent intent;
                        switch (userRole) {
                            case 4: // Официант
                                intent = new Intent(this, WaiterActivity.class);
                                break;
                            case 3: // Повар
                                intent = new Intent(this, ChefActivity.class);
                                break;
                            default:
                                intent = new Intent(this, MainActivity.class);
                        }
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    });
                } else {
                    JsonObject error = new Gson().fromJson(responseBody, JsonObject.class);
                    String msg = error.has("message")
                            ? error.get("message").getAsString()
                            : "Неверный логин или пароль";
                    runOnUiThread(() ->
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}