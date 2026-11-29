package com.angelonmx.megaequalizer;

import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

/** Displays the app's privacy policy. */
public class PrivacyPolicyActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy_policy);
        setupBackToolbar();
        TextView textPrivacyPolicy = findViewById(R.id.textPrivacyPolicy);
        textPrivacyPolicy.setText(R.string.about_privacy_text);
    }
}
