package com.rxconflict.rxconflict;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.PopupMenu;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.rxconflict.rxconflict.databinding.ActivityHistoryBinding;
import com.rxconflict.rxconflict.history.HistoryDatabase;
import com.rxconflict.rxconflict.history.SavedCheck.Summary;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {
    private ActivityHistoryBinding binding;
    private SavedCheckAdapter adapter;
    private List<Summary> checks = Collections.emptyList();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.backButton.setOnClickListener(v -> finish());
        adapter = new SavedCheckAdapter(this);
        binding.historyList.setAdapter(adapter);
        binding.searchIcon.setOnClickListener(v ->
                setSearchVisible(binding.search.getVisibility() != View.VISIBLE));
        if (savedInstanceState != null && savedInstanceState.getBoolean("searching")) {
            showSearchField(true);
        }
        binding.search.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            hideKeyboard();
            return true;
        });
        binding.listedOnly.setOnCheckedChangeListener((button, checked) -> filterChecks());
        binding.resetFilters.setOnClickListener(v -> {
            binding.listedOnly.setChecked(false);
            setSearchVisible(false);
        });
        binding.moreButton.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, v);
            menu.getMenu().add(R.string.history_clear).setOnMenuItemClickListener(item -> {
                SavedCheckAdapter.confirmDelete(this, null);
                return true;
            });
            menu.show();
        });
        binding.search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable text) { filterChecks(); }
        });

        HistoryDatabase.get(this).all().observe(this, saved -> {
            checks = saved;
            binding.historyList.setEmptyView(binding.emptyState);
            binding.moreButton.setVisibility(checks.isEmpty() ? View.GONE : View.VISIBLE);
            filterChecks();
        });
    }

    private void filterChecks() {
        String query = binding.search.getText().toString().trim().toLowerCase(Locale.ROOT);
        boolean listedOnly = binding.listedOnly.isChecked();
        boolean filtered = !query.isEmpty() || listedOnly;
        adapter.setNotifyOnChange(false);
        adapter.clear();
        for (Summary check : checks) {
            if (listedOnly && check.interactions == 0) continue;
            if (query.isEmpty() || check.medicineNames.toLowerCase(Locale.ROOT).contains(query)) {
                adapter.add(check);
            }
        }
        adapter.notifyDataSetChanged();
        int total = checks.size();
        binding.checkCount.setText(filtered
                ? getString(R.string.history_filtered_count, adapter.getCount(), total)
                : getResources().getQuantityString(R.plurals.history_saved_count, total, total));
        binding.emptyHistory.setText(filtered ? R.string.history_no_matches : R.string.history_empty);
        binding.resetFilters.setVisibility(filtered ? View.VISIBLE : View.GONE);
    }

    private void showSearchField(boolean visible) {
        binding.search.setVisibility(visible ? View.VISIBLE : View.GONE);
        binding.searchIcon.setImageResource(visible
                ? android.R.drawable.ic_menu_close_clear_cancel : R.drawable.ic_result_search);
        binding.searchIcon.setContentDescription(getString(visible
                ? R.string.history_close_search : R.string.action_search));
    }

    private void setSearchVisible(boolean visible) {
        showSearchField(visible);
        if (visible) {
            binding.search.requestFocus();
            binding.search.post(() -> getSystemService(InputMethodManager.class)
                    .showSoftInput(binding.search, 0));
        } else {
            binding.search.setText("");
            hideKeyboard();
        }
    }

    private void hideKeyboard() {
        getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(binding.search.getWindowToken(), 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("searching", binding.search.getVisibility() == View.VISIBLE);
        super.onSaveInstanceState(state);
    }
}
