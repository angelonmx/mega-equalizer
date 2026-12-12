package com.angelonmx.megaequalizer.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;

/**
 * Configurable multi-band preset supporting from {@link #MIN_BANDS} (3) to
 * {@link #MAX_BANDS} (32) bands, defaulting to 20 standard bands. Cada preset
 * guarda su cantidad de bandas y su rango de frecuencias ({@link #freqMinHz} y
 * {@link #freqMaxHz}) y no los cambia al exportar, copiar o importar.
 * Gains are expressed in decibels, clamped to {@link #MIN_GAIN}..{@link #MAX_GAIN}
 * and rounded to the configured step.
 */
public final class Preset {

    public static final int MIN_BANDS = 3;
    /** Maximo que ofrece el selector de Ajustes para presets nuevos. */
    public static final int MAX_BANDS = 32;
    /** Limite interno al leer archivos: un preset guardado con mas bandas se respeta. */
    public static final int MAX_PRESET_BANDS = 200;
    public static final int DEFAULT_BAND_COUNT = 20;
    public static final int BAND_COUNT = DEFAULT_BAND_COUNT;

    /** Absolute storage bounds; the editable range is limited by {@link #getGainLimit()}. */
    public static final float MIN_GAIN = -15f;
    public static final float MAX_GAIN = 15f;
    /** Paso por omisión; el usuario lo cambia en Ajustes con {@link #setGainStep(float)}. */
    public static final float GAIN_STEP = 0.5f;
    public static final float DEFAULT_GAIN_STEP = GAIN_STEP;
    public static final float MIN_GAIN_STEP = 0.1f;
    public static final float MAX_GAIN_STEP = 1f;

    private static volatile float gainLimit = 12f;
    private static volatile float gainStep = DEFAULT_GAIN_STEP;

    /** Sets the maximum gain (in dB) the editor controls allow, 3..15. */
    public static void setGainLimit(float maxDb) {
        gainLimit = Math.max(3f, Math.min(MAX_GAIN, Math.abs(maxDb)));
    }

    /** Maximum gain (in dB) offered by the editor controls. */
    public static float getGainLimit() {
        return gainLimit;
    }

    /** Sets the dB step of the editor controls, clamped to 0.1..1 in 0.1 steps. */
    public static void setGainStep(float stepDb) {
        gainStep = sanitizeGainStep(stepDb);
    }

    /** dB step currently used by the editor controls. */
    public static float getGainStep() {
        return gainStep;
    }

    /** Clamps a step to 0.1..1 dB and rounds it to one decimal. */
    public static float sanitizeGainStep(float stepDb) {
        if (Float.isNaN(stepDb) || Float.isInfinite(stepDb)) {
            return DEFAULT_GAIN_STEP;
        }
        float clamped = Math.max(MIN_GAIN_STEP, Math.min(MAX_GAIN_STEP, Math.abs(stepDb)));
        float rounded = Math.round(clamped * 10f) / 10f;
        return rounded < MIN_GAIN_STEP ? MIN_GAIN_STEP : rounded;
    }

    public static final float[] STANDARD_20_FREQUENCIES = {
            20f, 30f, 45f, 65f, 100f, 150f, 220f, 320f, 470f, 700f,
            1000f, 1500f, 2200f, 3200f, 4700f, 6800f, 10000f, 13500f, 17000f, 20000f
    };

    public static final float[] FREQUENCIES = STANDARD_20_FREQUENCIES;

    /** Frequencies used by the 1.x ten-band presets. */
    private static final float[] LEGACY_FREQUENCIES = {
            31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
    };

    private static volatile int activeBandCount = DEFAULT_BAND_COUNT;

    public String id;
    public String name;
    public float[] gains;
    public float preamp;
    /** Master compatibility flag; always written as true by 2.0.9+. */
    public boolean effectsEnabled = true;
    /** Per-effect switches, each with its own settings. Off by default. */
    public boolean equalizerEnabled;
    /** Vibración del preset: cada preset decide si hace vibrar el teléfono. Off por defecto. */
    public boolean vibrationEnabled;
    public long updatedAt;
    /** Rango de frecuencias con el que se creó este preset. */
    public float freqMinHz = DEFAULT_FREQ_MIN;
    public float freqMaxHz = DEFAULT_FREQ_MAX;

