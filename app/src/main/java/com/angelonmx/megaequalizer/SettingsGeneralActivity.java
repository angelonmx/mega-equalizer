package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Ajustes › General: servicio, permisos, anuncios, cobertura total y actualización automática. */
public class SettingsGeneralActivity extends BaseActivity {

    private PresetRepository repository;
    private MaterialSwitch switchEqualizerEnabled;
    private MaterialSwitch switchStartOnBoot;
    private MaterialSwitch switchAnnouncements;
    private MaterialSwitch switchAutoUpdate;
    private TextView textCoverageSummary;
    private boolean binding;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_general);
        repository = PresetRepository.get(this);
        setupCategoryToolbar(R.string.settings_category_general);

        switchEqualizerEnabled = findViewById(R.id.switchEqualizerEnabled);
        switchStartOnBoot = findViewById(R.id.switchStartOnBoot);
        switchAnnouncements = findViewById(R.id.switchAnnouncements);
        switchAutoUpdate = findViewById(R.id.switchAutoUpdate);
        textCoverageSummary = findViewById(R.id.textCoverageSummary);

        switchEqualizerEnabled.setOnCheckedChangeListener((button, checked) -> {
            if (binding) {
                return;
            }
            if (checked) {
                repository.setEnabled(true);
                EqualizerService.start(this);
            } else {
                EqualizerService.requestStop(this);
            }
        });
        switchStartOnBoot.setOnCheckedChangeListener((button, checked) -> {
            if (!binding) {
                repository.setStartOnBootEnabled(checked);
            }
        });
        switchAnnouncements.setOnCheckedChangeListener((button, checked) -> {
            if (!binding) {
                repository.setVerboseAnnouncements(checked);
            }
        });
        switchAutoUpdate.setOnCheckedChangeListener((button, checked) -> {
            if (!binding) {
                repository.setAutoUpdateEnabled(checked);
            }
        });
        findViewById(R.id.buttonPermissions).setOnClickListener(view ->
                startActivity(new Intent(this, PermissionsActivity.class)));
        findViewById(R.id.buttonCoverage).setOnClickListener(view ->
                startActivity(new Intent(this, TotalCoverageActivity.class)));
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
        binding = true;
        switchEqualizerEnabled.setChecked(repository.isEnabled());
        switchStartOnBoot.setChecked(repository.isStartOnBootEnabled());
        switchAnnouncements.setChecked(repository.isVerboseAnnouncements());
        switchAutoUpdate.setChecked(repository.isAutoUpdateEnabled());
        binding = false;

        textCoverageSummary.setText(repository.isTotalCoverageEnabled()
                ? R.string.settings_coverage_summary_on
                : R.string.settings_coverage_summary_off);
    }
}
