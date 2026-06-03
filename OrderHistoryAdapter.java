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

public class OrderHistoryAdapter extends
        RecyclerView.Adapter<OrderHistoryAdapter.VH> {

    public static class OrderHistory {
        public int    id;
        public String date;
        public double totalAmount;
        public String status;
        public int    statusId;
    }

    private final Context context;
    private final List<OrderHistory> items;

    public OrderHistoryAdapter(Context context, List<OrderHistory> items) {
        this.context = context;
        this.items   = items;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_order_history, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        OrderHistory item = items.get(pos);
        h.orderId.setText("Заказ №" + item.id);
        h.date.setText(item.date);
        h.total.setText(String.format("%.0f ₽", item.totalAmount));
        h.status.setText(item.status);

        // Цвет статуса
        switch (item.statusId) {
            case 1: h.status.setTextColor(Color.parseColor("#2196F3")); break;
            case 2: h.status.setTextColor(Color.parseColor("#FF6F00")); break;
            case 3: h.status.setTextColor(Color.parseColor("#2E7D32")); break;
            case 4: h.status.setTextColor(Color.parseColor("#800000")); break;
            case 5: h.status.setTextColor(Color.parseColor("#CC0000")); break;
            default: h.status.setTextColor(Color.GRAY);
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView orderId, date, total, status;
        VH(View v) {
            super(v);
            orderId = v.findViewById(R.id.historyOrderId);
            date    = v.findViewById(R.id.historyDate);
            total   = v.findViewById(R.id.historyTotal);
            status  = v.findViewById(R.id.historyStatus);
        }
    }
}