    public Preset() {
        this(null, "", new float[getBandCount()], 0f, true);
    }

    public Preset(String id, String name, float[] gains, float preamp) {
        this(id, name, gains, preamp, true);
    }

    public Preset(String id, String name, float[] gains, float preamp, boolean effectsEnabled) {
        int count = clampPresetBands(gains != null && gains.length >= MIN_BANDS ? gains.length : getBandCount());
        this.id = id;
        this.name = name == null ? "" : name;
        this.gains = new float[count];
        if (gains != null) {
            for (int i = 0; i < Math.min(gains.length, count); i++) {
                this.gains[i] = snapGain(gains[i]);
            }
        }
        this.preamp = snapGain(preamp);
        this.effectsEnabled = effectsEnabled;
        this.equalizerEnabled = effectsEnabled;
        this.updatedAt = System.currentTimeMillis();
    }

    public static int sanitizeBandCount(int count) {
        if (count < MIN_BANDS) {
            return MIN_BANDS;
        }
        if (count > MAX_BANDS) {
            return MAX_BANDS;
        }
        return count;
    }

    public static int getBandCount() {
        return activeBandCount;
    }

    public static void setBandCount(int count) {
        activeBandCount = sanitizeBandCount(count);
    }

    /** Limites que ofrece el selector de Ajustes, en Hz. */
    public static final float MIN_FREQ_HZ = 20f;
    public static final float MAX_FREQ_HZ = 20000f;
    public static final float DEFAULT_FREQ_MIN = 20f;
    public static final float DEFAULT_FREQ_MAX = 20000f;

    /** Rango valido para un preset: cualquier frecuencia positiva con maximo mayor. */
    public static boolean isValidRange(float minHz, float maxHz) {
        return Float.isFinite(minHz) && Float.isFinite(maxHz) && minHz > 0f && maxHz > minHz;
    }

    /** Cantidad de bandas al leer un preset guardado; no recorta lo que trae el archivo. */
    public static int clampPresetBands(int count) {
        if (count < MIN_BANDS) {
            return MIN_BANDS;
        }
        if (count > MAX_PRESET_BANDS) {
            return MAX_PRESET_BANDS;
        }
        return count;
    }

    /** Band frequencies for a band count on the default range. */
    public static float[] getFrequencies(int count) {
        return frequenciesFor(count, DEFAULT_FREQ_MIN, DEFAULT_FREQ_MAX);
    }

    /** Band frequencies for a band count between two limits. */
    public static float[] frequenciesFor(int count, float minHz, float maxHz) {
        int safeCount = clampPresetBands(count);
        float min = isValidRange(minHz, maxHz) ? minHz : DEFAULT_FREQ_MIN;
        float max = isValidRange(minHz, maxHz) ? maxHz : DEFAULT_FREQ_MAX;
        boolean standardRange = Math.abs(min - DEFAULT_FREQ_MIN) < 0.01f
                && Math.abs(max - DEFAULT_FREQ_MAX) < 0.01f;
        if (safeCount == STANDARD_20_FREQUENCIES.length && standardRange) {
            return Arrays.copyOf(STANDARD_20_FREQUENCIES, safeCount);
        }
        return logSpacedFrequencies(safeCount, min, max);
    }

    /** Band frequencies of this preset, using its own count and range. */
    public float[] frequencies() {
        int count = gains == null || gains.length == 0 ? getBandCount() : gains.length;
        return frequenciesFor(count, freqMinHz, freqMaxHz);
    }

    public Preset copy() {
        Preset copy = new Preset(id, name, gains, preamp, effectsEnabled);
        copy.equalizerEnabled = equalizerEnabled;
        copy.vibrationEnabled = vibrationEnabled;
        copy.updatedAt = updatedAt;
        copy.freqMinHz = freqMinHz;
        copy.freqMaxHz = freqMaxHz;
        return copy;
    }

