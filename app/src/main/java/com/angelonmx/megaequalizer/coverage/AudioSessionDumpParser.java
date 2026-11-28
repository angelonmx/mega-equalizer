package com.angelonmx.megaequalizer.coverage;

import android.content.pm.PackageManager;
import android.media.AudioDeviceInfo;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the playback section of {@code dumpsys audio}. ADB and root both
 * return the same text, so a single parser keeps both backends consistent.
 *
 * <p>The parser also extracts the output device for each session so the
 * equalizer can be applied per output (multi-output / separate app sound
 * support).</p>
 */
public final class AudioSessionDumpParser {

    private static final Pattern PID_PATTERN = Pattern.compile("u/pid:(\\d+)/(\\d+)");
    private static final Pattern SESSION_PATTERN = Pattern.compile("sessionId:(\\d+)");
    private static final Pattern STATE_PATTERN = Pattern.compile("state:([a-z]+)");
    private static final Pattern USAGE_PATTERN = Pattern.compile("usage=(USAGE_[A-Z0-9_]+)");
    private static final Pattern CONTENT_PATTERN = Pattern.compile("content=(CONTENT_TYPE_[A-Z0-9_]+)");
    /** Matches numeric device type, e.g. {@code deviceType: 0} or {@code type: 0}. */
    private static final Pattern DEVICE_TYPE_NUM_PATTERN = Pattern.compile("(?:deviceType|type)\\s*:\\s*(\\d+)");
    /** Matches named device type, e.g. {@code TYPE_BUILTIN_SPEAKER}. */
    private static final Pattern DEVICE_TYPE_NAME_PATTERN = Pattern.compile("TYPE_(BUILTIN_SPEAKER|BUILTIN_EARPIECE|WIRED_HEADSET|WIRED_HEADPHONES|BLUETOOTH_A2DP|BLUETOOTH_SCO|USB_DEVICE|USB_HEADSET|AUX_LINE|LINE_ANALOG|LINE_DIGITAL|HDMI|SPEAKER)");
    /** Matches a Bluetooth MAC address. */
    private static final Pattern BLUETOOTH_ADDR_PATTERN = Pattern.compile(
            "([0-9A-Fa-f]{2}[:.-]){5}[0-9A-Fa-f]{2}"
    );

    private AudioSessionDumpParser() {
    }

