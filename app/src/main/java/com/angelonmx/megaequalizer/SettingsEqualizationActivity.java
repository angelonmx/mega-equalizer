package com.angelonmx.megaequalizer;

import android.os.Bundle;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

/** Ajustes › Ecualización: cantidad de bandas, rango de ganancia y aumento de decibelios. */
public class SettingsEqualizationActivity extends BaseActivity {

    private PresetRepository repository;
    private TextView textBandCount;
    private TextView textGainRange;
    private TextView textGainStep;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_equalization);
        repository = PresetRepository.get(this);
        setupCategoryToolbar(R.string.settings_category_equalization);

        textBandCount = findViewById(R.id.textBandCount);
        textGainRange = findViewById(R.id.textGainRange);
        textGainStep = findViewById(R.id.textGainStep);
        findViewById(R.id.buttonBandCount).setOnClickListener(view -> showBandCountDialog());
        findViewById(R.id.buttonGainRange).setOnClickListener(view -> showGainRangeDialog());
        findViewById(R.id.buttonGainStep).setOnClickListener(view -> showGainStepDialog());
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        if (repository == null) {
            return;
        }
        textBandCount.setText(getString(
                R.string.band_count_value_format,
                repository.getBandCount()
        ));
        textGainRange.setText(getString(
                R.string.gain_range_value_format,
                repository.getGainRangeDb()
        ));
        textGainStep.setText(getString(
                R.string.gain_step_value_format,
                stepLabel(repository.getGainStepDb())
        ));
    }

    private void showBandCountDialog() {
        NumberPicker picker = new NumberPicker(this);
        picker.setMinValue(Preset.MIN_BANDS);
        picker.setMaxValue(Preset.MAX_BANDS);
        picker.setValue(repository.getBandCount());
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.band_count_dialog_title)
                .setView(picker)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    repository.setBandCount(picker.getValue());
                    EqualizerService.requestRefresh(this);
                    String message = getString(
                            R.string.band_count_changed_format,
                            picker.getValue()
                    );
                    textBandCount.setText(getString(
                            R.string.band_count_value_format,
                            picker.getValue()
                    ));
                    announce(message);
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showGainRangeDialog() {
        final int[] values = {6, 9, 12, 15};
        String[] labels = new String[values.length];
        int current = repository.getGainRangeDb();
        int checked = 2;
        for (int i = 0; i < values.length; i++) {
            labels[i] = getString(R.string.gain_range_value_format, values[i]);
            if (values[i] == current) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.gain_range_dialog_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    repository.setGainRangeDb(values[which]);
                    textGainRange.setText(getString(
                            R.string.gain_range_value_format,
                            values[which]
                    ));
                    announce(getString(R.string.gain_range_changed_format, values[which]));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** dB step of every subir/bajar press in the editor, 0.1 to 1 dB. */
    private void showGainStepDialog() {
        final float[] values = {0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1f};
        String[] labels = new String[values.length];
        float current = repository.getGainStepDb();
        int checked = 4;
        for (int i = 0; i < values.length; i++) {
            labels[i] = getString(R.string.gain_step_value_format, stepLabel(values[i]));
            if (Math.abs(values[i] - current) < 0.001f) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.gain_step_dialog_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    repository.setGainStepDb(values[which]);
                    String message = getString(
                            R.string.gain_step_changed_format,
                            stepLabel(values[which])
                    );
                    textGainStep.setText(getString(
                            R.string.gain_step_value_format,
                            stepLabel(values[which])
                    ));
                    announce(message);
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String stepLabel(float stepDb) {
        return String.format(Locale.getDefault(), "%.1f", stepDb);
    }
}
