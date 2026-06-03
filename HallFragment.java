package com.example.bite;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Request;
import okhttp3.Response;

public class HallFragment extends Fragment {

    public static class TableInfo {
        public int    id;
        public int    tableNumber;
        public int    capacity;
        public String status;
        public int    orderId;
        public int    orderStatusId;
    }

    private RecyclerView      hallRecycler;
    private TableHallAdapter  hallAdapter;
    private final List<TableInfo> tables = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_hall, container, false);
        hallRecycler = view.findViewById(R.id.hallRecycler);
        hallRecycler.setLayoutManager(new GridLayoutManager(getContext(), 2));
        hallAdapter = new TableHallAdapter(getContext(), tables, table -> {
            Intent intent = new Intent(getContext(), TableDetailActivity.class);
            intent.putExtra("table_id",     table.id);
            intent.putExtra("table_number", table.tableNumber);
            intent.putExtra("order_id",     table.orderId);
            startActivity(intent);
        });
        hallRecycler.setAdapter(hallAdapter);
        loadTables();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTables();
    }

    private void loadTables() {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Waiter/tables")
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();
                String body = response.body().string();
                JsonArray arr = new Gson().fromJson(body, JsonArray.class);

                List<TableInfo> newTables = new ArrayList<>();
                for (int i = 0; i < arr.size(); i++) {
                    JsonObject o = arr.get(i).getAsJsonObject();
                    TableInfo t  = new TableInfo();
                    t.id          = o.get("id").getAsInt();
                    t.tableNumber = o.get("table_number").getAsInt();
                    t.capacity    = o.get("capacity").getAsInt();
                    t.status      = o.get("status").getAsString();
                    t.orderId     = o.has("order_id")
                            && !o.get("order_id").isJsonNull()
                            ? o.get("order_id").getAsInt() : -1;
                    t.orderStatusId = o.has("order_status_id")
                            && !o.get("order_status_id").isJsonNull()
                            ? o.get("order_status_id").getAsInt() : -1;
                    newTables.add(t);
                }

                requireActivity().runOnUiThread(() -> {
                    tables.clear();
                    tables.addAll(newTables);
                    hallAdapter.notifyDataSetChanged();
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}