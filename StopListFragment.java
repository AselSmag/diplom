package com.example.bite;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Request;
import okhttp3.Response;

public class StopListFragment extends Fragment {

    public static class StopDish {
        public int    id;
        public String name;
        public String photoUrl;
        public boolean inStop;
    }

    private RecyclerView    stopRecycler;
    private StopListAdapter stopAdapter;
    private EditText        searchInput;
    private final List<StopDish> allDishes      = new ArrayList<>();
    private final List<StopDish> filteredDishes = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stoplist, container, false);

        stopRecycler = view.findViewById(R.id.stopRecycler);
        searchInput  = view.findViewById(R.id.stopSearchInput);

        stopRecycler.setLayoutManager(new GridLayoutManager(getContext(), 2));
        stopAdapter = new StopListAdapter(getContext(), filteredDishes,
                dish -> toggleStop(dish));
        stopRecycler.setAdapter(stopAdapter);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                filterDishes(s.toString());
            }
        });

        loadDishes();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDishes();
    }

    private void loadDishes() {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(ApiConfig.API_URL + "Chef/stoplist")
                        .build();
                Response response = ApiConfig.getClient().newCall(request).execute();
                String body = response.body().string();

                android.util.Log.d("CHEF_STOP", "Response: " + body);

                JsonArray arr = new Gson().fromJson(body, JsonArray.class);

                List<StopDish> dishes = new ArrayList<>();
                for (int i = 0; i < arr.size(); i++) {
                    JsonObject o = arr.get(i).getAsJsonObject();
                    StopDish d   = new StopDish();
                    d.id       = o.get("id").getAsInt();
                    d.name     = o.get("name").getAsString();
                    d.photoUrl = o.has("photo_url")
                            && !o.get("photo_url").isJsonNull()
                            ? o.get("photo_url").getAsString() : null;
                    d.inStop   = o.get("in_stop").getAsBoolean();
                    dishes.add(d);
                }

                requireActivity().runOnUiThread(() -> {
                    allDishes.clear();
                    allDishes.addAll(dishes);
                    filterDishes(searchInput.getText().toString());
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void filterDishes(String query) {
        filteredDishes.clear();
        String q = query.toLowerCase().trim();
        for (StopDish d : allDishes)
            if (q.isEmpty() || d.name.toLowerCase().contains(q))
                filteredDishes.add(d);
        stopAdapter.notifyDataSetChanged();
    }

    private void toggleStop(StopDish dish) {
        new Thread(() -> {
            try {
                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(ApiConfig.API_URL + "Chef/dish/"
                                + dish.id + "/toggle-stop")
                        .patch(okhttp3.RequestBody.create("",
                                okhttp3.MediaType.parse("application/json")))
                        .build();
                okhttp3.Response response = ApiConfig.getClient()
                        .newCall(request).execute();
                if (response.isSuccessful())
                    requireActivity().runOnUiThread(this::loadDishes);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}