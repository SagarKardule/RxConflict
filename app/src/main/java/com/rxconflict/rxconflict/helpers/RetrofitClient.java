package com.rxconflict.rxconflict.helpers;

import androidx.annotation.VisibleForTesting;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // Share the same Retrofit connection pool for extraction and interaction checks.
    @VisibleForTesting
    static MedicineApi api = new Retrofit.Builder()
            .baseUrl("http://10.25.11.211:8000/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MedicineApi.class);

    public static MedicineApi getApi() {
        return api;
    }
}
