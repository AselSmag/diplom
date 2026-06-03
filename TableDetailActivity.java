package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Request;
import okhttp3.Response;

public class TableDetailActivity extends AppCompatActivity {

    private int tableId, tableNumber, orderId;
    private TextView  orderStatusText, totalText, guestsText, noOrderText;
    private RecyclerView itemsRecycler;
    private Button   billBtn;
    private View     orderContent;

    private final List<WaiterDishItem> dishItems = new ArrayList<>();
    private WaiterDishAdapter dishAdapter;

    public static class WaiterDishItem {
        public int    itemId;
        public String dishName;
        public double dishPrice;
        public String photoUrl;
        public int    quantity;
        public String readinessStatus;
        public int    readinessStatusId;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_table_detail);

        tableId     = getIntent().getIntExtra("table_id",     0);
        tableNumber = getIntent().getIntExtra("table_number", 0);
        orderId     = getIntent().getIntExtra("order_id",    -1);

        TextView title = findViewById(R.id.tableDetailTitle);
        title.setText("Стол №" + tableNumber);

        orderStatusText = findViewById(R.id.orderStatusText);
        totalText       = findViewById(R.id.orderTotalText);
        guestsText      = findViewById(R.id.orderGuestsText);
        noOrderText     = findViewById(R.id.noOrderText);
        orderContent    = findViewById(R.id.orderContent);
        itemsRecycler   = findViewById(R.id.tableItemsRecycler);
        billBtn         = findViewById(R.id.billBtn);

        itemsRecycler.setLayoutManager(new LinearLayoutManager(this));
        dishAdapter = new WaiterDishAdapter(this, dishItems, itemId -> {
            serveItem(itemId);
        });
        itemsRecycler.setAdapter(dishAdapter);

        billBtn.setOnClickListener(v -> issueBill());

        if (orderId == -1) {
            noOrderText.setVisibility(View.VISIBLE);
            orderContent.setVisibility(View.GONE);
        } else {
            loadOrder();
        }
    }

    private void loadOrder() {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Waiter/table/" + tableId + "/order")
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();
                String body = response.body().string();

                if (!response.isSuccessful()) {
                    runOnUiThread(() -> {
                        noOrderText.setVisibility(View.VISIBLE);
                        orderContent.setVisibility(View.GONE);
                    });
                    return;
                }

                JsonObject json = new Gson().fromJson(body, JsonObject.class);
                String status  = json.get("order_status").getAsString();
                double total   = json.get("total_amount").getAsDouble();
                int guests     = json.get("guests_count").getAsInt();
                orderId        = json.get("order_id").getAsInt();

                JsonArray arr  = json.getAsJsonArray("items");
                List<WaiterDishItem> items = new ArrayList<>();
                for (int i = 0; i < arr.size(); i++) {
                    JsonObject o = arr.get(i).getAsJsonObject();
                    WaiterDishItem d  = new WaiterDishItem();
                    d.itemId          = o.get("id").getAsInt();
                    d.dishName        = o.get("dish_name").getAsString();
                    d.dishPrice       = o.get("dish_price").getAsDouble();
                    d.photoUrl        = o.has("dish_photo")
                            && !o.get("dish_photo").isJsonNull()
                            ? o.get("dish_photo").getAsString() : null;
                    d.quantity        = o.get("quantity").getAsInt();
                    d.readinessStatus = o.get("readiness_status").getAsString();
                    d.readinessStatusId = o.get("readiness_status_id").getAsInt();
                    items.add(d);
                }

                runOnUiThread(() -> {
                    noOrderText.setVisibility(View.GONE);
                    orderContent.setVisibility(View.VISIBLE);
                    orderStatusText.setText("Статус: " + status);
                    totalText.setText(String.format("Итого: %.0f ₽", total));
                    guestsText.setText("Гостей: " + guests);
                    dishItems.clear();
                    dishItems.addAll(items);
                    dishAdapter.notifyDataSetChanged();
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void serveItem(int itemId) {
        new Thread(() -> {
            try {
                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(ApiConfig.API_URL + "Waiter/item/" + itemId + "/serve")
                        .patch(okhttp3.RequestBody.create("",
                                okhttp3.MediaType.parse("application/json")))
                        .build();
                okhttp3.Response response = ApiConfig.getClient()
                        .newCall(request).execute();

                runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        Toast.makeText(this, "Блюдо отмечено как поданное",
                                Toast.LENGTH_SHORT).show();
                        loadOrder();
                    } else {
                        Toast.makeText(this, "Ошибка",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void issueBill() {
        // Открываем экран чека вместо диалога
        Intent intent = new Intent(this, BillActivity.class);
        intent.putExtra("order_id",     orderId);
        intent.putExtra("table_number", tableNumber);
        intent.putExtra("total",        parseTotal());
        intent.putExtra("guests",       parseGuests());
        intent.putExtra("items_count",  dishItems.size());

        for (int i = 0; i < dishItems.size(); i++) {
            intent.putExtra("item_name_"  + i, dishItems.get(i).dishName);
            intent.putExtra("item_price_" + i, dishItems.get(i).dishPrice);
            intent.putExtra("item_qty_"   + i, dishItems.get(i).quantity);
        }

        startActivity(intent);
    }

    private double parseTotal() {
        try {
            String text = totalText.getText().toString()
                    .replace("Итого: ", "").replace(" ₽", "");
            return Double.parseDouble(text);
        } catch (Exception e) { return 0; }
    }

    private int parseGuests() {
        try {
            return Integer.parseInt(
                    guestsText.getText().toString().replace("Гостей: ", ""));
        } catch (Exception e) { return 1; }
    }
}