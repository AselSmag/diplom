package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginTelActivity extends AppCompatActivity {

    private EditText phoneInput;
    private Button getCodeBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login_tel_activity);

        phoneInput = findViewById(R.id.phoneInput);
        getCodeBtn = findViewById(R.id.getCodeBtn);

        phoneInput.setText("+7 ");
        phoneInput.setSelection(phoneInput.getText().length());

        phoneInput.addTextChangedListener(new TextWatcher() {
            private boolean isUpdating = false;

            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isUpdating) return;
                String digits = s.toString().replaceAll("[^\\d]", "");
                if (!digits.startsWith("7")) digits = "7" + digits;
                StringBuilder formatted = new StringBuilder("+7 ");
                if (digits.length() > 1)
                    formatted.append("(").append(digits.substring(1, Math.min(digits.length(), 4)));
                if (digits.length() > 4)
                    formatted.append(") ").append(digits.substring(4, Math.min(digits.length(), 7)));
                if (digits.length() > 7)
                    formatted.append("-").append(digits.substring(7, Math.min(digits.length(), 9)));
                if (digits.length() > 9)
                    formatted.append("-").append(digits.substring(9, Math.min(digits.length(), 11)));
                isUpdating = true;
                phoneInput.setText(formatted.toString());
                phoneInput.setSelection(formatted.length());
                isUpdating = false;
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!s.toString().startsWith("+7 ")) {
                    phoneInput.setText("+7 ");
                    phoneInput.setSelection(3);
                }
            }
        });

        getCodeBtn.setOnClickListener(v -> {
            String digits = phoneInput.getText().toString().replaceAll("[^\\d]", "");
            if (digits.length() == 11) {
                String formattedPhone = "+" + digits;
                sendOtp(formattedPhone);
            } else {
                Toast.makeText(this, "Введите полный номер", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void sendOtp(String phone) {
        new Thread(() -> {
            try {
                JSONObject json = new JSONObject();
                json.put("phone", phone);

                RequestBody body = RequestBody.create(
                        json.toString(),
                        MediaType.parse("application/json; charset=utf-8"));

                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Auth/send-otp")
                        .addHeader("Content-Type", "application/json")
                        .post(body)
                        .build();

                Response response = ApiConfig.getClient().newCall(request).execute();

                if (response.isSuccessful()) {
                    runOnUiThread(() -> {
                        Intent intent = new Intent(this, LoginKodActivity.class);
                        intent.putExtra("USER_PHONE", phone);
                        startActivity(intent);
                    });
                } else {
                    runOnUiThread(() ->
                            Toast.makeText(this, "Ошибка отправки кода", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Ошибка сети: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}