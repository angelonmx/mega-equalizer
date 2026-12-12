package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

/** Ajustes: índice de categorías. Cada categoría es su propia pantalla. */
public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setupDrawerToolbar(R.id.nav_settings);

        bindLink(
                R.id.rowCategoryGeneral,
                R.string.settings_category_general,
                R.string.settings_category_general_description,
                SettingsGeneralActivity.class
        );
        bindLink(
                R.id.rowCategoryAppearance,
                R.string.settings_category_appearance,
                R.string.settings_category_appearance_description,
                SettingsAppearanceActivity.class
        );
        bindLink(
                R.id.rowCategoryEqualization,
                R.string.settings_category_equalization,
                R.string.settings_category_equalization_description,
                SettingsEqualizationActivity.class
        );
        bindLink(
                R.id.rowCategoryData,
                R.string.settings_category_data,
                R.string.settings_category_data_description,
                SettingsDataActivity.class
        );
    }

    private void bindLink(int rowId, int titleRes, int subtitleRes, Class<?> target) {
        View row = findViewById(rowId);
        if (row == null) {
            return;
        }
        ((TextView) row.findViewById(R.id.textLinkTitle)).setText(titleRes);
        ((TextView) row.findViewById(R.id.textLinkSubtitle)).setText(subtitleRes);
        row.setContentDescription(getString(titleRes) + ". " + getString(subtitleRes));
        row.setOnClickListener(view -> startActivity(new Intent(this, target)));
    }
}
