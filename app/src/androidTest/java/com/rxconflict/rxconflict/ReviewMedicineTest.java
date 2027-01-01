package com.rxconflict.rxconflict;

import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ReviewMedicineTest {
    @Test
    public void reviewDisplaysPhotoAndRescanClearsItBeforeOpeningCamera() {
        Bitmap photo = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888);
        ScanSession session = SessionManager.getSession();
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("name", "Ingredient X");
        JsonArray ingredients = new JsonArray();
        ingredients.add(ingredient);
        JsonObject medicine = new JsonObject();
        medicine.addProperty("is_medicine_identified", true);
        medicine.addProperty("medicine_name", "Medicine A");
        medicine.add("active_ingredients", ingredients);
        assertTrue(session.addMedicine(medicine, photo));

        // Intercept the launch so the test never opens the camera.
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Instrumentation.ActivityMonitor scanner =
                instrumentation.addMonitor(ScannerActivity.class.getName(), null, true);
        try (ActivityScenario<ReviewMedicineActivity> review =
                     ActivityScenario.launch(ReviewMedicineActivity.class)) {
            review.onActivity(activity -> {
                ImageView image = activity.findViewById(R.id.medicineImage);
                assertSame(photo, ((BitmapDrawable) image.getDrawable()).getBitmap());
                TextView name = activity.findViewById(R.id.MedName);
                assertEquals("Medicine A", name.getText().toString());
                activity.findViewById(R.id.btnRescan).performClick();
                assertNull(session.getLatestImage());
                assertNull(session.getLatestMedicine());
                assertEquals(1, scanner.getHits());
            });
        } finally {
            instrumentation.removeMonitor(scanner);
            session.clearSession();
        }
    }
}
