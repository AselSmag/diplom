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
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import okhttp3.Request;
import okhttp3.Response;

public class WaiterProfileFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_waiter_profile, container, false);

        TextView name        = view.findViewById(R.id.waiterName);
        TextView phone       = view.findViewById(R.id.waiterPhone);
        TextView callsCount  = view.findViewById(R.id.waiterCallsCount);
        TextView tablesCount = view.findViewById(R.id.waiterTablesCount);
        Button   logout      = view.findViewById(R.id.waiterLogoutBtn);

        SessionManager session = new SessionManager(requireContext());
        name.setText(session.getFullName() != null
                ? session.getFullName() : "Официант");
        phone.setText(session.getPhone() != null
                ? session.getPhone() : "—");

        loadStats(session.getProfileId(), callsCount, tablesCount);

        logout.setOnClickListener(v ->
                new android.app.AlertDialog.Builder(requireContext())
                        .setTitle("Выход")
                        .setMessage("Вы действительно хотите выйти?")
                        .setPositiveButton("Выйти", (d, w) -> {
                            session.clear();
                            Intent intent = new Intent(requireContext(),
                                    LoginTelActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        })
                        .setNegativeButton("Отмена", null)
                        .show());

        return view;
    }

    private void loadStats(String profileId,
                           TextView callsCount, TextView tablesCount) {
        if (profileId == null || profileId.isEmpty()) return;

        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Waiter/stats/" + profileId)
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();
                String body = response.body().string();
                JsonObject json = new Gson().fromJson(body, JsonObject.class);

                int calls  = json.get("calls_accepted").getAsInt();
                int tables = json.get("tables_served").getAsInt();

                requireActivity().runOnUiThread(() -> {
                    callsCount.setText(String.valueOf(calls));
                    tablesCount.setText(String.valueOf(tables));
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}