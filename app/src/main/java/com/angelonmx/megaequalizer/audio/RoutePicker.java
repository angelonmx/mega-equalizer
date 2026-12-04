package com.angelonmx.megaequalizer.audio;

import android.media.AudioDeviceInfo;

import com.angelonmx.megaequalizer.data.AudioRoute;
import com.angelonmx.megaequalizer.data.DeviceCategory;

import java.util.List;

/** Pure route selection: the output in use decides; no preset is consulted. */
final class RoutePicker {

    private RoutePicker() {
    }

    static AudioRoute pickPrimary(List<AudioRoute> routes) {
        AudioRoute best = null;
        int bestScore = Integer.MAX_VALUE;
        if (routes != null) {
            for (AudioRoute route : routes) {
                int score = priorityScore(route);
                if (score < bestScore) {
                    bestScore = score;
                    best = route;
                }
            }
        }
        return best == null ? AudioRoute.fallbackSpeaker() : best;
    }

    static int priorityScore(AudioRoute route) {
        return DeviceCategory.priority(route.type) * 100 + typeScore(route.type);
    }

    static int typeScore(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_WIRED_HEADSET:
            case AudioDeviceInfo.TYPE_USB_HEADSET:
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER:
                return 0;
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_BLE_HEADSET:
                return 1;
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
            case AudioDeviceInfo.TYPE_BLE_SPEAKER:
            case AudioDeviceInfo.TYPE_BUILTIN_EARPIECE:
                return 2;
            default:
                return 3;
        }
    }
}
