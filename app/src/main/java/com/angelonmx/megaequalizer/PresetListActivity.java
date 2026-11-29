package com.angelonmx.megaequalizer;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.angelonmx.megaequalizer.data.PpqFormat;
import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.ui.PresetAdapter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** List of saved presets with import, export and multi-selection. */
public class PresetListActivity extends BaseActivity implements PresetAdapter.Listener {

    private static final int MENU_IMPORT = 1;
    private static final int MENU_SELECT = 2;
    private static final int MENU_SELECT_ALL = 3;
    private static final int MENU_CLEAR_SELECTION = 4;
    private static final int MENU_EXPORT = 5;
    private static final int MENU_SHARE = 6;
    private static final int MENU_DELETE = 7;
    private static final int MENU_CANCEL_SELECTION = 8;

    private static final int MAX_IMPORT_BYTES = 2 * 1024 * 1024;

    private PresetRepository repository;
    private PresetAdapter adapter;
    private RecyclerView list;
    private View emptyState;
    private MaterialToolbar toolbar;
    private boolean selectionMode;
    private List<Preset> pendingExport;

    private ActivityResultLauncher<String> createDocumentLauncher;
    private ActivityResultLauncher<String[]> openDocumentLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preset_list);
        repository = PresetRepository.get(this);

        toolbar = setupBackToolbar();
        toolbar.setOnMenuItemClickListener(this::onMenuItemClick);

        list = findViewById(R.id.listPresets);
        emptyState = findViewById(R.id.emptyState);
        adapter = new PresetAdapter(this, this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.buttonCreateFirst).setOnClickListener(view -> createPreset());

        createDocumentLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument(PpqFormat.MIME_TYPE),
                uri -> {
                    List<Preset> presets = pendingExport;
                    pendingExport = null;
                    if (uri != null && presets != null && !presets.isEmpty()) {
                        writeExport(uri, presets);
                    }
                }
        );
        openDocumentLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        importFromUri(uri);
                    }
                }
        );

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (selectionMode) {
                    setSelectionMode(false);
                } else {
                    finish();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        List<Preset> presets = repository.getPresets();
        adapter.setPresets(presets);
        boolean empty = presets.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        list.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty && selectionMode) {
            setSelectionMode(false);
        }
        updateSelectionSubtitle(adapter.getSelectedCount());
    }

    private boolean onMenuItemClick(MenuItem item) {
        if (item.getItemId() == R.id.action_add) {
            createPreset();
            return true;
        }
        if (item.getItemId() == R.id.action_more) {
            View anchor = toolbar.findViewById(R.id.action_more);
            if (anchor == null) {
                anchor = toolbar;
            }
            showMoreOptions(anchor);
            return true;
        }
        return false;
    }

    private void showMoreOptions(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        Menu menu = popup.getMenu();
        menu.add(0, MENU_IMPORT, 0, R.string.import_presets_file);
        if (!selectionMode) {
            menu.add(0, MENU_SELECT, 1, R.string.select_presets);
        } else {
            menu.add(0, MENU_SELECT_ALL, 1, R.string.select_all_presets);
            menu.add(0, MENU_CLEAR_SELECTION, 2, R.string.deselect_all_presets);
            menu.add(0, MENU_EXPORT, 3, R.string.export_selected_presets);
            menu.add(0, MENU_SHARE, 4, R.string.share_selected_presets);
            menu.add(0, MENU_DELETE, 5, R.string.delete_selected_presets);
            menu.add(0, MENU_CANCEL_SELECTION, 6, R.string.cancel_selection);
        }
        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case MENU_IMPORT:
                    importFile();
                    return true;
                case MENU_SELECT:
                    setSelectionMode(true);
                    return true;
                case MENU_SELECT_ALL:
                    adapter.selectAll();
                    announceSelection();
                    return true;
                case MENU_CLEAR_SELECTION:
                    adapter.clearSelection();
                    announceSelection();
                    return true;
                case MENU_EXPORT:
                    exportSelected();
                    return true;
                case MENU_SHARE:
                    shareSelected();
                    return true;
                case MENU_DELETE:
                    deleteSelected();
                    return true;
                case MENU_CANCEL_SELECTION:
                    setSelectionMode(false);
                    return true;
                default:
                    return false;
            }
        });
        popup.show();
    }

    private void setSelectionMode(boolean enabled) {
        selectionMode = enabled;
        adapter.setSelectionMode(enabled);
        updateSelectionSubtitle(adapter.getSelectedCount());
    }

    private void updateSelectionSubtitle(int selectedCount) {
        if (!selectionMode) {
            toolbar.setSubtitle(null);
            return;
        }
        if (selectedCount == 0) {
            toolbar.setSubtitle(R.string.selection_none);
        } else {
            toolbar.setSubtitle(getString(R.string.selection_count_format, selectedCount));
        }
    }

    private void announceSelection() {
        int count = adapter.getSelectedCount();
        String message = count == 0
                ? getString(R.string.no_presets_selected)
                : getString(R.string.selection_count_format, count);
        announce(message);
    }

    private void createPreset() {
        startActivity(new Intent(this, PresetEditorActivity.class));
    }

    private void importFile() {
        openDocumentLauncher.launch(new String[]{"*/*"});
    }

    private void importFromUri(Uri uri) {
        String raw;
        try {
            raw = readText(uri);
        } catch (ImportTooLargeException error) {
            showError(R.string.import_error_title, getString(R.string.import_error_too_large));
            return;
        } catch (IOException error) {
            showError(R.string.import_error_title, getString(R.string.import_error_read));
            return;
        }

        try {
            List<Preset> presets = PpqFormat.parse(this, raw);
            PresetRepository.ImportResult result = repository.importPresets(presets);
            if (result.imported == 0) {
                showError(R.string.import_error_title, getString(R.string.ppq_error_no_presets));
                return;
            }
            EqualizerService.requestRefresh(this);
            reload();
            showImportSuccess(result);
        } catch (PpqFormat.PpqException error) {
            String message = error.getMessage();
            if (TextUtils.isEmpty(message)) {
                message = getString(R.string.import_error_read);
            }
            showError(R.string.import_error_title, message);
        }
    }

    private String readText(Uri uri) throws IOException {
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) {
                throw new IOException("No se pudo abrir el archivo");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            int total = 0;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > MAX_IMPORT_BYTES) {
                    throw new ImportTooLargeException();
                }
                output.write(buffer, 0, read);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void showImportSuccess(PresetRepository.ImportResult result) {
        String message;
        if (result.imported == 1) {
            message = getString(R.string.import_success_one_format, result.names.get(0));
        } else if (result.renamed > 0) {
            message = getString(
                    R.string.import_success_renamed_format,
                    result.imported,
                    result.renamed
            );
        } else {
            message = getString(R.string.import_success_format, result.imported);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.import_success_title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        announce(message);
    }

    private void exportSelected() {
        List<Preset> selected = adapter.getSelectedPresets();
        if (selected.isEmpty()) {
            announceSelection();
            Toast.makeText(this, R.string.no_presets_selected, Toast.LENGTH_SHORT).show();
            return;
        }
        pendingExport = new ArrayList<>(selected);
        createDocumentLauncher.launch(fileName());
    }

    private void writeExport(Uri uri, List<Preset> presets) {
        String name = fileName();
        try {
            String json = PpqFormat.export(presets);
            try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                if (output == null) {
                    throw new IOException("No se pudo abrir el destino");
                }
                output.write(json.getBytes(StandardCharsets.UTF_8));
            }
            String message = getString(R.string.export_success_format, presets.size(), name);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            announce(message);
        } catch (Exception error) {
            showError(R.string.export_error_title, getString(R.string.export_error_message));
        }
    }

    private void shareSelected() {
        List<Preset> selected = adapter.getSelectedPresets();
        if (selected.isEmpty()) {
            announceSelection();
            Toast.makeText(this, R.string.no_presets_selected, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File directory = new File(getCacheDir(), "exports");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("No se pudo crear la carpeta de exportación");
            }
            File file = new File(directory, fileName());
            String json = PpqFormat.export(selected);
            try (FileOutputStream output = new FileOutputStream(file)) {
                output.write(json.getBytes(StandardCharsets.UTF_8));
            }
            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType(PpqFormat.MIME_TYPE)
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(
                            Intent.EXTRA_SUBJECT,
                            getString(R.string.share_presets_subject_format, selected.size())
                    )
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, getString(R.string.share_presets_title)));
            announce(getString(R.string.share_presets_started_format, selected.size()));
        } catch (ActivityNotFoundException error) {
            showError(R.string.export_error_title, getString(R.string.share_error_message));
        } catch (Exception error) {
            showError(R.string.export_error_title, getString(R.string.export_error_message));
        }
    }

    private void deleteSelected() {
        List<Preset> selected = adapter.getSelectedPresets();
        if (selected.isEmpty()) {
            announceSelection();
            Toast.makeText(this, R.string.no_presets_selected, Toast.LENGTH_SHORT).show();
            return;
        }
        List<String> ids = new ArrayList<>();
        for (Preset preset : selected) {
            ids.add(preset.id);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_selected_title)
                .setMessage(getString(R.string.delete_selected_message, ids.size()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    repository.deletePresets(ids);
                    EqualizerService.requestRefresh(this);
                    setSelectionMode(false);
                    reload();
                    String message = getString(R.string.presets_deleted_format, ids.size());
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                    announce(message);
                })
                .show();
    }

    private String fileName() {
        String timestamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
                .format(new Date());
        return "mega-equalizer-" + timestamp + PpqFormat.EXTENSION;
    }

    private void showError(int titleRes, String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(titleRes)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        announce(message);
    }

    @Override
    public void onEdit(Preset preset) {
        if (selectionMode) {
            adapter.toggleSelection(preset);
            return;
        }
        Intent intent = new Intent(this, PresetEditorActivity.class)
                .putExtra(PresetEditorActivity.EXTRA_PRESET_ID, preset.id);
        startActivity(intent);
    }

    @Override
    public void onMore(Preset preset, View anchor) {
        if (selectionMode) {
            return;
        }
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, R.string.duplicate);
        popup.getMenu().add(0, 2, 1, R.string.delete);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                Preset copy = repository.duplicatePreset(preset);
                if (copy != null) {
                    EqualizerService.requestRefresh(this);
                    reload();
                    announce(getString(R.string.preset_duplicated_format, preset.name));
                }
                return true;
            }
            if (item.getItemId() == 2) {
                confirmDelete(preset);
                return true;
            }
            return false;
        });
        popup.show();
    }

    @Override
    public void onSelectionChanged(int selectedCount) {
        updateSelectionSubtitle(selectedCount);
    }

    private void confirmDelete(Preset preset) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_preset_title)
                .setMessage(getString(R.string.delete_preset_message, preset.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    repository.deletePreset(preset.id);
                    EqualizerService.requestRefresh(this);
                    reload();
                    Toast.makeText(this, R.string.preset_deleted, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static final class ImportTooLargeException extends IOException {
    }
}
