package com.angelonmx.megaequalizer.data;

import android.content.Context;
import android.text.TextUtils;

import com.angelonmx.megaequalizer.BuildConfig;
import com.angelonmx.megaequalizer.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Reads and writes the preset exchange format used by Mega Equalizer.
 *
 * <p>The exported container has this shape:</p>
 * <pre>
 * {
 *   "format": "ppq",
 *   "version": 1,
 *   "app": "mega-equalizer",
 *   "app_version": "2.0.15",
 *   "exported_at": "2026-11-29T12:00:00Z",
 *   "presets": [
 *     {
 *       "id": "…",
 *       "name": "…",
 *       "preamp_db": 0.0,
 *       "effectsEnabled": true,
 *       "equalizerEnabled": true,
 *       "vibrationEnabled": false,
 *       "updatedAt": 1764374400000,
 *       "bands": [
 *         { "freq_hz": 20, "gain_db": 0.0 }
 *       ]
 *     }
 *   ]
 * }
 * </pre>
 *
 * <p>Import also accepts a single preset object and a JSON array of preset
 * objects, which makes it possible to paste one preset from the clipboard.</p>
 */
public final class PpqFormat {

    public static final String FORMAT = "ppq";
    public static final int VERSION = 1;
    /** Tipo MIME del contenido: el contenedor exportado es JSON. */
    public static final String MIME_TYPE = "application/json";
    /**
     * Tipos MIME con los que se crean los archivos. El proveedor de documentos agrega al
     * nombre la extensión que corresponde al tipo MIME pedido, así que con
     * "application/json" el archivo terminaba como "preset.pbmeq.json". Estos tipos son
     * propios de la app y no tienen extensión asociada, por lo que el nombre se guarda
     * tal como se escribe.
     */
    public static final String PRESET_MIME_TYPE = "application/vnd.angelonmx.megaequalizer.preset";
    public static final String BUNDLE_MIME_TYPE = "application/vnd.angelonmx.megaequalizer.presets";
    public static final String EXTENSION = ".pbmeq";
    public static final String BUNDLE_EXTENSION = ".bpbmeq";

    private static final int MAX_PRESETS = 1000;

    private PpqFormat() {
    }

    public static final class PpqException extends Exception {
        public PpqException(String message) {
            super(message);
        }

        public PpqException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** Serializes a preset container for {@code .pbmeq} or {@code .bpbmeq} files. */
    public static String export(List<Preset> presets) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("format", FORMAT);
        root.put("version", VERSION);
        root.put("app", "mega-equalizer");
        root.put("app_version", BuildConfig.VERSION_NAME);
        root.put("exported_at", utcNow());
        JSONArray array = new JSONArray();
        if (presets != null) {
            for (Preset preset : presets) {
                if (preset != null) {
                    array.put(toJson(preset));
                }
            }
        }
        root.put("presets", array);
        return root.toString(2);
    }

