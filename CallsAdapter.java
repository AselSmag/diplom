package com.example.bite;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CallsAdapter extends RecyclerView.Adapter<CallsAdapter.VH> {

    public interface OnAcceptListener { void onAccept(int callId); }

    private final Context context;
    private final List<CallsFragment.CallItem> items;
    private final OnAcceptListener listener;

    public CallsAdapter(Context context,
                        List<CallsFragment.CallItem> items,
                        OnAcceptListener listener) {
        this.context  = context;
        this.items    = items;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_call, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        CallsFragment.CallItem item = items.get(pos);
        h.tableNumber.setText("Стол №" + item.tableNumber);
        h.callType.setText(item.callType);
        h.time.setText(item.time);
        h.acceptBtn.setOnClickListener(v -> listener.onAccept(item.id));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tableNumber, callType, time;
        Button   acceptBtn;
        VH(View v) {
            super(v);
            tableNumber = v.findViewById(R.id.callTableNumber);
            callType    = v.findViewById(R.id.callType);
            time        = v.findViewById(R.id.callTime);
            acceptBtn   = v.findViewById(R.id.acceptCallBtn);
        }
    }
}