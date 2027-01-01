package com.rxconflict.rxconflict.helpers;

import android.graphics.Bitmap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ScanSession {

    private final List<JsonObject> medicines = new ArrayList<>();
    private JsonObject pendingMedicine;
    private InteractionResult lastCheck;
    private String checkId;
    // Only keep a small preview for the current review, never in the API payload.
    private Bitmap latestImage;

    public boolean addMedicine(JsonObject medicine, Bitmap image) {
        if (!startReview(medicine, image)) return false;
        confirmReview(medicine);
        return true;
    }

    // A scan is excluded from the list and interaction request until the user confirms it.
    public boolean startReview(JsonObject medicine, Bitmap image) {
        if (!isValidMedicine(medicine)) return false;
        pendingMedicine = medicine;
        latestImage = image;
        return true;
    }

    public static boolean isValidMedicine(JsonObject medicine) {
        JsonElement identified = medicine.get("is_medicine_identified");
        JsonElement ingredients = medicine.get("active_ingredients");
        if (identified == null || !identified.isJsonPrimitive() || !identified.getAsBoolean()
                || ingredients == null || !ingredients.isJsonArray()
                || ingredients.getAsJsonArray().size() == 0) {
            return false;
        }

        for (JsonElement ingredient : ingredients.getAsJsonArray()) {
            if (!ingredient.isJsonObject()) return false;
            JsonElement name = ingredient.getAsJsonObject().get("name");
            if (name == null || !name.isJsonPrimitive() || name.getAsString().trim().isEmpty()) {
                return false;
            }
        }

        return true;
    }

    public void confirmReview(JsonObject medicine) {
        if (medicine != null && medicine == pendingMedicine) {
            medicines.add(medicine);
            setLastCheck(null);
            pendingMedicine = null;
        }
    }

    // Match the exact selected row, even when two scans have identical JSON.
    public void removeMedicine(JsonObject medicine) {
        for (int i = 0; i < medicines.size(); i++) {
            if (medicines.get(i) == medicine) {
                if (medicine == getLatestMedicine()) latestImage = null;
                medicines.remove(i);
                setLastCheck(null);
                return;
            }
        }
    }

    public void updateMedicine(JsonObject original, JsonObject edited) {
        if (original == pendingMedicine) {
            pendingMedicine = edited;
            confirmReview(edited);
            return;
        }
        for (int i = 0; i < medicines.size(); i++) {
            if (medicines.get(i) == original) {
                medicines.set(i, edited);
                setLastCheck(null);
                return;
            }
        }
    }

    public List<JsonObject> getMedicines() {
        return medicines;
    }

    public JsonObject getLatestMedicine() {
        if (pendingMedicine != null) return pendingMedicine;
        return medicines.isEmpty() ? null : medicines.get(medicines.size() - 1);
    }

    public Bitmap getLatestImage() {
        return latestImage;
    }

    public void removeCurrentMedicine(JsonObject current) {
        // Compare by identity so equal scans never remove an earlier entry.
        if (current == null || current != getLatestMedicine()) return;
        if (pendingMedicine != null) {
            pendingMedicine = null;
        } else {
            medicines.remove(medicines.size() - 1);
            setLastCheck(null);
        }
        latestImage = null;
    }

    public static String textOf(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString().trim() : "";
    }

    public static String ingredientStrength(JsonObject ingredient) {
        return (textOf(ingredient, "strength") + " " + textOf(ingredient, "unit")).trim();
    }

    // Keep the full pair list in memory instead of passing a large Intent extra.
    public void setLastCheck(InteractionResult result) {
        lastCheck = result;
        checkId = result == null ? null : UUID.randomUUID().toString();
    }

    public String getCheckId() {
        return checkId;
    }

    public InteractionResult getLastCheck() {
        return lastCheck;
    }

    // Prepare request for interaction checking
    public JsonObject getCheckRequest() {

        JsonObject request = new JsonObject();
        JsonArray array = new JsonArray();

        for (JsonObject medicine : medicines) {
            array.add(medicine);
        }

        request.add("medicines", array);

        return request;
    }

    public int getMedicineCount() {
        return medicines.size();
    }

    public void clearSession() {
        medicines.clear();
        setLastCheck(null);
        pendingMedicine = null;
        latestImage = null;
    }
}