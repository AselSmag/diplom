package com.example.bite;

import java.util.ArrayList;
import java.util.List;

public class CartManager {
    private static CartManager instance;
    private final List<CartItem> items = new ArrayList<>();

    public static CartManager getInstance() {
        if (instance == null) instance = new CartManager();
        return instance;
    }

    public static class CartItem {
        public Dish dish;
        public int quantity;
        public CartItem(Dish dish, int quantity) {
            this.dish = dish;
            this.quantity = quantity;
        }
    }

    public void addDish(Dish dish) {
        for (CartItem item : items) {
            if (item.dish.id == dish.id) {
                item.quantity++;
                return;
            }
        }
        items.add(new CartItem(dish, 1));
    }

    public void removeDish(Dish dish) {
        for (CartItem item : items) {
            if (item.dish.id == dish.id) {
                if (item.quantity > 1) item.quantity--;
                else items.remove(item);
                return;
            }
        }
    }

    public int getQuantity(Dish dish) {
        for (CartItem item : items) {
            if (item.dish.id == dish.id) return item.quantity;
        }
        return 0;
    }

    public List<CartItem> getItems() { return items; }

    public int getTotalCount() {
        int count = 0;
        for (CartItem item : items) count += item.quantity;
        return count;
    }

    public double getTotalPrice() {
        double total = 0;
        for (CartItem item : items) total += item.dish.price * item.quantity;
        return total;
    }

    public void clear() { items.clear(); }
}