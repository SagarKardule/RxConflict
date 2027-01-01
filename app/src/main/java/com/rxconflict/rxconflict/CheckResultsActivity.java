package com.rxconflict.rxconflict;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.rxconflict.rxconflict.history.HistoryDao;
import com.rxconflict.rxconflict.history.HistoryDatabase;
import com.rxconflict.rxconflict.history.SaveCheckViewModel;
import com.rxconflict.rxconflict.databinding.ActivityCheckResultsBinding;
import com.rxconflict.rxconflict.databinding.ItemInteractionPairBinding;
import com.rxconflict.rxconflict.helpers.InteractionResult;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

import java.util.StringJoiner;

public class CheckResultsActivity extends AppCompatActivity {
    static final String HISTORY_ID = "history_id";
    private ActivityCheckResultsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityCheckResultsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        binding.backButton.setOnClickListener(v -> finish());
        String historyId = getIntent().getStringExtra(HISTORY_ID);
        if (historyId != null) {
            // Viewing history must never overwrite or clear a check in progress.
            binding.doneButton.setText(R.string.action_back);
            binding.doneButton.setOnClickListener(v -> finish());
            loadSavedCheck(historyId);
            return;
        }

        ScanSession session = SessionManager.getSession();
        InteractionResult result = session.getLastCheck();
        if (result == null) {
            unavailable();
            return;
        }

        showResult(result);
        SaveCheckViewModel save = new ViewModelProvider(this).get(SaveCheckViewModel.class);
        binding.doneButton.setOnClickListener(v -> {
            StringJoiner names = new StringJoiner(" + ");
            for (var medicine : session.getMedicines()) {
                String name = ScanSession.textOf(medicine, "medicine_name");
                names.add(name.isEmpty() ? getString(R.string.unnamed_medicine) : name);
            }
            save.save(HistoryDatabase.get(this), session.getCheckId(), names.toString(), result);
        });
        save.state().observe(this, state -> {
            boolean saving = state == SaveCheckViewModel.State.SAVING;
            binding.doneButton.setEnabled(!saving);
            binding.backButton.setEnabled(!saving);
            binding.doneButton.setText(saving ? R.string.saving_check : R.string.results_done);
            if (state == SaveCheckViewModel.State.FAILED) {
                Toast.makeText(this, R.string.history_save_failed, Toast.LENGTH_LONG).show();
            } else if (state == SaveCheckViewModel.State.SAVED) {
                session.clearSession();
                // Remove the completed scan flow from the back stack.
                startActivity(new Intent(this, activity_home.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                finish();
            }
        });
    }

    private void loadSavedCheck(String id) {
        binding.getRoot().setVisibility(View.INVISIBLE);
        HistoryDao dao = HistoryDatabase.get(this);
        HistoryDatabase.IO.execute(() -> {
            try {
                InteractionResult result = new Gson().fromJson(dao.result(id), InteractionResult.class);
                if (result == null || !result.isValid()) {
                    runOnUiThread(this::unavailable);
                    return;
                }
                runOnUiThread(() -> {
                    if (isDestroyed() || isFinishing()) return;
                    showResult(result);
                    binding.getRoot().setVisibility(View.VISIBLE);
                });
            } catch (RuntimeException error) {
                runOnUiThread(this::unavailable);
            }
        });
    }

    private void unavailable() {
        if (isFinishing() || isDestroyed()) return;
        Toast.makeText(this, R.string.interaction_unavailable, Toast.LENGTH_LONG).show();
        finish();
    }

    private void showResult(InteractionResult result) {
        showSummary(result);
        showReviewNotes(result);
        if (result.pairs.isEmpty()) binding.emptyPairs.setVisibility(View.VISIBLE);
        for (InteractionResult.Pair pair : result.pairs) {
            addPairCard(pair);
        }

        // The heading already says "Screening only". Preserve the rest of the server warning.
        if (result.warning != null) {
            String warning = result.warning.trim().replaceFirst("(?i)^Screening only\\.\\s*", "");
            if (!warning.isEmpty()) binding.warning.setText(warning);
        }
    }

    private void showSummary(InteractionResult result) {
        if (result.totalInteractionsFound == 0) {
            binding.interactionCount.setText(R.string.interaction_zero);
            binding.summaryIcon.setImageResource(R.drawable.ic_result_search);
            binding.summaryCard.setBackgroundResource(R.drawable.bg_result_neutral);
        } else {
            binding.interactionCount.setText(quantity(R.plurals.interaction_count,
                    result.totalInteractionsFound));
        }
        binding.checkSummary.setText(getString(R.string.check_summary,
                quantity(R.plurals.medicine_count, result.totalMedicines),
                quantity(R.plurals.pairs_checked, result.totalPairsChecked)));
    }

    private String quantity(int resource, int count) {
        return getResources().getQuantityString(resource, count, count);
    }

    private void addPairCard(InteractionResult.Pair pair) {
        ItemInteractionPairBinding card = ItemInteractionPairBinding.inflate(
                getLayoutInflater(), binding.pairList, true);
        card.ingredientNames.setText(getString(R.string.pair_names, nameOf(pair.a), nameOf(pair.b)));

        // Status and severity are separate. A missing level is not a missing match.
        boolean notListed = "not_listed".equals(pair.status);
        if (notListed) {
            card.level.setText(R.string.not_listed);
            card.explanation.setText(R.string.pair_unlisted_message);
        } else if ("listed".equals(pair.status)) {
            String level = pair.interactionLevel == null ? "" : pair.interactionLevel.trim();
            card.level.setText(level.isEmpty() ? getString(R.string.unknown_level) : level);
            card.explanation.setText(R.string.pair_listed_message);
        } else {
            card.level.setText(R.string.needs_review);
            card.explanation.setText(R.string.pair_unknown_message);
        }

        card.level.setBackgroundResource(notListed ? R.drawable.bg_result_neutral : R.drawable.bg_result_badge);
        card.level.setTextColor(getColor(notListed ? R.color.result_gray : R.color.result_amber));
        int icon = notListed ? R.drawable.ic_result_search : R.drawable.ic_result_warning;
        card.level.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
    }

    private String nameOf(InteractionResult.Ingredient ingredient) {
        if (!TextUtils.isEmpty(ingredient.name)) return ingredient.name;
        if (!TextUtils.isEmpty(ingredient.csvName)) return ingredient.csvName;
        return getString(R.string.unknown_ingredient);
    }

    private void showReviewNotes(InteractionResult result) {
        StringJoiner notes = new StringJoiner("\n");
        if (result.reviewMedicineIds != null && !result.reviewMedicineIds.isEmpty()) {
            notes.add(getString(R.string.review_medicine_ids, TextUtils.join(", ", result.reviewMedicineIds)));
        }
        if (result.unrecognizedIngredients != null && !result.unrecognizedIngredients.isEmpty()) {
            // The backend can provide plain names or ingredient records.
            StringJoiner names = new StringJoiner(", ");
            for (JsonElement entry : result.unrecognizedIngredients) {
                String name = "";
                if (entry.isJsonPrimitive()) name = entry.getAsString();
                if (entry.isJsonObject()) name = ScanSession.textOf(entry.getAsJsonObject(), "name");
                names.add(name.isEmpty() ? getString(R.string.unknown_ingredient) : name);
            }
            notes.add(getString(R.string.unrecognized_ingredients, names));
        }
        if (notes.length() > 0) {
            binding.reviewNotes.setText(notes.toString());
            binding.reviewNotes.setVisibility(View.VISIBLE);
        }
    }
}
