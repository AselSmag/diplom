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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class ChefOrderAdapter extends
        RecyclerView.Adapter<ChefOrderAdapter.VH> {

    public static final int ACTION_START = 1;
    public static final int ACTION_READY = 2;

    public interface OnItemActionListener {
        void onAction(int itemId, int action);
    }

    private final Context context;
    private final List<OrdersFragment.ChefOrder> orders;
    private final OnItemActionListener listener;

    public ChefOrderAdapter(Context context,
                            List<OrdersFragment.ChefOrder> orders,
                            OnItemActionListener listener) {
        this.context  = context;
        this.orders   = orders;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_chef_order, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        OrdersFragment.ChefOrder order = orders.get(pos);
        h.tableNumber.setText("Стол №" + order.tableNumber);
        h.orderTime.setText(order.createdAt);

        // Вложенный RecyclerView для блюд
        ChefDishAdapter dishAdapter = new ChefDishAdapter(
                context, order.items, listener);
        h.dishesRecycler.setLayoutManager(new LinearLayoutManager(context));
        h.dishesRecycler.setAdapter(dishAdapter);
        h.dishesRecycler.setNestedScrollingEnabled(false);
    }

    @Override public int getItemCount() { return orders.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView     tableNumber, orderTime;
        RecyclerView dishesRecycler;
        VH(View v) {
            super(v);
            tableNumber   = v.findViewById(R.id.chefOrderTable);
            orderTime     = v.findViewById(R.id.chefOrderTime);
            dishesRecycler = v.findViewById(R.id.chefDishesRecycler);
        }
    }
}