    /** Serializes one preset, retaining its selected band count and effects state. */
    public static JSONObject toJson(Preset preset) throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", preset.id == null ? "" : preset.id);
        object.put("name", preset.name == null ? "" : preset.name);
        object.put("preamp_db", roundOneDecimal(preset.preamp));
        object.put("freq_min_hz", Math.round(preset.freqMinHz * 10f) / 10d);
        object.put("freq_max_hz", Math.round(preset.freqMaxHz * 10f) / 10d);
        JSONArray bands = new JSONArray();
        float[] frequencies = preset.frequencies();
        for (int i = 0; i < preset.gains.length; i++) {
            JSONObject band = new JSONObject();
            band.put("freq_hz", Math.round(frequencies[i]));
            band.put("gain_db", roundOneDecimal(preset.gains[i]));
            bands.put(band);
        }
        object.put("bands", bands);
        object.put("effectsEnabled", preset.effectsEnabled);
        object.put("equalizerEnabled", preset.equalizerEnabled);
        object.put("vibrationEnabled", preset.vibrationEnabled);
        object.put("updatedAt", preset.updatedAt);
        return object;
    }

    /**
     * Parses a container, an individual preset object or an array of preset
     * objects. All presets are validated and converted to the current
     * currently configured band count.
     */
    public static List<Preset> parse(Context context, String raw) throws PpqException {
        if (TextUtils.isEmpty(raw) || raw.trim().isEmpty()) {
            throw new PpqException(context.getString(R.string.ppq_error_empty));
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("[")) {
            try {
                return parseArray(context, new JSONArray(trimmed));
            } catch (JSONException error) {
                throw new PpqException(
                        context.getString(R.string.ppq_error_invalid_json),
                        error
                );
            }
        }

        JSONObject root;
        try {
            root = new JSONObject(trimmed);
        } catch (JSONException error) {
            throw new PpqException(
                    context.getString(R.string.ppq_error_invalid_json),
                    error
            );
        }

        if (!root.has("format") && !root.has("presets")) {
            return Collections.singletonList(parsePreset(context, root));
        }

        String format = root.isNull("format") ? "" : root.optString("format", "");
        if (!FORMAT.equalsIgnoreCase(format.trim())) {
            throw new PpqException(context.getString(R.string.ppq_error_format));
        }
        int version = root.optInt("version", -1);
        if (version != VERSION) {
            throw new PpqException(context.getString(R.string.ppq_error_version));
        }
        JSONArray array = root.optJSONArray("presets");
        if (array == null) {
            throw new PpqException(context.getString(R.string.ppq_error_no_presets));
        }
        return parseArray(context, array);
    }

    private static List<Preset> parseArray(Context context, JSONArray array) throws PpqException {
        if (array == null || array.length() == 0) {
            throw new PpqException(context.getString(R.string.ppq_error_no_presets));
        }
        if (array.length() > MAX_PRESETS) {
            throw new PpqException(
                    context.getString(R.string.ppq_error_too_many, MAX_PRESETS)
            );
        }
        List<Preset> presets = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object == null) {
                throw new PpqException(context.getString(R.string.ppq_error_invalid_json));
            }
            presets.add(parsePreset(context, object));
        }
        return presets;
    }

    private static Preset parsePreset(Context context, JSONObject object) throws PpqException {
        String name = object.isNull("name") ? "" : object.optString("name", "");
        name = name.trim();
        if (TextUtils.isEmpty(name)) {
            throw new PpqException(context.getString(R.string.ppq_error_preset_name));
        }

        String id = object.isNull("id") ? null : object.optString("id", null);
        if (id != null && id.trim().isEmpty()) {
            id = null;
        }

        double preamp = object.optDouble("preamp_db", object.optDouble("preamp", 0d));
        if (!Double.isFinite(preamp)) {
            throw new PpqException(context.getString(R.string.ppq_error_preamp, name));
        }

        JSONArray bands = object.optJSONArray("bands");
        if (bands == null || bands.length() == 0) {
            // Also accept the internal 1.x/2.0 object with a "gains" array.
            JSONArray gains = object.optJSONArray("gains");
            if (gains != null && gains.length() > 0) {
                try {
                    return Preset.fromJson(object);
                } catch (JSONException error) {
                    throw new PpqException(
                            context.getString(R.string.ppq_error_preset_bands, name),
                            error
                    );
                }
            }
            throw new PpqException(context.getString(R.string.ppq_error_preset_bands, name));
        }

        int count = bands.length();
        float[] frequencies = new float[count];
        float[] values = new float[count];
        int valid = 0;
        for (int i = 0; i < count; i++) {
            JSONObject band = bands.optJSONObject(i);
            if (band == null) {
                throw new PpqException(context.getString(R.string.ppq_error_band, name));
            }
            double frequency = band.optDouble("freq_hz", Double.NaN);
            double gain = band.optDouble("gain_db", Double.NaN);
            if (!Double.isFinite(frequency) || frequency <= 0 || !Double.isFinite(gain)) {
                throw new PpqException(context.getString(R.string.ppq_error_band, name));
            }
            frequencies[valid] = (float) frequency;
            values[valid] = (float) gain;
            valid++;
        }
        if (valid == 0) {
            throw new PpqException(context.getString(R.string.ppq_error_preset_bands, name));
        }
        Preset preset = Preset.fromBands(id, name, frequencies, values, (float) preamp);
        double storedMin = object.optDouble("freq_min_hz", Double.NaN);
        double storedMax = object.optDouble("freq_max_hz", Double.NaN);
        if (Preset.isValidRange((float) storedMin, (float) storedMax)) {
            preset.freqMinHz = (float) storedMin;
            preset.freqMaxHz = (float) storedMax;
        }
        preset.effectsEnabled = object.optBoolean("effectsEnabled", true);
        preset.equalizerEnabled = object.optBoolean("equalizerEnabled", preset.effectsEnabled);
        preset.vibrationEnabled = object.optBoolean("vibrationEnabled", false);
        preset.updatedAt = object.optLong("updatedAt", preset.updatedAt);
        return preset;
    }

    private static String utcNow() {
        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                Locale.US
        );
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }

    private static double roundOneDecimal(float value) {
        if (!Float.isFinite(value)) {
            return 0d;
        }
        double rounded = Math.round(value * 10d) / 10d;
        return rounded == 0d ? 0d : rounded;
    }
}
