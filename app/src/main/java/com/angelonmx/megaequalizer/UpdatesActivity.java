package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.update.UpdateChecker;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.util.Locale;

/** Screen dedicated to checking, downloading and installing app updates with screen-reader announcements. */
public class UpdatesActivity extends BaseActivity {

    private PresetRepository repository;
    private UpdateChecker updateChecker;

    private TextView textUpdateState;
    private TextView textTargetVersion;
    private TextView textDownloadArch;
    private TextView textDeviceArch;
    private TextView textChangelog;
    private ProgressBar progressDownload;
    private TextView textDownloadProgress;
    private MaterialButton buttonCheckUpdate;
    private MaterialButton buttonPrimaryUpdateAction;

    private UpdateChecker.UpdateInfo latestInfo;
    private File downloadedApk;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_updates);
        setupDrawerToolbar(R.id.nav_updates);

        repository = new PresetRepository(this);
        updateChecker = new UpdateChecker(this, repository);

        textUpdateState = findViewById(R.id.textUpdateState);
        textTargetVersion = findViewById(R.id.textTargetVersion);
        textDownloadArch = findViewById(R.id.textDownloadArch);
        textDeviceArch = findViewById(R.id.textDeviceArch);
        textChangelog = findViewById(R.id.textChangelog);
        progressDownload = findViewById(R.id.progressDownload);
        textDownloadProgress = findViewById(R.id.textDownloadProgress);
        buttonCheckUpdate = findViewById(R.id.buttonCheckUpdate);
        buttonPrimaryUpdateAction = findViewById(R.id.buttonPrimaryUpdateAction);

        bindDeviceArchitecture();

        buttonCheckUpdate.setOnClickListener(v -> startSearchForUpdate());
        buttonPrimaryUpdateAction.setOnClickListener(v -> {
            if (downloadedApk != null && downloadedApk.exists()) {
                installDownloadedApk(downloadedApk);
            } else if (latestInfo != null) {
                startDownload(latestInfo);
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
        progressDownload.setVisibility(View.GONE);
        textDownloadProgress.setVisibility(View.GONE);
        buttonPrimaryUpdateAction.setVisibility(View.GONE);

        updateChecker.checkForUpdates(true, new UpdateChecker.Callback() {
            @Override
            public void onResult(@Nullable UpdateChecker.UpdateInfo info, @Nullable String errorMessage) {
                runOnUiThread(() -> {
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
                    if (info != null && info.hasUpdate) {
                        String available = getString(R.string.updates_status_available_format, info.versionName);
                        textUpdateState.setText(available);
                        announce(available);

                        textTargetVersion.setText(getString(
                                R.string.update_target_version_format,
                                info.versionName,
                                info.versionCode
                        ));
                        String arch = info.architecture != null && !info.architecture.isEmpty()
                                ? info.architecture
                                : (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0
                                ? Build.SUPPORTED_ABIS[0] : "universal");
                        textDownloadArch.setText(getString(R.string.update_download_arch_format, arch));
                        textChangelog.setText(info.changelog != null && !info.changelog.isEmpty()
                                ? info.changelog
                                : getString(R.string.app_name) + " " + info.versionName);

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
        });
    }

    private void startDownload(UpdateChecker.UpdateInfo info) {
        progressDownload.setVisibility(View.VISIBLE);
        progressDownload.setProgress(0);
        textDownloadProgress.setVisibility(View.VISIBLE);
        String startMsg = getString(R.string.updates_status_downloading_format, 0);
        textUpdateState.setText(startMsg);
        announce(startMsg);

        updateChecker.downloadUpdate(info, new UpdateChecker.DownloadCallback() {
            @Override
            public void onProgress(int percent, long downloadedBytes, long totalBytes) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    progressDownload.setProgress(percent);
                    String status = getString(R.string.updates_status_downloading_format, percent);
                    textUpdateState.setText(status);
                    textDownloadProgress.setText(getString(
                            R.string.update_progress_label_format,
                            percent,
                            formatSize(downloadedBytes),
                            formatSize(totalBytes)
                    ));
                });
            }

            @Override
            public void onComplete(File apkFile) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    downloadedApk = apkFile;
                    progressDownload.setProgress(100);
                    String done = getString(R.string.updates_status_completed_format, info.versionName);
                    textUpdateState.setText(done);
                    announce(done);
                    buttonPrimaryUpdateAction.setText(R.string.update_action_install);
                    buttonPrimaryUpdateAction.setVisibility(View.VISIBLE);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    String err = getString(R.string.updates_status_error);
                    textUpdateState.setText(err);
                    announce(err);
                });
            }
        });
    }

    private void installDownloadedApk(File apkFile) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        Uri uri = androidx.core.content.FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                apkFile
        );
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) {
            return "0 B";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.US, "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        return String.format(Locale.US, "%.1f MB", mb);
    }
}
