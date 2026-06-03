package com.example.bite;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Request;
import okhttp3.Response;

public class OrderFragment extends Fragment {

    private LinearLayout noOrderPanel, statusProgress;
    private androidx.core.widget.NestedScrollView orderPanel;
    private TextView     orderStatusText, orderTableText, orderTotalText;
    private RecyclerView orderItemsRecycler;

    private Button goToMenuBtn, callHelpBtn, callBillBtn;
    private LinearLayout callWaiterPanel;

    private OrderItemAdapter itemAdapter;
    private final List<OrderItemAdapter.OrderDishItem> dishItems = new ArrayList<>();

    private Handler  pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;
    private static final int POLL_INTERVAL = 10000; // 10 сек

    private final String[] STATUS_LABELS = {
            "", "Принят", "Готовится", "Готов", "Подан", "Отменён"
    };

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_order, container, false);

        noOrderPanel      = view.findViewById(R.id.noOrderPanel);
        orderPanel        = view.findViewById(R.id.orderPanel);
        orderStatusText   = view.findViewById(R.id.orderStatusText);
        orderTableText    = view.findViewById(R.id.orderTableText);
        orderTotalText    = view.findViewById(R.id.orderTotalText);
        orderItemsRecycler = view.findViewById(R.id.orderItemsRecycler);
        goToMenuBtn       = view.findViewById(R.id.goToMenuBtn);
        callHelpBtn    = view.findViewById(R.id.callHelpBtn);
        callBillBtn    = view.findViewById(R.id.callBillBtn);
        callWaiterPanel = view.findViewById(R.id.callWaiterPanel);

        callHelpBtn.setOnClickListener(v -> callWaiter("Нужна помощь"));
        callBillBtn.setOnClickListener(v -> callWaiter("Нужен счёт"));
        statusProgress    = view.findViewById(R.id.statusProgress);

        orderItemsRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        itemAdapter = new OrderItemAdapter(getContext(), dishItems);
        orderItemsRecycler.setAdapter(itemAdapter);

        goToMenuBtn.setOnClickListener(v -> {
            if (getActivity() instanceof ClientActivity)
                ((ClientActivity) getActivity()).switchTab(R.id.nav_menu);
        });

        callWaiterPanel.setOnClickListener(v ->
                Toast.makeText(getContext(),
                        "Официант вызван!", Toast.LENGTH_SHORT).show());

        loadOrder();
        startPolling();
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopPolling();
    }

    // ── Загрузка заказа ──────────────────────────────────────────────────

    private void loadOrder() {
        SessionManager session = new SessionManager(requireContext());
        int orderId = session.getOrderId();

        if (orderId == -1) {
            showNoOrder();
            return;
        }

        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Order/" + orderId)
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();

                if (!response.isSuccessful()) {
                    requireActivity().runOnUiThread(this::showNoOrder);
                    return;
                }

                String body = response.body().string();
                android.util.Log.d("ORDER_JSON", body); // лог для отладки
                JsonObject json = new Gson().fromJson(body, JsonObject.class);

                // Пробуем оба варианта имён полей
                int statusId = getIntField(json, "order_status_id", "orderStatusId", 1);
                int tableId  = getIntField(json, "table_id", "tableId", 0);
                double total = getDoubleField(json, "total_amount", "totalAmount", 0);

                String statusName = statusId >= 1 && statusId <= 5
                        ? STATUS_LABELS[statusId] : "—";

                // Позиции
                JsonArray itemsArr = null;
                if (json.has("items") && !json.get("items").isJsonNull())
                    itemsArr = json.getAsJsonArray("items");

                List<OrderItemAdapter.OrderDishItem> newItems = new ArrayList<>();
                if (itemsArr != null) {
                    for (int i = 0; i < itemsArr.size(); i++) {
                        JsonObject item = itemsArr.get(i).getAsJsonObject();
                        OrderItemAdapter.OrderDishItem di =
                                new OrderItemAdapter.OrderDishItem();
                        di.dishName = getStringField(item, "dish_name", "dishName", "—");
                        di.quantity = getIntField(item, "quantity", "quantity", 1);
                        di.readinessStatus = getStringField(item,
                                "readiness_status", "readinessStatus", "—");
                        di.readinessStatusId = getIntField(item,
                                "readiness_status_id", "readinessStatusId", 1);
                        newItems.add(di);
                    }
                }

                int finalStatusId = statusId;
                int finalTableId  = tableId;
                double finalTotal = total;
                new SessionManager(requireContext()).saveTableId(finalTableId);
                requireActivity().runOnUiThread(() -> {
                    showOrder();
                    orderStatusText.setText(statusName);
                    orderTableText.setText("№ " + finalTableId);
                    orderTotalText.setText(String.format("%.0f ₽", finalTotal));
                    buildStatusProgress(finalStatusId);

                    dishItems.clear();
                    dishItems.addAll(newItems);
                    itemAdapter.notifyDataSetChanged();

                    callWaiterPanel.setVisibility(
                            finalStatusId >= 4 ? View.GONE : View.VISIBLE);
                });

            } catch (Exception e) {
                e.printStackTrace();
                android.util.Log.e("ORDER_ERROR", e.getMessage());
            }
        }).start();
    }

