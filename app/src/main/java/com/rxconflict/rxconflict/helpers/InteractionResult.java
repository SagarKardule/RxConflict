package com.rxconflict.rxconflict.helpers;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Response from POST /check-interactions. Each pair compares two ingredients. */
public final class InteractionResult {
    // Nullable counts distinguish an incomplete response from a real zero.
    @SerializedName("total_medicines") public Integer totalMedicines;
    @SerializedName("total_pairs_checked") public Integer totalPairsChecked;
    @SerializedName("total_interactions_found") public Integer totalInteractionsFound;
    @SerializedName("review_medicine_ids") public List<String> reviewMedicineIds;
    @SerializedName("unrecognized_ingredients") public List<JsonElement> unrecognizedIngredients;
    @SerializedName("pairs") public List<Pair> pairs;
    @SerializedName("warning") public String warning;

    public static final class Pair {
        @SerializedName("a") public Ingredient a;
        @SerializedName("b") public Ingredient b;
        @SerializedName("status") public String status;
        @SerializedName("interaction_level") public String interactionLevel;
    }

    public static final class Ingredient {
        @SerializedName("medicine_id") public String medicineId;
        @SerializedName("name") public String name;
        @SerializedName("csv_name") public String csvName;
    }

    public boolean isValid() {
        if (totalMedicines == null || totalMedicines < 1
                || totalPairsChecked == null || totalPairsChecked < 0
                || totalInteractionsFound == null || totalInteractionsFound < 0
                || pairs == null || pairs.size() != totalPairsChecked) {
            return false;
        }

        int listed = 0;
        for (Pair pair : pairs) {
            if (pair == null || pair.a == null || pair.b == null) return false;
            if ("listed".equals(pair.status)) listed++;
        }
        return listed == totalInteractionsFound;
    }
}
