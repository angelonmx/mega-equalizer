package com.angelonmx.megaequalizer.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;

/**
 * A twenty-band preset. Gains are expressed in decibels and stored for the
 * frequencies in {@link #FREQUENCIES}. Every gain is clamped to
 * {@link #MIN_GAIN}..{@link #MAX_GAIN} and rounded to {@link #GAIN_STEP}.
 */
public final class Preset {

    public static final int BAND_COUNT = 20;
    public static final float MIN_GAIN = -12f;
    public static final float MAX_GAIN = 12f;
    public static final float GAIN_STEP = 0.5f;
    public static final float[] FREQUENCIES = {
            20f, 30f, 45f, 65f, 100f, 150f, 220f, 320f, 470f, 700f,
            1000f, 1500f, 2200f, 3200f, 4700f, 6800f, 10000f, 13500f, 17000f, 20000f
    };

    /** Frequencies used by the 1.x ten-band presets. */
    private static final float[] LEGACY_FREQUENCIES = {
            31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
    };

    public String id;
    public String name;
    public float[] gains;
    public float preamp;
    public long updatedAt;

    public Preset() {
        this(null, "", new float[BAND_COUNT], 0f);
    }

    public Preset(String id, String name, float[] gains, float preamp) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.gains = new float[BAND_COUNT];
        if (gains != null) {
            for (int i = 0; i < Math.min(gains.length, BAND_COUNT); i++) {
                this.gains[i] = snapGain(gains[i]);
            }
        }
        this.preamp = snapGain(preamp);
        this.updatedAt = System.currentTimeMillis();
    }

    public Preset copy() {
        Preset copy = new Preset(id, name, gains, preamp);
        copy.updatedAt = updatedAt;
        return copy;
    }

    public static float clamp(float value) {
        return Math.max(MIN_GAIN, Math.min(MAX_GAIN, value));
    }

    /** Clamps a gain and rounds it to the nearest 0.5 dB step. */
    public static float snapGain(float value) {
        if (Float.isNaN(value)) {
            return 0f;
        }
        float clamped = clamp(value);
        return Math.round(clamped * 2f) / 2f;
    }

    /**
     * Returns a logarithmically interpolated gain for an arbitrary frequency.
     * This is used for devices that only expose a fixed number of bands and
     * for migrating old ten-band presets to the current twenty bands.
     */
    public float gainAtFrequency(double frequency) {
        if (frequency <= FREQUENCIES[0]) {
            return gains[0];
        }
        if (frequency >= FREQUENCIES[FREQUENCIES.length - 1]) {
            return gains[FREQUENCIES.length - 1];
        }
        double target = Math.log10(frequency);
        for (int i = 1; i < FREQUENCIES.length; i++) {
            double previous = Math.log10(FREQUENCIES[i - 1]);
            double current = Math.log10(FREQUENCIES[i]);
            if (target <= current) {
                float ratio = (float) ((target - previous) / (current - previous));
                return gains[i - 1] + (gains[i] - gains[i - 1]) * ratio;
            }
        }
        return gains[FREQUENCIES.length - 1];
    }

    /**
     * Builds a preset from an arbitrary list of frequency/gain pairs. The
     * values are resampled to the twenty standard bands, so both the current
     * twenty-band files and old ten-band files load without errors.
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
        float[] gains = resample(frequencies, values, count, FREQUENCIES);
        return new Preset(id, name, gains, preamp);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("name", name);
        object.put("preamp", preamp);
        object.put("updatedAt", updatedAt);
        JSONArray gainArray = new JSONArray();
        for (float gain : gains) {
            gainArray.put(gain);
        }
        object.put("gains", gainArray);
        return object;
    }

    public static Preset fromJson(JSONObject object) throws JSONException {
        String id = object.isNull("id") ? null : object.optString("id", null);
        if (id != null && id.trim().isEmpty()) {
            id = null;
        }
        String name = object.isNull("name") ? "" : object.optString("name", "");
        float preamp = (float) object.optDouble("preamp", 0d);

        float[] gains = new float[BAND_COUNT];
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
                gains = resample(frequencies, values, count, FREQUENCIES);
            }
        } else {
            JSONArray gainArray = object.optJSONArray("gains");
            if (gainArray != null && gainArray.length() > 0) {
                float[] stored = new float[gainArray.length()];
                for (int i = 0; i < stored.length; i++) {
                    stored[i] = (float) gainArray.optDouble(i, 0d);
                }
                gains = migrateGains(stored);
            }
        }

        Preset preset = new Preset(id, name, gains, preamp);
        preset.updatedAt = object.optLong("updatedAt", System.currentTimeMillis());
        return preset;
    }

    private static float[] migrateGains(float[] stored) {
        if (stored.length == BAND_COUNT) {
            float[] result = new float[BAND_COUNT];
            for (int i = 0; i < BAND_COUNT; i++) {
                result[i] = snapGain(stored[i]);
            }
            return result;
        }
        if (stored.length == LEGACY_FREQUENCIES.length) {
            return resample(LEGACY_FREQUENCIES, stored, stored.length, FREQUENCIES);
        }
        return resample(logSpacedFrequencies(stored.length), stored, stored.length, FREQUENCIES);
    }

    private static float[] logSpacedFrequencies(int count) {
        float[] result = new float[Math.max(count, 0)];
        if (count <= 0) {
            return result;
        }
        if (count == 1) {
            result[0] = FREQUENCIES[0];
            return result;
        }
        double minimum = Math.log10(FREQUENCIES[0]);
        double maximum = Math.log10(FREQUENCIES[FREQUENCIES.length - 1]);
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
                ", preamp=" + preamp +
                ", gains=" + Arrays.toString(gains) +
                '}';
    }
}
