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

public class PromotionAdapter extends RecyclerView.Adapter<PromotionAdapter.VH> {

    private final Context context;
    private final List<Promotion> promos;
    private OnPromoClickListener listener;

    public interface OnPromoClickListener {
        void onClick(Promotion promo);
    }

    public PromotionAdapter(Context context, List<Promotion> promos,
                            OnPromoClickListener listener) {
        this.context  = context;
        this.promos   = promos;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_promotion, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Promotion p = promos.get(pos);
        h.name.setText(p.name);
        if (p.photoUrl != null && !p.photoUrl.isEmpty()) {
            Glide.with(context).load(p.photoUrl).centerCrop().into(h.image);
        } else {
            h.image.setImageResource(android.R.drawable.ic_menu_gallery);
        }
        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    @Override public int getItemCount() { return promos.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView image;
        TextView  name;
        VH(View v) {
            super(v);
            image = v.findViewById(R.id.promoImage);
            name  = v.findViewById(R.id.promoName);
        }
    }
}