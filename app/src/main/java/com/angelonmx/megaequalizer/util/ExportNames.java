package com.angelonmx.megaequalizer.util;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.text.TextUtils;

import java.util.Locale;

/**
 * Nombre y extensión de los archivos que exporta la app.
 *
 * <p>El nombre final lo decide el proveedor de documentos. Al crear un documento, el
 * proveedor quita la extensión sugerida solo si coincide con el tipo MIME pedido y
 * después agrega la extensión de ese tipo; con {@code application/json} el archivo
 * terminaba como {@code preset.pbmeq.json}. Por eso la exportación pide un tipo MIME
 * propio de la app y, además, se revisa el nombre real para que quede solo con la
 * extensión del formato.</p>
 */
public final class ExportNames {

    private ExportNames() {
    }

    /** Limpia un nombre escrito por el usuario para usarlo como nombre de archivo. */
    public static String safeBaseName(String value, String fallback) {
        String base = value == null ? "" : value.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        return TextUtils.isEmpty(base) ? fallback : base;
    }

    /** Devuelve {@code base} terminado en {@code extension}, sin repetirla. */
    public static String withExtension(String base, String extension) {
        String name = base == null ? "" : base.trim();
        if (TextUtils.isEmpty(extension)) {
            return name;
        }
        return endsWith(name, extension) ? name : name + extension;
    }

    /**
     * Deja el documento terminado en {@code extension} y devuelve el nombre final. Si el
     * proveedor agregó una extensión extra (por ejemplo {@code .bpbmeq.json}) se intenta
     * renombrar el documento; si el proveedor no permite renombrar, se conserva el nombre
     * que tenga y se informa ese.
     */
    public static String enforceExtension(
            Context context,
            Uri uri,
            String proposedName,
            String extension
    ) {
        String actual = displayName(context, uri, proposedName);
        if (TextUtils.isEmpty(extension) || endsWith(actual, extension)) {
            return actual;
        }
        String target = trimToExtension(actual, extension);
        if (target == null) {
            target = withExtension(proposedName, extension);
        }
        if (TextUtils.isEmpty(target) || target.equals(actual)) {
            return actual;
        }
        try {
            Uri renamed = DocumentsContract.renameDocument(
                    context.getContentResolver(),
                    uri,
                    target
            );
            if (renamed != null) {
                return target;
            }
        } catch (Exception ignored) {
            // El proveedor no permite renombrar: se informa el nombre real.
        }
        return actual;
    }

    /** Nombre con el que el proveedor guardó el documento, o {@code fallback}. */
    private static String displayName(Context context, Uri uri, String fallback) {
        if (uri == null) {
            return fallback;
        }
        try (Cursor cursor = context.getContentResolver().query(
                uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null,
                null,
                null
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0 && !cursor.isNull(index)) {
                    String name = cursor.getString(index);
                    if (!TextUtils.isEmpty(name)) {
                        return name;
                    }
                }
            }
        } catch (Exception ignored) {
            // Se usa el nombre propuesto.
        }
        return fallback;
    }

    /** Corta {@code name} justo después de {@code extension}, o devuelve {@code null}. */
    private static String trimToExtension(String name, String extension) {
        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(extension)) {
            return null;
        }
        String lowerName = name.toLowerCase(Locale.ROOT);
        int index = lowerName.lastIndexOf(extension.toLowerCase(Locale.ROOT));
        if (index <= 0) {
            return null;
        }
        return name.substring(0, index + extension.length());
    }

    private static boolean endsWith(String name, String extension) {
        if (name == null || extension == null) {
            return false;
        }
        return name.toLowerCase(Locale.ROOT).endsWith(extension.toLowerCase(Locale.ROOT));
    }
}
