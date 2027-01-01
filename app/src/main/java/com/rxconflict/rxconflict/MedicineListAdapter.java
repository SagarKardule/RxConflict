package com.rxconflict.rxconflict;

import static com.rxconflict.rxconflict.helpers.ScanSession.ingredientStrength;
import static com.rxconflict.rxconflict.helpers.ScanSession.textOf;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.databinding.MedicineIngredientItemBinding;
import com.rxconflict.rxconflict.databinding.MedicineListItemBinding;

import java.util.List;

final class MedicineListAdapter extends ArrayAdapter<JsonObject> {
    private final LayoutInflater inflater;

    private final YourMedicinesActivity activity;

    MedicineListAdapter(YourMedicinesActivity context, List<JsonObject> medicines) {
        super(context, R.layout.medicine_list_item, medicines);
        inflater = LayoutInflater.from(context);
        activity = context;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        MedicineListItemBinding card = convertView == null
                ? MedicineListItemBinding.inflate(inflater, parent, false)
                : MedicineListItemBinding.bind(convertView);
        JsonObject medicine = getItem(position);
        String name = textOf(medicine, "medicine_name");
        card.medicineName.setText(name.isEmpty() ? getContext().getString(R.string.unnamed_medicine) : name);

        String form = textOf(medicine, "dosage_form");
        if (form.isEmpty()) form = textOf(medicine, "form");
        card.medicineForm.setText(form);
        card.medicineForm.setVisibility(form.isEmpty() ? View.GONE : View.VISIBLE);

        card.editMedicine.setOnClickListener(v -> activity.startActivity(
                new Intent(activity, ReviewMedicineActivity.class)
                        .putExtra(ReviewMedicineActivity.EDIT_INDEX, position)));
        card.deleteMedicine.setOnClickListener(v -> activity.confirmDelete(medicine));

        card.ingredients.removeAllViews();
        for (JsonElement element : medicine.getAsJsonArray("active_ingredients")) {
            JsonObject ingredient = element.getAsJsonObject();
            MedicineIngredientItemBinding row =
                    MedicineIngredientItemBinding.inflate(inflater, card.ingredients, true);
            row.ingredientName.setText(textOf(ingredient, "name"));
            row.ingredientAmount.setText(ingredientStrength(ingredient));
        }
        return card.getRoot();
    }
}
