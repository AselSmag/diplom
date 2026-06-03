package com.example.bite;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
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

public class ProfileFragment extends Fragment {

    private RecyclerView historyRecycler;
    private TextView     noOrdersLabel;
    private final List<OrderHistoryAdapter.OrderHistory> historyItems = new ArrayList<>();
    private OrderHistoryAdapter historyAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        TextView profileName    = view.findViewById(R.id.profileName);
        TextView profilePhone   = view.findViewById(R.id.profilePhone);
        TextView profileBirthday = view.findViewById(R.id.profileBirthday);
        Button   logoutBtn      = view.findViewById(R.id.logoutBtn);
        historyRecycler         = view.findViewById(R.id.orderHistoryRecycler);
        noOrdersLabel           = view.findViewById(R.id.noOrdersLabel);

        // Данные из сессии
        SessionManager session = new SessionManager(requireContext());
        profileName.setText(session.getFullName() != null
                && !session.getFullName().isEmpty()
                ? session.getFullName() : "Клиент");
        profilePhone.setText(session.getPhone() != null
                ? session.getPhone() : "—");

        // Дата рождения
        String birthday = session.getBirthday();
        if (birthday != null && !birthday.isEmpty()) {
            // Конвертируем из YYYY-MM-DD в DD.MM.YYYY
            try {
                String[] parts = birthday.split("-");
                if (parts.length >= 3)
                    profileBirthday.setText("Дата рождения: "
                            + parts[2] + "." + parts[1] + "." + parts[0]);
                else
                    profileBirthday.setText("Дата рождения: " + birthday);
            } catch (Exception e) {
                profileBirthday.setText("Дата рождения: " + birthday);
            }
        } else {
            profileBirthday.setVisibility(View.GONE);
        }

        // История заказов
        historyRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        historyAdapter = new OrderHistoryAdapter(getContext(), historyItems);
        historyRecycler.setAdapter(historyAdapter);

        loadHistory(session.getProfileId());

        // Выход
        logoutBtn.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(requireContext())
                    .setTitle("Выход")
                    .setMessage("Вы действительно хотите выйти из профиля?")
                    .setPositiveButton("Выйти", (dialog, which) -> {
                        session.clear();
                        Intent intent = new Intent(requireContext(),
                                LoginTelActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
        });

        return view;
    }

    private void loadHistory(String profileId) {
        if (profileId == null || profileId.isEmpty()) {
            noOrdersLabel.setVisibility(View.VISIBLE);
            return;
        }

        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Order/client/"
                                + profileId + "/history")
                        .build();
                Response response = ApiConfig.getClient()
                        .newCall(request).execute();
                String body = response.body().string();

                JsonArray arr = new Gson().fromJson(body, JsonArray.class);
                List<OrderHistoryAdapter.OrderHistory> items = new ArrayList<>();

                if (arr != null) {
                    for (int i = 0; i < arr.size(); i++) {
                        JsonObject o = arr.get(i).getAsJsonObject();
                        OrderHistoryAdapter.OrderHistory h =
                                new OrderHistoryAdapter.OrderHistory();
                        h.id          = o.get("id").getAsInt();
                        h.totalAmount = o.get("total_amount").getAsDouble();
                        h.status      = o.get("order_status").getAsString();
                        h.statusId    = o.has("order_status_id")
                                && !o.get("order_status_id").isJsonNull()
                                ? o.get("order_status_id").getAsInt() : 0;

                        // Форматируем дату
                        String rawDate = o.has("created_at")
                                && !o.get("created_at").isJsonNull()
                                ? o.get("created_at").getAsString() : "";
                        h.date = formatDate(rawDate);

                        items.add(h);
                    }
                }

                requireActivity().runOnUiThread(() -> {
                    historyItems.clear();
                    historyItems.addAll(items);
                    historyAdapter.notifyDataSetChanged();

                    noOrdersLabel.setVisibility(
                            items.isEmpty() ? View.VISIBLE : View.GONE);
                });

            } catch (Exception e) {
                e.printStackTrace();
                requireActivity().runOnUiThread(() ->
                        noOrdersLabel.setVisibility(View.VISIBLE));
            }
        }).start();
    }

    private String formatDate(String raw) {
        try {
            // Формат: 2026-05-12T21:40:21.339044+00:00
            String datePart = raw.substring(0, 10); // YYYY-MM-DD
            String[] parts = datePart.split("-");
            return parts[2] + "." + parts[1] + "." + parts[0];
        } catch (Exception e) {
            return raw;
        }
    }
}