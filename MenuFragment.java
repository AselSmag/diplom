package com.example.bite;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Request;
import okhttp3.Response;

public class MenuFragment extends Fragment {

    private ViewPager2       promoViewPager;
    private LinearLayout     promoIndicator;
    private LinearLayout     categoriesContainer;
    private RecyclerView     dishesRecycler;
    private EditText         searchInput;

    private PromotionAdapter promoAdapter;
    private DishAdapter      dishAdapter;

    private List<Promotion>   allPromos     = new ArrayList<>();
    private List<DishCategory> allCategories = new ArrayList<>();
    private List<Dish>         allDishes     = new ArrayList<>();
    private List<Dish>         filteredDishes = new ArrayList<>();

    private int selectedCategoryId = -1; // -1 = все

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_menu, container, false);

        promoViewPager      = view.findViewById(R.id.promoViewPager);
        promoIndicator      = view.findViewById(R.id.promoIndicator);
        categoriesContainer = view.findViewById(R.id.categoriesContainer);
        dishesRecycler      = view.findViewById(R.id.dishesRecycler);
        searchInput         = view.findViewById(R.id.searchInput);

        // Сетка 2 колонки
        dishesRecycler.setLayoutManager(new GridLayoutManager(getContext(), 2));
        dishAdapter = new DishAdapter(getContext(), filteredDishes, dish -> {
            CartManager.getInstance().addDish(dish);
            Toast.makeText(getContext(),
                    dish.name + " добавлено в корзину", Toast.LENGTH_SHORT).show();
        });
        dishesRecycler.setAdapter(dishAdapter);

        // Поиск
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                filterDishes(s.toString());
            }
        });

        loadData();
        return view;
    }

    private void loadData() {
        new Thread(() -> {
            loadPromotions();
            loadCategories();
            loadDishes();
        }).start();
    }

    private void loadPromotions() {
        try {
            Request request = new Request.Builder()
                    .url(ApiConfig.API_URL + "Promotion")
                    .build();
            Response response = ApiConfig.getClient().newCall(request).execute();
            String body = response.body().string();

            Type type = new TypeToken<List<Promotion>>(){}.getType();
            List<Promotion> promos = new Gson().fromJson(body, type);
            // Только активные
            allPromos.clear();
            for (Promotion p : promos)
                if (p.isActive) allPromos.add(p);

            requireActivity().runOnUiThread(this::setupPromoSlider);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadCategories() {
        try {
            Request request = new Request.Builder()
                    .url(ApiConfig.API_URL + "Menu/categories")
                    .build();
            Response response = ApiConfig.getClient().newCall(request).execute();
            String body = response.body().string();

            Type type = new TypeToken<List<DishCategory>>(){}.getType();
            allCategories = new Gson().fromJson(body, type);

            requireActivity().runOnUiThread(this::setupCategories);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadDishes() {
        try {
            Request request = new Request.Builder()
                    .url(ApiConfig.API_URL + "Menu/dishes")
                    .build();
            Response response = ApiConfig.getClient().newCall(request).execute();
            String body = response.body().string();

            Type type = new TypeToken<List<Dish>>(){}.getType();
            allDishes = new Gson().fromJson(body, type);
            // Только доступные (не стоп-лист)
            List<Dish> available = new ArrayList<>();
            for (Dish d : allDishes)
                if (d.statusId != 2) available.add(d);
            allDishes = available;

            requireActivity().runOnUiThread(() -> {
                filteredDishes.clear();
                filteredDishes.addAll(allDishes);
                dishAdapter.updateData(filteredDishes);
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── Слайдер акций ────────────────────────────────────────────────────────

    private void setupPromoSlider() {
        if (allPromos.isEmpty()) {
            promoViewPager.setVisibility(View.GONE);
            promoIndicator.setVisibility(View.GONE);
            return;
        }

        promoAdapter = new PromotionAdapter(getContext(), allPromos, promo -> {
            // Показываем диалог с деталями акции
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle(promo.name)
                    .setMessage(promo.description != null ? promo.description : "")
                    .setPositiveButton("Закрыть", null)
                    .show();
        });
        promoViewPager.setAdapter(promoAdapter);

        // Индикатор точек
        setupIndicator(allPromos.size());
        promoViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicator(position);
            }
        });

        // Автопрокрутка
        new android.os.Handler(android.os.Looper.getMainLooper())
                .postDelayed(new Runnable() {
                    @Override public void run() {
                        if (!isAdded()) return;
                        int next = (promoViewPager.getCurrentItem() + 1) % allPromos.size();
                        promoViewPager.setCurrentItem(next, true);
                        new android.os.Handler(android.os.Looper.getMainLooper())
                                .postDelayed(this, 3000);
                    }
                }, 3000);
    }

    private void setupIndicator(int count) {
        promoIndicator.removeAllViews();
        for (int i = 0; i < count; i++) {
            View dot = new View(getContext());
            int size = 8;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    dpToPx(size), dpToPx(size));
            params.setMargins(dpToPx(4), 0, dpToPx(4), 0);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(i == 0
                    ? android.R.drawable.presence_online
                    : android.R.drawable.presence_invisible);
            promoIndicator.addView(dot);
        }
    }

    private void updateIndicator(int position) {
        for (int i = 0; i < promoIndicator.getChildCount(); i++) {
            promoIndicator.getChildAt(i).setBackgroundResource(
                    i == position
                            ? android.R.drawable.presence_online
                            : android.R.drawable.presence_invisible);
        }
    }

    // ── Категории ────────────────────────────────────────────────────────────

    private void setupCategories() {
        categoriesContainer.removeAllViews();

        // Кнопка "Все"
        addCategoryButton("Все", -1);
        for (DishCategory cat : allCategories)
            addCategoryButton(cat.name, cat.id);
    }

    private void addCategoryButton(String name, int categoryId) {
        Button btn = new Button(getContext());
        btn.setText(name);
        btn.setTextSize(13f);
        btn.setAllCaps(false);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, dpToPx(8), 0);
        btn.setLayoutParams(params);

        updateCategoryButtonStyle(btn, categoryId == selectedCategoryId);

        btn.setOnClickListener(v -> {
            selectedCategoryId = categoryId;
            // Сбрасываем стили всех кнопок
            for (int i = 0; i < categoriesContainer.getChildCount(); i++) {
                View child = categoriesContainer.getChildAt(i);
                if (child instanceof Button) {
                    updateCategoryButtonStyle((Button) child, false);
                }
            }
            updateCategoryButtonStyle(btn, true);
            filterByCategory(categoryId);
        });

        categoriesContainer.addView(btn);
    }

    private void updateCategoryButtonStyle(Button btn, boolean active) {
        if (active) {
            btn.setBackgroundColor(requireContext()
                    .getColor(R.color.burgundy));
            btn.setTextColor(requireContext().getColor(R.color.white));
        } else {
            btn.setBackgroundColor(requireContext().getColor(R.color.white));
            btn.setTextColor(requireContext().getColor(R.color.burgundy));
        }
    }

    private void filterByCategory(int categoryId) {
        filteredDishes.clear();
        if (categoryId == -1) {
            filteredDishes.addAll(allDishes);
        } else {
            for (Dish d : allDishes)
                if (d.categoryId == categoryId) filteredDishes.add(d);
        }
        String query = searchInput.getText().toString();
        if (!query.isEmpty()) filterDishes(query);
        else dishAdapter.updateData(new ArrayList<>(filteredDishes));
    }

    private void filterDishes(String query) {
        List<Dish> source = selectedCategoryId == -1
                ? allDishes : filteredDishes;
        List<Dish> result = new ArrayList<>();
        String q = query.toLowerCase().trim();
        for (Dish d : source)
            if (d.name.toLowerCase().contains(q)) result.add(d);
        dishAdapter.updateData(result);
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}