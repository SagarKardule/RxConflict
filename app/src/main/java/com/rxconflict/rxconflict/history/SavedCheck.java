package com.rxconflict.rxconflict.history;

import androidx.annotation.NonNull;
import androidx.room.Embedded;
import androidx.room.Entity;

import com.google.gson.Gson;
import com.rxconflict.rxconflict.helpers.InteractionResult;

@Entity(tableName = "checks", primaryKeys = "id")
public class SavedCheck {
    // Lists only read these columns. The full pair data is loaded when a check is opened.
    public static class Summary {
        @NonNull public String id = "";
        public long checkedAt;
        @NonNull public String medicineNames = "";
        public int medicineCount;
        public int interactions;
        public int pairs;
    }

    @Embedded @NonNull public Summary summary = new Summary();
    @NonNull public String resultJson = "";

    public static SavedCheck create(String id, String names, InteractionResult result) {
        SavedCheck entry = new SavedCheck();
        entry.summary.id = id;
        entry.summary.checkedAt = System.currentTimeMillis();
        entry.summary.medicineNames = names;
        entry.summary.medicineCount = result.totalMedicines;
        entry.summary.interactions = result.totalInteractionsFound;
        entry.summary.pairs = result.totalPairsChecked;
        entry.resultJson = new Gson().toJson(result);
        return entry;
    }
}
