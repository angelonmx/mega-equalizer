package com.angelonmx.megaequalizer;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.util.AccessibilityUtils;
/** Shows permission states and provides the appropriate system actions. */
public class PermissionsActivity extends BaseActivity {

    private static final String KEY_NOTIFICATION_PERMISSION_REQUESTED =
            "notification_permission_requested";
    private static final String KEY_BLUETOOTH_PERMISSION_REQUESTED =
            "bluetooth_permission_requested";

    private ActivityResultLauncher<String> notificationPermissionLauncher;
    private ActivityResultLauncher<String> bluetoothPermissionLauncher;
    private View notificationRow;
    private View bluetoothRow;
    private View batteryRow;
    private View installerRow;
    private View accessibilityRow;
    private View audioRow;
    private View shizukuRow;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permissions);
        setupBackToolbar();

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> refresh()
        );
        bluetoothPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> refresh()
        );
        accessibilityRow = findViewById(R.id.permissionAccessibility);
        notificationRow = findViewById(R.id.permissionNotifications);
        bluetoothRow = findViewById(R.id.permissionBluetooth);
        batteryRow = findViewById(R.id.permissionBattery);
        installerRow = findViewById(R.id.permissionInstaller);
        audioRow = findViewById(R.id.permissionAudio);
        shizukuRow = findViewById(R.id.permissionShizuku);
        setDescription(accessibilityRow, R.string.permission_accessibility);
        setDescription(notificationRow, R.string.permission_notifications);
        setDescription(bluetoothRow, R.string.permission_bluetooth);
        setDescription(batteryRow, R.string.permission_battery);
        setDescription(installerRow, R.string.permission_install);
        setDescription(audioRow, R.string.permission_audio_settings);
        setDescription(shizukuRow, R.string.permission_shizuku);

        action(accessibilityRow).setOnClickListener(view ->
                AccessibilityUtils.openAccessibilitySettings(this));
        action(notificationRow).setOnClickListener(view -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED) {
                if (permissionRequestBlocked(
                        Manifest.permission.POST_NOTIFICATIONS,
                        KEY_NOTIFICATION_PERMISSION_REQUESTED
                )) {
                    AccessibilityUtils.openNotificationSettings(this);
                } else {
                    markPermissionRequested(KEY_NOTIFICATION_PERMISSION_REQUESTED);
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
            } else {
                AccessibilityUtils.openNotificationSettings(this);
            }
        });
        action(bluetoothRow).setOnClickListener(view -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED) {
                if (permissionRequestBlocked(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        KEY_BLUETOOTH_PERMISSION_REQUESTED
                )) {
                    startActivity(new Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + getPackageName())
                    ));
                } else {
                    markPermissionRequested(KEY_BLUETOOTH_PERMISSION_REQUESTED);
                    bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT);
                }
            } else {
                startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));
            }
        });
        action(batteryRow).setOnClickListener(view ->
                AccessibilityUtils.openBatterySettings(this));
        action(installerRow).setOnClickListener(view ->
                AccessibilityUtils.openInstallPermissionSettings(this));
        action(shizukuRow).setOnClickListener(view ->
                startActivity(new Intent(this, TotalCoverageActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** true cuando todo lo que la app puede comprobar está concedido. */
    public static boolean allPermissionsGranted(Context context) {
        boolean accessibility = AccessibilityUtils.isServiceEnabled(context);
        boolean notifications = AccessibilityUtils.areNotificationsEnabled(context);
        boolean bluetooth = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
        boolean battery = AccessibilityUtils.isIgnoringBatteryOptimizations(context);
        boolean installer = AccessibilityUtils.canRequestPackageInstalls(context);
        return accessibility && notifications && bluetooth && battery && installer;
    }

    private void refresh() {
        boolean accessibility = AccessibilityUtils.isServiceEnabled(this);
        boolean notifications = AccessibilityUtils.areNotificationsEnabled(this);
        boolean bluetooth = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
        boolean battery = AccessibilityUtils.isIgnoringBatteryOptimizations(this);
        boolean installer = AccessibilityUtils.canRequestPackageInstalls(this);
        setStatus(accessibilityRow, accessibility);
        setStatus(notificationRow, notifications);
        setStatus(bluetoothRow, bluetooth);
        setStatus(batteryRow, battery);
        setStatus(installerRow, installer);
        setStatus(audioRow, ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.MODIFY_AUDIO_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED);
        setStatus(shizukuRow, R.string.permission_optional);
        bluetoothRow.setVisibility(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? View.VISIBLE : View.GONE);
        boolean notificationBlocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !notifications
                && permissionRequestBlocked(
                        Manifest.permission.POST_NOTIFICATIONS,
                        KEY_NOTIFICATION_PERMISSION_REQUESTED
                );
        action(notificationRow).setText(notifications || notificationBlocked
                ? R.string.open_notification_settings
                : R.string.allow_notifications);
        boolean bluetoothBlocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !bluetooth
                && permissionRequestBlocked(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        KEY_BLUETOOTH_PERMISSION_REQUESTED
                );
        action(bluetoothRow).setText(bluetooth
                ? R.string.open_bluetooth_settings
                : bluetoothBlocked
                        ? R.string.open_app_settings
                        : R.string.grant_bluetooth_permission);
        action(batteryRow).setText(R.string.open_battery_settings);
        action(installerRow).setText(R.string.open_install_permission_settings);
        action(accessibilityRow).setText(R.string.open_accessibility_settings);
        action(audioRow).setVisibility(View.GONE);
        action(shizukuRow).setText(R.string.manage_shizuku);
    }

    private void setDescription(View row, int description) {
        ((TextView) row.findViewById(R.id.textPermissionDescription)).setText(description);
    }

    private void setStatus(View row, boolean granted) {
        setStatus(row, granted
                ? R.string.permission_granted_status : R.string.permission_denied_status);
    }

    private void setStatus(View row, int statusText) {
        ((TextView) row.findViewById(R.id.textPermissionStatus)).setText(statusText);
    }

    private boolean permissionRequestBlocked(String permission, String preferenceKey) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && PresetRepository.get(this).getPreferences().getBoolean(preferenceKey, false)
                && !shouldShowRequestPermissionRationale(permission);
    }

    private void markPermissionRequested(String preferenceKey) {
        PresetRepository.get(this).getPreferences().edit()
                .putBoolean(preferenceKey, true)
                .apply();
    }

    private com.google.android.material.button.MaterialButton action(View row) {
        return row.findViewById(R.id.buttonPermissionAction);
    }
}
