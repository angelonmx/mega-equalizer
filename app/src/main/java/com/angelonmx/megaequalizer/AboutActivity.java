package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.util.AccessibilityUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Dedicated screen displaying version details, audio notes, repository, privacy policy and license. */
public class AboutActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        setupDrawerToolbar(R.id.nav_about);

        TextView textVersion = findViewById(R.id.textAboutVersion);
        textVersion.setText(getString(
                R.string.version_current_format,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE
        ));

        MaterialButton buttonRepo = findViewById(R.id.buttonAboutRepo);
        MaterialButton buttonPrivacy = findViewById(R.id.buttonAboutPrivacy);
        MaterialButton buttonLicense = findViewById(R.id.buttonAboutLicense);

        buttonRepo.setOnClickListener(v ->
                AccessibilityUtils.openUrl(this, BuildConfig.PROJECT_URL));
        buttonPrivacy.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.about_privacy)
                .setMessage(R.string.about_privacy_text)
                .setPositiveButton(R.string.close, null)
                .show());
        buttonLicense.setOnClickListener(v -> startActivity(new Intent(this, LicenseActivity.class)));
    }
}
