package com.example.bite;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Request;
import okhttp3.Response;

public class CallsFragment extends Fragment {

    public static class CallItem {
        public int    id;
        public int    tableNumber;
        public String callType;
        public String time;
    }

    private RecyclerView  callsRecycler;
    private TextView      noCallsLabel;
    private CallsAdapter  callsAdapter;
    private final List<CallItem> calls = new ArrayList<>();

    private final Handler  pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_calls, container, false);

        callsRecycler = view.findViewById(R.id.callsRecycler);
        noCallsLabel  = view.findViewById(R.id.noCallsLabel);

        callsRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        callsAdapter = new CallsAdapter(getContext(), calls, callId -> {
            acceptCall(callId);
        });
        callsRecycler.setAdapter(callsAdapter);

        loadCalls();
        startPolling();
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void loadCalls() {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Waiter/calls")
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();
                String body = response.body().string();
                JsonArray arr = new Gson().fromJson(body, JsonArray.class);

                List<CallItem> newCalls = new ArrayList<>();
                for (int i = 0; i < arr.size(); i++) {
                    JsonObject o = arr.get(i).getAsJsonObject();
                    CallItem c   = new CallItem();
                    c.id          = o.get("id").getAsInt();
                    c.tableNumber = o.get("table_number").getAsInt();
                    c.callType    = o.get("call_type").getAsString();
                    String raw    = o.has("created_at")
                            && !o.get("created_at").isJsonNull()
                            ? o.get("created_at").getAsString() : "";
                    c.time = formatTime(raw);
                    newCalls.add(c);
                }

                requireActivity().runOnUiThread(() -> {
                    calls.clear();
                    calls.addAll(newCalls);
                    callsAdapter.notifyDataSetChanged();
                    noCallsLabel.setVisibility(
                            calls.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void acceptCall(int callId) {
        new Thread(() -> {
            try {
                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(ApiConfig.API_URL + "Waiter/calls/" + callId + "/accept")
                        .patch(okhttp3.RequestBody.create("",
                                okhttp3.MediaType.parse("application/json")))
                        .build();
                okhttp3.Response response = ApiConfig.getClient()
                        .newCall(request).execute();
                requireActivity().runOnUiThread(() -> {
                    if (response.isSuccessful()) {
                        Toast.makeText(getContext(),
                                "Вызов принят", Toast.LENGTH_SHORT).show();
                        loadCalls();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void startPolling() {
        pollRunnable = new Runnable() {
            @Override public void run() {
                loadCalls();
                pollHandler.postDelayed(this, 10000);
            }
        };
        pollHandler.postDelayed(pollRunnable, 10000);
    }

    private String formatTime(String raw) {
        try {
            return raw.substring(11, 16); // HH:mm
        } catch (Exception e) {
            return "";
        }
    }
}