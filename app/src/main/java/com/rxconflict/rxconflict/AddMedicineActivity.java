package com.rxconflict.rxconflict;

import static com.rxconflict.rxconflict.R.*;
import static com.rxconflict.rxconflict.R.id.deleteIngredient;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class AddMedicineActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.enableEdgeToEdge(getWindow());

        setContentView(layout.activity_add_medicine4);

        // WINDOW INSETS
        @SuppressLint({"MissingInflatedId","local Layout","LocalSuppress"}) View mainLayout = findViewById(id.main);

        ViewCompat.setOnApplyWindowInsetsListener(
                mainLayout, (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                });


        // 1. DOSAGE FORM DROPDOWN

        AutoCompleteTextView dosageForm =
                findViewById(id.etDosageForm);

        String[] dosageOptions = {
                "Tablet",
                "Capsule",
                "Syrup",
                "Injection",
                "Cream",
                "Drops"
        };

        ArrayAdapter<String> dosageAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        dosageOptions
                );

        dosageForm.setAdapter(dosageAdapter);
        dosageForm.setThreshold(0);

        dosageForm.setOnClickListener(
                v -> dosageForm.showDropDown());


        // 2. UNIT DROPDOWN

        AutoCompleteTextView unit =
                findViewById(id.etUnit);

        String[] unitOptions = {
                "mg",
                "g",
                "mcg",
                "ml",
                "IU"
        };

        ArrayAdapter<String> unitAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        unitOptions
                );

        unit.setAdapter(unitAdapter);
        unit.setThreshold(0);

        unit.setOnClickListener(
                v -> unit.showDropDown());


        // 3. STRENGTH BASIS DROPDOWN

        AutoCompleteTextView basis =
                findViewById(id.etStrengthBasis);

        String[] basisOptions = {
                "Per tablet",
                "Per capsule",
                "Per 5 ml",
                "Per ml",
                "Per dose"
        };

        ArrayAdapter<String> basisAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        basisOptions
                );

        basis.setAdapter(basisAdapter);
        basis.setThreshold(0);

        basis.setOnClickListener(
                v -> basis.showDropDown());


        // 4. DELETE INGREDIENT BUTTON

        LinearLayout ingredientContainer =
                findViewById(id.ingredientContainer);

        @SuppressLint({}) ImageButton deleteButton =
                findViewById(deleteIngredient);

        deleteButton.setOnClickListener(v -> {

            View ingredientCard = (View) v.getParent();

            ingredientContainer.removeView(ingredientCard);

        });


        // 5. BACK BUTTON

        TextView backButton =
                findViewById(id.btnAddMedicineBack);

        backButton.setOnClickListener(v -> finish());

    }
}