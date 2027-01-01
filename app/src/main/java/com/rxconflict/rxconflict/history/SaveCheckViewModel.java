package com.rxconflict.rxconflict.history;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.rxconflict.rxconflict.helpers.InteractionResult;

public class SaveCheckViewModel extends ViewModel {
    public enum State { SAVING, SAVED, FAILED }

    private final MutableLiveData<State> state = new MutableLiveData<>();

    public LiveData<State> state() {
        return state;
    }

    // Keep the pending write across rotation. Only a failed write can be retried.
    public void save(HistoryDao dao, String id, String names, InteractionResult result) {
        if (state.getValue() == State.SAVING || state.getValue() == State.SAVED) return;
        state.setValue(State.SAVING);
        HistoryDatabase.IO.execute(() -> {
            try {
                dao.insert(SavedCheck.create(id, names, result));
                state.postValue(State.SAVED);
            } catch (RuntimeException error) {
                state.postValue(State.FAILED);
            }
        });
    }
}
