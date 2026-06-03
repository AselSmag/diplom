package com.example.bite;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class TableHallAdapter extends
        RecyclerView.Adapter<TableHallAdapter.VH> {

    public interface OnTableClickListener {
        void onClick(HallFragment.TableInfo table);
    }

    private final Context context;
    private final List<HallFragment.TableInfo> tables;
    private final OnTableClickListener listener;

    public TableHallAdapter(Context context,
                            List<HallFragment.TableInfo> tables,
                            OnTableClickListener listener) {
        this.context  = context;
        this.tables   = tables;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_table_hall, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        HallFragment.TableInfo t = tables.get(pos);

        h.tableNumber.setText("Стол №" + t.tableNumber);
        h.capacity.setText(t.capacity + " чел.");

        if ("occupied".equals(t.status)) {
            h.status.setText("Занят");
            h.card.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
            h.status.setTextColor(Color.parseColor("#800000"));
        } else {
            h.status.setText("Свободен");
            h.card.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
            h.status.setTextColor(Color.parseColor("#2E7D32"));
        }

        h.itemView.setOnClickListener(v -> listener.onClick(t));
    }

    @Override public int getItemCount() { return tables.size(); }

    static class VH extends RecyclerView.ViewHolder {
        CardView card;
        TextView tableNumber, status, capacity;
        VH(View v) {
            super(v);
            card        = v.findViewById(R.id.tableCard);
            tableNumber = v.findViewById(R.id.tableNumber);
            status      = v.findViewById(R.id.tableStatus);
            capacity    = v.findViewById(R.id.tableCapacity);
        }
    }
}