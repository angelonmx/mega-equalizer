package com.angelonmx.megaequalizer;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.util.AccessibilityUtils;

/**
 * Shows one row per permission with its resolved state and opens the matching system screen
 * when the row is tapped.
 */
public class PermissionsActivity extends BaseActivity {

    private static final String KEY_NOTIFICATION_PERMISSION_REQUESTED =
            "notification_permission_requested";
    private static final String KEY_BLUETOOTH_PERMISSION_REQUESTED =
            "bluetooth_permission_requested";

    private ActivityResultLauncher<String> notificationPermissionLauncher;
    private ActivityResultLauncher<String> bluetoothPermissionLauncher;
    private TextView notificationRow;
    private TextView bluetoothRow;
    private TextView batteryRow;
    private TextView installerRow;
    private TextView accessibilityRow;
    private TextView audioRow;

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

        accessibilityRow.setOnClickListener(view ->
                AccessibilityUtils.openAccessibilitySettings(this));
        notificationRow.setOnClickListener(view -> {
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
        bluetoothRow.setOnClickListener(view -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED) {
                if (permissionRequestBlocked(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        KEY_BLUETOOTH_PERMISSION_REQUESTED
                )) {
                    openAppSettings();
                } else {
                    markPermissionRequested(KEY_BLUETOOTH_PERMISSION_REQUESTED);
                    bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT);
                }
            } else {
                startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            }
        });
        batteryRow.setOnClickListener(view ->
                AccessibilityUtils.openBatterySettings(this));
        installerRow.setOnClickListener(view ->
                AccessibilityUtils.openInstallPermissionSettings(this));
        audioRow.setOnClickListener(view -> openAppSettings());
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
        boolean audio = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.MODIFY_AUDIO_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED;

        setSummary(accessibilityRow, accessibility,
                R.string.permission_summary_accessibility_on,
                R.string.permission_summary_accessibility_off);
        setSummary(notificationRow, notifications,
                R.string.permission_summary_notifications_on,
                R.string.permission_summary_notifications_off);
        setSummary(bluetoothRow, bluetooth,
                R.string.permission_summary_bluetooth_on,
                R.string.permission_summary_bluetooth_off);
        setSummary(batteryRow, battery,
                R.string.permission_summary_battery_on,
                R.string.permission_summary_battery_off);
        setSummary(installerRow, installer,
                R.string.permission_summary_installer_on,
                R.string.permission_summary_installer_off);
        setSummary(audioRow, audio,
                R.string.permission_summary_audio_on,
                R.string.permission_summary_audio_off);

        bluetoothRow.setVisibility(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? TextView.VISIBLE : TextView.GONE);
    }

    private void setSummary(TextView row, boolean granted, int grantedText, int deniedText) {
        row.setText(granted ? grantedText : deniedText);
    }

    private void openAppSettings() {
        startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName())
        ));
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
}
