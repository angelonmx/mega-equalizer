package com.angelonmx.megaequalizer;

import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.data.PresetRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Ajustes › Apariencia: tema y color de acento. */
public class SettingsAppearanceActivity extends BaseActivity {

    private PresetRepository repository;
    private TextView textThemeSummary;
    private TextView textAccentSummary;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_appearance);
        repository = PresetRepository.get(this);
        setupCategoryToolbar(R.string.settings_category_appearance);

        textThemeSummary = findViewById(R.id.textThemeSummary);
        textAccentSummary = findViewById(R.id.textAccentSummary);
        findViewById(R.id.buttonTheme).setOnClickListener(view -> showThemeDialog());
        findViewById(R.id.buttonAccent).setOnClickListener(view -> showAccentDialog());
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        if (repository == null) {
            return;
        }
        textThemeSummary.setText(themeLabel(repository.getThemeMode()));
        textAccentSummary.setText(accentLabel(repository.getAccentTheme()));
    }

    private String themeLabel(String mode) {
        if (PresetRepository.THEME_LIGHT.equals(mode)) {
            return getString(R.string.theme_light);
        }
        if (PresetRepository.THEME_DARK.equals(mode)) {
            return getString(R.string.theme_dark);
        }
        if (PresetRepository.THEME_AMOLED.equals(mode)) {
            return getString(R.string.theme_amoled);
        }
        return getString(R.string.theme_system);
    }

    private String accentLabel(String accent) {
        if ("green".equals(accent)) {
            return getString(R.string.accent_green);
        }
        if ("orange".equals(accent)) {
            return getString(R.string.accent_orange);
        }
        if ("pink".equals(accent)) {
            return getString(R.string.accent_pink);
        }
        if ("purple".equals(accent)) {
            return getString(R.string.accent_purple);
        }
        return getString(R.string.accent_default);
    }

    private void showThemeDialog() {
        String[] values = {
                PresetRepository.THEME_SYSTEM,
                PresetRepository.THEME_LIGHT,
                PresetRepository.THEME_DARK,
                PresetRepository.THEME_AMOLED
        };
        String[] labels = {
                getString(R.string.theme_system),
                getString(R.string.theme_light),
                getString(R.string.theme_dark),
                getString(R.string.theme_amoled)
        };
        String current = repository.getThemeMode();
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                checked = i;
                break;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.theme_dialog_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    repository.setThemeMode(values[which]);
                    MegaApp.applySavedTheme(this);
                    textThemeSummary.setText(themeLabel(values[which]));
                    announceEssential(getString(R.string.theme_changed_format, labels[which]));
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showAccentDialog() {
        String[] values = {
                PresetRepository.ACCENT_DEFAULT,
                "green",
                "orange",
                "pink",
                "purple"
        };
        String[] labels = {
                getString(R.string.accent_default),
                getString(R.string.accent_green),
                getString(R.string.accent_orange),
                getString(R.string.accent_pink),
                getString(R.string.accent_purple)
        };
        String current = repository.getAccentTheme();
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                checked = i;
                break;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.accent_dialog_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    repository.setAccentTheme(values[which]);
                    textAccentSummary.setText(accentLabel(values[which]));
                    announceEssential(getString(R.string.accent_changed_format, labels[which]));
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
