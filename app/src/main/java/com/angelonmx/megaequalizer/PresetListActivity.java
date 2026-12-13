package com.angelonmx.megaequalizer;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.angelonmx.megaequalizer.audio.AudioRouteManager;
import com.angelonmx.megaequalizer.data.AudioRoute;
import com.angelonmx.megaequalizer.data.PpqFormat;
import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.ui.PresetAdapter;
import com.angelonmx.megaequalizer.util.ExportNameDialog;
import com.angelonmx.megaequalizer.util.ExportNames;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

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
    private static final int MENU_EXPORT_ALL = 9;
    private static final int MENU_SHARE_SELECTION = 10;

    private static final int MAX_IMPORT_BYTES = 2 * 1024 * 1024;

    private PresetRepository repository;
    private PresetAdapter adapter;
    private RecyclerView list;
    private View emptyState;
    private View selectionBar;
    private MaterialToolbar toolbar;
    private boolean selectionMode;
    private List<Preset> pendingExport;
    private String pendingExportFileName;
    private String pendingExportExtension;
    private TextInputEditText editSearch;
    private android.widget.TextView textNoResults;
    private final List<Preset> allPresets = new ArrayList<>();

    private ActivityResultLauncher<String> createPresetDocumentLauncher;
    private ActivityResultLauncher<String> createBundleDocumentLauncher;
    private ActivityResultLauncher<String[]> openDocumentLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preset_list);
        repository = PresetRepository.get(this);

        toolbar = setupDrawerToolbar(R.id.nav_presets);
        toolbar.setOnMenuItemClickListener(this::onMenuItemClick);

        list = findViewById(R.id.listPresets);
        emptyState = findViewById(R.id.emptyState);
        selectionBar = findViewById(R.id.bottomSelectionBar);
        adapter = new PresetAdapter(this, this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        editSearch = findViewById(R.id.editSearchPresets);
        textNoResults = findViewById(R.id.textNoResults);
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                applyFilter();
            }
        });

        findViewById(R.id.buttonCreateFirst).setOnClickListener(view -> createPreset());
        findViewById(R.id.buttonBottomExport).setOnClickListener(view -> exportSelected());
        findViewById(R.id.buttonBottomDelete).setOnClickListener(view -> deleteSelected());
        findViewById(R.id.buttonBottomCancel).setOnClickListener(view -> setSelectionMode(false));

        createPresetDocumentLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument(PpqFormat.PRESET_MIME_TYPE),
                this::onExportDestination
        );
        createBundleDocumentLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument(PpqFormat.BUNDLE_MIME_TYPE),
                this::onExportDestination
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
        allPresets.clear();
        allPresets.addAll(repository.getPresets());
        applyFilter();
        if (allPresets.isEmpty() && selectionMode) {
            setSelectionMode(false);
        }
        updateSelectionSubtitle(adapter.getSelectedCount());
    }

    /** Applies the search query over the full preset list. */
    private void applyFilter() {
        String query = editSearch.getText() == null
                ? ""
                : editSearch.getText().toString().trim().toLowerCase(Locale.getDefault());
        List<Preset> filtered = new ArrayList<>();
        for (Preset preset : allPresets) {
            if (TextUtils.isEmpty(query)
                    || preset.name.toLowerCase(Locale.getDefault()).contains(query)) {
                filtered.add(preset);
            }
        }
        adapter.setPresets(filtered);
        boolean noPresets = allPresets.isEmpty();
        emptyState.setVisibility(noPresets ? View.VISIBLE : View.GONE);
        textNoResults.setVisibility(!noPresets && filtered.isEmpty() ? View.VISIBLE : View.GONE);
        list.setVisibility(!noPresets && !filtered.isEmpty() ? View.VISIBLE : View.GONE);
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
        menu.add(0, MENU_EXPORT_ALL, 1, R.string.export_all_presets);
        if (!selectionMode) {
            menu.add(0, MENU_SHARE, 2, R.string.share_all_presets);
            menu.add(0, MENU_SELECT, 3, R.string.select_presets);
        } else {
            menu.add(0, MENU_SHARE_SELECTION, 2, R.string.share_selected_presets);
            menu.add(0, MENU_SELECT_ALL, 3, R.string.select_all_presets);
            menu.add(0, MENU_CLEAR_SELECTION, 4, R.string.deselect_all_presets);
            menu.add(0, MENU_CANCEL_SELECTION, 5, R.string.cancel_selection);
        }
        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case MENU_IMPORT:
                    importFile();
                    return true;
                case MENU_EXPORT_ALL:
                    promptExportAll();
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
                    shareAllPresets();
                    return true;
                case MENU_SHARE_SELECTION:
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
        selectionBar.setVisibility(enabled ? View.VISIBLE : View.GONE);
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
        EditText nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setHint(R.string.preset_name_hint);
        int padding = getResources().getDimensionPixelSize(R.dimen.space_m);
        nameInput.setPadding(padding, padding, padding, padding);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.create_preset_dialog_title)
                .setMessage(R.string.create_preset_name_prompt)
                .setView(nameInput)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.create_preset_continue, null);
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String name = nameInput.getText() == null
                            ? ""
                            : nameInput.getText().toString().trim();
                    if (TextUtils.isEmpty(name)) {
                        nameInput.setError(getString(R.string.preset_name_required));
                        return;
                    }
                    if (repository.isNameTaken(name, null)) {
                        nameInput.setError(getString(R.string.preset_name_duplicate));
                        return;
                    }
                    dialog.dismiss();
                    startActivity(new Intent(this, PresetEditorActivity.class)
                            .putExtra(PresetEditorActivity.EXTRA_INITIAL_NAME, name));
                }));
        dialog.show();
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

    /** Escribe la exportación en el destino que eligió el usuario. */
    private void onExportDestination(@Nullable Uri uri) {
        List<Preset> presets = pendingExport;
        String exportName = pendingExportFileName;
        String extension = pendingExportExtension;
        pendingExport = null;
        pendingExportFileName = null;
        pendingExportExtension = null;
        if (uri != null && presets != null && !presets.isEmpty()) {
            writeExport(uri, presets, exportName, extension);
        }
    }

    private void exportSelected() {
        List<Preset> selected = adapter.getSelectedPresets();
        if (selected.isEmpty()) {
            announceSelection();
            Toast.makeText(this, R.string.no_presets_selected, Toast.LENGTH_SHORT).show();
            return;
        }
        if (selected.size() == 1) {
            // Un preset individual ya trae su nombre: no se pregunta.
            launchExport(selected, fileNameFor(selected), PpqFormat.EXTENSION);
            return;
        }
        List<Preset> group = new ArrayList<>(selected);
        promptBundleName(R.string.export_all_filename_title, fileName ->
                launchExport(group, fileName, PpqFormat.BUNDLE_EXTENSION));
    }

    /** Abre el selector de destino con el nombre que ya eligió el usuario. */
    private void launchExport(List<Preset> presets, String fileName, String extension) {
        pendingExport = new ArrayList<>(presets);
        pendingExportExtension = extension;
        pendingExportFileName = fileName;
        if (PpqFormat.EXTENSION.equals(extension)) {
            createPresetDocumentLauncher.launch(fileName);
        } else {
            createBundleDocumentLauncher.launch(fileName);
        }
    }

    /** Pregunta el nombre del archivo para un grupo de presets o la copia completa. */
    private void promptBundleName(int titleRes, ExportNameDialog.Callback callback) {
        ExportNameDialog.show(
                this,
                titleRes,
                R.string.export_all_filename_hint,
                getString(R.string.default_export_name),
                PpqFormat.BUNDLE_EXTENSION,
                callback
        );
    }

    private void writeExport(Uri uri, List<Preset> presets, String exportName, String extension) {
        String proposed = exportName == null ? fileName() : exportName;
        try {
            String json = PpqFormat.export(presets);
            try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                if (output == null) {
                    throw new IOException("No se pudo abrir el destino");
                }
                output.write(json.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception error) {
            showError(R.string.export_error_title, getString(R.string.export_error_message));
            return;
        }
        String name = ExportNames.enforceExtension(this, uri, proposed, extension);
        String message = getString(R.string.export_success_format, presets.size(), name);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        announce(message);
    }

    private void shareSelected() {
        List<Preset> selected = adapter.getSelectedPresets();
        if (selected.isEmpty()) {
            announceSelection();
            Toast.makeText(this, R.string.no_presets_selected, Toast.LENGTH_SHORT).show();
            return;
        }
        if (selected.size() == 1) {
            sharePresets(selected, fileNameFor(selected));
            return;
        }
        List<Preset> group = new ArrayList<>(selected);
        promptBundleName(R.string.share_presets_title, fileName -> sharePresets(group, fileName));
    }

    private void shareAllPresets() {
        List<Preset> presets = repository.getPresets();
        if (presets.isEmpty()) {
            Toast.makeText(this, R.string.ppq_error_no_presets, Toast.LENGTH_SHORT).show();
            return;
        }
        promptBundleName(R.string.share_presets_title, fileName -> sharePresets(presets, fileName));
    }

    private void sharePresets(List<Preset> presets, String sharedFileName) {
        try {
            File directory = new File(getCacheDir(), "exports");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("No se pudo crear la carpeta de exportación");
            }
            File file = new File(directory, sharedFileName);
            String json = PpqFormat.export(presets);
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
                            getString(R.string.share_presets_subject_format, presets.size())
                    )
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, getString(R.string.share_presets_title)));
            announce(getString(R.string.share_presets_started_format, presets.size()));
        } catch (ActivityNotFoundException error) {
            showError(R.string.export_error_title, getString(R.string.share_error_message));
        } catch (Exception error) {
            showError(R.string.export_error_title, getString(R.string.export_error_message));
        }
    }

    private void copyPreset(Preset preset) {
        try {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) {
                throw new IllegalStateException("Portapapeles no disponible");
            }
            String data = PpqFormat.export(java.util.Collections.singletonList(preset));
            clipboard.setPrimaryClip(ClipData.newPlainText(preset.name, data));
            String message = getString(R.string.preset_copied_clipboard, preset.name);
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            announce(message);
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
        return ExportNames.withExtension("mega-equalizer-" + timestamp, PpqFormat.BUNDLE_EXTENSION);
    }

    private String fileNameFor(List<Preset> presets) {
        if (presets != null && presets.size() == 1) {
            return ExportNames.withExtension(
                    safeFileBaseName(presets.get(0).name),
                    PpqFormat.EXTENSION
            );
        }
        return fileName();
    }

    private String safeFileBaseName(String value) {
        return ExportNames.safeBaseName(value, getString(R.string.app_name));
    }

    private void promptExportAll() {
        List<Preset> presets = repository.getPresets();
        if (presets.isEmpty()) {
            Toast.makeText(this, R.string.ppq_error_no_presets, Toast.LENGTH_SHORT).show();
            return;
        }
        promptBundleName(R.string.export_all_filename_title, fileName ->
                launchExport(presets, fileName, PpqFormat.BUNDLE_EXTENSION));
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
        showPresetActionsDialog(preset);
    }

    /** Double-tap on a preset: same actions as the TalkBack actions menu. */
    private void showPresetActionsDialog(Preset preset) {
        CharSequence[] actions = {
                getString(R.string.action_activate),
                getString(R.string.edit),
                getString(R.string.delete)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(preset.name)
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        onActivate(preset);
                    } else if (which == 1) {
                        openEditor(preset);
                    } else {
                        confirmDelete(preset);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void openEditor(Preset preset) {
        Intent intent = new Intent(this, PresetEditorActivity.class)
                .putExtra(PresetEditorActivity.EXTRA_PRESET_ID, preset.id);
        startActivity(intent);
    }

    @Override
    public void onActivate(Preset preset) {
        AudioRoute route = AudioRouteManager.getPreferredConnectedRoute(this);
        repository.rememberDevice(route);
        repository.assign(route.targetKey(), preset.id);
        EqualizerService.requestRefresh(this);
        announceEssential(getString(
                R.string.preset_activated_format,
                preset.name,
                route.displayName(this)
        ));
        reload();
    }

    @Override
    public void onDelete(Preset preset) {
        confirmDelete(preset);
    }

    @Override
    public void onPresetActions(Preset preset) {
        if (selectionMode) {
            return;
        }
        CharSequence[] actions = {
                getString(R.string.action_activate),
                getString(R.string.edit),
                getString(R.string.duplicate),
                getString(R.string.copy_to_clipboard),
                getString(R.string.share_preset),
                getString(R.string.delete)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(preset.name)
                .setItems(actions, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            onActivate(preset);
                            break;
                        case 1:
                            onEdit(preset);
                            break;
                        case 2:
                            duplicatePreset(preset);
                            break;
                        case 3:
                            copyPreset(preset);
                            break;
                        case 4:
                            sharePresets(
                                    java.util.Collections.singletonList(preset),
                                    fileNameFor(java.util.Collections.singletonList(preset))
                            );
                            break;
                        case 5:
                            confirmDelete(preset);
                            break;
                        default:
                            break;
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void duplicatePreset(Preset preset) {
        Preset copy = repository.duplicatePreset(preset);
        if (copy != null) {
            EqualizerService.requestRefresh(this);
            reload();
            announce(getString(R.string.preset_duplicated_format, preset.name));
        }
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
