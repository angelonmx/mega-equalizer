package com.angelonmx.megaequalizer.audio;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.content.ContextCompat;
import androidx.annotation.RequiresApi;

import com.angelonmx.megaequalizer.R;
import com.angelonmx.megaequalizer.data.AudioRoute;
import com.angelonmx.megaequalizer.data.DeviceCategory;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Detects connected outputs and exposes Bluetooth devices for assignments. */
public final class AudioRouteManager {

    private AudioRouteManager() {
    }

    public static boolean hasBluetoothPermission(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * The output that is actually playing media now. Uses the routing Android
     * reports for media audio (API 33+) and falls back to the priority order
     * among connected outputs. It never prefers an output because it has a
     * preset: the output in use decides, and no preset there means no EQ.
     */
    public static AudioRoute getPreferredConnectedRoute(Context context) {
        return pickPrimary(listActiveOutputs(context));
    }

    /** Picks the highest priority route (lowest score); speaker if the list is empty. */
    public static AudioRoute pickPrimary(List<AudioRoute> routes) {
        return RoutePicker.pickPrimary(routes);
    }

    /**
     * Outputs that media audio is routed to right now. On API 33+ this asks
     * AudioManager for the devices that match media attributes; if that is
     * unavailable or empty, every connected output is returned instead.
     */
    public static List<AudioRoute> listActiveOutputs(Context context) {
        // A connected Bluetooth output always wins, even when Android also
        // routes media to the phone speaker (Samsung independent app sound).
        List<AudioRoute> bluetooth = new ArrayList<>();
        for (AudioRoute route : listConnectedOutputs(context)) {
            if (route.category == DeviceCategory.BLUETOOTH
                    && route.type != AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                bluetooth.add(route);
            }
        }
        if (!bluetooth.isEmpty()) {
            return bluetooth;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (audioManager != null) {
                List<AudioRoute> active = Api33ActiveRoutes.query(context, audioManager);
                if (!active.isEmpty()) {
                    return active;
                }
            }
        }
        return listConnectedOutputs(context);
    }

    /**
     * Deterministic priority score for a route; lower wins. Shared by every
     * code path that picks a primary output so the choice never depends on
     * the order in which Android happens to list the connected devices.
     */
    public static int priorityScore(AudioRoute route) {
        return RoutePicker.priorityScore(route);
    }

    public static List<AudioRoute> listConnectedOutputs(Context context) {
        List<AudioRoute> result = new ArrayList<>();
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Api23OutputRoutes.append(context, audioManager, result);
            } else {
                appendLegacyOutputRoutes(context, audioManager, result);
            }
        }
        if (result.isEmpty()) {
            result.add(AudioRoute.fallbackSpeaker());
        }
        return result;
    }

    /**
     * Returns connected and bonded Bluetooth devices. Connected devices are
     * listed first. Needs BLUETOOTH_CONNECT to read bonded devices on Android
     * 12 and newer; connected outputs can still be read without it.
     */
    public static List<AudioRoute> listBluetoothDevices(Context context) {
        Map<String, AudioRoute> byKey = new LinkedHashMap<>();
        for (AudioRoute route : listConnectedOutputs(context)) {
            if (route.category == DeviceCategory.BLUETOOTH) {
                byKey.put(route.targetKey(), route);
            }
        }

        if (hasBluetoothPermission(context)) {
            try {
                BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
                if (adapter != null) {
                    if (adapter.isEnabled()) {
                        Set<String> knownAddresses = new HashSet<>();
                        for (AudioRoute route : byKey.values()) {
                            if (route.address != null) {
                                knownAddresses.add(route.address.toUpperCase(Locale.ROOT));
                            }
                        }
                        for (BluetoothDevice device : adapter.getBondedDevices()) {
                            String address = device.getAddress();
                            if (address == null || knownAddresses.contains(address.toUpperCase(Locale.ROOT))) {
                                continue;
                            }
                            String name;
                            try {
                                name = device.getName();
                            } catch (SecurityException error) {
                                name = null;
                            }
                            if (TextUtils.isEmpty(name)) {
                                name = context.getString(R.string.device_bluetooth);
                            }
                            AudioRoute route = new AudioRoute(
                                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                                    DeviceCategory.BLUETOOTH,
                                    name,
                                    address,
                                    false
                            );
                            byKey.put(route.targetKey(), route);
                        }
                    }
                }
            } catch (SecurityException ignored) {
                // Permission can be revoked between the check and the call.
            } catch (RuntimeException ignored) {
                // Bluetooth may be unavailable on this device.
            }
        }

        List<AudioRoute> result = new ArrayList<>(byKey.values());
        Collator collator = Collator.getInstance(Locale.getDefault());
        Collections.sort(result, (left, right) -> {
            if (left.connected != right.connected) {
                return left.connected ? -1 : 1;
            }
            return collator.compare(left.name, right.name);
        });
        return result;
    }

    public static String describeBluetoothRoute(Context context, AudioRoute route, boolean connected) {
        return context.getString(
                connected ? R.string.bluetooth_connected_format : R.string.bluetooth_bonded_format,
                route.name
        );
    }

    /**
     * Returns every output that can receive an individual preset: connected
     * outputs, bonded Bluetooth devices and devices remembered from previous
     * assignments. Connected devices come first.
     */
    public static List<AudioRoute> listAssignableDevices(Context context) {
        Map<String, AudioRoute> byKey = new LinkedHashMap<>();
        for (AudioRoute route : listConnectedOutputs(context)) {
            String key = route.targetKey();
            if (AudioRoute.isSpecificTarget(key)) {
                byKey.put(key, route);
            }
        }
        for (AudioRoute route : listBluetoothDevices(context)) {
            String key = route.targetKey();
            if (AudioRoute.isSpecificTarget(key)) {
                byKey.put(key, route);
            }
        }
        for (AudioRoute route : com.angelonmx.megaequalizer.data.PresetRepository
                .get(context).getRememberedRoutes()) {
            String key = route.targetKey();
            if (AudioRoute.isSpecificTarget(key)) {
                if (!byKey.containsKey(key)) {
                    byKey.put(key, route);
                }
            }
        }
        List<AudioRoute> result = new ArrayList<>(byKey.values());
        Collator collator = Collator.getInstance(Locale.getDefault());
        Collections.sort(result, (left, right) -> {
            if (left.connected != right.connected) {
                return left.connected ? -1 : 1;
            }
            return collator.compare(left.name, right.name);
        });
        return result;
    }

    public static String describeAssignableRoute(Context context, AudioRoute route) {
        String type = route.typeLabel(context);
        int format = route.connected
                ? R.string.device_connected_detail_format
                : R.string.device_remembered_detail_format;
        return context.getString(format, route.name, type);
    }

    private static void appendLegacyOutputRoutes(
            Context context,
            AudioManager audioManager,
            List<AudioRoute> routes
    ) {
        boolean wired = false;
        boolean bluetooth = false;
        try {
            wired = audioManager.isWiredHeadsetOn();
        } catch (RuntimeException ignored) {
        }
        if (hasBluetoothPermission(context)) {
            try {
                bluetooth = audioManager.isBluetoothA2dpOn();
            } catch (RuntimeException ignored) {
            }
        }
        if (wired) {
            routes.add(new AudioRoute(
                    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    DeviceCategory.WIRED,
                    context.getString(R.string.output_type_wired_headset),
                    null,
                    true
            ));
        }
        if (bluetooth) {
            routes.add(new AudioRoute(
                    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    DeviceCategory.BLUETOOTH,
                    context.getString(R.string.device_bluetooth),
                    null,
                    true
            ));
        }
        appendLegacyUsbRoutes(context, routes);
        boolean hdmi = appendLegacyHdmiRoute(context, routes);
        try {
            if (!wired && !bluetooth && !hdmi || audioManager.isSpeakerphoneOn()) {
                routes.add(AudioRoute.fallbackSpeaker());
            }
        } catch (RuntimeException ignored) {
            if (!wired && !bluetooth && !hdmi) {
                routes.add(AudioRoute.fallbackSpeaker());
            }
        }
    }

    private static void appendLegacyUsbRoutes(Context context, List<AudioRoute> routes) {
        UsbManager usbManager = (UsbManager) context.getSystemService(Context.USB_SERVICE);
        if (usbManager == null) {
            return;
        }
        try {
            for (UsbDevice device : usbManager.getDeviceList().values()) {
                boolean audioInterface = false;
                for (int i = 0; i < device.getInterfaceCount(); i++) {
                    UsbInterface usbInterface = device.getInterface(i);
                    if (usbInterface.getInterfaceClass() == UsbConstants.USB_CLASS_AUDIO) {
                        for (int endpointIndex = 0;
                             endpointIndex < usbInterface.getEndpointCount();
                             endpointIndex++) {
                            UsbEndpoint endpoint = usbInterface.getEndpoint(endpointIndex);
                            if (endpoint.getDirection() == UsbConstants.USB_DIR_OUT) {
                                audioInterface = true;
                                break;
                            }
                        }
                        if (audioInterface) {
                            break;
                        }
                    }
                }
                if (audioInterface) {
                    routes.add(new AudioRoute(
                            AudioDeviceInfo.TYPE_USB_DEVICE,
                            DeviceCategory.USB,
                            device.getProductName() == null
                                    ? context.getString(R.string.device_usb)
                                    : device.getProductName().toString(),
                            device.getDeviceName(),
                            true
                    ));
                }
            }
        } catch (RuntimeException ignored) {
            // USB enumeration is best effort on legacy Android releases.
        }
    }

    private static boolean appendLegacyHdmiRoute(Context context, List<AudioRoute> routes) {
        try {
            Intent stickyIntent = context.registerReceiver(
                    null,
                    new IntentFilter(AudioManager.ACTION_HDMI_AUDIO_PLUG)
            );
            if (stickyIntent == null
                    || stickyIntent.getIntExtra(AudioManager.EXTRA_AUDIO_PLUG_STATE, 0) == 0) {
                return false;
            }
            routes.add(new AudioRoute(
                    AudioDeviceInfo.TYPE_HDMI,
                    DeviceCategory.HDMI,
                    context.getString(R.string.device_hdmi),
                    null,
                    true
            ));
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private static String bluetoothName(String address) {
        if (TextUtils.isEmpty(address)) {
            return "";
        }
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter != null) {
                BluetoothDevice device = adapter.getRemoteDevice(address);
                String name = device.getName();
                return name == null ? "" : name;
            }
        } catch (SecurityException ignored) {
            // Reading the name requires BLUETOOTH_CONNECT on Android 12+.
        } catch (RuntimeException ignored) {
            // Invalid or unavailable address.
        }
        return "";
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private static final class Api23OutputRoutes {

        static void append(Context context, AudioManager audioManager, List<AudioRoute> routes) {
            try {
                for (android.media.AudioDeviceInfo device
                        : audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                    if (device == null) {
                        continue;
                    }
                    AudioRoute route = routeFrom(context, device, true);
                    if (route != null) {
                        routes.add(route);
                    }
                }
            } catch (RuntimeException error) {
                // Some vendor implementations throw when querying audio devices.
            }
        }

        static AudioRoute routeFrom(Context context, android.media.AudioDeviceInfo device,
                                    boolean requireBluetoothPermission) {
            DeviceCategory category = DeviceCategory.fromAudioDeviceType(device.getType());
            if (AudioRoute.isVirtualOutputType(device.getType())
                    || requireBluetoothPermission && category == DeviceCategory.BLUETOOTH
                    && !hasBluetoothPermission(context)) {
                return null;
            }
            String name = readProductName(device);
            String address = readAddress(device);
            if (category == DeviceCategory.BLUETOOTH && TextUtils.isEmpty(name)) {
                name = bluetoothName(address);
            }
            if (TextUtils.isEmpty(name)) {
                name = context.getString(category.labelRes);
            }
            return new AudioRoute(device.getType(), category, name, address, true);
        }

        private static String readProductName(android.media.AudioDeviceInfo device) {
            try {
                CharSequence productName = device.getProductName();
                return productName == null ? "" : productName.toString().trim();
            } catch (RuntimeException error) {
                return "";
            }
        }

        private static String readAddress(android.media.AudioDeviceInfo device) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                return null;
            }
            try {
                return device.getAddress();
            } catch (RuntimeException error) {
                return null;
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private static final class Api33ActiveRoutes {

        static List<AudioRoute> query(Context context, AudioManager audioManager) {
            List<AudioRoute> routes = new ArrayList<>();
            try {
                android.media.AudioAttributes attributes = new android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build();
                for (android.media.AudioDeviceInfo device
                        : audioManager.getAudioDevicesForAttributes(attributes)) {
                    if (device == null || !device.isSink()) {
                        continue;
                    }
                    AudioRoute route = Api23OutputRoutes.routeFrom(context, device, false);
                    if (route != null) {
                        routes.add(route);
                    }
                }
            } catch (RuntimeException error) {
                // Some vendor implementations throw; the caller falls back.
            }
            return routes;
        }
    }
}