    /**
     * @param dump     output of {@code dumpsys audio}
     * @param manager  package manager used to turn UIDs into package names
     * @param ownUid   sessions owned by this app are ignored
     */
    @NonNull
    public static List<AudioSessionInfo> parse(
            String dump,
            PackageManager manager,
            int ownUid
    ) {
        List<AudioSessionInfo> result = new ArrayList<>();
        if (dump == null || dump.isEmpty()) {
            return result;
        }

        Map<Integer, AudioSessionInfo> bySession = new LinkedHashMap<>();
        String[] records = dump.split("AudioPlaybackConfiguration");
        for (int i = 1; i < records.length; i++) {
            String record = records[i];
            Matcher sessionMatcher = SESSION_PATTERN.matcher(record);
            Matcher pidMatcher = PID_PATTERN.matcher(record);
            Matcher stateMatcher = STATE_PATTERN.matcher(record);
            if (!sessionMatcher.find() || !pidMatcher.find() || !stateMatcher.find()) {
                continue;
            }
            int sessionId;
            int uid;
            try {
                sessionId = Integer.parseInt(sessionMatcher.group(1));
                uid = Integer.parseInt(pidMatcher.group(1));
            } catch (NumberFormatException ignored) {
                continue;
            }
            if (sessionId <= 0 || uid == ownUid) {
                continue;
            }
            String state = stateMatcher.group(1);
            if (!"started".equals(state) && !"paused".equals(state)) {
                continue;
            }
            String usage = match(USAGE_PATTERN, record, "USAGE_UNKNOWN");
            String contentType = match(CONTENT_PATTERN, record, "CONTENT_TYPE_UNKNOWN");
            int pid;
            try {
                pid = Integer.parseInt(pidMatcher.group(2));
            } catch (NumberFormatException ignored) {
                pid = 0;
            }

            // Detect output device type
            int deviceType = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
            Matcher typeNameMatcher = DEVICE_TYPE_NAME_PATTERN.matcher(record);
            if (typeNameMatcher.find()) {
                deviceType = typeNameToDeviceType(typeNameMatcher.group(1));
            } else {
                Matcher typeNumMatcher = DEVICE_TYPE_NUM_PATTERN.matcher(record);
                if (typeNumMatcher.find()) {
                    try {
                        deviceType = Integer.parseInt(typeNumMatcher.group(1));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            // Build a stable device key
            String deviceKey = buildDeviceKey(deviceType, record);

            AudioSessionInfo info = new AudioSessionInfo(
                    sessionId,
                    uid,
                    pid,
                    state,
                    usage,
                    contentType,
                    resolvePackage(manager, uid),
                    deviceType,
                    deviceKey
            );
            AudioSessionInfo previous = bySession.get(sessionId);
            if (previous == null || (!previous.isActive() && info.isActive())) {
                bySession.put(sessionId, info);
            }
        }
        result.addAll(bySession.values());
        return result;
    }

    private static int typeNameToDeviceType(String name) {
        switch (name) {
            case "BUILTIN_SPEAKER":
            case "SPEAKER":
                return AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
            case "BUILTIN_EARPIECE":
                return AudioDeviceInfo.TYPE_BUILTIN_EARPIECE;
            case "WIRED_HEADSET":
                return AudioDeviceInfo.TYPE_WIRED_HEADSET;
            case "WIRED_HEADPHONES":
                return AudioDeviceInfo.TYPE_WIRED_HEADPHONES;
            case "BLUETOOTH_A2DP":
                return AudioDeviceInfo.TYPE_BLUETOOTH_A2DP;
            case "BLUETOOTH_SCO":
                return AudioDeviceInfo.TYPE_BLUETOOTH_SCO;
            case "USB_DEVICE":
                return AudioDeviceInfo.TYPE_USB_DEVICE;
            case "USB_HEADSET":
                return AudioDeviceInfo.TYPE_USB_HEADSET;
            case "AUX_LINE":
                return AudioDeviceInfo.TYPE_AUX_LINE;
            case "LINE_ANALOG":
                return AudioDeviceInfo.TYPE_LINE_ANALOG;
            case "LINE_DIGITAL":
                return AudioDeviceInfo.TYPE_LINE_DIGITAL;
            case "HDMI":
                return AudioDeviceInfo.TYPE_HDMI;
            default:
                return AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
        }
    }

    private static String buildDeviceKey(int deviceType, String record) {
        // Bluetooth devices get an address-based key
        Matcher addrMatcher = BLUETOOTH_ADDR_PATTERN.matcher(record);
        if (addrMatcher.find() && isBluetoothType(deviceType)) {
            return "bt:" + addrMatcher.group().toUpperCase();
        }
        // Other devices get a type-based key
        return "type:" + deviceTypeToCategoryKey(deviceType);
    }

    private static boolean isBluetoothType(int deviceType) {
        return deviceType == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                || deviceType == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                || deviceType == AudioDeviceInfo.TYPE_BLE_HEADSET
                || deviceType == AudioDeviceInfo.TYPE_BLE_SPEAKER
                || deviceType == AudioDeviceInfo.TYPE_BLE_BROADCAST
                || deviceType == AudioDeviceInfo.TYPE_HEARING_AID;
    }

    private static String deviceTypeToCategoryKey(int deviceType) {
        switch (deviceType) {
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER:
            case AudioDeviceInfo.TYPE_BUILTIN_EARPIECE:
                return "speaker";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET:
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                return "wired";
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_HEADSET:
            case AudioDeviceInfo.TYPE_USB_ACCESSORY:
                return "usb";
            case AudioDeviceInfo.TYPE_AUX_LINE:
            case AudioDeviceInfo.TYPE_LINE_ANALOG:
            case AudioDeviceInfo.TYPE_LINE_DIGITAL:
                return "aux";
            case AudioDeviceInfo.TYPE_HDMI:
            case AudioDeviceInfo.TYPE_HDMI_ARC:
            case AudioDeviceInfo.TYPE_HDMI_EARC:
                return "hdmi";
            default:
                return "other";
        }
    }

    private static String match(Pattern pattern, String text, String fallback) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : fallback;
    }

    @NonNull
    private static String resolvePackage(PackageManager manager, int uid) {
        if (manager == null) {
            return "";
        }
        try {
            String name = manager.getNameForUid(uid);
            if (name != null && !name.isEmpty()) {
                return name;
            }
        } catch (RuntimeException ignored) {
        }
        try {
            String[] packages = manager.getPackagesForUid(uid);
            if (packages != null && packages.length > 0) {
                return packages[0] == null ? "" : packages[0];
            }
        } catch (RuntimeException ignored) {
        }
        return "";
    }
}
