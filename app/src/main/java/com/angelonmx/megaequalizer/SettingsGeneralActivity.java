package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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
    private View rowPermissions;
    private View rowCoverage;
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
        rowPermissions = findViewById(R.id.rowPermissions);
        rowCoverage = findViewById(R.id.rowCoverage);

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
        rowPermissions.setOnClickListener(view ->
                startActivity(new Intent(this, PermissionsActivity.class)));
        rowCoverage.setOnClickListener(view ->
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

        bindRow(
                rowPermissions,
                R.string.settings_permissions_row,
                PermissionsActivity.allPermissionsGranted(this)
                        ? R.string.settings_permissions_summary_ok
                        : R.string.settings_permissions_summary_pending
        );
        bindRow(
                rowCoverage,
                R.string.settings_coverage_row,
                repository.isTotalCoverageEnabled()
                        ? R.string.settings_coverage_summary_on
                        : R.string.settings_coverage_summary_off
        );
    }

    private void bindRow(View row, int titleRes, int subtitleRes) {
        if (row == null) {
            return;
        }
        String title = getString(titleRes);
        String subtitle = getString(subtitleRes);
        ((TextView) row.findViewById(R.id.textLinkTitle)).setText(title);
        ((TextView) row.findViewById(R.id.textLinkSubtitle)).setText(subtitle);
        row.setContentDescription(title + ". " + subtitle);
    }
}
