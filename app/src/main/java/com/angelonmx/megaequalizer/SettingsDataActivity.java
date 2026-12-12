package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.util.ExportNames;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Ajustes › Datos y respaldo: exportar, importar y restablecer todo. */
public class SettingsDataActivity extends BaseActivity {

    private PresetRepository repository;
    private ActivityResultLauncher<String> createBackupLauncher;
    private ActivityResultLauncher<String[]> openBackupLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_data);
        repository = PresetRepository.get(this);
        setupCategoryToolbar(R.string.settings_category_data);

        createBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument(PresetRepository.BACKUP_MIME_TYPE),
                this::writeBackup
        );
        openBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                this::readBackup
        );

        findViewById(R.id.buttonExportBackup).setOnClickListener(view ->
                createBackupLauncher.launch(PresetRepository.BACKUP_FILE_NAME));
        findViewById(R.id.buttonImportBackup).setOnClickListener(view ->
                openBackupLauncher.launch(new String[]{"*/*"}));
        findViewById(R.id.buttonReset).setOnClickListener(view -> confirmReset());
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
            if (!PresetRepository.BACKUP_FORMAT.equals(backup.optString("format"))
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
