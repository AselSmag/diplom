package com.example.bite;

import okhttp3.OkHttpClient;

public class ApiConfig {
    public static final String BASE_URL = "https://restaurant-api-smagulovaasel.amvera.io";
    public static final String API_URL = BASE_URL + "/api/";

    private static OkHttpClient client;

    public static OkHttpClient getClient() {
        if (client == null) {
            client = new OkHttpClient();
        }
        return client;
    }
}