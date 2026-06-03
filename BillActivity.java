package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class BillActivity extends AppCompatActivity {

    private int    orderId;
    private int    tableNumber;
    private int    guests;
    private double total;
    private List<TableDetailActivity.WaiterDishItem> dishItems = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill);

        // Получаем данные из Intent
        orderId     = getIntent().getIntExtra("order_id",     -1);
        tableNumber = getIntent().getIntExtra("table_number",  0);
        guests      = getIntent().getIntExtra("guests",         1);
        total       = getIntent().getDoubleExtra("total",      0.0);

        // Позиции заказа
        int count = getIntent().getIntExtra("items_count", 0);
        for (int i = 0; i < count; i++) {
            TableDetailActivity.WaiterDishItem d =
                    new TableDetailActivity.WaiterDishItem();
            d.dishName  = getIntent().getStringExtra("item_name_"  + i);
            d.dishPrice = getIntent().getDoubleExtra("item_price_" + i, 0);
            d.quantity  = getIntent().getIntExtra("item_qty_"   + i, 1);
            dishItems.add(d);
        }

        // Шапка
        ((TextView) findViewById(R.id.billTableNumber))
                .setText("№" + tableNumber);
        ((TextView) findViewById(R.id.billGuests))
                .setText(String.valueOf(guests));
        ((TextView) findViewById(R.id.billOrderId))
                .setText(String.valueOf(orderId));
        ((TextView) findViewById(R.id.billTotal))
                .setText(String.format("%.0f ₽", total));

        // Список позиций
        RecyclerView recycler = findViewById(R.id.billItemsRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(new BillAdapter(this, dishItems));

        // Подтверждение оплаты
        Button confirmBtn = findViewById(R.id.confirmPaymentBtn);
        RadioGroup payGroup = findViewById(R.id.paymentMethodGroup);

        confirmBtn.setOnClickListener(v -> {
            // Определяем выбранный способ оплаты
            String method;
            int checked = payGroup.getCheckedRadioButtonId();
            if (checked == R.id.paymentCash)
                method = "Наличные";
            else if (checked == R.id.paymentCard)
                method = "Банковская карта";
            else
                method = "СБП (QR-код)";

            confirmBtn.setEnabled(false);
            confirmBtn.setText("Обработка...");

            // Отправляем запрос закрытия заказа
            new Thread(() -> {
                try {
                    okhttp3.Request request = new okhttp3.Request.Builder()
                            .url(ApiConfig.API_URL + "Waiter/order/"
                                    + orderId + "/bill")
                            .patch(okhttp3.RequestBody.create("",
                                    okhttp3.MediaType.parse("application/json")))
                            .build();
                    okhttp3.Response response = ApiConfig.getClient()
                            .newCall(request).execute();

                    String finalMethod = method;
                    runOnUiThread(() -> {
                        if (response.isSuccessful()) {
                            // Показываем диалог успешной оплаты
                            new android.app.AlertDialog.Builder(this)
                                    .setTitle("✅ Оплата принята")
                                    .setMessage("Способ оплаты: " + finalMethod
                                            + "\nСумма: " + String.format("%.0f ₽", total)
                                            + "\n\nСпасибо! Стол освобождён.")
                                    .setPositiveButton("Готово", (d, w) -> {
                                        // Возвращаемся к схеме зала
                                        Intent intent = new Intent(this,
                                                WaiterActivity.class);
                                        intent.setFlags(
                                                Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                        startActivity(intent);
                                        finish();
                                    })
                                    .setCancelable(false)
                                    .show();
                        } else {
                            Toast.makeText(this, "Ошибка при закрытии заказа",
                                    Toast.LENGTH_SHORT).show();
                            confirmBtn.setEnabled(true);
                            confirmBtn.setText("Подтвердить оплату");
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Ошибка: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        confirmBtn.setEnabled(true);
                        confirmBtn.setText("Подтвердить оплату");
                    });
                }
            }).start();
        });
    }
}