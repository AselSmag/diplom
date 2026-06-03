package com.example.bite;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;

public class DishDetailActivity extends AppCompatActivity {

    private int quantity = 1;
    private Dish dish;
    private boolean fromCart = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dish_detail);

        // Получаем данные блюда из Intent
        dish = new Dish();
        dish.id          = getIntent().getIntExtra("dish_id", 0);
        dish.name        = getIntent().getStringExtra("dish_name");
        dish.description = getIntent().getStringExtra("dish_description");
        dish.price       = getIntent().getDoubleExtra("dish_price", 0);
        dish.weight      = getIntent().getIntExtra("dish_weight", 0);
        dish.photoUrl    = getIntent().getStringExtra("dish_photo_url");
        dish.isNew       = getIntent().getBooleanExtra("dish_is_new", false);
        dish.isPromo     = getIntent().getBooleanExtra("dish_is_promo", false);
        fromCart         = getIntent().getBooleanExtra("from_cart", false);

        // Вью
        ImageView   detailImage       = findViewById(R.id.detailImage);
        TextView    detailName        = findViewById(R.id.detailName);
        TextView    detailPrice       = findViewById(R.id.detailPrice);
        TextView    detailWeight      = findViewById(R.id.detailWeight);
        TextView    detailDescription = findViewById(R.id.detailDescription);
        TextView    detailTags        = findViewById(R.id.detailTags);
        TextView    quantityText      = findViewById(R.id.quantityText);
        TextView    totalPrice        = findViewById(R.id.totalPrice);
        Button      decreaseBtn       = findViewById(R.id.decreaseBtn);
        Button      increaseBtn       = findViewById(R.id.increaseBtn);
        Button      addToCartBtn      = findViewById(R.id.addToCartBtn);
        Button      removeFromCartBtn = findViewById(R.id.removeFromCartBtn);
        ImageButton backBtn           = findViewById(R.id.backBtn);

        // Если открыто из корзины — меняем кнопки
        if (fromCart) {
            int currentQty = CartManager.getInstance().getQuantity(dish);
            quantity = currentQty > 0 ? currentQty : 1;
            quantityText.setText(String.valueOf(quantity));
            totalPrice.setText(String.format("%.0f ₽", dish.price * quantity));

            addToCartBtn.setText("Обновить количество");
            removeFromCartBtn.setVisibility(View.VISIBLE);
        }

        // Заполняем данные
        detailName.setText(dish.name);
        detailPrice.setText(String.format("%.0f ₽", dish.price));
        totalPrice.setText(String.format("%.0f ₽", dish.price * quantity));

        if (dish.weight > 0)
            detailWeight.setText(dish.weight + " г");
        else
            detailWeight.setVisibility(View.GONE);

        if (dish.description != null && !dish.description.isEmpty()) {
            detailDescription.setText(dish.description);
            detailDescription.setVisibility(View.VISIBLE);
        }

        // Метки
        StringBuilder tags = new StringBuilder();
        if (dish.isNew)   tags.append("🆕 ");
        if (dish.isPromo) tags.append("🎁");
        if (tags.length() > 0) {
            detailTags.setText(tags.toString().trim());
            detailTags.setVisibility(View.VISIBLE);
        }

        // Фото
        if (dish.photoUrl != null && !dish.photoUrl.isEmpty())
            Glide.with(this).load(dish.photoUrl).centerCrop().into(detailImage);
        else
            detailImage.setImageResource(android.R.drawable.ic_menu_gallery);

        // Счётчик — уменьшить
        decreaseBtn.setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                quantityText.setText(String.valueOf(quantity));
                totalPrice.setText(String.format("%.0f ₽", dish.price * quantity));
            }
        });

        // Счётчик — увеличить
        increaseBtn.setOnClickListener(v -> {
            if (quantity < 99) {
                quantity++;
                quantityText.setText(String.valueOf(quantity));
                totalPrice.setText(String.format("%.0f ₽", dish.price * quantity));
            }
        });

        // Добавить / обновить в корзине
        addToCartBtn.setOnClickListener(v -> {
            if (fromCart) {
                // Обновляем количество — сначала удаляем все, потом добавляем нужное
                CartManager cart = CartManager.getInstance();
                // Убираем все вхождения этого блюда
                int current = cart.getQuantity(dish);
                for (int i = 0; i < current; i++) cart.removeDish(dish);
                // Добавляем нужное количество
                for (int i = 0; i < quantity; i++) cart.addDish(dish);
                Toast.makeText(this,
                        "Количество обновлено", Toast.LENGTH_SHORT).show();
            } else {
                for (int i = 0; i < quantity; i++)
                    CartManager.getInstance().addDish(dish);
                Toast.makeText(this,
                        dish.name + " × " + quantity + " добавлено в корзину",
                        Toast.LENGTH_SHORT).show();
            }
            finish();
        });

        // Удалить из корзины
        removeFromCartBtn.setOnClickListener(v -> {
            int current = CartManager.getInstance().getQuantity(dish);
            for (int i = 0; i < current; i++)
                CartManager.getInstance().removeDish(dish);
            Toast.makeText(this, dish.name + " удалено из корзины",
                    Toast.LENGTH_SHORT).show();
            finish();
        });

        // Назад
        backBtn.setOnClickListener(v -> finish());
    }
}