    /** Changes the band count of this preset, resampling by frequency. */
    public void ensureBandCount(int targetCount) {
        int safe = clampPresetBands(targetCount);
        if (this.gains != null && this.gains.length == safe) {
            return;
        }
        this.gains = resampleGains(safe, freqMinHz, freqMaxHz);
    }

    /** Returns these gains resampled onto another band count and range. */
    public float[] resampleGains(int targetCount, float targetMinHz, float targetMaxHz) {
        float[] source = frequencies();
        float[] values = gains == null ? new float[0] : gains;
        return resample(source, values, values.length, frequenciesFor(targetCount, targetMinHz, targetMaxHz));
    }

    public static float clamp(float value) {
        return Math.max(MIN_GAIN, Math.min(MAX_GAIN, value));
    }

    /** Clamps a gain and rounds it to the configured step (0.5 dB by default). */
    public static float snapGain(float value) {
        if (Float.isNaN(value)) {
            return 0f;
        }
        float clamped = clamp(value);
        float step = gainStep;
        return Math.round(Math.round(clamped / step) * step * 10f) / 10f;
    }

    /**
     * Returns a logarithmically interpolated gain for an arbitrary frequency.
     * This is used for devices that only expose a fixed number of bands and
     * for migrating old ten-band presets to the current twenty bands.
     */
    public float gainAtFrequency(double frequency) {
        if (!equalizerEnabled) {
            return 0f;
        }
        float[] freqs = frequencies();
        if (frequency <= freqs[0]) {
            return gains[0];
        }
        if (frequency >= freqs[freqs.length - 1]) {
            return gains[freqs.length - 1];
        }
        double target = Math.log10(frequency);
        for (int i = 1; i < freqs.length; i++) {
            double previous = Math.log10(freqs[i - 1]);
            double current = Math.log10(freqs[i]);
            if (target <= current) {
                float ratio = (float) ((target - previous) / (current - previous));
                return gains[i - 1] + (gains[i] - gains[i - 1]) * ratio;
            }
        }
        return gains[freqs.length - 1];
    }

    /**
     * Builds a preset from an arbitrary list of frequency/gain pairs. The
     * values are resampled onto the target frequencies using logarithmic
     * interpolation so legacy and custom band counts load cleanly.
     */
    public static Preset fromBands(
            String id,
            String name,
            float[] frequencies,
            float[] values,
            float preamp
    ) {
        int count = frequencies == null || values == null
                ? 0
                : Math.min(frequencies.length, values.length);
        if (count == 0) {
            return new Preset(id, name, new float[getBandCount()], preamp, true);
        }
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        float[] gains = new float[count];
        for (int i = 0; i < count; i++) {
            gains[i] = snapGain(values[i]);
            if (frequencies[i] > 0f) {
                min = Math.min(min, frequencies[i]);
                max = Math.max(max, frequencies[i]);
            }
        }
        Preset preset = new Preset(id, name, gains, preamp, true);
        if (isValidRange(min, max)) {
            preset.freqMinHz = min;
            preset.freqMaxHz = max;
        }
        return preset;
    }

