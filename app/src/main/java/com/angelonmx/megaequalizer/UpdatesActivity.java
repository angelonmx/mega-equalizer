package com.angelonmx.megaequalizer;

import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.update.UpdateChecker;
import com.angelonmx.megaequalizer.update.UpdateInfo;
import com.google.android.material.button.MaterialButton;

/** Screen dedicated to checking, downloading and installing app updates with screen-reader announcements. */
public class UpdatesActivity extends BaseActivity {

    private TextView textUpdateState;
    private TextView textTargetVersion;
    private TextView textDownloadArch;
    private TextView textDeviceArch;
    private TextView textChangelog;
    private MaterialButton buttonCheckUpdate;
    private MaterialButton buttonPrimaryUpdateAction;

    private UpdateInfo latestInfo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_updates);
        setupDrawerToolbar(R.id.nav_updates);

        textUpdateState = findViewById(R.id.textUpdateState);
        textTargetVersion = findViewById(R.id.textTargetVersion);
        textDownloadArch = findViewById(R.id.textDownloadArch);
        textDeviceArch = findViewById(R.id.textDeviceArch);
        textChangelog = findViewById(R.id.textChangelog);
        buttonCheckUpdate = findViewById(R.id.buttonCheckUpdate);
        buttonPrimaryUpdateAction = findViewById(R.id.buttonPrimaryUpdateAction);

        bindDeviceArchitecture();

        buttonCheckUpdate.setOnClickListener(v -> startSearchForUpdate());
        buttonPrimaryUpdateAction.setOnClickListener(v -> {
            if (latestInfo != null) {
                UpdateChecker.download(this, latestInfo);
                buttonPrimaryUpdateAction.setVisibility(View.GONE);
            }
        });

        startSearchForUpdate();
    }

    private void bindDeviceArchitecture() {
        String abi = Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0
                ? Build.SUPPORTED_ABIS[0]
                : Build.CPU_ABI;
        textDeviceArch.setText(getString(R.string.update_device_arch_format, abi));
    }

    private void startSearchForUpdate() {
        String searchingText = getString(R.string.updates_status_searching);
        textUpdateState.setText(searchingText);
        announce(searchingText);
        buttonPrimaryUpdateAction.setVisibility(View.GONE);

        UpdateChecker.check(this, (info, errorMessage) -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (errorMessage != null && info == null) {
                String err = getString(R.string.updates_status_error);
                textUpdateState.setText(err);
                announce(err);
                return;
            }
            latestInfo = info;
            if (info != null) {
                String available = getString(R.string.updates_status_available_format, info.versionName);
                textUpdateState.setText(available);
                announce(available);

                textTargetVersion.setText(getString(
                        R.string.update_target_version_format,
                        info.versionName,
                        info.versionCode
                ));
                String arch = UpdateChecker.selectedAbi(info);
                textDownloadArch.setText(getString(R.string.update_download_arch_format, arch));
                String changelog = !TextUtils.isEmpty(info.notes)
                        ? UpdateChecker.plainNotes(info.notes)
                        : getString(R.string.app_name) + " " + info.versionName;
                textChangelog.setText(changelog);

                buttonPrimaryUpdateAction.setText(R.string.update_action_update);
                buttonPrimaryUpdateAction.setVisibility(View.VISIBLE);
            } else {
                String upToDate = getString(R.string.updates_status_up_to_date);
                textUpdateState.setText(upToDate);
                announce(upToDate);
                textTargetVersion.setText(getString(
                        R.string.update_target_version_format,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE
                ));
                textDownloadArch.setText("");
                textChangelog.setText("");
            }
        });
    }

}
