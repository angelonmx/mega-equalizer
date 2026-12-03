package com.angelonmx.megaequalizer.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatSeekBar;

import com.angelonmx.megaequalizer.R;
import com.angelonmx.megaequalizer.data.Preset;

/**
 * SeekBar with decibel semantics and explicit accessibility actions. Screen
 * readers hear the actual gain instead of an internal slider position. The
 * control moves in 0.5 dB steps inside the configured gain range.
 */
public class GainSeekBar extends AppCompatSeekBar {

    public interface OnGainChangedListener {
        void onGainChanged(float gain, boolean fromUser);
    }

    private static final int ACTION_GAIN_UP = 0x01020001;
    private static final int ACTION_GAIN_DOWN = 0x01020002;

    private static final float STEP_DB = Preset.GAIN_STEP;

    private float minDb = -Preset.getGainLimit();
    private float maxDb = Preset.getGainLimit();
    private String label = "";
    private boolean internalChange;
    @Nullable
    private OnGainChangedListener gainListener;

    public GainSeekBar(Context context) {
        super(context);
        initialize();
    }

    public GainSeekBar(Context context, android.util.AttributeSet attrs) {
        super(context, attrs);
        initialize();
    }

    public GainSeekBar(Context context, android.util.AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initialize();
    }

    private void initialize() {
        setMax(Math.round((maxDb - minDb) / STEP_DB));
        setProgress(progressForGain(0f));
        setSplitTrack(false);
        super.setOnSeekBarChangeListener(new OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateAccessibilityDescription();
                if (!internalChange && gainListener != null) {
                    gainListener.onGainChanged(getGain(), fromUser);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        updateAccessibilityDescription();
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
        updateAccessibilityDescription();
    }

    public void setOnGainChangedListener(@Nullable OnGainChangedListener listener) {
        gainListener = listener;
    }

    public float getGain() {
        float raw = minDb + getProgress() * STEP_DB;
        return Preset.snapGain(Math.max(minDb, Math.min(maxDb, raw)));
    }

    /** Changes the editable ±dB range; the current value clamps into it. */
    public void setRangeDb(float newMaxDb) {
        float safe = Math.max(1f, Math.min(Preset.MAX_GAIN, Math.abs(newMaxDb)));
        minDb = -safe;
        maxDb = safe;
        setMax(Math.round((maxDb - minDb) / STEP_DB));
        if (getGain() > maxDb || getGain() < minDb) {
            setGain(getGain(), true);
        } else {
            updateAccessibilityDescription();
        }
    }

    public void setGain(float gain) {
        setGain(gain, true);
    }

    public void setGain(float gain, boolean notify) {
        float clamped = Preset.clamp(gain);
        internalChange = true;
        setProgress(progressForGain(clamped));
        internalChange = false;
        updateAccessibilityDescription();
        if (notify && gainListener != null) {
            gainListener.onGainChanged(getGain(), false);
        }
    }

    public void changeGainBy(float deltaDb) {
        float next = getGain() + deltaDb;
        if (next > maxDb) {
            next = maxDb;
        }
        if (next < minDb) {
            next = minDb;
        }
        setGain(next, true);
        announceForAccessibility(getAccessibilityDescription());
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(@NonNull AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT,
                minDb,
                maxDb,
                getGain()
        ));
        info.setContentDescription(getAccessibilityDescription());
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                ACTION_GAIN_UP,
                getContext().getString(R.string.gain_action_up)
        ));
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                ACTION_GAIN_DOWN,
                getContext().getString(R.string.gain_action_down)
        ));
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        if (action == ACTION_GAIN_UP || action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) {
            changeGainBy(STEP_DB);
            return true;
        }
        if (action == ACTION_GAIN_DOWN || action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            changeGainBy(-STEP_DB);
            return true;
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N
                && action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId()
                && arguments != null) {
            float value = arguments.getFloat(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,
                    getGain()
            );
            setGain(value);
            return true;
        }
        return super.performAccessibilityAction(action, arguments);
    }

    private int progressForGain(float gain) {
        return Math.round((gain - minDb) / STEP_DB);
    }

    private void updateAccessibilityDescription() {
        setContentDescription(getAccessibilityDescription());
    }

    private String getAccessibilityDescription() {
        String gainText = GainText.accessible(getContext(), getGain());
        String fullLabel = getContext().getString(R.string.gain_slider_description_format, label);
        return getContext().getString(R.string.gain_slider_full_description, fullLabel, gainText);
    }
}
