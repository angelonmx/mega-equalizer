package com.angelonmx.megaequalizer;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.update.UpdateChecker;
import com.angelonmx.megaequalizer.update.UpdateInfo;
import com.angelonmx.megaequalizer.util.AccessibilityUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Permissions, updates, theme, service and legal information. */
public class SettingsActivity extends BaseActivity {

    private PresetRepository repository;
    private TextView textAccessibilityStatus;
    private TextView textNotificationStatus;
    private TextView textLastCheck;
    private TextView textUpdateStatus;
    private TextView textThemeSummary;
    private TextView textCoverageSummary;
    private MaterialSwitch switchAutoUpdate;
    private MaterialButton buttonNotifications;
    private MaterialButton buttonInstallReady;
    private TextView textBandCount;
    private boolean binding;
    private boolean readyReceiverRegistered;
    private ActivityResultLauncher<String> createBackupLauncher;
    private ActivityResultLauncher<String[]> openBackupLauncher;

    private final BroadcastReceiver readyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!isFinishing() && !isDestroyed()) {
                UpdateChecker.promptReadyUpdateIfNeeded(SettingsActivity.this);
                refresh();
            }
        }
    };

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                refresh();
                if (!granted) {
                    Toast.makeText(
                            this,
                            R.string.notifications_permission_denied,
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        repository = PresetRepository.get(this);
        setupDrawerToolbar(R.id.nav_settings);

        textAccessibilityStatus = findViewById(R.id.textAccessibilityStatus);
        textNotificationStatus = findViewById(R.id.textNotificationStatus);
        textLastCheck = findViewById(R.id.textLastCheck);
        textUpdateStatus = findViewById(R.id.textUpdateStatus);
        textThemeSummary = findViewById(R.id.textThemeSummary);
        textCoverageSummary = findViewById(R.id.textCoverageSummary);
        switchAutoUpdate = findViewById(R.id.switchAutoUpdate);
        buttonNotifications = findViewById(R.id.buttonNotifications);
        buttonInstallReady = findViewById(R.id.buttonInstallReady);
        textBandCount = findViewById(R.id.textBandCount);
        createBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"),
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
        findViewById(R.id.buttonAccessibility).setOnClickListener(view ->
                AccessibilityUtils.openAccessibilitySettings(this));
        buttonNotifications.setOnClickListener(view -> handleNotificationAction());
        findViewById(R.id.buttonCheckUpdates).setOnClickListener(view -> checkUpdates());
        buttonInstallReady.setOnClickListener(view ->
                UpdateChecker.promptReadyUpdate(this));
        findViewById(R.id.buttonTheme).setOnClickListener(view -> showThemeDialog());
        findViewById(R.id.buttonBandCount).setOnClickListener(view -> showBandCountDialog());
        findViewById(R.id.buttonExportBackup).setOnClickListener(view ->
                createBackupLauncher.launch("mega-equalizer-backup.stnmeq"));
        findViewById(R.id.buttonImportBackup).setOnClickListener(view ->
                openBackupLauncher.launch(new String[]{"*/*"}));
        findViewById(R.id.buttonCoverage).setOnClickListener(view ->
                startActivity(new Intent(this, TotalCoverageActivity.class)));
        findViewById(R.id.buttonBattery).setOnClickListener(view ->
                AccessibilityUtils.openBatterySettings(this));
        findViewById(R.id.buttonStopService).setOnClickListener(view -> stopService());
        findViewById(R.id.buttonReset).setOnClickListener(view -> confirmReset());
        findViewById(R.id.buttonRepository).setOnClickListener(view ->
                AccessibilityUtils.openUrl(this, BuildConfig.PROJECT_URL));
        findViewById(R.id.buttonPrivacy).setOnClickListener(view ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.about_privacy)
                        .setMessage(R.string.about_privacy_text)
                        .setPositiveButton(R.string.close, null)
                        .show());
        findViewById(R.id.buttonLicense).setOnClickListener(view ->
                startActivity(new Intent(this, LicenseActivity.class)));

        TextView textVersion = findViewById(R.id.textVersion);
        textVersion.setText(getString(
                R.string.about_version_format,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE
        ));
        refresh();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Comprueba actualizaciones cada vez que se abre la pantalla de ajustes.
        UpdateChecker.maybeCheckOnLaunch(this, (update, error) -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (error != null && !UpdateChecker.ERROR_CHECKING.equals(error)) {
                textUpdateStatus.setText(R.string.updates_error);
            } else if (update != null) {
                textUpdateStatus.setText(getString(
                        R.string.update_available_status_format,
                        update.versionName
                ));
                UpdateChecker.showUpdateDialog(this, update);
            }
        });
        if (!readyReceiverRegistered) {
            ContextCompat.registerReceiver(
                    this,
                    readyReceiver,
                    new IntentFilter(UpdateChecker.ACTION_UPDATE_READY),
                    ContextCompat.RECEIVER_NOT_EXPORTED
            );
            readyReceiverRegistered = true;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateChecker.promptReadyUpdateIfNeeded(this);
        refresh();
    }

    @Override
    protected void onStop() {
        if (readyReceiverRegistered) {
            try {
                unregisterReceiver(readyReceiver);
            } catch (RuntimeException ignored) {
            }
            readyReceiverRegistered = false;
        }
        super.onStop();
    }

    private void refresh() {
        if (repository == null) {
            return;
        }
        boolean accessibility = AccessibilityUtils.isServiceEnabled(this);
        textAccessibilityStatus.setText(accessibility
                ? R.string.accessibility_active
                : R.string.accessibility_inactive);

        boolean notifications = AccessibilityUtils.areNotificationsEnabled(this);
        textNotificationStatus.setText(notifications
                ? R.string.notifications_enabled
                : R.string.notifications_disabled);
        buttonNotifications.setText(notifications
                ? R.string.open_notification_settings
                : R.string.allow_notifications);

        binding = true;
        switchAutoUpdate.setChecked(repository.isAutoUpdateEnabled());
        binding = false;

        long lastCheck = repository.getLastUpdateCheck();
        textLastCheck.setText(lastCheck <= 0
                ? getString(R.string.last_update_check_never)
                : getString(
                        R.string.last_update_check_format,
                        AccessibilityUtils.formatDateTime(this, lastCheck)
                ));
        textThemeSummary.setText(themeLabel(repository.getThemeMode()));
        textCoverageSummary.setText(repository.isTotalCoverageEnabled()
                ? R.string.settings_coverage_summary_on
                : R.string.settings_coverage_summary_off);
        textBandCount.setText(getString(
                R.string.band_count_value_format,
                repository.getBandCount()
        ));

        boolean ready = UpdateChecker.hasReadyUpdate(this);
        buttonInstallReady.setVisibility(ready ? View.VISIBLE : View.GONE);
        if (ready) {
            String version = UpdateChecker.pending(this)
                    .getString(UpdateChecker.KEY_READY_VERSION, "");
            if (!TextUtils.isEmpty(version)) {
                textUpdateStatus.setText(getString(
                        R.string.update_ready_summary_format,
                        version
                ));
            }
        }
    }

    private String themeLabel(String mode) {
        if (PresetRepository.THEME_LIGHT.equals(mode)) {
            return getString(R.string.theme_light);
        }
        if (PresetRepository.THEME_DARK.equals(mode)) {
            return getString(R.string.theme_dark);
        }
        return getString(R.string.theme_system);
    }

    private void handleNotificationAction() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        AccessibilityUtils.openNotificationSettings(this);
    }

    private void checkUpdates() {
        textUpdateStatus.setText(R.string.updates_checking);
        MaterialButton button = findViewById(R.id.buttonCheckUpdates);
        button.setEnabled(false);
        UpdateChecker.check(this, (update, error) -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            button.setEnabled(true);
            if (update != null) {
                textUpdateStatus.setText(getString(
                        R.string.update_available_status_format,
                        update.versionName
                ));
                UpdateChecker.showUpdateDialog(this, update);
            } else if (error != null) {
                textUpdateStatus.setText(R.string.updates_error);
            } else {
                textUpdateStatus.setText(R.string.updates_up_to_date);
            }
            refreshLastCheck();
        });
    }

    private void refreshLastCheck() {
        long lastCheck = repository.getLastUpdateCheck();
        textLastCheck.setText(lastCheck <= 0
                ? getString(R.string.last_update_check_never)
                : getString(
                        R.string.last_update_check_format,
                        AccessibilityUtils.formatDateTime(this, lastCheck)
                ));
    }

    private void showThemeDialog() {
        String[] values = {
                PresetRepository.THEME_SYSTEM,
                PresetRepository.THEME_LIGHT,
                PresetRepository.THEME_DARK
        };
        String[] labels = {
                getString(R.string.theme_system),
                getString(R.string.theme_light),
                getString(R.string.theme_dark)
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
            String message = getString(
                    R.string.backup_export_success,
                    "mega-equalizer-backup.stnmeq"
            );
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            announce(message);
        } catch (Exception error) {
            showBackupError();
        }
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

    private void stopService() {
        EqualizerService.requestStop(this);
        EqualizerService.requestRefresh(this);
        Toast.makeText(this, R.string.service_stopped, Toast.LENGTH_SHORT).show();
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
