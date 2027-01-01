package com.rxconflict.rxconflict;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.rxconflict.rxconflict.helpers.Medicine;

public class MedicineTest {
    @Test
    public void savedMedicineKeepsItsIdAndOwnCopyOfIngredients() {
        List<Medicine.Ingredient> ingredients = new ArrayList<>();
        ingredients.add(new Medicine.Ingredient("Ingredient X", new BigDecimal("0.125"), "mg"));
        Medicine original = new Medicine("Medicine A", ingredients);
        Medicine restored = new Medicine(original.getId(), original.getName(), ingredients);
        ingredients.clear();

        assertEquals(original.getId(), restored.getId());
        assertNotEquals(original.getId(), new Medicine("Medicine A", original.getIngredients()).getId());
        assertEquals(1, restored.getIngredients().size());
        assertEquals(new BigDecimal("0.125"), restored.getIngredients().get(0).getAmount());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonPositiveAmount() {
        new Medicine.Ingredient("Ingredient X", BigDecimal.ZERO, "mg");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMissingUnit() {
        new Medicine.Ingredient("Ingredient X", BigDecimal.ONE, "  ");
    }
}
