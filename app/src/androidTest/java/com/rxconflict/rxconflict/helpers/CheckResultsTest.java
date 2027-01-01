package com.rxconflict.rxconflict.helpers;

import android.app.Activity;
import android.app.Instrumentation;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.CheckInteractionAnimationActivity;
import com.rxconflict.rxconflict.CheckResultsActivity;
import com.rxconflict.rxconflict.R;
import com.rxconflict.rxconflict.YourMedicinesActivity;
import com.rxconflict.rxconflict.activity_home;
import com.rxconflict.rxconflict.history.HistoryDatabase;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;
import java.util.Objects;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class CheckResultsTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final ScanSession session = SessionManager.getSession();
    private final MedicineApi originalApi = RetrofitClient.getApi();

    @After
    public void reset() {
        RetrofitClient.api = originalApi;
        session.clearSession();
    }

    @Test
    public void checkSendsConfirmedMedicinesAndShowsBothStatuses() throws Exception {
        String sample;
        try (InputStream input = instrumentation.getContext().getAssets().open("check_results.json");
             Scanner scanner = new Scanner(input, "UTF-8")) {
            sample = scanner.useDelimiter("\\A").next();
        }
        AtomicReference<String> requestBody = new AtomicReference<>();
        // Exercise the real Retrofit converter without contacting the live server.
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            Buffer buffer = new Buffer();
            Objects.requireNonNull(chain.request().body()).writeTo(buffer);
            requestBody.set(buffer.readUtf8());
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(200).message("OK")
                    .body(ResponseBody.create(MediaType.parse("application/json"), sample)).build();
        }).build();
        RetrofitClient.api = new Retrofit.Builder().baseUrl("https://example.invalid/")
                .client(client).addConverterFactory(GsonConverterFactory.create())
                .build().create(MedicineApi.class);

        session.addMedicine(medicine("A", "Amoxicillin", "Clavulanic Acid"), null);
        session.addMedicine(medicine("B", "Warfarin"), null);
        Instrumentation.ActivityMonitor home =
                instrumentation.addMonitor(activity_home.class.getName(), null, false);
        String savedId = null;
        Instrumentation.ActivityMonitor results =
                instrumentation.addMonitor(CheckResultsActivity.class.getName(), null, false);
        try (ActivityScenario<YourMedicinesActivity> list = ActivityScenario.launch(YourMedicinesActivity.class)) {
            list.onActivity(activity -> activity.findViewById(R.id.checkInteractionsButton).performClick());
            Activity activity = instrumentation.waitForMonitorWithTimeout(results, 15000);
            assertNotNull(activity);
            savedId = session.getCheckId();
            instrumentation.waitForIdleSync();
            assertEquals(session.getCheckRequest(), new Gson().fromJson(requestBody.get(), JsonObject.class));
            instrumentation.runOnMainSync(() -> {
                LinearLayout pairs = activity.findViewById(R.id.pairList);
                assertEquals(2, pairs.getChildCount());
                assertEquals("Moderate", text(pairs.getChildAt(0), R.id.level));
                assertEquals("Amoxicillin + Warfarin", text(pairs.getChildAt(0), R.id.ingredientNames));
                assertEquals("Not listed", text(pairs.getChildAt(1), R.id.level));
                assertEquals("Clavulanic Acid + Warfarin", text(pairs.getChildAt(1), R.id.ingredientNames));
                TextView count = activity.findViewById(R.id.interactionCount);
                assertEquals("1 potential interaction", count.getText().toString());
                activity.findViewById(R.id.doneButton).performClick();
            });
            Activity destination = instrumentation.waitForMonitorWithTimeout(home, 15000);
            assertNotNull("Done should return to Home after writing to Room", destination);
            instrumentation.waitForIdleSync();
            assertNull(session.getLastCheck());
            assertNull(session.getLatestImage());
            assertEquals(0, session.getMedicineCount());
            String stored = HistoryDatabase.get(destination).result(savedId);
            assertNotNull(stored);
            assertEquals(2, new Gson().fromJson(stored, InteractionResult.class).pairs.size());
            instrumentation.runOnMainSync(destination::finish);
        } finally {
            if (savedId != null) HistoryDatabase.get(instrumentation.getTargetContext()).delete(savedId);
            instrumentation.removeMonitor(home);
            instrumentation.removeMonitor(results);
        }
    }

    @Test
    public void missingMedicinesClosesTheLoadingScreen() {
        try (ActivityScenario<CheckInteractionAnimationActivity> check =
                     ActivityScenario.launch(CheckInteractionAnimationActivity.class)) {
            assertEquals(androidx.lifecycle.Lifecycle.State.DESTROYED, check.getState());
        }
    }

    @Test
    public void noPairsStillShowsMissingIngredientsAndScreeningWarning() {
        InteractionResult empty = new Gson().fromJson("{\"total_medicines\":2,"
                + "\"total_pairs_checked\":0,\"total_interactions_found\":0,\"pairs\":[],"
                + "\"review_medicine_ids\":[\"m2\"],\"unrecognized_ingredients\":[\"Ingredient X\"]}",
                InteractionResult.class);
        session.setLastCheck(empty);
        try (ActivityScenario<CheckResultsActivity> results =
                     ActivityScenario.launch(CheckResultsActivity.class)) {
            results.onActivity(activity -> {
                View root = activity.getWindow().getDecorView();
                assertEquals(View.VISIBLE, activity.findViewById(R.id.emptyPairs).getVisibility());
                assertTrue(text(root, R.id.reviewNotes).contains("m2"));
                assertTrue(text(root, R.id.reviewNotes).contains("Ingredient X"));
                assertEquals(activity.getString(R.string.screening_warning), text(root, R.id.warning));
            });
        }
    }

    private static String text(View parent, int id) {
        TextView label = parent.findViewById(id);
        return label.getText().toString();
    }

    private static JsonObject medicine(String name, String... ingredients) {
        JsonObject medicine = new JsonObject();
        medicine.addProperty("is_medicine_identified", true);
        medicine.addProperty("medicine_name", name);
        JsonArray items = new JsonArray();
        for (String ingredient : ingredients) {
            JsonObject item = new JsonObject();
            item.addProperty("name", ingredient);
            items.add(item);
        }
        medicine.add("active_ingredients", items);
        return medicine;
    }
}
