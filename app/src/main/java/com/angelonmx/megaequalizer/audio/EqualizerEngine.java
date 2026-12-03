package com.angelonmx.megaequalizer.audio;

import android.content.Context;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.BassBoost;
import android.media.audiofx.DynamicsProcessing;
import android.media.audiofx.Equalizer;
import android.media.audiofx.PresetReverb;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.RequiresApi;

import com.angelonmx.megaequalizer.data.AudioRoute;
import com.angelonmx.megaequalizer.data.DeviceCategory;
import com.angelonmx.megaequalizer.data.Preset;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the Android audio effects. It first tries the modern 20-band
 * DynamicsProcessing effect on the global output mix, then falls back to the
 * device's built-in Equalizer. If the device does not allow global effects at
 * all, effects can still be attached to individual audio sessions opened by
 * compatible media players.
 *
 * <p>Global effects use session 0. Android applies them to the complete output
 * mix, so media, notifications, accessibility speech (TalkBack) and every other
 * stream share the same equalization when the device supports global effects.
 * The accessibility service does not capture audio; it only keeps this engine
 * alive and detects the foreground app for optional per-app profiles.</p>
 */
public final class EqualizerEngine {

    private static final String TAG = "EqualizerEngine";
    private static final int PRIORITY = 100;

    private final Context context;
    private final Map<Integer, SessionEffect> sessions = new ConcurrentHashMap<>();

    private DynamicsProcessing globalDynamics;
    private int dynamicsBandCount;
    private Equalizer globalEqualizer;
    private int equalizerBandCount;
    private BassBoost globalBassBoost;
    private PresetReverb globalReverb;
    private DeviceCategory globalCategory;
    private DeviceCategory failedCategory;
    private String engineLabel = "";
    private String lastError = "";
    private Preset currentPreset;
    private AudioRoute currentRoute;
    private volatile Runnable needsReapplyListener;
    private volatile boolean controlLost;
    private volatile boolean globalAllowed = true;
    private long lastGlobalAttemptAt;

