package com.rxconflict.rxconflict;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.gson.JsonObject;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

import java.util.StringJoiner;

public class CheckInteractionAnimationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScanSession session = SessionManager.getSession();
        if (session.getMedicineCount() < 2) {
            Toast.makeText(this, R.string.interaction_minimum, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_checking_interactions_animation);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.cancelCheckButton).setOnClickListener(v -> finish());

        if (savedInstanceState == null) {
            ViewMotion.enter(findViewById(R.id.medicineIllustration));
        }

        StringJoiner names = new StringJoiner("  ·  ");
        for (JsonObject medicine : session.getMedicines()) {
            String name = ScanSession.textOf(medicine, "medicine_name");
            names.add(name.isEmpty() ? getString(R.string.unnamed_medicine) : name);
        }
        TextView medicineNames = findViewById(R.id.medicineNames);
        medicineNames.setText(names.toString());

        InteractionCheckViewModel check = new ViewModelProvider(this)
                .get(InteractionCheckViewModel.class);
        check.getResult().observe(this, result -> {
            if (isFinishing()) return;
            if (result == null) {
                Toast.makeText(this, R.string.interaction_failed, Toast.LENGTH_LONG).show();
            } else {
                session.setLastCheck(result);
                startActivity(new Intent(this, CheckResultsActivity.class));
            }
            // Return directly to the medicine list when the user leaves results.
            finish();
        });
    }
}