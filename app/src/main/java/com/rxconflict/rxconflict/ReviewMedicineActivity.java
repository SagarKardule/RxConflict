package com.rxconflict.rxconflict;

import static com.rxconflict.rxconflict.helpers.ScanSession.ingredientStrength;
import static com.rxconflict.rxconflict.helpers.ScanSession.textOf;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.databinding.ActivityReviewMedicineBinding;
import com.rxconflict.rxconflict.databinding.DialogIngredientBinding;
import com.rxconflict.rxconflict.databinding.IngredientsListviewItemBinding;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

import java.math.BigDecimal;
import java.util.StringJoiner;

public class ReviewMedicineActivity extends AppCompatActivity {
    static final String EDIT_INDEX = "edit_index";
    static final String ADD_SIDE = "add_side";
    private ActivityReviewMedicineBinding binding;
    private JsonArray ingredients;

    private final ActivityResultLauncher<Intent> sideScanner = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                String json = result.getData().getStringExtra(ADD_SIDE);
                if (json != null) reviewSide(new Gson().fromJson(json, JsonObject.class));
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityReviewMedicineBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.backButton.setOnClickListener(v -> finish());
        ScanSession session = SessionManager.getSession();
        int index = getIntent().getIntExtra(EDIT_INDEX, -1);
        JsonObject medicine = index < 0 ? session.getLatestMedicine()
                : index < session.getMedicineCount() ? session.getMedicines().get(index) : null;
        if (medicine == null) {
            Toast.makeText(this, R.string.no_medicine_to_review, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.btnRescan.setOnClickListener(v -> {
            session.removeCurrentMedicine(medicine);
            startActivity(new Intent(this, ScannerActivity.class));
            finish();
        });

        if (index >= 0) {
            binding.btnRescan.setVisibility(View.GONE);
            binding.btnConfirmMedicine.setText(R.string.medicine_change);
        }
        if (medicine == session.getLatestMedicine() && session.getLatestImage() != null) {
            binding.medicineImage.setImageBitmap(session.getLatestImage());
        } else {
            binding.medicineImage.setVisibility(View.GONE);
        }

        // Edit a copy so Back discards changes and Save updates the selected row only.
        JsonObject draft = medicine.deepCopy();
        binding.MedName.setText(textOf(draft, "medicine_name"));
        ingredients = savedInstanceState == null ? draft.getAsJsonArray("active_ingredients")
                : new Gson().fromJson(savedInstanceState.getString("ingredients"), JsonArray.class);
        renderIngredients();
        binding.btnAddIngredient.setOnClickListener(v -> editIngredient(-1));
        binding.btnAddAnotherSide.setOnClickListener(v -> sideScanner.launch(
                new Intent(this, ScannerActivity.class).putExtra(ADD_SIDE, true)));
        binding.btnConfirmMedicine.setOnClickListener(view -> {
            draft.addProperty("medicine_name", binding.MedName.getText().toString().trim());
            draft.add("active_ingredients", ingredients);
            session.updateMedicine(medicine, draft);
            Intent listIntent = new Intent(this, YourMedicinesActivity.class);
            listIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(listIntent);
            finish();
        });

        if (savedInstanceState == null) {
            ViewMotion.enter(binding.scanCard);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (ingredients != null) state.putString("ingredients", ingredients.toString());
        super.onSaveInstanceState(state);
    }

    private void renderIngredients() {
        binding.ingredientListView.removeAllViews();
        binding.NoOfIngredients.setText(getString(R.string.ingredient_count, ingredients.size()));
        for (int i = 0; i < ingredients.size(); i++) {
            int position = i;
            JsonObject ingredient = ingredients.get(i).getAsJsonObject();
            IngredientsListviewItemBinding row = IngredientsListviewItemBinding.inflate(
                    getLayoutInflater(), binding.ingredientListView, true);
            row.ingredientname.setText(textOf(ingredient, "name"));
            row.ingredientamount.setText(ingredientStrength(ingredient));
            row.editIngredient.setOnClickListener(v -> editIngredient(position));
            row.deleteIngredient.setOnClickListener(v -> deleteIngredient(position));
        }
    }

    private void deleteIngredient(int position) {
        if (ingredients.size() == 1) {
            Toast.makeText(this, R.string.ingredient_required, Toast.LENGTH_SHORT).show();
            return;
        }
        String name = textOf(ingredients.get(position).getAsJsonObject(), "name");
        new MaterialAlertDialogBuilder(this)
                .setMessage(getString(R.string.ingredient_remove_prompt, name))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.delete_action, (dialog, which) -> {
                    ingredients.remove(position);
                    renderIngredients();
                }).show();
    }

    private void editIngredient(int position) {
        JsonObject item = position < 0 ? new JsonObject() : ingredients.get(position).getAsJsonObject();
        DialogIngredientBinding form = DialogIngredientBinding.inflate(getLayoutInflater());
        form.name.setText(textOf(item, "name"));
        form.amount.setText(textOf(item, "strength"));
        form.unit.setText(textOf(item, "unit"));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(position < 0 ? R.string.ingredient_add : R.string.ingredient_edit)
                .setView(form.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.save_action, null).show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = form.name.getText().toString().trim();
            String amount = form.amount.getText().toString().trim();
            String unit = form.unit.getText().toString().trim();
            if (name.isEmpty()) {
                form.name.setError(getString(R.string.name_required));
                return;
            }
            BigDecimal strength = null;
            if (!amount.isEmpty() || !unit.isEmpty()) {
                try {
                    strength = new BigDecimal(amount.replace(',', '.'));
                    if (strength.signum() <= 0) throw new NumberFormatException();
                } catch (NumberFormatException error) {
                    form.amount.setError(getString(R.string.strength_invalid));
                    return;
                }
                if (unit.isEmpty()) {
                    form.unit.setError(getString(R.string.add_unit));
                    return;
                }
            }
            item.addProperty("name", name);
            item.addProperty("strength", strength);
            item.addProperty("unit", unit.isEmpty() ? null : unit);
            if (position < 0) ingredients.add(item);
            renderIngredients();
            dialog.dismiss();
        });
    }

    private void reviewSide(JsonObject side) {
        // Never overwrite an ingredient the user has already reviewed.
        JsonArray additions = new JsonArray();
        StringJoiner names = new StringJoiner("\n");
        for (JsonElement entry : side.getAsJsonArray("active_ingredients")) {
            JsonObject item = entry.getAsJsonObject();
            String name = textOf(item, "name");
            if (containsName(ingredients, name) || containsName(additions, name)) continue;
            additions.add(item);
            names.add(name + " " + ingredientStrength(item));
        }
        if (additions.size() == 0) {
            Toast.makeText(this, R.string.no_new_ingredients, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_side)
                .setMessage(getString(R.string.side_details, textOf(side, "medicine_name"), names))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.add_ingredients, (dialog, which) -> {
                    ingredients.addAll(additions);
                    renderIngredients();
                }).show();
    }

    private static boolean containsName(JsonArray entries, String name) {
        for (JsonElement entry : entries) {
            if (name.equalsIgnoreCase(textOf(entry.getAsJsonObject(), "name"))) return true;
        }
        return false;
    }
}