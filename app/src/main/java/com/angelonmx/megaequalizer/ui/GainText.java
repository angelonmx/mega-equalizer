package com.angelonmx.megaequalizer.ui;

import android.content.Context;

import com.angelonmx.megaequalizer.R;
import com.angelonmx.megaequalizer.data.Preset;

import java.text.NumberFormat;
import java.util.Locale;

/** Shared formatting for gain values with one decimal and the configured dB step. */
public final class GainText {

    private GainText() {
    }

    /** Returns a localized unsigned number such as "1,5" or "12". */
    public static String number(float gain) {
        float value = Math.abs(gain);
        if (!Float.isFinite(value)) {
            value = 0f;
        }
        float snapped = Math.abs(Preset.snapGain(value));
        NumberFormat format = NumberFormat.getNumberInstance(Locale.getDefault());
        format.setGroupingUsed(false);
        format.setMaximumFractionDigits(1);
        format.setMinimumFractionDigits(snapped == Math.rint(snapped) ? 0 : 1);
        return format.format(snapped);
    }

    /** Returns a signed value such as "+1,5 dB", "0 dB" or "−2 dB". */
    public static String signed(Context context, float gain) {
        float snapped = Preset.snapGain(gain);
        if (Math.abs(snapped) < 0.001f) {
            return context.getString(R.string.gain_value_zero);
        }
        if (snapped > 0) {
            return context.getString(R.string.gain_value_positive, number(snapped));
        }
        return context.getString(R.string.gain_value_negative, number(snapped));
    }

    /** Returns a screen-reader friendly value such as "más 1,5 decibelios". */
    public static String accessible(Context context, float gain) {
        float snapped = Preset.snapGain(gain);
        if (Math.abs(snapped) < 0.001f) {
            return context.getString(R.string.gain_accessible_zero);
        }
        if (snapped > 0) {
            return context.getString(R.string.gain_accessible_positive, number(snapped));
        }
        return context.getString(R.string.gain_accessible_negative, number(snapped));
    }
}