    public EqualizerEngine(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Called when Android loses control of the global effect. */
    public void setOnNeedsReapplyListener(Runnable listener) {
        needsReapplyListener = listener;
    }

    public synchronized void applyPreset(Preset preset, AudioRoute route) {
        currentPreset = normalizePreset(preset);
        currentRoute = route;
        preset = currentPreset;
        if (preset == null) {
            disableGlobal();
            releaseAllSessions();
            engineLabel = "";
            lastError = "";
            return;
        }

        if (!globalAllowed) {
            // Session-only coverage: the user explicitly asked for per-session
            // effects even if the global mix is available on this device.
            releaseGlobal();
            engineLabel = context.getString(com.angelonmx.megaequalizer.R.string.engine_session_only);
            lastError = "";
            return;
        }

        DeviceCategory category = route == null ? DeviceCategory.OTHER : route.category;
        boolean globalExists = globalDynamics != null || globalEqualizer != null;
        if (globalExists && (globalCategory != category
                || (globalDynamics != null && dynamicsBandCount != preset.gains.length))) {
            releaseGlobal();
            globalExists = false;
        }

        if (!globalExists) {
            if (failedCategory == category) {
                engineLabel = context.getString(com.angelonmx.megaequalizer.R.string.engine_session_only);
                lastError = context.getString(com.angelonmx.megaequalizer.R.string.effect_not_supported);
                return;
            }
            createGlobalEffect(category);
        }

        if (globalDynamics != null || globalEqualizer != null) {
            if (!updateGlobalEffect(preset)) {
                releaseGlobal();
                createGlobalEffect(category);
                if ((globalDynamics != null || globalEqualizer != null) && !updateGlobalEffect(preset)) {
                    releaseGlobal();
                    failedCategory = category;
                    engineLabel = context.getString(com.angelonmx.megaequalizer.R.string.engine_session_only);
                    lastError = context.getString(com.angelonmx.megaequalizer.R.string.effect_not_supported);
                }
            }
        }
    }

    /**
     * Periodic health check used by the foreground service. It reapplies the
     * current preset, reattaches the global effect after Android steals or
     * loses it, and retries a previously blocked output every two minutes.
     *
     * @return true when the engine state changed and the UI should refresh.
     */
    public synchronized boolean ensureApplied() {
        if (currentPreset == null || !globalAllowed) {
            return false;
        }
        currentPreset = normalizePreset(currentPreset);
        boolean changed = false;
        if (controlLost) {
            releaseGlobal();
            failedCategory = null;
            controlLost = false;
            changed = true;
        }
        if (!isGlobalActive()) {
            long now = System.currentTimeMillis();
            if (failedCategory != null && now - lastGlobalAttemptAt < 120000L) {
                return changed;
            }
            failedCategory = null;
            applyPreset(currentPreset, currentRoute);
            return true;
        }
        if ((globalDynamics != null && dynamicsBandCount != currentPreset.gains.length)
                || !updateGlobalEffect(currentPreset)) {
            releaseGlobal();
            failedCategory = null;
            createGlobalEffect(currentRoute == null ? DeviceCategory.OTHER : currentRoute.category);
            changed = true;
        }
        return changed;
    }

    public synchronized boolean isGlobalActive() {
        return isEffectEnabled(globalDynamics) || isEffectEnabled(globalEqualizer);
    }

    public synchronized String getEngineLabel() {
        return engineLabel == null ? "" : engineLabel;
    }

    public synchronized String getLastError() {
        return lastError == null ? "" : lastError;
    }

    public synchronized Preset getCurrentPreset() {
        return currentPreset;
    }

    public synchronized void disableAll() {
        disableGlobal();
        for (SessionEffect effect : sessions.values()) {
            effect.disable();
        }
        engineLabel = "";
        lastError = "";
    }

    public synchronized void releaseAll() {
        releaseGlobal();
        releaseAllSessions();
        currentPreset = null;
        currentRoute = null;
        engineLabel = "";
        lastError = "";
        failedCategory = null;
        globalAllowed = true;
    }

    public synchronized void applyToSession(int sessionId, Preset preset, AudioRoute route) {
        preset = normalizePreset(preset);
        if (sessionId < 0) {
            return;
        }
        currentRoute = route;
        if (preset == null) {
            releaseSession(sessionId);
            return;
        }
        SessionEffect effect = sessions.get(sessionId);
        if (effect == null) {
            effect = new SessionEffect();
            if (!effect.create(sessionId, preset)) {
                return;
            }
            sessions.put(sessionId, effect);
        } else if (!effect.update(sessionId, preset)) {
            effect.release();
            sessions.remove(sessionId);
            SessionEffect replacement = new SessionEffect();
            if (replacement.create(sessionId, preset)) {
                sessions.put(sessionId, replacement);
            }
            return;
        }
        if (TextUtils.isEmpty(engineLabel)) {
            engineLabel = context.getString(com.angelonmx.megaequalizer.R.string.engine_session_only);
        }
    }

    public synchronized void releaseSession(int sessionId) {
        SessionEffect effect = sessions.remove(sessionId);
        if (effect != null) {
            effect.release();
        }
    }

    public synchronized void releaseAllSessions() {
        for (SessionEffect effect : sessions.values()) {
            effect.release();
        }
        sessions.clear();
    }

    /** Recreates effects after the platform changes the active output route. */
    public synchronized void releaseForRouteChange() {
        releaseGlobal();
        releaseAllSessions();
        failedCategory = null;
        engineLabel = "";
    }

    private static Preset normalizePreset(Preset preset) {
        if (preset == null) {
            return null;
        }
        Preset normalized = preset.copy();
        normalized.ensureBandCount(Preset.getBandCount());
        return normalized;
    }

    /**
     * Enables or disables the global session-0 effect. The session-only
     * fallback releases session 0 so Android does not apply two equalizers to
     * the same output.
     */
    public synchronized void setGlobalAllowed(boolean allowed) {
        if (globalAllowed == allowed) {
            return;
        }
        globalAllowed = allowed;
        if (!allowed) {
            releaseGlobal();
            if (currentPreset != null) {
                engineLabel = context.getString(
                        com.angelonmx.megaequalizer.R.string.engine_session_only
                );
            }
        } else {
            failedCategory = null;
            controlLost = false;
        }
    }

    public synchronized boolean isGlobalAllowed() {
        return globalAllowed;
    }

    public synchronized int getSessionCount() {
        return sessions.size();
    }

    public synchronized boolean hasSession(int sessionId) {
        return sessions.containsKey(sessionId);
    }

    private void createGlobalEffect(DeviceCategory category) {
        releaseGlobal();
        lastError = "";
        lastGlobalAttemptAt = System.currentTimeMillis();
        controlLost = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                DynamicsProcessing processor = createDynamics(0, currentPreset);
                if (processor != null) {
                    globalDynamics = processor;
                    dynamicsBandCount = currentPreset.gains.length;
                    attachControlListener(processor);
                    globalCategory = category;
                    failedCategory = null;
                    engineLabel = context.getString(
                            com.angelonmx.megaequalizer.R.string.engine_dynamics_format,
                            currentPreset.gains.length
                    );
                    lastError = "";
                    return;
                }
            } catch (Throwable error) {
                Log.w(TAG, "DynamicsProcessing global no disponible", error);
            }
        }
        try {
            Equalizer equalizer = createEqualizer(0, currentPreset);
            if (equalizer != null) {
                globalEqualizer = equalizer;
                attachControlListener(equalizer);
                globalCategory = category;
                failedCategory = null;
                engineLabel = context.getString(
                        com.angelonmx.megaequalizer.R.string.engine_equalizer_format,
                        equalizerBandCount
                );
                lastError = "";
                return;
            }
        } catch (Throwable error) {
            Log.w(TAG, "Equalizer global no disponible", error);
        }
        failedCategory = category;
        engineLabel = context.getString(com.angelonmx.megaequalizer.R.string.engine_session_only);
        lastError = context.getString(com.angelonmx.megaequalizer.R.string.effect_not_supported);
    }

    private void attachControlListener(AudioEffect effect) {
        try {
            effect.setControlStatusListener((audioEffect, controlGranted) -> {
                if (controlGranted) {
                    controlLost = false;
                    return;
                }
                Log.w(TAG, "Android perdió el control del efecto global");
                controlLost = true;
                Runnable listener = needsReapplyListener;
                if (listener != null) {
                    listener.run();
                }
            });
        } catch (Throwable error) {
            Log.w(TAG, "No se pudo vigilar el estado del efecto global", error);
        }
    }

    private boolean updateGlobalEffect(Preset preset) {
        if (preset == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && globalDynamics != null) {
            try {
                float[] frequencies = Preset.getFrequencies(preset.gains.length);
                for (int i = 0; i < preset.gains.length; i++) {
                    DynamicsProcessing.EqBand band = new DynamicsProcessing.EqBand(
                            true,
                            frequencies[i],
                            preset.equalizerEnabled ? preset.gains[i] : 0f
                    );
                    globalDynamics.setPreEqBandAllChannelsTo(i, band);
                }
                globalDynamics.setInputGainAllChannelsTo(
                        preset.equalizerEnabled ? preset.preamp : 0f
                );
                globalDynamics.setEnabled(true);
                if (!isEffectEnabled(globalDynamics)) {
                    return false;
                }
                updateGlobalExtras(preset);
                lastError = "";
                return true;
            } catch (Throwable error) {
                Log.w(TAG, "No se pudo actualizar DynamicsProcessing", error);
                return false;
            }
        }
        if (globalEqualizer != null) {
            boolean applied = applyToEqualizer(globalEqualizer, equalizerBandCount, preset);
            if (applied) {
                updateGlobalExtras(preset);
            }
            return applied;
        }
        return false;
    }

    /**
     * Applies the preset's extra effects (bass boost and reverb) to the
     * global mix. Best-effort: a device without these effects keeps its
     * equalization untouched.
     */
    private void updateGlobalExtras(Preset preset) {
        if (preset.bassBoostEnabled) {
            if (globalBassBoost == null) {
                try {
                    globalBassBoost = new BassBoost(PRIORITY, 0);
                } catch (Throwable error) {
                    Log.w(TAG, "BassBoost global no disponible", error);
                    globalBassBoost = null;
                }
            }
            if (globalBassBoost != null) {
                try {
                    globalBassBoost.setStrength((short) Math.max(0, Math.min(1000, preset.bassBoostStrength)));
                    globalBassBoost.setEnabled(true);
                } catch (Throwable error) {
                    Log.w(TAG, "No se pudo ajustar BassBoost global", error);
                }
            }
        } else if (globalBassBoost != null) {
            try {
                globalBassBoost.setEnabled(false);
            } catch (Throwable ignored) {
            }
        }

        if (preset.reverbEnabled && preset.reverbPreset >= 1) {
            if (globalReverb == null) {
                try {
                    globalReverb = new PresetReverb(PRIORITY, 0);
                } catch (Throwable error) {
                    Log.w(TAG, "PresetReverb global no disponible", error);
                    globalReverb = null;
                }
            }
            if (globalReverb != null) {
                try {
                    globalReverb.setPreset((short) preset.reverbPreset);
                    globalReverb.setEnabled(true);
                } catch (Throwable error) {
                    Log.w(TAG, "No se pudo ajustar PresetReverb global", error);
                }
            }
        } else if (globalReverb != null) {
            try {
                globalReverb.setEnabled(false);
            } catch (Throwable ignored) {
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private DynamicsProcessing createDynamics(int sessionId, Preset preset) {
        if (preset == null) {
            return null;
        }
        DynamicsProcessing.Config.Builder builder = new DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true,
                preset.gains.length,
                false,
                0,
                false,
                0,
                true
        );
        float[] frequencies = Preset.getFrequencies(preset.gains.length);
        DynamicsProcessing.Eq eq = new DynamicsProcessing.Eq(
                true,
                true,
                preset.gains.length
        );
        for (int i = 0; i < preset.gains.length; i++) {
            eq.setBand(i, new DynamicsProcessing.EqBand(
                    true,
                    frequencies[i],
                    preset.equalizerEnabled ? preset.gains[i] : 0f
            ));
        }
        builder.setPreEqAllChannelsTo(eq);
        builder.setInputGainAllChannelsTo(preset.equalizerEnabled ? preset.preamp : 0f);
        builder.setLimiterAllChannelsTo(new DynamicsProcessing.Limiter(
                true,
                true,
                0,
                0.001f,
                0.06f,
                20f,
                -3f,
                0f
        ));
        DynamicsProcessing processor = new DynamicsProcessing(PRIORITY, sessionId, builder.build());
        processor.setEnabled(true);
        if (!isEffectEnabled(processor)) {
            processor.release();
            return null;
        }
        return processor;
    }

    private Equalizer createEqualizer(int sessionId, Preset preset) {
        if (preset == null) {
            return null;
        }
        Equalizer equalizer = new Equalizer(PRIORITY, sessionId);
        equalizer.setEnabled(true);
        int bands = equalizer.getNumberOfBands();
        if (!applyToEqualizer(equalizer, bands, preset)) {
            equalizer.release();
            return null;
        }
        if (sessionId == 0) {
            equalizerBandCount = bands;
        }
        return equalizer;
    }

    private boolean applyToEqualizer(Equalizer equalizer, int bandCount, Preset preset) {
        try {
            short[] range = equalizer.getBandLevelRange();
            short min = range != null && range.length >= 2 ? range[0] : -1500;
            short max = range != null && range.length >= 2 ? range[1] : 1500;
            for (short band = 0; band < bandCount; band++) {
                int centerHz = equalizer.getCenterFreq(band) / 1000;
                float gain = preset.equalizerEnabled
                        ? preset.gainAtFrequency(centerHz) + preset.preamp
                        : 0f;
                short millibels = (short) Math.round(gain * 100f);
                millibels = (short) Math.max(min, Math.min(max, millibels));
                equalizer.setBandLevel(band, millibels);
            }
            equalizer.setEnabled(true);
            if (!isEffectEnabled(equalizer)) {
                return false;
            }
            lastError = "";
            return true;
        } catch (Throwable error) {
            Log.w(TAG, "No se pudo aplicar el ecualizador de respaldo", error);
            return false;
        }
    }

    private boolean isEffectEnabled(AudioEffect effect) {
        if (effect == null) {
            return false;
        }
        try {
            return effect.getEnabled();
        } catch (RuntimeException error) {
            Log.d(TAG, "No se pudo consultar el estado del efecto", error);
            return false;
        }
    }

    private void disableGlobal() {
        try {
            if (globalDynamics != null) {
                globalDynamics.setEnabled(false);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (globalEqualizer != null) {
                globalEqualizer.setEnabled(false);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (globalBassBoost != null) {
                globalBassBoost.setEnabled(false);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (globalReverb != null) {
                globalReverb.setEnabled(false);
            }
        } catch (Throwable ignored) {
        }
    }

    private void releaseGlobal() {
        if (globalDynamics != null) {
            try {
                globalDynamics.release();
            } catch (Throwable ignored) {
            }
            globalDynamics = null;
        }
        if (globalEqualizer != null) {
            try {
                globalEqualizer.release();
            } catch (Throwable ignored) {
            }
            globalEqualizer = null;
        }
        if (globalBassBoost != null) {
            try {
                globalBassBoost.release();
            } catch (Throwable ignored) {
            }
            globalBassBoost = null;
        }
        if (globalReverb != null) {
            try {
                globalReverb.release();
            } catch (Throwable ignored) {
            }
            globalReverb = null;
        }
        globalCategory = null;
        dynamicsBandCount = 0;
        equalizerBandCount = 0;
        controlLost = false;
    }

    private final class SessionEffect {
        private DynamicsProcessing dynamics;
        private Equalizer equalizer;
        private BassBoost bassBoost;
        private PresetReverb reverb;
        private int bandCount;
        private int dynamicsBandCount;

        boolean create(int sessionId, Preset preset) {
            boolean created = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    dynamics = createDynamics(sessionId, preset);
                    if (dynamics != null) {
                        dynamicsBandCount = preset.gains.length;
                        created = true;
                    }
                } catch (Throwable error) {
                    Log.w(TAG, "DynamicsProcessing de sesión no disponible", error);
                }
            }
            if (!created) {
                try {
                    equalizer = createEqualizer(sessionId, preset);
                    if (equalizer != null) {
                        bandCount = equalizer.getNumberOfBands();
                        created = true;
                    }
                } catch (Throwable error) {
                    Log.w(TAG, "Equalizer de sesión no disponible", error);
                }
            }
            if (created) {
                updateExtras(sessionId, preset);
            }
            return created;
        }

        private void updateExtras(int sessionId, Preset preset) {
            if (preset.bassBoostEnabled) {
                if (bassBoost == null) {
                    try {
                        bassBoost = new BassBoost(PRIORITY, sessionId);
                    } catch (Throwable error) {
                        Log.w(TAG, "BassBoost de sesión no disponible", error);
                        bassBoost = null;
                    }
                }
                if (bassBoost != null) {
                    try {
                        bassBoost.setStrength((short) Math.max(0, Math.min(1000, preset.bassBoostStrength)));
                        bassBoost.setEnabled(true);
                    } catch (Throwable error) {
                        Log.w(TAG, "No se pudo ajustar BassBoost de sesión", error);
                    }
                }
            } else if (bassBoost != null) {
                try {
                    bassBoost.setEnabled(false);
                } catch (Throwable ignored) {
                }
            }

            if (preset.reverbEnabled && preset.reverbPreset >= 1) {
                if (reverb == null) {
                    try {
                        reverb = new PresetReverb(PRIORITY, sessionId);
                    } catch (Throwable error) {
                        Log.w(TAG, "PresetReverb de sesión no disponible", error);
                        reverb = null;
                    }
                }
                if (reverb != null) {
                    try {
                        reverb.setPreset((short) preset.reverbPreset);
                        reverb.setEnabled(true);
                    } catch (Throwable error) {
                        Log.w(TAG, "No se pudo ajustar PresetReverb de sesión", error);
                    }
                }
            } else if (reverb != null) {
                try {
                    reverb.setEnabled(false);
                } catch (Throwable ignored) {
                }
            }
        }

        boolean update(int sessionId, Preset preset) {
            boolean updated;
            if (dynamics != null) {
                if (dynamicsBandCount != preset.gains.length
                        || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                    return false;
                }
                updated = updateDynamics(preset);
            } else if (equalizer != null) {
                updated = applyToEqualizer(equalizer, bandCount, preset);
            } else {
                return false;
            }
            if (updated) {
                updateExtras(sessionId, preset);
            }
            return updated;
        }

        @RequiresApi(Build.VERSION_CODES.P)
        private boolean updateDynamics(Preset preset) {
            try {
                float[] frequencies = Preset.getFrequencies(preset.gains.length);
                for (int i = 0; i < preset.gains.length; i++) {
                    dynamics.setPreEqBandAllChannelsTo(
                            i,
                            new DynamicsProcessing.EqBand(
                                    true,
                                    frequencies[i],
                                    preset.equalizerEnabled ? preset.gains[i] : 0f
                            )
                    );
                }
                dynamics.setInputGainAllChannelsTo(
                        preset.equalizerEnabled ? preset.preamp : 0f
                );
                dynamics.setEnabled(true);
                return isEffectEnabled(dynamics);
            } catch (Throwable error) {
                return false;
            }
        }

        void disable() {
            try {
                if (dynamics != null) {
                    dynamics.setEnabled(false);
                }
            } catch (Throwable ignored) {
            }
            try {
                if (equalizer != null) {
                    equalizer.setEnabled(false);
                }
            } catch (Throwable ignored) {
            }
            try {
                if (bassBoost != null) {
                    bassBoost.setEnabled(false);
                }
            } catch (Throwable ignored) {
            }
            try {
                if (reverb != null) {
                    reverb.setEnabled(false);
                }
            } catch (Throwable ignored) {
            }
        }

        void release() {
            if (dynamics != null) {
                try {
                    dynamics.release();
                } catch (Throwable ignored) {
                }
                dynamics = null;
            }
            if (equalizer != null) {
                try {
                    equalizer.release();
                } catch (Throwable ignored) {
                }
                equalizer = null;
            }
            if (bassBoost != null) {
                try {
                    bassBoost.release();
                } catch (Throwable ignored) {
                }
                bassBoost = null;
            }
            if (reverb != null) {
                try {
                    reverb.release();
                } catch (Throwable ignored) {
                }
                reverb = null;
            }
        }
    }
}
