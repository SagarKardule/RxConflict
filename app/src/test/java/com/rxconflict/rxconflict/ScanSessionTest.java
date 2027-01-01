package com.rxconflict.rxconflict;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.helpers.ScanSession;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import static org.junit.Assert.*;

@RunWith(JUnit4.class)
public class ScanSessionTest {
    private final ScanSession session = new ScanSession();

    @Test
    public void rescanRemovesOnlyTheSelectedCopyEvenWhenLabelsMatch() {
        JsonObject first = medicine();
        JsonObject second = medicine();
        assertTrue(session.addMedicine(first, null));
        assertTrue(session.addMedicine(second, null));

        session.removeCurrentMedicine(second);
        session.removeCurrentMedicine(second);

        assertEquals(1, session.getMedicineCount());
        assertSame(first, session.getLatestMedicine());
        assertSame(first, session.getCheckRequest().getAsJsonArray("medicines").get(0));
    }

    @Test
    public void rejectedExtractionDoesNotReplacePreviousMedicine() {
        JsonObject first = medicine();
        assertTrue(session.addMedicine(first, null));
        JsonObject rejected = medicine();
        rejected.addProperty("is_medicine_identified", false);

        assertFalse(session.addMedicine(rejected, null));
        assertFalse(session.addMedicine(new JsonObject(), null));
        rejected.addProperty("is_medicine_identified", true);
        rejected.add("active_ingredients", new JsonArray());
        assertFalse(session.addMedicine(rejected, null));

        assertSame(first, session.getLatestMedicine());
        assertEquals(1, session.getMedicineCount());
    }

    @Test
    public void pendingReviewIsExcludedUntilConfirmedAndCannotBeAddedTwice() {
        JsonObject first = medicine();
        JsonObject next = medicine();
        session.addMedicine(first, null);
        assertTrue(session.startReview(next, null));
        assertSame(next, session.getLatestMedicine());
        assertEquals(1, session.getMedicineCount());
        assertEquals(1, session.getCheckRequest().getAsJsonArray("medicines").size());

        session.confirmReview(next);
        session.confirmReview(next);
        assertEquals(2, session.getMedicineCount());
        assertSame(first, session.getMedicines().get(0));
        assertSame(next, session.getMedicines().get(1));
    }

    @Test
    public void rescanOfPendingMedicineKeepsTheConfirmedList() {
        JsonObject first = medicine();
        JsonObject next = medicine();
        session.addMedicine(first, null);
        session.startReview(next, null);
        session.removeCurrentMedicine(next);
        session.confirmReview(next);
        assertEquals(1, session.getMedicineCount());
        assertSame(first, session.getLatestMedicine());
    }

    @Test
    public void editingOrDeletingADuplicateOnlyAffectsThatRow() {
        JsonObject first = medicine();
        JsonObject second = medicine();
        session.addMedicine(first, null);
        session.addMedicine(second, null);
        JsonObject edited = first.deepCopy();
        edited.addProperty("medicine_name", "Edited");
        session.updateMedicine(first, edited);
        assertSame(edited, session.getMedicines().get(0));
        assertSame(second, session.getMedicines().get(1));
        session.removeMedicine(edited);
        assertEquals(1, session.getMedicineCount());
        assertSame(second, session.getLatestMedicine());
    }

    @Test
    public void clearingSessionDiscardsPendingAndConfirmedMedicines() {
        session.addMedicine(medicine(), null);
        session.startReview(medicine(), null);
        session.clearSession();
        assertNull(session.getLatestMedicine());
        assertTrue(session.getMedicines().isEmpty());
        assertNull(session.getCheckId());
    }

    private JsonObject medicine() {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("name", "Ingredient X");
        JsonArray ingredients = new JsonArray();
        ingredients.add(ingredient);
        JsonObject medicine = new JsonObject();
        medicine.addProperty("is_medicine_identified", true);
        medicine.add("active_ingredients", ingredients);
        return medicine;
    }
}
