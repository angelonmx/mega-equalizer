package com.angelonmx.megaequalizer;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.angelonmx.megaequalizer.audio.AudioRouteManager;
import com.angelonmx.megaequalizer.data.AudioRoute;
import com.angelonmx.megaequalizer.data.DeviceCategory;
import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.util.TalkBackActions;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Single list of every assignable audio output: connected outputs first
 * (the one in use is marked), then bonded Bluetooth devices, then remembered
 * ones. Each row is one accessible action that opens the shared preset
 * picker. Category defaults live behind one row that opens a picker dialog.
 */
public class DevicesActivity extends BaseActivity {

    private PresetRepository repository;
    private LinearLayout containerDevices;
    private TextView textBluetoothPermission;
    private TextView textNoDevices;
    private com.google.android.material.button.MaterialButton buttonBluetoothPermission;
    private boolean receiverRegistered;

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refresh();
        }
    };

    private final ActivityResultLauncher<String> bluetoothPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                refresh();
                if (!granted) {
                    Toast.makeText(
                            this,
                            R.string.bluetooth_permission_denied,
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_devices);
        repository = PresetRepository.get(this);
        setupDrawerToolbar(R.id.nav_devices);

        containerDevices = findViewById(R.id.containerDevices);
        textBluetoothPermission = findViewById(R.id.textBluetoothPermission);
        textNoDevices = findViewById(R.id.textNoDevices);
        buttonBluetoothPermission = findViewById(R.id.buttonBluetoothPermission);

        buttonBluetoothPermission.setOnClickListener(view ->
                bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT));
        findViewById(R.id.buttonAddAssignment).setOnClickListener(view -> showAddAssignmentWizard());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                    this,
                    stateReceiver,
                    new IntentFilter(EqualizerService.ACTION_STATE_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED
            );
            receiverRegistered = true;
        }
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onStop() {
        if (receiverRegistered) {
            try {
                unregisterReceiver(stateReceiver);
            } catch (RuntimeException ignored) {
            }
            receiverRegistered = false;
        }
        super.onStop();
    }

    private void refresh() {
        if (repository == null) {
            return;
        }
        containerDevices.removeAllViews();

        AudioRoute currentRoute = AudioRouteManager.getPreferredConnectedRoute(this);
        String currentKey = currentRoute.targetKey();

        Set<String> knownKeys = new HashSet<>();
        int rowCount = 0;

        // Connected non-Bluetooth outputs, in priority order.
        for (AudioRoute route : AudioRouteManager.listConnectedOutputs(this)) {
            if (route.isBluetooth()) {
                continue;
            }
            String target = route.targetKey();
            if (!AudioRoute.isSpecificTarget(target) || !knownKeys.add(target)) {
                continue;
            }
            if (repository.getAssignedPresetId(target) == null) {
                // La lista muestra solo las asignaciones que ya existen.
                continue;
            }
            repository.rememberDevice(route);
            addRow(
                    route.displayName(this),
                    getString(target.equals(currentKey)
                            ? R.string.device_state_in_use
                            : R.string.device_state_connected),
                    target,
                    route.categoryKey(),
                    true,
                    route
            );
            rowCount++;
        }

        boolean canReadBluetooth = AudioRouteManager.hasBluetoothPermission(this);
        boolean showPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canReadBluetooth;
        textBluetoothPermission.setVisibility(showPermission ? View.VISIBLE : View.GONE);
        buttonBluetoothPermission.setVisibility(showPermission ? View.VISIBLE : View.GONE);

        // Bluetooth devices: connected first, then bonded.
        for (AudioRoute route : AudioRouteManager.listBluetoothDevices(this)) {
            String target = route.targetKey();
            if (!AudioRoute.isSpecificTarget(target) || !knownKeys.add(target)) {
                continue;
            }
            if (repository.getAssignedPresetId(target) == null) {
                // Los dispositivos emparejados sin asignación no van en la lista.
                continue;
            }
            repository.rememberDevice(route);
            addRow(
                    route.name,
                    getString(route.connected
                            ? (target.equals(currentKey)
                                    ? R.string.device_state_in_use
                                    : R.string.device_state_connected)
                            : R.string.device_state_bonded),
                    target,
                    route.categoryKey(),
                    true,
                    route
            );
            rowCount++;
        }

        // Remembered devices that are neither connected nor bonded.
        for (AudioRoute route : repository.getRememberedRoutes()) {
            String target = route.targetKey();
            if (!AudioRoute.isSpecificTarget(target) || knownKeys.contains(target)) {
                continue;
            }
            knownKeys.add(target);
            if (repository.getAssignedPresetId(target) == null) {
                continue;
            }
            addRow(
                    route.name,
                    getString(R.string.device_state_remembered),
                    target,
                    route.categoryKey(),
                    true,
                    route
            );
            rowCount++;
        }

        textNoDevices.setVisibility(rowCount == 0 ? View.VISIBLE : View.GONE);
    }

    private void addRow(
            String name,
            String state,
            String target,
            String categoryKey,
            boolean specific,
            @Nullable AudioRoute route
    ) {
        View row = LayoutInflater.from(this).inflate(R.layout.view_output_row, containerDevices, false);
        TextView nameView = row.findViewById(R.id.textOutputName);
        TextView presetView = row.findViewById(R.id.textOutputPreset);

        String assignment = assignmentSummary(target, categoryKey, specific);
        nameView.setText(name);
        presetView.setText(getString(R.string.device_row_summary_format, state, assignment));
        boolean hasDirectAssignment = repository.getAssignedPresetId(target) != null;
        if (hasDirectAssignment) {
            // Rows with an assignment behave as assignments: double-tap opens
            // the same actions as the TalkBack actions menu.
            row.setContentDescription(name + ". "
                    + getString(R.string.device_row_summary_format, state, assignment) + ". "
                    + getString(R.string.tap_to_view_actions));
            row.setOnClickListener(view -> showAssignmentActions(name, target, specific, route));
            TalkBackActions.apply(
                    row,
                    new CharSequence[]{
                            getString(R.string.action_change_preset),
                            getString(R.string.action_remove_assignment)
                    },
                    new Runnable[]{
                            () -> showPresetChooser(name, target, specific, route),
                            () -> confirmRemoveAssignment(name, target)
                    }
            );
        } else {
            row.setContentDescription(name + ". "
                    + getString(R.string.device_row_summary_format, state, assignment) + ". "
                    + getString(R.string.tap_to_choose_preset));
            row.setOnClickListener(view -> showPresetChooser(name, target, specific, route));
            TalkBackActions.apply(
                    row,
                    new CharSequence[]{getString(R.string.action_change_preset)},
                    new Runnable[]{() -> showPresetChooser(name, target, specific, route)}
            );
        }
        containerDevices.addView(row);
    }

    /** Double-tap on an assignment: same actions as the TalkBack actions menu. */
    private void showAssignmentActions(
            String name,
            String target,
            boolean specific,
            @Nullable AudioRoute route
    ) {
        CharSequence[] actions = {
                getString(R.string.action_change_preset),
                getString(R.string.action_remove_assignment)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(name)
                .setItems(actions, (DialogInterface dialog, int which) -> {
                    if (which == 0) {
                        showPresetChooser(name, target, specific, route);
                    } else {
                        confirmRemoveAssignment(name, target);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmRemoveAssignment(String name, String target) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_remove_assignment)
                .setMessage(getString(R.string.remove_assignment_confirm_format, name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_remove_assignment, (dialog, which) -> {
                    repository.assign(target, null);
                    EqualizerService.requestRefresh(this);
                    announceEssential(getString(R.string.assignment_removed));
                    refresh();
                })
                .show();
    }

    /** Step 1 of the assignment wizard: pick the output category. */
    private void showAddAssignmentWizard() {
        DeviceCategory[] categories = DeviceCategory.values();
        CharSequence[] labels = new CharSequence[categories.length];
        for (int i = 0; i < categories.length; i++) {
            labels[i] = getString(categories[i].labelRes);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_assignment_choose_type)
                .setItems(labels, (DialogInterface dialog, int which) ->
                        showAddAssignmentDeviceStep(categories[which]))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Step 2: pick a concrete device of the category, or the whole category. */
    private void showAddAssignmentDeviceStep(DeviceCategory category) {
        List<AudioRoute> devices = new ArrayList<>();
        for (AudioRoute route : AudioRouteManager.listAssignableDevices(this)) {
            if (!category.targetKey().equals(route.categoryKey())) {
                continue;
            }
            if (repository.getAssignedPresetId(route.targetKey()) != null) {
                // Solo se ofrecen los dispositivos que todavía no tienen asignación.
                continue;
            }
            devices.add(route);
        }
        if (devices.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.add_assignment_device_title, getString(category.labelRes)))
                    .setMessage(R.string.add_assignment_no_devices)
                    .setNegativeButton(R.string.back, (dialog, which) -> showAddAssignmentWizard())
                    .setNeutralButton(R.string.cancel, null)
                    .show();
            return;
        }
        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.whole_category_format, getString(category.labelRes)));
        for (AudioRoute route : devices) {
            labels.add(AudioRouteManager.describeAssignableRoute(this, route));
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_assignment_choose_device)
                .setItems(labels.toArray(new CharSequence[0]), (DialogInterface dialog, int which) -> {
                    if (which == 0) {
                        showPresetChooser(
                                getString(category.labelRes),
                                category.targetKey(),
                                false,
                                null
                        );
                    } else {
                        AudioRoute route = devices.get(which - 1);
                        showPresetChooser(
                                AudioRouteManager.describeAssignableRoute(this, route),
                                route.targetKey(),
                                true,
                                route
                        );
                    }
                })
                .setNegativeButton(R.string.back, (dialog, which) -> showAddAssignmentWizard())
                .setNeutralButton(R.string.cancel, null)
                .show();
    }

    private String assignmentSummary(String target, String categoryKey, boolean specific) {
        Preset direct = repository.getPreset(repository.getAssignedPresetId(target));
        if (direct != null) {
            return direct.name;
        }
        if (specific && !TextUtils.isEmpty(categoryKey) && !categoryKey.equals(target)) {
            Preset category = repository.getPreset(repository.getAssignedPresetId(categoryKey));
            if (category != null) {
                String categoryName = getString(
                        DeviceCategory.fromKey(categoryKey.substring("type:".length())).labelRes
                );
                return getString(R.string.uses_category_format, categoryName, category.name);
            }
        }
        if (!target.equals(DeviceCategory.ALL.targetKey())) {
            Preset fallback = repository.getPreset(
                    repository.getAssignedPresetId(DeviceCategory.ALL.targetKey())
            );
            if (fallback != null) {
                return getString(R.string.all_devices_assignment_format, fallback.name);
            }
        }
        if (specific) {
            return getString(R.string.no_specific_preset_short);
        }
        return getString(R.string.no_preset_short);
    }

    private void showPresetChooser(
            String outputName,
            String target,
            boolean specific,
            @Nullable AudioRoute route
    ) {
        List<Preset> presets = repository.getPresets();
        if (presets.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.preset_for_format, outputName))
                    .setMessage(R.string.no_presets_available)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.create_preset, (dialog, which) ->
                            startActivity(new Intent(this, PresetListActivity.class)))
                    .show();
            return;
        }

        List<String> labels = new ArrayList<>();
        labels.add(getString(specific
                ? R.string.no_specific_preset_option
                : R.string.no_preset_option));
        String currentId = repository.getAssignedPresetId(target);
        final int[] checked = {0};
        for (int i = 0; i < presets.size(); i++) {
            Preset preset = presets.get(i);
            labels.add(preset.name);
            if (preset.id.equals(currentId)) {
                checked[0] = i + 1;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.preset_for_format, outputName))
                .setSingleChoiceItems(
                        labels.toArray(new CharSequence[0]),
                        checked[0],
                        (DialogInterface dialog, int which) -> checked[0] = which
                )
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    if (route != null) {
                        repository.rememberDevice(route);
                    }
                    if (checked[0] == 0) {
                        repository.assign(target, null);
                    } else {
                        repository.assign(target, presets.get(checked[0] - 1).id);
                    }
                    EqualizerService.requestRefresh(this);
                    announceEssential(getString(R.string.assignment_saved));
                    refresh();
                })
                .show();
    }
}
