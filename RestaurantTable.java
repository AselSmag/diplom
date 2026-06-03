package com.example.bite;

import com.google.gson.annotations.SerializedName;

public class RestaurantTable {
    @SerializedName("id")           public int id;
    @SerializedName("table_number") public int tableNumber;
    @SerializedName("capacity")     public int capacity;
    @SerializedName("status")       public String status;
}