package com.example.bite;

import com.google.gson.annotations.SerializedName;

public class Promotion {
    @SerializedName("id")          public int id;
    @SerializedName("name")        public String name;
    @SerializedName("description") public String description;
    @SerializedName("photo_url")   public String photoUrl;
    @SerializedName("is_active")   public boolean isActive;
}