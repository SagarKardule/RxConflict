package com.rxconflict.rxconflict;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.util.Patterns;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.rxconflict.rxconflict.databinding.ActivitySettingsBinding;
import com.rxconflict.rxconflict.databinding.DialogProfileBinding;

public class SettingsActivity extends AppCompatActivity {
    private ActivitySettingsBinding binding;
    private SharedPreferences profile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        profile = getSharedPreferences("profile", MODE_PRIVATE);
        showProfile();
        binding.backButton.setOnClickListener(v -> finish());
        binding.editProfileButton.setOnClickListener(v -> editProfile());
        binding.moreButton.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, v);
            menu.getMenu().add(R.string.history_title).setOnMenuItemClickListener(item -> {
                startActivity(new Intent(this, HistoryActivity.class));
                return true;
            });
            menu.getMenu().add(R.string.history_clear).setOnMenuItemClickListener(item -> {
                SavedCheckAdapter.confirmDelete(this, null);
                return true;
            });
            menu.show();
        });

        // Let Android manage notification permissions, alarms and the system theme.
        binding.notifications.setOnClickListener(v -> open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
        binding.reminders.setOnClickListener(v -> open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        binding.themeRow.setOnClickListener(v -> open(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
        binding.language.setOnClickListener(v -> showLanguage(this));
        binding.privacy.setOnClickListener(v -> info(R.string.settings_privacy, R.string.settings_storage));
        binding.terms.setOnClickListener(v -> info(R.string.settings_limits, R.string.screening_warning));
        binding.help.setOnClickListener(v -> info(R.string.settings_support, R.string.settings_help));
        binding.contact.setOnClickListener(v -> open(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.settings_mail))));
        try {
            binding.version.setText(getString(R.string.settings_about,
                    getPackageManager().getPackageInfo(getPackageName(), 0).versionName));
        } catch (PackageManager.NameNotFoundException ignored) {
            binding.version.setText(R.string.app_name);
        }
        binding.about.setOnClickListener(v -> open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null))));
    }

    @Override
    protected void onResume() {
        super.onResume();
        int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        binding.darkModeSwitch.setChecked(night == Configuration.UI_MODE_NIGHT_YES);
    }

    private void showProfile() {
        binding.profileName.setText(profile.getString("name", getString(R.string.profile_default)));
        binding.profileEmail.setText(profile.getString("email", getString(R.string.profile_local)));
    }

    private void editProfile() {
        DialogProfileBinding form = DialogProfileBinding.inflate(getLayoutInflater());
        form.displayName.setText(profile.getString("name", ""));
        form.email.setText(profile.getString("email", ""));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_edit_profile).setView(form.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.save_action, null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = form.displayName.getText().toString().trim();
            String email = form.email.getText().toString().trim();
            if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                form.email.setError(getString(R.string.email_invalid));
                return;
            }
            profile.edit().putString("name", name.isEmpty() ? null : name)
                    .putString("email", email.isEmpty() ? null : email).apply();
            showProfile();
            dialog.dismiss();
        });
    }

    static void showLanguage(Context context) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.language_title).setMessage(R.string.language_description)
                .setPositiveButton(android.R.string.ok, null).show();
    }

    private void info(int title, int message) {
        new MaterialAlertDialogBuilder(this).setTitle(title).setMessage(message)
                .setPositiveButton(android.R.string.ok, null).show();
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, R.string.settings_no_app, Toast.LENGTH_SHORT).show();
        }
    }
}
