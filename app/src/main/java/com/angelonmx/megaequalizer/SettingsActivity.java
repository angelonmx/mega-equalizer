package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.util.ExportNames;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Service, permissions, equalizer, appearance, updates and backup settings. */
public class SettingsActivity extends BaseActivity {

    private PresetRepository repository;
    private TextView textThemeSummary;
    private TextView textCoverageSummary;
    private MaterialSwitch switchEqualizerEnabled;
    private MaterialSwitch switchAutoUpdate;
    private MaterialSwitch switchStartOnBoot;
    private MaterialSwitch switchAnnouncements;
    private TextView textAccentSummary;
    private TextView textBandCount;
    private TextView textGainRange;
    private TextView textGainStep;
    private boolean binding;
    private ActivityResultLauncher<String> createBackupLauncher;
    private ActivityResultLauncher<String[]> openBackupLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        repository = PresetRepository.get(this);
        setupDrawerToolbar(R.id.nav_settings);

        textThemeSummary = findViewById(R.id.textThemeSummary);
        textCoverageSummary = findViewById(R.id.textCoverageSummary);
        switchEqualizerEnabled = findViewById(R.id.switchEqualizerEnabled);
        switchAutoUpdate = findViewById(R.id.switchAutoUpdate);
        switchStartOnBoot = findViewById(R.id.switchStartOnBoot);
        switchAnnouncements = findViewById(R.id.switchAnnouncements);
        textAccentSummary = findViewById(R.id.textAccentSummary);
        textBandCount = findViewById(R.id.textBandCount);
        textGainRange = findViewById(R.id.textGainRange);
        textGainStep = findViewById(R.id.textGainStep);
        createBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument(PresetRepository.BACKUP_MIME_TYPE),
                this::writeBackup
        );
        openBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                this::readBackup
        );

        switchAutoUpdate.setOnCheckedChangeListener((button, checked) -> {
            if (!binding) {
                repository.setAutoUpdateEnabled(checked);
            }
        });
        switchStartOnBoot.setOnCheckedChangeListener((button, checked) -> {
            if (!binding) {
                repository.setStartOnBootEnabled(checked);
            }
        });
        switchAnnouncements.setOnCheckedChangeListener((button, checked) -> {
            if (!binding) {
                repository.setVerboseAnnouncements(checked);
            }
        });
        switchEqualizerEnabled.setOnCheckedChangeListener((button, checked) -> {
            if (binding) {
                return;
            }
            if (checked) {
                repository.setEnabled(true);
                EqualizerService.start(this);
            } else {
                EqualizerService.requestStop(this);
            }
        });
        findViewById(R.id.buttonPermissions).setOnClickListener(view ->
                startActivity(new Intent(this, PermissionsActivity.class)));
        findViewById(R.id.buttonOpenUpdates).setOnClickListener(view ->
                startActivity(new Intent(this, UpdatesActivity.class)));
        findViewById(R.id.buttonTheme).setOnClickListener(view -> showThemeDialog());
        findViewById(R.id.buttonAccent).setOnClickListener(view -> showAccentDialog());
        findViewById(R.id.buttonBandCount).setOnClickListener(view -> showBandCountDialog());
        findViewById(R.id.buttonGainRange).setOnClickListener(view -> showGainRangeDialog());
        findViewById(R.id.buttonGainStep).setOnClickListener(view -> showGainStepDialog());
        findViewById(R.id.buttonExportBackup).setOnClickListener(view ->
                createBackupLauncher.launch(PresetRepository.BACKUP_FILE_NAME));
        findViewById(R.id.buttonImportBackup).setOnClickListener(view ->
                openBackupLauncher.launch(new String[]{"*/*"}));
        findViewById(R.id.buttonCoverage).setOnClickListener(view ->
                startActivity(new Intent(this, TotalCoverageActivity.class)));
        findViewById(R.id.buttonReset).setOnClickListener(view -> confirmReset());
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
        binding = true;
        switchEqualizerEnabled.setChecked(repository.isEnabled());
        switchAutoUpdate.setChecked(repository.isAutoUpdateEnabled());
        switchStartOnBoot.setChecked(repository.isStartOnBootEnabled());
        switchAnnouncements.setChecked(repository.isVerboseAnnouncements());
        binding = false;

        textThemeSummary.setText(themeLabel(repository.getThemeMode()));
        textAccentSummary.setText(accentLabel(repository.getAccentTheme()));
        textCoverageSummary.setText(repository.isTotalCoverageEnabled()
                ? R.string.settings_coverage_summary_on
                : R.string.settings_coverage_summary_off);
        textBandCount.setText(getString(
                R.string.band_count_value_format,
                repository.getBandCount()
        ));
        textGainRange.setText(getString(
                R.string.gain_range_value_format,
                repository.getGainRangeDb()
        ));
        textGainStep.setText(getString(
                R.string.gain_step_value_format,
                stepLabel(repository.getGainStepDb())
        ));
    }

    private void showGainRangeDialog() {
        final int[] values = {6, 9, 12, 15};
        String[] labels = new String[values.length];
        int current = repository.getGainRangeDb();
        int checked = 2;
        for (int i = 0; i < values.length; i++) {
            labels[i] = getString(R.string.gain_range_value_format, values[i]);
            if (values[i] == current) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.gain_range_dialog_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    repository.setGainRangeDb(values[which]);
                    textGainRange.setText(getString(
                            R.string.gain_range_value_format,
                            values[which]
                    ));
                    announce(getString(R.string.gain_range_changed_format, values[which]));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** dB step of every subir/bajar press in the editor, 0.1 to 1 dB. */
    private void showGainStepDialog() {
        final float[] values = {0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1f};
        String[] labels = new String[values.length];
        float current = repository.getGainStepDb();
        int checked = 4;
        for (int i = 0; i < values.length; i++) {
            labels[i] = getString(R.string.gain_step_value_format, stepLabel(values[i]));
            if (Math.abs(values[i] - current) < 0.001f) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.gain_step_dialog_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    repository.setGainStepDb(values[which]);
                    String message = getString(
                            R.string.gain_step_changed_format,
                            stepLabel(values[which])
                    );
                    textGainStep.setText(getString(
                            R.string.gain_step_value_format,
                            stepLabel(values[which])
                    ));
                    announce(message);
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String stepLabel(float stepDb) {
        return String.format(Locale.getDefault(), "%.1f", stepDb);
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
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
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
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showBandCountDialog() {
        NumberPicker picker = new NumberPicker(this);
        picker.setMinValue(Preset.MIN_BANDS);
        picker.setMaxValue(Preset.MAX_BANDS);
        picker.setValue(repository.getBandCount());
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.band_count_dialog_title)
                .setView(picker)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    repository.setBandCount(picker.getValue());
                    EqualizerService.requestRefresh(this);
                    String message = getString(
                            R.string.band_count_changed_format,
                            picker.getValue()
                    );
                    textBandCount.setText(getString(
                            R.string.band_count_value_format,
                            picker.getValue()
                    ));
                    announce(message);
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void writeBackup(Uri uri) {
        if (uri == null) {
            return;
        }
        try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
            if (output == null) {
                throw new IOException("No se pudo abrir el destino del respaldo");
            }
            String json = repository.exportFullBackupJson().toString(2);
            output.write(json.getBytes(StandardCharsets.UTF_8));
        } catch (Exception error) {
            showBackupError();
            return;
        }
        String name = ExportNames.enforceExtension(
                this,
                uri,
                PresetRepository.BACKUP_FILE_NAME,
                PresetRepository.BACKUP_EXTENSION
        );
        String message = getString(R.string.backup_export_success, name);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        announce(message);
    }

    private void readBackup(Uri uri) {
        if (uri == null) {
            return;
        }
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) {
                throw new IOException("No se pudo abrir el archivo de respaldo");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int total = 0;
            int count;
            while ((count = input.read(buffer)) != -1) {
                total += count;
                if (total > 5 * 1024 * 1024) {
                    throw new IOException("El respaldo supera el tamaño permitido");
                }
                output.write(buffer, 0, count);
            }
            org.json.JSONObject backup = new org.json.JSONObject(
                    new String(output.toByteArray(), StandardCharsets.UTF_8)
            );
            if (!"mega_equalizer_full_backup".equals(backup.optString("format"))
                    || backup.optInt("version", -1) != 1) {
                throw new org.json.JSONException("Formato de respaldo no compatible");
            }
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.import_full_backup)
                    .setMessage(R.string.reset_all_message)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.import_full_backup, (dialog, which) -> {
                        try {
                            repository.importFullBackupJson(backup);
                            MegaApp.applySavedTheme(this);
                            EqualizerService.requestRefresh(this);
                            refresh();
                            String message = getString(R.string.backup_import_success);
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                            announce(message);
                        } catch (Exception error) {
                            showBackupError();
                        }
                    })
                    .show();
        } catch (Exception error) {
            showBackupError();
        }
    }

    private void showBackupError() {
        String message = getString(R.string.backup_import_error);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.error)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        announce(message);
    }

    private void confirmReset() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_all_title)
                .setMessage(R.string.reset_all_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.reset, (dialog, which) -> {
                    EqualizerService.requestStop(this);
                    repository.resetAll();
                    MegaApp.applySavedTheme(this);
                    Toast.makeText(this, R.string.all_reset, Toast.LENGTH_LONG).show();
                    Intent main = new Intent(this, MainActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(main);
                    finish();
                })
                .show();
    }
}
