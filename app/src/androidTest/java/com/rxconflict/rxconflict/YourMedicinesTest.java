package com.rxconflict.rxconflict;

import android.app.Activity;
import android.app.Instrumentation;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class YourMedicinesTest {
    private final ScanSession session = SessionManager.getSession();

    @After
    public void clearSession() {
        session.clearSession();
    }

    @Test
    public void confirmationShowsEditedNameAndAllIngredients() {
        session.startReview(medicine("Original", 2), null);
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Instrumentation.ActivityMonitor destination =
                instrumentation.addMonitor(YourMedicinesActivity.class.getName(), null, true);
        try (ActivityScenario<ReviewMedicineActivity> review =
                     ActivityScenario.launch(ReviewMedicineActivity.class)) {
            review.onActivity(activity -> {
                TextView name = activity.findViewById(R.id.MedName);
                name.setText("Edited");
                activity.findViewById(R.id.btnConfirmMedicine).performClick();
                assertEquals(1, destination.getHits());
            });
        } finally {
            instrumentation.removeMonitor(destination);
        }

        try (ActivityScenario<YourMedicinesActivity> list =
                     ActivityScenario.launch(YourMedicinesActivity.class)) {
            list.onActivity(activity -> {
                ListView rows = activity.findViewById(R.id.medicineList);
                assertEquals(1, rows.getCount() - rows.getHeaderViewsCount() - rows.getFooterViewsCount());
                View card = rows.getAdapter().getView(rows.getHeaderViewsCount(), null, rows);
                assertEquals("Edited", text(card, R.id.medicineName));
                LinearLayout ingredients = card.findViewById(R.id.ingredients);
                assertEquals(2, ingredients.getChildCount());
                assertEquals("Ingredient 1", text(ingredients.getChildAt(0), R.id.ingredientName));
                assertEquals("Ingredient 2", text(ingredients.getChildAt(1), R.id.ingredientName));
                assertEquals("2 mg", text(ingredients.getChildAt(1), R.id.ingredientAmount));
                View footer = rows.getAdapter().getView(rows.getCount() - 1, null, rows);
                assertEquals(activity.getString(R.string.medicine_summary,
                        "1 medicine", "2 ingredient entries"), text(footer, R.id.medicineSummary));
            });
        }
    }

    @Test
    public void reusedCardReplacesPreviousIngredients() {
        session.addMedicine(medicine("First", 3), null);
        session.addMedicine(medicine("Second", 1), null);
        try (ActivityScenario<YourMedicinesActivity> list =
                     ActivityScenario.launch(YourMedicinesActivity.class)) {
            list.onActivity(activity -> {
                ListView rows = activity.findViewById(R.id.medicineList);
                int start = rows.getHeaderViewsCount();
                View card = rows.getAdapter().getView(start, null, rows);
                card = rows.getAdapter().getView(start + 1, card, rows);
                assertEquals("Second", text(card, R.id.medicineName));
                LinearLayout ingredients = card.findViewById(R.id.ingredients);
                assertEquals(1, ingredients.getChildCount());
            });
        }
    }

    @Test
    public void editIconUpdatesOnlyTheSelectedDuplicate() {
        session.addMedicine(medicine("Same", 2), null);
        session.addMedicine(medicine("Same", 2), null);
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Instrumentation.ActivityMonitor review =
                instrumentation.addMonitor(ReviewMedicineActivity.class.getName(), null, false);
        try (ActivityScenario<YourMedicinesActivity> list =
                     ActivityScenario.launch(YourMedicinesActivity.class)) {
            list.onActivity(activity -> {
                ListView rows = activity.findViewById(R.id.medicineList);
                View second = rows.getAdapter().getView(rows.getHeaderViewsCount() + 1, null, rows);
                assertTrue(second.findViewById(R.id.deleteMedicine).hasOnClickListeners());
                second.findViewById(R.id.editMedicine).performClick();
            });
            Activity editor = instrumentation.waitForMonitorWithTimeout(review, 10000);
            assertNotNull(editor);
            instrumentation.waitForIdleSync();
            instrumentation.runOnMainSync(() -> {
                assertTrue(editor.findViewById(R.id.editIngredient).hasOnClickListeners());
                assertTrue(editor.findViewById(R.id.deleteIngredient).hasOnClickListeners());
                TextView name = editor.findViewById(R.id.MedName);
                name.setText("Edited second");
                editor.findViewById(R.id.btnConfirmMedicine).performClick();
            });
            instrumentation.waitForIdleSync();
            assertEquals(2, session.getMedicineCount());
            assertEquals("Same", ScanSession.textOf(session.getMedicines().get(0), "medicine_name"));
            assertEquals("Edited second", ScanSession.textOf(session.getMedicines().get(1), "medicine_name"));
        } finally {
            instrumentation.removeMonitor(review);
        }
    }

    private static String text(View root, int id) {
        TextView label = root.findViewById(id);
        return label.getText().toString();
    }

    private static JsonObject medicine(String name, int count) {
        JsonArray ingredients = new JsonArray();
        for (int i = 1; i <= count; i++) {
            JsonObject ingredient = new JsonObject();
            ingredient.addProperty("name", "Ingredient " + i);
            ingredient.addProperty("strength", i);
            ingredient.addProperty("unit", "mg");
            ingredients.add(ingredient);
        }
        JsonObject medicine = new JsonObject();
        medicine.addProperty("is_medicine_identified", true);
        medicine.addProperty("medicine_name", name);
        medicine.add("active_ingredients", ingredients);
        return medicine;
    }
}
