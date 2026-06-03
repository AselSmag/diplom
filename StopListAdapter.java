package com.example.bite;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class StopListAdapter extends
        RecyclerView.Adapter<StopListAdapter.VH> {

    public interface OnToggleListener {
        void onToggle(StopListFragment.StopDish dish);
    }

    private final Context context;
    private final List<StopListFragment.StopDish> items;
    private final OnToggleListener listener;

    public StopListAdapter(Context context,
                           List<StopListFragment.StopDish> items,
                           OnToggleListener listener) {
        this.context  = context;
        this.items    = items;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_stoplist_dish, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        StopListFragment.StopDish dish = items.get(pos);

        h.name.setText(dish.name);

        if (dish.photoUrl != null && !dish.photoUrl.isEmpty())
            Glide.with(context).load(dish.photoUrl).centerCrop().into(h.image);
        else
            h.image.setImageResource(android.R.drawable.ic_menu_gallery);

        h.statusText.setText(dish.inStop ? "Стоп-лист" : "В наличии");
        h.statusText.setTextColor(dish.inStop
                ? Color.parseColor("#CC0000")
                : Color.parseColor("#2E7D32"));

        // Переключатель без лишних срабатываний
        h.toggle.setOnCheckedChangeListener(null);
        h.toggle.setChecked(dish.inStop);
        h.toggle.setOnCheckedChangeListener((btn, checked) ->
                listener.onToggle(dish));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView image;
        TextView  name, statusText;
        Switch    toggle;
        VH(View v) {
            super(v);
            image      = v.findViewById(R.id.stopDishImage);
            name       = v.findViewById(R.id.stopDishName);
            statusText = v.findViewById(R.id.stopDishStatus);
            toggle     = v.findViewById(R.id.stopDishToggle);
        }
    }
}