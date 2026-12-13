package com.angelonmx.megaequalizer.util;

import android.app.Activity;
import android.text.TextUtils;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.angelonmx.megaequalizer.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Diálogo para ponerle nombre al archivo antes de exportar o compartir.
 *
 * <p>Se usa con los grupos de presets y con la copia de configuración completa. Un preset
 * individual no lo necesita: ya trae su nombre.</p>
 */
public final class ExportNameDialog {

    /** Recibe el nombre final del archivo, ya con su extensión. */
    public interface Callback {
        void onName(String fileName);
    }

    private ExportNameDialog() {
    }

    public static void show(
            Activity activity,
            int titleRes,
            int hintRes,
            String defaultBaseName,
            String extension,
            Callback callback
    ) {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setHint(hintRes);
        input.setText(defaultBaseName == null ? "" : defaultBaseName);
        input.setSelectAllOnFocus(true);
        int padding = activity.getResources().getDimensionPixelSize(R.dimen.space_m);
        input.setPadding(padding, padding, padding, padding);

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(titleRes)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String typed = input.getText() == null ? "" : input.getText().toString();
                    String base = ExportNames.safeBaseName(typed, "");
                    if (TextUtils.isEmpty(base)) {
                        input.setError(activity.getString(R.string.export_all_filename_empty));
                        return;
                    }
                    dialog.dismiss();
                    callback.onName(ExportNames.withExtension(base, extension));
                }));
        dialog.show();
    }
}
