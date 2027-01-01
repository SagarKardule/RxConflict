package com.rxconflict.rxconflict.history;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HistoryDao {
    String SUMMARIES = "SELECT id, checkedAt, medicineNames, medicineCount, interactions, pairs "
            + "FROM checks ORDER BY checkedAt DESC, rowid DESC";

    @Query(SUMMARIES)
    LiveData<List<SavedCheck.Summary>> all();

    @Query(SUMMARIES + " LIMIT 2")
    LiveData<List<SavedCheck.Summary>> recent();

    class Totals {
        public int checks;
        public int interactions;
        public int pairs;
    }

    @Query("SELECT COUNT(*) AS checks, COALESCE(SUM(interactions),0) AS interactions, "
            + "COALESCE(SUM(pairs),0) AS pairs FROM checks")
    LiveData<Totals> totals();

    @Query("SELECT resultJson FROM checks WHERE id = :id")
    String result(String id);

    // Retrying Done for the same check must not duplicate its history entry.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(SavedCheck entry);

    @Query("DELETE FROM checks WHERE id = :id")
    void delete(String id);

    @Query("DELETE FROM checks")
    void deleteAll();
}
