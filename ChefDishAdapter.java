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

public class ChefDishAdapter extends
        RecyclerView.Adapter<ChefDishAdapter.VH> {

    private final Context context;
    private final List<OrdersFragment.ChefOrderItem> items;
    private final ChefOrderAdapter.OnItemActionListener listener;

    public ChefDishAdapter(Context context,
                           List<OrdersFragment.ChefOrderItem> items,
                           ChefOrderAdapter.OnItemActionListener listener) {
        this.context  = context;
        this.items    = items;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_chef_dish, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        OrdersFragment.ChefOrderItem item = items.get(pos);

        h.name.setText(item.dishName + " × " + item.quantity);

        if (item.clientComment != null && !item.clientComment.isEmpty()) {
            h.comment.setText("💬 " + item.clientComment);
            h.comment.setVisibility(View.VISIBLE);
        } else {
            h.comment.setVisibility(View.GONE);
        }

        if (item.dishPhoto != null && !item.dishPhoto.isEmpty())
            Glide.with(context).load(item.dishPhoto).centerCrop().into(h.image);
        else
            h.image.setImageResource(android.R.drawable.ic_menu_gallery);

        // Статус
        h.status.setText(item.readinessStatus);
        switch (item.readinessStatusId) {
            case 1: h.status.setTextColor(Color.parseColor("#888888")); break;
            case 2: h.status.setTextColor(Color.parseColor("#FF6F00")); break;
            case 3: h.status.setTextColor(Color.parseColor("#2E7D32")); break;
        }

        // Кнопки по статусу
        switch (item.readinessStatusId) {
            case 1: // ожидает
                h.startBtn.setVisibility(View.VISIBLE);
                h.readyBtn.setVisibility(View.GONE);
                h.startBtn.setOnClickListener(v ->
                        listener.onAction(item.itemId,
                                ChefOrderAdapter.ACTION_START));
                break;
            case 2: // готовится
                h.startBtn.setVisibility(View.GONE);
                h.readyBtn.setVisibility(View.VISIBLE);
                h.readyBtn.setOnClickListener(v ->
                        listener.onAction(item.itemId,
                                ChefOrderAdapter.ACTION_READY));
                break;
            default: // готово или подано
                h.startBtn.setVisibility(View.GONE);
                h.readyBtn.setVisibility(View.GONE);
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView image;
        TextView  name, comment, status;
        Button    startBtn, readyBtn;
        VH(View v) {
            super(v);
            image    = v.findViewById(R.id.chefDishImage);
            name     = v.findViewById(R.id.chefDishName);
            comment  = v.findViewById(R.id.chefDishComment);
            status   = v.findViewById(R.id.chefDishStatus);
            startBtn = v.findViewById(R.id.startDishBtn);
            readyBtn = v.findViewById(R.id.readyDishBtn);
        }
    }
}