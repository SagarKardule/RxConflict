package com.rxconflict.rxconflict;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.rxconflict.rxconflict.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.settingsbtn.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), SettingsActivity.class)));
        binding.historybtn.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), HistoryActivity.class)));
        binding.extracetdSaltbtn.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), ReviewMedicineActivity.class)));
        binding.yourMedbtn.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), YourMedicinesActivity.class)));
        binding.checkInteractionsbtn.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), CheckInteractionAnimationActivity.class)));
        binding.addMedbtn.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), activity_home.class)));
    }
}