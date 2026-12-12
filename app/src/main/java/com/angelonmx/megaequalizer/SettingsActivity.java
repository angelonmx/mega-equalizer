package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

/** Ajustes: índice de categorías. Cada categoría es su propia pantalla. */
public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setupDrawerToolbar(R.id.nav_settings);

        findViewById(R.id.buttonCategoryGeneral).setOnClickListener(view ->
                startActivity(new Intent(this, SettingsGeneralActivity.class)));
        findViewById(R.id.buttonCategoryAppearance).setOnClickListener(view ->
                startActivity(new Intent(this, SettingsAppearanceActivity.class)));
        findViewById(R.id.buttonCategoryEqualization).setOnClickListener(view ->
                startActivity(new Intent(this, SettingsEqualizationActivity.class)));
        findViewById(R.id.buttonCategoryData).setOnClickListener(view ->
                startActivity(new Intent(this, SettingsDataActivity.class)));
    }
}
