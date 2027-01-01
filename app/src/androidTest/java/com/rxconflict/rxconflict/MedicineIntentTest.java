package com.rxconflict.rxconflict;

import android.content.Intent;
import android.os.Parcel;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.rxconflict.rxconflict.helpers.Medicine;

@RunWith(AndroidJUnit4.class)
public class MedicineIntentTest {
    @Test
    public void intentPreservesAllMedicineDetailsAcrossParcelBoundary() {
        Medicine medicine = new Medicine("Medicine A", Arrays.asList(
                new Medicine.Ingredient("Ingredient X", new BigDecimal("2.50"), "mg/5 mL"),
                new Medicine.Ingredient("Ingredient Y", new BigDecimal("10"), "mcg")
        ));
        Parcel parcel = Parcel.obtain();
        try {
            medicine.putInto(new Intent()).writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            Intent received = Intent.CREATOR.createFromParcel(parcel);
            received.setExtrasClassLoader(Medicine.class.getClassLoader());
            Medicine restored = Medicine.fromIntent(received);

            assertNotNull(restored);
            assertEquals(medicine.getId(), restored.getId());
            assertEquals(medicine.getName(), restored.getName());
            assertEquals(2, restored.getIngredients().size());
            for (int i = 0; i < 2; i++) {
                Medicine.Ingredient expected = medicine.getIngredients().get(i);
                Medicine.Ingredient actual = restored.getIngredients().get(i);
                assertEquals(expected.getName(), actual.getName());
                assertEquals(expected.getAmount(), actual.getAmount());
                assertEquals(expected.getUnit(), actual.getUnit());
            }
        } finally {
            parcel.recycle();
        }
    }

    @Test
    public void absentMedicineReturnsNull() {
        assertNull(Medicine.fromIntent(new Intent()));
    }
}
