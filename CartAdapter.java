package com.example.bite;

import android.content.Context;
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

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.VH> {

    private final Context context;
    private final List<CartManager.CartItem> items;
    private final OnCartChangedListener listener;

    public interface OnCartChangedListener {
        void onChanged();
    }

    public CartAdapter(Context context, List<CartManager.CartItem> items,
                       OnCartChangedListener listener) {
        this.context  = context;
        this.items    = items;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_cart, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        CartManager.CartItem item = items.get(pos);
        Dish dish = item.dish;

        h.name.setText(dish.name);
        h.price.setText(String.format("%.0f ₽", dish.price * item.quantity));
        h.quantity.setText(String.valueOf(item.quantity));

        if (dish.photoUrl != null && !dish.photoUrl.isEmpty())
            Glide.with(context).load(dish.photoUrl).centerCrop().into(h.image);
        else
            h.image.setImageResource(android.R.drawable.ic_menu_gallery);

        h.decreaseBtn.setOnClickListener(v -> {
            CartManager.getInstance().removeDish(dish);
            listener.onChanged();
        });

        h.increaseBtn.setOnClickListener(v -> {
            CartManager.getInstance().addDish(dish);
            listener.onChanged();
        });

        h.itemView.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(
                    context, DishDetailActivity.class);
            intent.putExtra("dish_id",          dish.id);
            intent.putExtra("dish_name",        dish.name);
            intent.putExtra("dish_description", dish.description);
            intent.putExtra("dish_price",       dish.price);
            intent.putExtra("dish_weight",      dish.weight);
            intent.putExtra("dish_photo_url",   dish.photoUrl);
            intent.putExtra("dish_is_new",      dish.isNew);
            intent.putExtra("dish_is_promo",    dish.isPromo);
            intent.putExtra("from_cart",        true);
            context.startActivity(intent);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView image;
        TextView  name, price, quantity;
        Button    decreaseBtn, increaseBtn;

        VH(View v) {
            super(v);
            image       = v.findViewById(R.id.cartDishImage);
            name        = v.findViewById(R.id.cartDishName);
            price       = v.findViewById(R.id.cartDishPrice);
            quantity    = v.findViewById(R.id.cartQuantity);
            decreaseBtn = v.findViewById(R.id.cartDecreaseBtn);
            increaseBtn = v.findViewById(R.id.cartIncreaseBtn);
        }
    }
}