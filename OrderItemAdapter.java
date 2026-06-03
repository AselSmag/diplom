package com.example.bite;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class OrderItemAdapter extends RecyclerView.Adapter<OrderItemAdapter.VH> {

    public static class OrderDishItem {
        public String dishName;
        public int    quantity;
        public String readinessStatus;
        public int    readinessStatusId;
    }

    private final Context context;
    private final List<OrderDishItem> items;

    public OrderItemAdapter(Context context, List<OrderDishItem> items) {
        this.context = context;
        this.items   = items;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_order_dish, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        OrderDishItem item = items.get(pos);
        h.name.setText(item.dishName);
        h.qty.setText("× " + item.quantity);
        h.readiness.setText(item.readinessStatus);

        // Цвет статуса готовности
        switch (item.readinessStatusId) {
            case 1: h.readiness.setTextColor(Color.parseColor("#888888")); break; // ожидает
            case 2: h.readiness.setTextColor(Color.parseColor("#FF6F00")); break; // готовится
            case 3: h.readiness.setTextColor(Color.parseColor("#2E7D32")); break; // готово
            case 4: h.readiness.setTextColor(Color.parseColor("#800000")); break; // подано
            default: h.readiness.setTextColor(Color.GRAY);
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView name, qty, readiness;
        VH(View v) {
            super(v);
            name      = v.findViewById(R.id.orderDishName);
            qty       = v.findViewById(R.id.orderDishQty);
            readiness = v.findViewById(R.id.orderDishReadiness);
        }
    }
}