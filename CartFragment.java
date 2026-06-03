package com.example.bite;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.json.JSONArray;
import org.json.JSONObject;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class CartFragment extends Fragment {

    private RecyclerView cartRecycler;
    private CartAdapter  cartAdapter;
    private TextView     emptyLabel, totalPriceLabel, guestsCount;
    private Spinner      tableSpinner;
    private EditText     commentInput;
    private Button       orderBtn, decreaseGuestsBtn, increaseGuestsBtn;

    private List<RestaurantTable> tables = new ArrayList<>();
    private int guests = 1;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_cart, container, false);

        cartRecycler      = view.findViewById(R.id.cartRecycler);
        emptyLabel        = view.findViewById(R.id.emptyLabel);
        totalPriceLabel   = view.findViewById(R.id.totalPriceLabel);
        tableSpinner      = view.findViewById(R.id.tableSpinner);
        commentInput      = view.findViewById(R.id.commentInput);
        orderBtn          = view.findViewById(R.id.orderBtn);
        guestsCount       = view.findViewById(R.id.guestsCount);
        decreaseGuestsBtn = view.findViewById(R.id.decreaseGuestsBtn);
        increaseGuestsBtn = view.findViewById(R.id.increaseGuestsBtn);

        cartRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        cartAdapter = new CartAdapter(getContext(),
                CartManager.getInstance().getItems(), this::refreshCart);
        cartRecycler.setAdapter(cartAdapter);

        // Счётчик гостей
        decreaseGuestsBtn.setOnClickListener(v -> {
            if (guests > 1) {
                guests--;
                guestsCount.setText(String.valueOf(guests));
            }
        });

        increaseGuestsBtn.setOnClickListener(v -> {
            if (guests < 20) {
                guests++;
                guestsCount.setText(String.valueOf(guests));
            }
        });

        orderBtn.setOnClickListener(v -> placeOrder());

        loadTables();
        refreshCart();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshCart();
    }

    // ── Обновление корзины ────────────────────────────────────────────────

    private void refreshCart() {
        List<CartManager.CartItem> items = CartManager.getInstance().getItems();
        cartAdapter.notifyDataSetChanged();

        if (items.isEmpty()) {
            emptyLabel.setVisibility(View.VISIBLE);
            cartRecycler.setVisibility(View.GONE);
        } else {
            emptyLabel.setVisibility(View.GONE);
            cartRecycler.setVisibility(View.VISIBLE);
        }

        totalPriceLabel.setText(String.format("%.0f ₽",
                CartManager.getInstance().getTotalPrice()));
    }

    // ── Загрузка столов ──────────────────────────────────────────────────

    private void loadTables() {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Table")
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();
                String body = response.body().string();

                Type type = new TypeToken<List<RestaurantTable>>(){}.getType();
                List<RestaurantTable> allTables = new Gson().fromJson(body, type);

                // Только свободные столы
                tables.clear();
                for (RestaurantTable t : allTables)
                    if ("free".equals(t.status)) tables.add(t);

                requireActivity().runOnUiThread(() -> {
                    List<String> tableNames = new ArrayList<>();
                    for (RestaurantTable t : tables)
                        tableNames.add("Стол №" + t.tableNumber
                                + " (" + t.capacity + " чел.)");

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            requireContext(),
                            android.R.layout.simple_spinner_item,
                            tableNames);
                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item);
                    tableSpinner.setAdapter(adapter);
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    // ── Оформление заказа ────────────────────────────────────────────────

    private void placeOrder() {
        List<CartManager.CartItem> items = CartManager.getInstance().getItems();

        if (items.isEmpty()) {
            Toast.makeText(getContext(), "Корзина пуста", Toast.LENGTH_SHORT).show();
            return;
        }

        if (tables.isEmpty()) {
            Toast.makeText(getContext(), "Нет свободных столов",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedIndex = tableSpinner.getSelectedItemPosition();
        if (selectedIndex < 0 || selectedIndex >= tables.size()) {
            Toast.makeText(getContext(), "Выберите стол", Toast.LENGTH_SHORT).show();
            return;
        }

        RestaurantTable selectedTable = tables.get(selectedIndex);
        SessionManager session = new SessionManager(requireContext());
        String profileId = session.getProfileId();
        String comment   = commentInput.getText().toString().trim();

        double totalAmount = CartManager.getInstance().getTotalPrice();

        orderBtn.setEnabled(false);
        orderBtn.setText("Оформляем...");

        new Thread(() -> {
            try {
                // Формируем тело заказа
                JSONObject orderJson = new JSONObject();
                orderJson.put("clientProfileId", profileId);
                orderJson.put("tableId",         selectedTable.id);
                orderJson.put("totalAmount",      totalAmount);
                orderJson.put("guestsCount",      guests);
                orderJson.put("orderStatusId",    1); // accepted
                orderJson.put("paymentStatusId",  1); // pending

                // Позиции заказа
                JSONArray itemsArray = new JSONArray();
                for (CartManager.CartItem item : items) {
                    JSONObject itemJson = new JSONObject();
                    itemJson.put("dishId",          item.dish.id);
                    itemJson.put("quantity",         item.quantity);
                    itemJson.put("clientComment",
                            comment.isEmpty() ? null : comment);
                    itemJson.put("readinessStatusId", 1); // waiting
                    itemsArray.put(itemJson);
                }
                orderJson.put("items", itemsArray);

                RequestBody body = RequestBody.create(
                        orderJson.toString(),
                        MediaType.parse("application/json; charset=utf-8"));

                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Order")
                        .addHeader("Content-Type", "application/json")
                        .post(body)
                        .build();

                Response response = ApiConfig.getClient().newCall(request).execute();
                String responseBody = response.body().string();



                if (response.isSuccessful()) {
                    // Парсим orderId
                    JSONObject result = new JSONObject(responseBody);
                    int orderId = result.optInt("id", 0);

                    // Сохраняем orderId в сессию
                    session.saveOrderId(orderId);

                    // Очищаем корзину
                    CartManager.getInstance().clear();

                    requireActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(),
                                "Заказ оформлен!", Toast.LENGTH_SHORT).show();
                        orderBtn.setEnabled(true);
                        orderBtn.setText("Оформить заказ");
                        refreshCart();

                        // Переходим на вкладку "Заказ"
                        if (getActivity() instanceof ClientActivity) {
                            ((ClientActivity) getActivity())
                                    .switchTab(R.id.nav_order);
                        }
                    });
                } else {
                    String finalBody = responseBody;
                    requireActivity().runOnUiThread(() -> {
                        // Выводим полный текст в лог
                        android.util.Log.e("ORDER_ERROR", finalBody);
                        Toast.makeText(getContext(),
                                "Ошибка: " + finalBody, Toast.LENGTH_LONG).show();
                        orderBtn.setEnabled(true);
                        orderBtn.setText("Оформить заказ");
                    });
                }
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(),
                            "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    orderBtn.setEnabled(true);
                    orderBtn.setText("Оформить заказ");
                });
            }
        }).start();
    }
}