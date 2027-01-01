package com.rxconflict.rxconflict.history;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = SavedCheck.class, version = 1, exportSchema = false)
public abstract class HistoryDatabase extends RoomDatabase {
    private static HistoryDatabase instance;
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    public abstract HistoryDao history();

    public static synchronized HistoryDao get(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    HistoryDatabase.class, "check-history.db").build();
        }
        return instance.history();
    }
}
