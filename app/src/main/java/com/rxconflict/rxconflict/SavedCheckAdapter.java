package com.rxconflict.rxconflict;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.rxconflict.rxconflict.databinding.ItemHistoryCheckBinding;
import com.rxconflict.rxconflict.databinding.ItemSavedCheckBinding;
import com.rxconflict.rxconflict.history.HistoryDao;
import com.rxconflict.rxconflict.history.HistoryDatabase;
import com.rxconflict.rxconflict.history.SavedCheck.Summary;

import java.text.DateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

final class SavedCheckAdapter extends ArrayAdapter<Summary> {
    private final DateFormat timeFormat;
    private final DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.LONG);

    SavedCheckAdapter(Context context) {
        super(context, R.layout.item_history_check);
        timeFormat = android.text.format.DateFormat.getTimeFormat(context);
    }

    @NonNull
    @Override
    public View getView(int position, View recycled, @NonNull ViewGroup parent) {
        Context context = getContext();
        ItemHistoryCheckBinding row = recycled == null
                ? ItemHistoryCheckBinding.inflate(LayoutInflater.from(context), parent, false)
                : ItemHistoryCheckBinding.bind(recycled);
        Summary check = getItem(position);

        // Compare adjacent visible checks so filtering or deleting a row keeps its date heading.
        LocalDate day = localDay(check.checkedAt);
        boolean startsDay = position == 0 || !day.equals(localDay(getItem(position - 1).checkedAt));
        row.dateHeading.setVisibility(startsDay ? View.VISIBLE : View.GONE);
        if (startsDay) {
            LocalDate today = LocalDate.now();
            if (day.equals(today)) row.dateHeading.setText(R.string.history_today);
            else if (day.equals(today.minusDays(1))) row.dateHeading.setText(R.string.history_yesterday);
            else row.dateHeading.setText(dateFormat.format(new Date(check.checkedAt)));
        }

        row.medicineNames.setText(check.medicineNames);
        row.checkedAt.setText(timeFormat.format(new Date(check.checkedAt)));
        row.checkSummary.setText(context.getString(R.string.check_summary,
                context.getResources().getQuantityString(R.plurals.medicine_count,
                        check.medicineCount, check.medicineCount),
                context.getResources().getQuantityString(R.plurals.pairs_checked, check.pairs, check.pairs)));

        int icon = check.interactions > 0 ? R.drawable.ic_result_warning : R.drawable.ic_result_search;
        row.status.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        bindActions(row.historyCard, row.deleteCheck, row.status, check);
        row.viewDetails.setOnClickListener(v -> row.historyCard.performClick());
        return row.getRoot();
    }

    private static LocalDate localDay(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    // Home keeps a compact version of the same check.
    static void bind(ItemSavedCheckBinding row, Summary check) {
        Context context = row.getRoot().getContext();
        row.medicineNames.setText(check.medicineNames);
        row.medicineCount.setText(context.getString(R.string.history_count, check.medicineCount));
        String date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(check.checkedAt));
        String pairs = context.getResources().getQuantityString(R.plurals.pairs_checked, check.pairs, check.pairs);
        row.checkedAt.setText(context.getString(R.string.history_date_counts, date, pairs));

        row.status.setBackgroundResource(check.interactions > 0
                ? R.drawable.bg_result_badge : R.drawable.bg_result_neutral);
        bindActions(row.historyCard, row.deleteCheck, row.status, check);
    }

    private static void bindActions(View card, View delete, TextView status, Summary check) {
        Context context = card.getContext();
        boolean listed = check.interactions > 0;
        status.setText(listed ? context.getResources().getQuantityString(
                R.plurals.interaction_count, check.interactions, check.interactions)
                : context.getString(R.string.interaction_zero));
        status.setTextColor(context.getColor(listed ? R.color.result_amber : R.color.result_gray));

        card.setOnClickListener(v -> context.startActivity(
                new Intent(context, CheckResultsActivity.class).putExtra(CheckResultsActivity.HISTORY_ID, check.id)));
        delete.setContentDescription(context.getString(R.string.history_delete_named, check.medicineNames));
        delete.setOnClickListener(v -> confirmDelete(context, check));
    }

    static void confirmDelete(Context context, Summary check) {
        String message = check == null ? context.getString(R.string.history_clear_prompt)
                : context.getString(R.string.history_delete_prompt, check.medicineNames);
        new MaterialAlertDialogBuilder(context)
                .setTitle(check == null ? R.string.history_clear : R.string.history_delete)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.delete_action, (dialog, which) -> {
                    HistoryDao dao = HistoryDatabase.get(context);
                    HistoryDatabase.IO.execute(() -> {
                        try {
                            if (check == null) dao.deleteAll();
                            else dao.delete(check.id);
                        } catch (RuntimeException error) {
                            context.getMainExecutor().execute(() -> Toast.makeText(context,
                                    R.string.history_delete_failed, Toast.LENGTH_SHORT).show());
                        }
                    });
                }).show();
    }
}
