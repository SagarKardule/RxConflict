package com.rxconflict.rxconflict;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.rxconflict.rxconflict.databinding.ActivityHomeBinding;

public class activity_home extends AppCompatActivity {

    private ActivityHomeBinding activity_home_binding;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        activity_home_binding = ActivityHomeBinding.inflate(getLayoutInflater());
        View view = activity_home_binding.getRoot();
        ViewCompat.setOnApplyWindowInsetsListener(activity_home_binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        getWindow().setStatusBarColor(Color.rgb(248, 250, 252));
        getWindow().setNavigationBarColor(Color.rgb(248, 250, 252));

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                        View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        setContentView(view);

        // Scan multiple medicines
        activity_home_binding.btnScanMedicine.setOnClickListener(v -> {
            Intent intent = new Intent(
                    activity_home.this,
                    ScannerActivity.class
            );

            cameraLauncher.launch(intent);
        });

        // Language selection
        activity_home_binding.btnLanguage.setOnClickListener(v -> {
            // Open language selector
        });

        // View all scans
        activity_home_binding.btnViewAll.setOnClickListener(v -> {
            // Open scan history
        });

        // Recent scan details
        activity_home_binding.cardRecentScan1.setOnClickListener(v -> {
            // Open first scan details
        });

        activity_home_binding.cardRecentScan2.setOnClickListener(v -> {
            // Open second scan details
        });



    }

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null) {

                            String extractedText = result.getData()
                                    .getStringExtra("ocr_text");

                            activity_home_binding.tvExtractedText.setText(extractedText);
                        }
                    }
            );
}