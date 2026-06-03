package com.example.bite;

import com.google.gson.annotations.SerializedName;

public class Dish {
    @SerializedName("id")          public int id;
    @SerializedName("name")        public String name;
    @SerializedName("description") public String description;
    @SerializedName("price")       public double price;
    @SerializedName("weight")      public int weight;
    @SerializedName("photo_url")   public String photoUrl;
    @SerializedName("status_id")   public int statusId;
    @SerializedName("is_new")      public boolean isNew;
    @SerializedName("is_promo")    public boolean isPromo;
    @SerializedName("category_id") public int categoryId;
}