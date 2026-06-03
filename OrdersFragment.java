package com.example.bite;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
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

public class OrdersFragment extends Fragment {

    public static class ChefOrderItem {
        public int    itemId;
        public String dishName;
        public String dishPhoto;
        public int    quantity;
        public String clientComment;
        public String readinessStatus;
        public int    readinessStatusId;
    }

    public static class ChefOrder {
        public int    orderId;
        public int    tableNumber;
        public String createdAt;
        public List<ChefOrderItem> items = new ArrayList<>();
    }

    private RecyclerView    ordersRecycler;
    private TextView        noOrdersLabel;
    private ChefOrderAdapter adapter;
    private final List<ChefOrder> orders = new ArrayList<>();

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_orders, container, false);

        ordersRecycler = view.findViewById(R.id.ordersRecycler);
        noOrdersLabel  = view.findViewById(R.id.noOrdersChefLabel);

        ordersRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ChefOrderAdapter(getContext(), orders,
                (itemId, action) -> {
                    if (action == ChefOrderAdapter.ACTION_START)
                        startItem(itemId);
                    else
                        markReady(itemId);
                });
        ordersRecycler.setAdapter(adapter);

        loadOrders();

        startPolling();
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void loadOrders() {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Chef/orders")
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();
                android.util.Log.d("CHEF_ORDERS", "Code: " + response.code());
                String body = response.body().string();
                android.util.Log.d("CHEF_ORDERS", "Body: " + body);

                JsonArray arr = new Gson().fromJson(body, JsonArray.class);

                List<ChefOrder> newOrders = new ArrayList<>();
                for (int i = 0; i < arr.size(); i++) {
                    JsonObject o = arr.get(i).getAsJsonObject();
                    ChefOrder order   = new ChefOrder();
                    order.orderId     = o.get("order_id").getAsInt();
                    order.tableNumber = o.get("table_number").getAsInt();
                    order.createdAt   = formatTime(
                            o.get("created_at").getAsString());

                    JsonArray items = o.getAsJsonArray("items");
                    for (int j = 0; j < items.size(); j++) {
                        JsonObject it  = items.get(j).getAsJsonObject();
                        ChefOrderItem di = new ChefOrderItem();
                        di.itemId          = it.get("id").getAsInt();
                        di.dishName        = it.get("dish_name").getAsString();
                        di.dishPhoto       = it.has("dish_photo")
                                && !it.get("dish_photo").isJsonNull()
                                ? it.get("dish_photo").getAsString() : null;
                        di.quantity        = it.get("quantity").getAsInt();
                        di.clientComment   = it.has("client_comment")
                                && !it.get("client_comment").isJsonNull()
                                ? it.get("client_comment").getAsString() : "";
                        di.readinessStatus = it.get("readiness_status").getAsString();
                        di.readinessStatusId = it.get("readiness_status_id").getAsInt();
                        order.items.add(di);
                    }
                    newOrders.add(order);
                }

                requireActivity().runOnUiThread(() -> {
                    orders.clear();
                    orders.addAll(newOrders);
                    adapter.notifyDataSetChanged();
                    noOrdersLabel.setVisibility(
                            orders.isEmpty() ? View.VISIBLE : View.GONE);
                });


            } catch (Exception e) {
                e.printStackTrace();
                android.util.Log.e("CHEF_ORDERS", "Error: " + e.getMessage());

            }
        }).start();

    }

    private void startItem(int itemId) {
        patchItem("Chef/item/" + itemId + "/start", "В работу");
    }

    private void markReady(int itemId) {
        patchItem("Chef/item/" + itemId + "/ready", "Готово");
    }

    private void patchItem(String endpoint, String successMsg) {
        new Thread(() -> {
            try {
                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(ApiConfig.API_URL + endpoint)
                        .patch(okhttp3.RequestBody.create("",
                                okhttp3.MediaType.parse("application/json")))
                        .build();
                okhttp3.Response response = ApiConfig.getClient()
                        .newCall(request).execute();
                requireActivity().runOnUiThread(() -> {
                    if (response.isSuccessful()) loadOrders();
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void startPolling() {
        pollRunnable = new Runnable() {
            @Override public void run() {
                loadOrders();
                pollHandler.postDelayed(this, 10000);
            }
        };
        pollHandler.postDelayed(pollRunnable, 10000);
    }

    private String formatTime(String raw) {
        try { return raw.substring(11, 16); }
        catch (Exception e) { return ""; }
    }
}