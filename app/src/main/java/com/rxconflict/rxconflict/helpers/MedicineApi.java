package com.rxconflict.rxconflict.helpers;

import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface MedicineApi {

    @POST("extract")
    Call<JsonObject> extract(@Body JsonObject request);

    @POST("check-interactions")
    Call<InteractionResult> check(@Body JsonObject request);
}
