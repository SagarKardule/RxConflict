package com.rxconflict.rxconflict;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.rxconflict.rxconflict.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

<<<<<<< Updated upstream
    Button button1, button2, button3, button4, button5, button6;
=======
    private ActivityMainBinding binding;
>>>>>>> Stashed changes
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

<<<<<<< Updated upstream
        button1 = findViewById(R.id.settingsbtn);
        button2 = findViewById(R.id.historybtn);
        button3 = findViewById(R.id.extracetd_saltbtn);
        button4 = findViewById(R.id.your_medbtn);
        button5 = findViewById(R.id.check_interactionsbtn);
        button6 = findViewById(R.id.add_medbtn);

        button1.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), SettingsActivity.class)));
        button2.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), HistoryActivity.class)));
        button3.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), ReviewMedicineActivity.class)));
        button4.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), YourMedicinesActivity.class)));
        button5.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), CheckInteractionAnimationActivity.class)));
        button6.setOnClickListener(view -> startActivity(new Intent(getApplicationContext(), AddIngredientActivity.class)));

=======
        startActivity(new Intent(getApplicationContext(), activity_home.class));
>>>>>>> Stashed changes

    }
}