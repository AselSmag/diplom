package com.example.bite;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class WaiterDishAdapter extends
        RecyclerView.Adapter<WaiterDishAdapter.VH> {

    public interface OnServeClickListener {
        void onServe(int itemId);
    }

    private final Context context;
    private final List<TableDetailActivity.WaiterDishItem> items;
    private final OnServeClickListener listener;

    public WaiterDishAdapter(Context context,
                             List<TableDetailActivity.WaiterDishItem> items,
                             OnServeClickListener listener) {
        this.context  = context;
        this.items    = items;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_waiter_dish, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        TableDetailActivity.WaiterDishItem item = items.get(pos);

        h.name.setText(item.dishName);
        h.price.setText(String.format("%.0f ₽ × %d", item.dishPrice, item.quantity));
        h.readiness.setText(item.readinessStatus);

        // Цвет статуса
        switch (item.readinessStatusId) {
            case 1: h.readiness.setTextColor(Color.parseColor("#888888")); break;
            case 2: h.readiness.setTextColor(Color.parseColor("#FF6F00")); break;
            case 3: h.readiness.setTextColor(Color.parseColor("#2E7D32")); break;
            case 4: h.readiness.setTextColor(Color.parseColor("#800000")); break;
        }

        if (item.photoUrl != null && !item.photoUrl.isEmpty())
            Glide.with(context).load(item.photoUrl).centerCrop().into(h.image);
        else
            h.image.setImageResource(android.R.drawable.ic_menu_gallery);

        // Кнопка "Подать" только для готовых блюд
        if (item.readinessStatusId == 3) {
            h.serveBtn.setVisibility(View.VISIBLE);
            h.serveBtn.setOnClickListener(v -> listener.onServe(item.itemId));
        } else {
            h.serveBtn.setVisibility(View.GONE);
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView image;
        TextView  name, price, readiness;
        Button    serveBtn;
        VH(View v) {
            super(v);
            image     = v.findViewById(R.id.waiterDishImage);
            name      = v.findViewById(R.id.waiterDishName);
            price     = v.findViewById(R.id.waiterDishPrice);
            readiness = v.findViewById(R.id.waiterDishReadiness);
            serveBtn  = v.findViewById(R.id.serveDishBtn);
        }
    }
}