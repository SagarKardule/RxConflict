package com.rxconflict.rxconflict;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.rxconflict.rxconflict.helpers.InteractionResult;
import com.rxconflict.rxconflict.helpers.RetrofitClient;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** One request per check, even if the loading screen rotates. */
public class InteractionCheckViewModel extends ViewModel {
    private final MutableLiveData<InteractionResult> result = new MutableLiveData<>();
    private final Call<InteractionResult> request;

    public InteractionCheckViewModel() {
        ScanSession session = SessionManager.getSession();
        session.setLastCheck(null);
        request = RetrofitClient.getApi().check(session.getCheckRequest());
        request.enqueue(new Callback<InteractionResult>() {
            @Override
            public void onResponse(Call<InteractionResult> call, Response<InteractionResult> response) {
                InteractionResult body = response.body();
                // Never present an error or incomplete response as zero interactions.
                result.setValue(response.isSuccessful() && body != null && body.isValid() ? body : null);
            }

            @Override
            public void onFailure(Call<InteractionResult> call, Throwable error) {
                if (!call.isCanceled()) result.setValue(null);
            }
        });
    }

    public LiveData<InteractionResult> getResult() {
        return result;
    }

    @Override
    protected void onCleared() {
        // Back and Cancel finish the activity and release its ViewModel.
        request.cancel();
    }
}
