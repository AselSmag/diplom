package com.example.bite;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class BillAdapter extends RecyclerView.Adapter<BillAdapter.VH> {

    private final Context context;
    private final List<TableDetailActivity.WaiterDishItem> items;

    public BillAdapter(Context context,
                       List<TableDetailActivity.WaiterDishItem> items) {
        this.context = context;
        this.items   = items;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_bill_row, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        TableDetailActivity.WaiterDishItem item = items.get(pos);
        h.name.setText(item.dishName);
        h.qty.setText("× " + item.quantity);
        h.sum.setText(String.format("%.0f ₽",
                item.dishPrice * item.quantity));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView name, qty, sum;
        VH(View v) {
            super(v);
            name = v.findViewById(R.id.billDishName);
            qty  = v.findViewById(R.id.billDishQty);
            sum  = v.findViewById(R.id.billDishSum);
        }
    }
}