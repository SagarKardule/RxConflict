package com.rxconflict.rxconflict;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.PopupMenu;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.databinding.YourMedicinesFooterBinding;
import com.rxconflict.rxconflict.databinding.YourMedicinesHeaderBinding;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

public class YourMedicinesActivity extends AppCompatActivity {
    private final MedicineImagePicker imagePicker = new MedicineImagePicker(this);
    private final ScanSession session = SessionManager.getSession();
    private MedicineListAdapter adapter;
    private YourMedicinesHeaderBinding header;
    private YourMedicinesFooterBinding footer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_your_medicines);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        ListView list = findViewById(R.id.medicineList);
        header = YourMedicinesHeaderBinding.inflate(getLayoutInflater(), list, false);
        footer = YourMedicinesFooterBinding.inflate(getLayoutInflater(), list, false);
        list.addHeaderView(header.getRoot(), null, false);
        list.addFooterView(footer.getRoot(), null, false);
        adapter = new MedicineListAdapter(this, session.getMedicines());
        list.setAdapter(adapter);

        header.backButton.setOnClickListener(v -> finish());
        header.moreButton.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, v);
            menu.getMenu().add(R.string.history_title).setOnMenuItemClickListener(item -> {
                startActivity(new Intent(this, HistoryActivity.class));
                return true;
            });
            menu.getMenu().add(R.string.clear_medicines).setOnMenuItemClickListener(item -> {
                confirmDelete(null);
                return true;
            });
            menu.show();
        });
        footer.addMedicineButton.setOnClickListener(v -> showAddOptions());
        findViewById(R.id.checkInteractionsButton).setOnClickListener(v ->
                startActivity(new Intent(this, CheckInteractionAnimationActivity.class)));

        if (savedInstanceState == null) {
            ViewMotion.enter(list);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        refreshList();
    }

    void confirmDelete(JsonObject medicine) {
        String message = getString(R.string.clear_medicines_prompt);
        if (medicine != null) {
            String name = ScanSession.textOf(medicine, "medicine_name");
            message = getString(R.string.delete_medicine_prompt,
                    name.isEmpty() ? getString(R.string.unnamed_medicine) : name);
        }
        new MaterialAlertDialogBuilder(this)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.delete_action, (dialog, which) -> {
                    if (medicine == null) session.clearSession();
                    else session.removeMedicine(medicine);
                    refreshList();
                }).show();
    }

    private void refreshList() {
        adapter.notifyDataSetChanged();
        int count = session.getMedicineCount();
        int ingredients = 0;
        for (JsonObject medicine : session.getMedicines()) {
            ingredients += medicine.getAsJsonArray("active_ingredients").size();
        }
        header.subtitle.setText(count == 0 ? R.string.medicines_empty : R.string.medicines_subtitle);
        footer.medicineSummary.setText(getString(R.string.medicine_summary,
                getResources().getQuantityString(R.plurals.medicine_count, count, count),
                getResources().getQuantityString(R.plurals.ingredient_entries, ingredients, ingredients)));
    }

    private void showAddOptions() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_medicine_title)
                .setItems(R.array.add_medicine_options, (dialog, which) -> {
                    if (which == 0) {
                        startActivity(new Intent(this, ScannerActivity.class));
                    } else if (which == 1) {
                        imagePicker.launch();
                    }
                    // Enter Manually is reserved for a later flow.
                })
                .show();
    }
}