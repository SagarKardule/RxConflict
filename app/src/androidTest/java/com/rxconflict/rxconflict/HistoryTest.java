package com.rxconflict.rxconflict;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.view.View;
import android.os.SystemClock;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.gson.Gson;
import com.rxconflict.rxconflict.helpers.InteractionResult;
import com.rxconflict.rxconflict.helpers.SessionManager;
import com.rxconflict.rxconflict.history.HistoryDao;
import com.rxconflict.rxconflict.history.HistoryDatabase;
import com.rxconflict.rxconflict.history.SavedCheck;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class HistoryTest {
    private final HistoryDao dao = HistoryDatabase.get(
            InstrumentationRegistry.getInstrumentation().getTargetContext());
    private final String id = UUID.randomUUID().toString();
    private final InteractionResult result = new Gson().fromJson("{\"total_medicines\":2,"
            + "\"total_pairs_checked\":0,\"total_interactions_found\":0,\"pairs\":[]}",
            InteractionResult.class);

    @After
    public void cleanUp() {
        dao.delete(id);
        dao.delete(id + "-second");
        dao.delete(id + "-older");
        SessionManager.getSession().clearSession();
    }

    @Test
    public void duplicateSaveSearchAndDeleteUpdateHistory() {
        SavedCheck entry = SavedCheck.create(id, "Sample " + id, result);
        dao.insert(entry);
        dao.insert(entry);
        try (ActivityScenario<HistoryActivity> screen = ActivityScenario.launch(HistoryActivity.class)) {
            screen.onActivity(activity -> {
                activity.findViewById(R.id.searchIcon).performClick();
                EditText search = activity.findViewById(R.id.search);
                search.setText(id);
            });
            awaitRows(screen, 1);
            dao.delete(id);
            awaitRows(screen, 0);
            assertNull(dao.result(id));
        }
    }

    @Test
    public void dateHeadingsFollowVisibleChecksAndDetailsOpenTheRightResult() {
        LocalDate today = LocalDate.now();
        SavedCheck first = SavedCheck.create(id, "Medicine A + Medicine B " + id, result);
        first.summary.checkedAt = today.atTime(15, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        InteractionResult listed = new Gson().fromJson("{\"total_medicines\":2,\"total_pairs_checked\":1,"
                + "\"total_interactions_found\":1,\"pairs\":[{\"a\":{\"name\":\"A\"},\"b\":{\"name\":\"C\"},"
                + "\"status\":\"listed\",\"interaction_level\":\"Moderate\"}]}", InteractionResult.class);
        SavedCheck second = SavedCheck.create(id + "-second", "Medicine A + Medicine C " + id, listed);
        second.summary.checkedAt = first.summary.checkedAt - 3600000;
        SavedCheck older = SavedCheck.create(id + "-older", "Medicine D + Medicine E " + id, result);
        older.summary.checkedAt = today.minusDays(1).atTime(10, 0)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        dao.insert(older);
        dao.insert(first);
        dao.insert(second);

        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Instrumentation.ActivityMonitor details =
                instrumentation.addMonitor(CheckResultsActivity.class.getName(), null, false);
        try (ActivityScenario<HistoryActivity> screen = ActivityScenario.launch(HistoryActivity.class)) {
            // Isolate the three fixtures even if other history exists on the device.
            screen.onActivity(activity -> {
                activity.findViewById(R.id.searchIcon).performClick();
                EditText search = activity.findViewById(R.id.search);
                search.setText(id);
            });
            awaitRows(screen, 3);
            instrumentation.waitForIdleSync();
            screen.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.historyList);
                View card = list.getAdapter().getView(0, null, list);
                TextView heading = card.findViewById(R.id.dateHeading);
                assertEquals(activity.getString(R.string.history_today), heading.getText().toString());
                card = list.getAdapter().getView(1, card, list);
                assertEquals(View.GONE, card.findViewById(R.id.dateHeading).getVisibility());
                card = list.getAdapter().getView(2, card, list);
                TextView yesterday = card.findViewById(R.id.dateHeading);
                assertEquals(View.VISIBLE, yesterday.getVisibility());
                assertEquals(activity.getString(R.string.history_yesterday), yesterday.getText().toString());
                activity.findViewById(R.id.listedOnly).performClick();
            });
            awaitRows(screen, 1);
            screen.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.historyList);
                View card = list.getAdapter().getView(0, null, list);
                assertEquals(View.VISIBLE, card.findViewById(R.id.dateHeading).getVisibility());
                card.findViewById(R.id.viewDetails).performClick();
            });
            Activity opened = instrumentation.waitForMonitorWithTimeout(details, 10000);
            assertNotNull(opened);
            assertEquals(second.summary.id, opened.getIntent().getStringExtra(CheckResultsActivity.HISTORY_ID));
            instrumentation.runOnMainSync(opened::finish);
        } finally {
            instrumentation.removeMonitor(details);
        }
    }

    private void awaitRows(ActivityScenario<HistoryActivity> screen, int expected) {
        long deadline = SystemClock.elapsedRealtime() + 5000;
        AtomicBoolean matched = new AtomicBoolean();
        do {
            screen.onActivity(activity -> {
                ListView list = activity.findViewById(R.id.historyList);
                matched.set(list.getCount() == expected);
            });
            if (matched.get()) return;
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("History list did not update");
    }

    @Test
    public void savedResultDoesNotReplaceCurrentSession() throws Exception {
        dao.insert(SavedCheck.create(id, "One + Two", result));
        SessionManager.getSession().setLastCheck(result);
        String activeId = SessionManager.getSession().getCheckId();
        Intent intent = new Intent(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                CheckResultsActivity.class).putExtra(CheckResultsActivity.HISTORY_ID, id);
        try (ActivityScenario<CheckResultsActivity> screen = ActivityScenario.launch(intent)) {
            HistoryDatabase.IO.submit(() -> {}).get(5, TimeUnit.SECONDS);
            screen.onActivity(activity -> {
                TextView close = activity.findViewById(R.id.doneButton);
                assertEquals(activity.getString(R.string.action_back), close.getText().toString());
                close.performClick();
            });
        }
        assertEquals(activeId, SessionManager.getSession().getCheckId());
        assertNotNull(dao.result(id));
    }

    @Test
    public void homeObservesSavedChecks() {
        dao.insert(SavedCheck.create(id, "First + Second", result));
        try (ActivityScenario<activity_home> home = ActivityScenario.launch(activity_home.class)) {
            AtomicBoolean loaded = new AtomicBoolean();
            long deadline = SystemClock.elapsedRealtime() + 5000;
            do {
                home.onActivity(activity -> {
                    LinearLayout cards = activity.findViewById(R.id.recentChecks);
                    if (cards.getChildCount() == 0) return;
                    TextView title = cards.getChildAt(0).findViewById(R.id.medicineNames);
                    loaded.set("First + Second".contentEquals(title.getText()));
                });
                if (loaded.get()) break;
                SystemClock.sleep(50);
            } while (SystemClock.elapsedRealtime() < deadline);
            assertTrue(loaded.get());
        }
    }
}
