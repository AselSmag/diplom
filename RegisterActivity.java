package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextWatcher;
import android.text.Editable;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class RegisterActivity extends AppCompatActivity {

    private EditText nameInput, birthdayInput;
    private Button registerBtn;
    private String userPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        nameInput = findViewById(R.id.nameInput);
        birthdayInput = findViewById(R.id.birthdayInput);
        registerBtn = findViewById(R.id.registerBtn);
        TextView subTitle = findViewById(R.id.subTitleRegister);

        userPhone = getIntent().getStringExtra("USER_PHONE");
        subTitle.setText("Номер: " + userPhone);

        birthdayInput.addTextChangedListener(new TextWatcher() {
            private boolean isUpdating = false;

            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isUpdating) return;
                String input = s.toString().replaceAll("[^\\d]", "");
                if (input.length() > 8) input = input.substring(0, 8);
                StringBuilder formatted = new StringBuilder();
                for (int i = 0; i < input.length(); i++) {
                    if (i == 2 || i == 4) formatted.append(".");
                    formatted.append(input.charAt(i));
                }
                isUpdating = true;
                birthdayInput.setText(formatted.toString());
                birthdayInput.setSelection(formatted.length());
                isUpdating = false;
            }

            @Override public void afterTextChanged(Editable s) {}
        });

        registerBtn.setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            String rawBirthday = birthdayInput.getText().toString().trim();

            if (name.isEmpty() || rawBirthday.isEmpty()) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!rawBirthday.matches("\\d{2}\\.\\d{2}\\.\\d{4}")) {
                Toast.makeText(this, "Дата должна быть в формате ДД.ММ.ГГГГ", Toast.LENGTH_SHORT).show();
                return;
            }
            String birthday = convertDate(rawBirthday);
            registerClient(userPhone, name, birthday);
        });
    }

    private String convertDate(String input) {
        String[] parts = input.split("\\.");
        return parts[2] + "-" + parts[1] + "-" + parts[0];
    }

    private void registerClient(String phone, String name, String birthday) {
        new Thread(() -> {
            try {
                JSONObject json = new JSONObject();
                json.put("phone",    phone);
                json.put("fullName", name);
                json.put("birthday", birthday);

                RequestBody body = RequestBody.create(
                        json.toString(),
                        MediaType.parse("application/json; charset=utf-8"));

                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Auth/register")
                        .addHeader("Content-Type", "application/json")
                        .post(body)
                        .build();

                Response response = ApiConfig.getClient().newCall(request).execute();
                String responseBody = response.body().string();

                if (response.isSuccessful()) {
                    com.google.gson.JsonObject result =
                            new com.google.gson.Gson().fromJson(responseBody,
                                    com.google.gson.JsonObject.class);

                    String profileId = "";
                    String savedBirthday = birthday; // уже есть как локальная переменная

                    if (result.has("profile") && !result.get("profile").isJsonNull()) {
                        com.google.gson.JsonObject profileObj =
                                result.getAsJsonObject("profile");
                        profileId = profileObj.has("id")
                                ? profileObj.get("id").getAsString() : "";
                    }

                    new SessionManager(this).saveSession(
                            profileId, phone, name, 1, savedBirthday);

                    runOnUiThread(() -> {
                        Toast.makeText(this, "Добро пожаловать!", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(this, ClientActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    });
                } else {
                    String err = response.body().string();
                    runOnUiThread(() ->
                            Toast.makeText(this, "Ошибка: " + err, Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Ошибка: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}