// ── Вспомогательные методы для чтения JSON ───────────────────────────

    private int getIntField(JsonObject obj, String key1, String key2, int def) {
        if (obj.has(key1) && !obj.get(key1).isJsonNull())
            return obj.get(key1).getAsInt();
        if (obj.has(key2) && !obj.get(key2).isJsonNull())
            return obj.get(key2).getAsInt();
        return def;
    }

    private double getDoubleField(JsonObject obj, String key1, String key2, double def) {
        if (obj.has(key1) && !obj.get(key1).isJsonNull())
            return obj.get(key1).getAsDouble();
        if (obj.has(key2) && !obj.get(key2).isJsonNull())
            return obj.get(key2).getAsDouble();
        return def;
    }

    private String getStringField(JsonObject obj, String key1, String key2, String def) {
        if (obj.has(key1) && !obj.get(key1).isJsonNull())
            return obj.get(key1).getAsString();
        if (obj.has(key2) && !obj.get(key2).isJsonNull())
            return obj.get(key2).getAsString();
        return def;
    }

    // ── Прогресс статусов ────────────────────────────────────────────────

    private void buildStatusProgress(int currentStatusId) {
        statusProgress.removeAllViews();

        String[] steps   = { "Принят", "Готовится", "Готов", "Подан" };
        int[]    stepIds = { 1, 2, 3, 4 };

        for (int i = 0; i < steps.length; i++) {
            // Точка
            View dot = new View(getContext());
            int size = dpToPx(12);
            LinearLayout.LayoutParams dotParams =
                    new LinearLayout.LayoutParams(size, size);
            dotParams.setMargins(0, 0, 0, 0);
            dot.setLayoutParams(dotParams);

            boolean active = stepIds[i] <= currentStatusId;
            dot.setBackgroundColor(active
                    ? getResources().getColor(R.color.burgundy, null)
                    : getResources().getColor(R.color.white, null));

            // Обводка для неактивных
            if (!active) dot.setBackgroundResource(
                    android.R.drawable.presence_invisible);

            // Лейбл + точка в колонке
            LinearLayout col = new LinearLayout(getContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(android.view.Gravity.CENTER);
            LinearLayout.LayoutParams colParams =
                    new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            col.setLayoutParams(colParams);

            col.addView(dot);

            TextView label = new TextView(getContext());
            label.setText(steps[i]);
            label.setTextSize(10f);
            label.setGravity(android.view.Gravity.CENTER);
            label.setTextColor(active
                    ? getResources().getColor(R.color.burgundy, null)
                    : 0xFF888888);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dpToPx(4), 0, 0);
            label.setLayoutParams(lp);
            col.addView(label);

            statusProgress.addView(col);

            // Линия между шагами
            if (i < steps.length - 1) {
                View line = new View(getContext());
                LinearLayout.LayoutParams lineParams =
                        new LinearLayout.LayoutParams(0, dpToPx(2), 1f);
                lineParams.setMargins(0, dpToPx(5), 0, 0);
                line.setLayoutParams(lineParams);
                line.setBackgroundColor(stepIds[i] < currentStatusId
                        ? getResources().getColor(R.color.burgundy, null)
                        : 0xFFE0D8D0);
                statusProgress.addView(line);
            }
        }
    }

    // ── Polling ──────────────────────────────────────────────────────────

    private void startPolling() {
        pollRunnable = new Runnable() {
            @Override public void run() {
                loadOrder();
                pollHandler.postDelayed(this, POLL_INTERVAL);
            }
        };
        pollHandler.postDelayed(pollRunnable, POLL_INTERVAL);
    }

    private void stopPolling() {
        if (pollRunnable != null)
            pollHandler.removeCallbacks(pollRunnable);
    }

    // ── Вспомогательные ─────────────────────────────────────────────────

    private void callWaiter(String reason) {
        // call_type_id: 2 = Нужна помощь, 3 = Нужен счёт
        int callTypeId = reason.equals("Нужна помощь") ? 2 : 3;

        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("Вызов официанта")
                .setMessage("Вызвать официанта? Причина: " + reason)
                .setPositiveButton("Да", (dialog, which) -> {
                    int tableId = new SessionManager(requireContext()).getTableId();
                    if (tableId == -1) {
                        Toast.makeText(getContext(),
                                "Ошибка: стол не определён", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    sendWaiterCall(tableId, callTypeId);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void sendWaiterCall(int tableId, int callTypeId) {
        new Thread(() -> {
            try {
                org.json.JSONObject json = new org.json.JSONObject();
                json.put("tableId",    tableId);
                json.put("callTypeId", callTypeId);
                json.put("orderItemId", org.json.JSONObject.NULL);

                okhttp3.RequestBody body = okhttp3.RequestBody.create(
                        json.toString(),
                        okhttp3.MediaType.parse("application/json; charset=utf-8"));

                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(ApiConfig.API_URL + "Waiter/calls")
                        .post(body)
                        .build();

                okhttp3.Response response = ApiConfig.getClient()
                        .newCall(request).execute();

                requireActivity().runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        Toast.makeText(getContext(),
                                "Официант вызван!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(),
                                "Ошибка вызова", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
    private void showNoOrder() {
        noOrderPanel.setVisibility(View.VISIBLE);
        orderPanel.setVisibility(View.GONE);
    }

    private void showOrder() {
        noOrderPanel.setVisibility(View.GONE);
        orderPanel.setVisibility(View.VISIBLE);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}