    /**
     * Serializes the preset. The {@code bands} array carries the frequency of every
     * band, so the gains keep their place when the band count changes; {@code gains}
     * stays as a plain list for older readers.
     */
    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("name", name);
        object.put("preamp", preamp);
        object.put("effectsEnabled", effectsEnabled);
        object.put("equalizerEnabled", equalizerEnabled);
        object.put("vibrationEnabled", vibrationEnabled);
        object.put("updatedAt", updatedAt);
        object.put("bandCount", gains.length);
        object.put("freq_min_hz", freqMinHz);
        object.put("freq_max_hz", freqMaxHz);
        float[] frequencies = frequencies();
        JSONArray gainArray = new JSONArray();
        JSONArray bandArray = new JSONArray();
        for (int i = 0; i < gains.length; i++) {
            gainArray.put(gains[i]);
            JSONObject band = new JSONObject();
            band.put("freq_hz", Math.round(frequencies[i]));
            band.put("gain_db", gains[i]);
            bandArray.put(band);
        }
        object.put("gains", gainArray);
        object.put("bands", bandArray);
        return object;
    }

    public static Preset fromJson(JSONObject object) throws JSONException {
        String id = object.isNull("id") ? null : object.optString("id", null);
        if (id != null && id.trim().isEmpty()) {
            id = null;
        }
        String name = object.isNull("name") ? "" : object.optString("name", "");
        float preamp = (float) object.optDouble("preamp", 0d);
        boolean effectsEnabled = object.optBoolean("effectsEnabled", true);

        float minHz = (float) object.optDouble("freq_min_hz", Double.NaN);
        float maxHz = (float) object.optDouble("freq_max_hz", Double.NaN);
        boolean hasRange = isValidRange(minHz, maxHz);

        float[] gains = null;
        JSONArray bands = object.optJSONArray("bands");
        if (bands != null && bands.length() > 0) {
            float[] frequencies = new float[bands.length()];
            float[] values = new float[bands.length()];
            int count = 0;
            for (int i = 0; i < bands.length(); i++) {
                JSONObject band = bands.optJSONObject(i);
                if (band == null) {
                    continue;
                }
                double frequency = band.optDouble("freq_hz", Double.NaN);
                double gain = band.optDouble("gain_db", Double.NaN);
                if (!Double.isFinite(frequency) || frequency <= 0 || !Double.isFinite(gain)) {
                    continue;
                }
                frequencies[count] = (float) frequency;
                values[count] = (float) gain;
                count++;
            }
            if (count > 0) {
                // Las bandas guardadas mandan: el preset conserva su cantidad y su rango.
                gains = new float[count];
                float low = Float.MAX_VALUE;
                float high = -Float.MAX_VALUE;
                for (int i = 0; i < count; i++) {
                    gains[i] = snapGain(values[i]);
                    low = Math.min(low, frequencies[i]);
                    high = Math.max(high, frequencies[i]);
                }
                if (!hasRange && isValidRange(low, high)) {
                    minHz = low;
                    maxHz = high;
                    hasRange = true;
                }
            }
        }
        if (gains == null) {
            JSONArray gainArray = object.optJSONArray("gains");
            if (gainArray != null && gainArray.length() > 0) {
                float[] stored = new float[gainArray.length()];
                for (int i = 0; i < stored.length; i++) {
                    stored[i] = (float) gainArray.optDouble(i, 0d);
                }
                gains = migrateGains(stored, minHz, maxHz, hasRange);
            }
        }
        if (gains == null) {
            gains = new float[getBandCount()];
        }

        Preset preset = new Preset(id, name, gains, preamp, effectsEnabled);
        if (hasRange) {
            preset.freqMinHz = minHz;
            preset.freqMaxHz = maxHz;
        }
        preset.equalizerEnabled = object.optBoolean("equalizerEnabled", effectsEnabled);
        preset.vibrationEnabled = object.optBoolean("vibrationEnabled", false);
        preset.updatedAt = object.optLong("updatedAt", System.currentTimeMillis());
        return preset;
    }

    private static float[] migrateGains(
            float[] stored,
            float minHz,
            float maxHz,
            boolean hasRange
    ) {
        float low = hasRange ? minHz : DEFAULT_FREQ_MIN;
        float high = hasRange ? maxHz : DEFAULT_FREQ_MAX;
        float[] targetFreqs = frequenciesFor(stored.length, low, high);
        if (stored.length == LEGACY_FREQUENCIES.length && !hasRange) {
            // Presets de la 1.x: diez bandas por octava desde 31 Hz.
            return resample(LEGACY_FREQUENCIES, stored, stored.length, targetFreqs);
        }
        if (stored.length == targetFreqs.length) {
            float[] result = new float[targetFreqs.length];
            for (int i = 0; i < targetFreqs.length; i++) {
                result[i] = snapGain(stored[i]);
            }
            return result;
        }
        return resample(targetFreqs, stored, stored.length, targetFreqs);
    }

    private static float[] logSpacedFrequencies(int count, float minHz, float maxHz) {
        float[] result = new float[Math.max(count, 0)];
        if (count <= 0) {
            return result;
        }
        if (count == 1) {
            result[0] = minHz;
            return result;
        }
        double minimum = Math.log10(minHz);
        double maximum = Math.log10(maxHz);
        for (int i = 0; i < count; i++) {
            double value = minimum + (maximum - minimum) * i / (count - 1d);
            result[i] = (float) Math.pow(10d, value);
        }
        return result;
    }

    /**
     * Resamples frequency/gain pairs onto the target frequencies using
     * logarithmic interpolation. Input pairs may be unsorted or repeated.
     */
    private static float[] resample(
            float[] sourceFrequencies,
            float[] sourceGains,
            int count,
            float[] targetFrequencies
    ) {
        float[] result = new float[targetFrequencies.length];
        if (sourceFrequencies == null || sourceGains == null || count <= 0) {
            return result;
        }
        int limit = Math.min(count, Math.min(sourceFrequencies.length, sourceGains.length));
        float[] frequencies = new float[limit];
        float[] values = new float[limit];
        int valid = 0;
        for (int i = 0; i < limit; i++) {
            float frequency = sourceFrequencies[i];
            float gain = sourceGains[i];
            if (!Float.isFinite(frequency) || frequency <= 0 || !Float.isFinite(gain)) {
                continue;
            }
            frequencies[valid] = frequency;
            values[valid] = gain;
            valid++;
        }
        if (valid == 0) {
            return result;
        }

        // Insertion sort: the number of bands is always small.
        for (int i = 1; i < valid; i++) {
            float frequency = frequencies[i];
            float gain = values[i];
            int j = i - 1;
            while (j >= 0 && frequencies[j] > frequency) {
                frequencies[j + 1] = frequencies[j];
                values[j + 1] = values[j];
                j--;
            }
            frequencies[j + 1] = frequency;
            values[j + 1] = gain;
        }

        // Remove repeated frequencies, keeping the last value for each one.
        int unique = 0;
        for (int i = 0; i < valid; i++) {
            if (unique == 0 || frequencies[i] > frequencies[unique - 1]) {
                frequencies[unique] = frequencies[i];
                values[unique] = values[i];
                unique++;
            } else {
                values[unique - 1] = values[i];
            }
        }

        if (unique == 1) {
            for (int i = 0; i < result.length; i++) {
                result[i] = snapGain(values[0]);
            }
            return result;
        }

        double first = Math.log10(frequencies[0]);
        double last = Math.log10(frequencies[unique - 1]);
        for (int targetIndex = 0; targetIndex < targetFrequencies.length; targetIndex++) {
            double target = Math.log10(targetFrequencies[targetIndex]);
            float gain;
            if (target <= first) {
                gain = values[0];
            } else if (target >= last) {
                gain = values[unique - 1];
            } else {
                gain = values[unique - 1];
                for (int i = 1; i < unique; i++) {
                    double current = Math.log10(frequencies[i]);
                    if (target <= current) {
                        double previous = Math.log10(frequencies[i - 1]);
                        double span = current - previous;
                        float ratio = span <= 0d
                                ? 0f
                                : (float) ((target - previous) / span);
                        gain = values[i - 1] + (values[i] - values[i - 1]) * ratio;
                        break;
                    }
                }
            }
            result[targetIndex] = snapGain(gain);
        }
        return result;
    }

    public boolean isFlat() {
        if (!equalizerEnabled) {
            return true;
        }
        for (float gain : gains) {
            if (Math.abs(gain) > 0.01f) {
                return false;
            }
        }
        return Math.abs(preamp) <= 0.01f;
    }

    @Override
    public String toString() {
        return "Preset{" +
                "name='" + name + '\'' +
                ", effectsEnabled=" + effectsEnabled +
                ", preamp=" + preamp +
                ", gains=" + Arrays.toString(gains) +
                '}';
    }
}
