package com.rxconflict.rxconflict;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.rxconflict.rxconflict.databinding.ActivityHomeBinding;
import com.rxconflict.rxconflict.databinding.ItemSavedCheckBinding;
import com.rxconflict.rxconflict.history.HistoryDao;
import com.rxconflict.rxconflict.history.HistoryDatabase;

public class activity_home extends AppCompatActivity {
    private final MedicineImagePicker imagePicker = new MedicineImagePicker(this);
    private ActivityHomeBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        View.OnClickListener scan = v -> startActivity(new Intent(this, ScannerActivity.class));
        binding.btnScanMedicine.setOnClickListener(scan);
        binding.fabScan.setOnClickListener(scan);
        binding.btnImportImage.setOnClickListener(v -> imagePicker.launch());
        binding.btnLanguage.setOnClickListener(v -> SettingsActivity.showLanguage(this));
        binding.navHome.setOnClickListener(v -> binding.homeScroll.smoothScrollTo(0, 0));
        binding.navCabinet.setOnClickListener(v -> startActivity(new Intent(this, YourMedicinesActivity.class)));
        binding.navSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        View.OnClickListener history = v -> startActivity(new Intent(this, HistoryActivity.class));
        binding.btnViewAll.setOnClickListener(history);
        binding.navHistory.setOnClickListener(history);

        // Room updates the cards and totals automatically after inserts and deletions.
        HistoryDao dao = HistoryDatabase.get(this);
        dao.totals().observe(this, totals -> {
            binding.tvTotalScans.setText(String.valueOf(totals.checks));
            binding.tvActiveAlerts.setText(String.valueOf(totals.interactions));
            binding.tvPairsChecked.setText(String.valueOf(totals.pairs));
        });
        dao.recent().observe(this, checks -> {
            binding.noHistory.setVisibility(checks.isEmpty() ? View.VISIBLE : View.GONE);
            binding.recentChecks.removeAllViews();
            for (var check : checks) {
                ItemSavedCheckBinding row = ItemSavedCheckBinding.inflate(
                        getLayoutInflater(), binding.recentChecks, true);
                SavedCheckAdapter.bind(row, check);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        String name = getSharedPreferences("profile", MODE_PRIVATE).getString("name", "");
        binding.greeting.setText(name.isEmpty() ? getString(R.string.home_default)
                : getString(R.string.home_greeting, name));
    }
}
