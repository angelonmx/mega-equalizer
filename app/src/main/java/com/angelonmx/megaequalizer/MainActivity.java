package com.angelonmx.megaequalizer;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.angelonmx.megaequalizer.audio.AudioRouteManager;
import com.angelonmx.megaequalizer.data.AudioRoute;
import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.update.UpdateChecker;
import com.angelonmx.megaequalizer.util.AccessibilityUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Main status screen and entry point for every section. */
public class MainActivity extends BaseActivity {

    private static final String KEY_NOTIFICATION_PERMISSION_REQUESTED =
            "notification_permission_requested";
    private static final String KEY_BLUETOOTH_PERMISSION_REQUESTED =
            "bluetooth_permission_requested";

    private PresetRepository repository;
    private TextView textStatus;
    private TextView textActiveOutputs;
    private boolean receiverRegistered;
    private boolean readyReceiverRegistered;
    private boolean permissionsCheckedThisStart;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateStatus();
        }
    };

    private final BroadcastReceiver readyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!isFinishing() && !isDestroyed()) {
                UpdateChecker.promptReadyUpdateIfNeeded(MainActivity.this);
            }
        }
    };

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(
                            MainActivity.this,
                            R.string.notifications_denied_service,
                            Toast.LENGTH_LONG
                    ).show();
                }
                requestBluetoothPermissionIfNeeded();
            });
    private final ActivityResultLauncher<String> bluetoothPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(
                            MainActivity.this,
                            R.string.bluetooth_permission_denied,
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        repository = PresetRepository.get(this);
        setupDrawerToolbar(R.id.nav_home);

        textStatus = findViewById(R.id.textStatus);
        textActiveOutputs = findViewById(R.id.textActiveOutputs);

        UpdateChecker.reconcilePendingDownload(this);
        handler.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed()) {
                UpdateChecker.promptReadyUpdateIfNeeded(this);
            }
        }, 700L);
        handler.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed()) {
                UpdateChecker.showWhatsNewIfNeeded(this);
            }
        }, 1400L);
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Se comprueba en cada apertura de la interfaz, no solo al crear la
        // actividad, porque el servicio puede seguir vivo entre aperturas.
        UpdateChecker.maybeCheckOnLaunch(this);
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                    this,
                    stateReceiver,
                    new IntentFilter(EqualizerService.ACTION_STATE_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED
            );
            receiverRegistered = true;
        }
        if (!readyReceiverRegistered) {
            ContextCompat.registerReceiver(
                    this,
                    readyReceiver,
                    new IntentFilter(UpdateChecker.ACTION_UPDATE_READY),
                    ContextCompat.RECEIVER_NOT_EXPORTED
            );
            readyReceiverRegistered = true;
        }
        updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (requestInitialRuntimePermissions()) {
            return;
        }
        verifyRequiredPermissionsOnce();
        if (repository.isEnabled()) {
            EqualizerService.start(this);
        }
        UpdateChecker.promptReadyUpdateIfNeeded(this);
        updateStatus();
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
        if (readyReceiverRegistered) {
            try {
                unregisterReceiver(readyReceiver);
            } catch (RuntimeException ignored) {
            }
            readyReceiverRegistered = false;
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    /**
     * Every time the app UI starts (the service may keep running in the
     * background), verifies the required permissions and offers to fix any
     * missing one. Runs once per activity start to avoid stacking dialogs.
     */
    private void verifyRequiredPermissionsOnce() {
        if (permissionsCheckedThisStart) {
            return;
        }
        permissionsCheckedThisStart = true;
        boolean accessibility = AccessibilityUtils.isServiceEnabled(this);
        boolean notifications = AccessibilityUtils.areNotificationsEnabled(this);
        boolean bluetooth = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
        if (accessibility && notifications && bluetooth) {
            return;
        }
        announce(getString(R.string.permissions_missing_title));
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.permissions_missing_title)
                .setMessage(R.string.permissions_missing_message)
                .setNegativeButton(R.string.not_now, null)
                .setPositiveButton(R.string.manage_permissions, (dialog, which) ->
                        startActivity(new Intent(this, PermissionsActivity.class)))
                .show();
    }

    private boolean requestInitialRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
                && !repository.getPreferences().getBoolean(
                        KEY_NOTIFICATION_PERMISSION_REQUESTED,
                        false
                )) {
            repository.getPreferences().edit()
                    .putBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, true)
                    .apply();
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return true;
        }
        return requestBluetoothPermissionIfNeeded();
    }

    private boolean requestBluetoothPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED
                || repository.getPreferences().getBoolean(
                        KEY_BLUETOOTH_PERMISSION_REQUESTED,
                        false
                )) {
            return false;
        }
        repository.getPreferences().edit()
                .putBoolean(KEY_BLUETOOTH_PERMISSION_REQUESTED, true)
                .apply();
        bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT);
        return true;
    }

    private void updateStatus() {
        if (repository == null || isFinishing() || isDestroyed()) {
            return;
        }
        boolean enabled = repository.isEnabled();
        boolean accessibility = AccessibilityUtils.isServiceEnabled(this);
        boolean perApp = repository.isPerAppEnabled() && accessibility;
        String foreground = perApp ? repository.getForegroundPackage() : "";
        setTextIfChanged(
                textStatus,
                getString(enabled ? R.string.eq_status_on : R.string.eq_status_off)
        );

        List<AudioRoute> routes = AudioRouteManager.listConnectedOutputs(this);
        StringBuilder outputs = new StringBuilder();
        if (routes.isEmpty()) {
            outputs.append(getString(R.string.output_no_active_outputs));
        }
        for (AudioRoute output : routes) {
            Preset assigned = repository.resolvePreset(
                    output,
                    foreground,
                    perApp
            );
            if (outputs.length() > 0) {
                outputs.append('\n');
            }
            outputs.append(getString(
                    R.string.output_preset_line_format,
                    output.displayName(this),
                    assigned == null
                            ? getString(R.string.output_no_preset_assigned)
                            : assigned.name
            ));
        }
        setTextIfChanged(textActiveOutputs, outputs.toString());
    }

    private void setTextIfChanged(TextView view, String text) {
        if (!TextUtils.equals(view.getText(), text)) {
            view.setText(text);
        }
    }
}
