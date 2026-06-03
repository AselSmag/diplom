package com.example.bite;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class DishAdapter extends RecyclerView.Adapter<DishAdapter.VH> {

    private final Context context;
    private List<Dish> dishes;
    private final OnAddClickListener listener;

    public interface OnAddClickListener {
        void onAdd(Dish dish);
    }

    public DishAdapter(Context context, List<Dish> dishes, OnAddClickListener listener) {
        this.context  = context;
        this.dishes   = dishes;
        this.listener = listener;
    }

    public void updateData(List<Dish> newDishes) {
        this.dishes = newDishes;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_dish, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Dish d = dishes.get(pos);
        h.name.setText(d.name);
        h.price.setText(String.format("%.0f ₽", d.price));

        if (d.weight > 0)
            h.weight.setText(d.weight + " г");
        else
            h.weight.setVisibility(View.GONE);

        // Метки
        StringBuilder tags = new StringBuilder();
        if (d.isNew)   tags.append("🆕 ");
        if (d.isPromo) tags.append("🎁");
        h.tags.setText(tags.toString().trim());
        h.tags.setVisibility(tags.length() > 0 ? View.VISIBLE : View.GONE);

        if (d.photoUrl != null && !d.photoUrl.isEmpty()) {
            Glide.with(context).load(d.photoUrl).centerCrop().into(h.image);
        } else {
            h.image.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        h.addBtn.setOnClickListener(v -> listener.onAdd(d));
        // Клик на карточку — открыть детали
        h.itemView.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(
                    context, DishDetailActivity.class);
            intent.putExtra("dish_id",          d.id);
            intent.putExtra("dish_name",        d.name);
            intent.putExtra("dish_description", d.description);
            intent.putExtra("dish_price",       d.price);
            intent.putExtra("dish_weight",      d.weight);
            intent.putExtra("dish_photo_url",   d.photoUrl);
            intent.putExtra("dish_is_new",      d.isNew);
            intent.putExtra("dish_is_promo",    d.isPromo);
            context.startActivity(intent);
        });
    }

    @Override public int getItemCount() { return dishes.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView image;
        TextView  name, price, weight, tags;
        View      addBtn;
        VH(View v) {
            super(v);
            image  = v.findViewById(R.id.dishImage);
            name   = v.findViewById(R.id.dishName);
            price  = v.findViewById(R.id.dishPrice);
            weight = v.findViewById(R.id.dishWeight);
            tags   = v.findViewById(R.id.dishTags);
            addBtn = v.findViewById(R.id.addToCartBtn);
        }
    }
}