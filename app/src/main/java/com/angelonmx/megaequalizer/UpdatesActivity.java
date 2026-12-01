package com.angelonmx.megaequalizer;

import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.update.UpdateChecker;
import com.angelonmx.megaequalizer.update.UpdateInfo;
import com.angelonmx.megaequalizer.util.NativeAbi;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;

/** Accessible update status, architecture details and in-screen download progress. */
public class UpdatesActivity extends BaseActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable progressPoll = this::readDownloadProgress;

    private TextView textUpdateState;
    private TextView textTargetVersion;
    private TextView textDownloadArch;
    private TextView textDeviceArch;
    private TextView textChangelog;
    private ProgressBar progressDownload;
    private TextView textDownloadProgress;
    private MaterialButton buttonCheckUpdate;
    private MaterialButton buttonPrimaryUpdateAction;

    private UpdateInfo latestInfo;
    private long downloadId = -1L;
    private int lastAnnouncedPercent = -10;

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
        progressDownload = findViewById(R.id.progressDownload);
        textDownloadProgress = findViewById(R.id.textDownloadProgress);
        buttonCheckUpdate = findViewById(R.id.buttonCheckUpdate);
        buttonPrimaryUpdateAction = findViewById(R.id.buttonPrimaryUpdateAction);

        bindDeviceArchitecture();
        buttonCheckUpdate.setOnClickListener(v -> startSearchForUpdate());
        buttonPrimaryUpdateAction.setOnClickListener(v -> {
            if (UpdateChecker.hasReadyUpdate(this)) {
                UpdateChecker.promptReadyUpdate(this);
            } else if (latestInfo != null) {
                startDownload(latestInfo);
            }
        });
        startSearchForUpdate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateChecker.reconcilePendingDownload(this);
        watchPendingDownload();
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(progressPoll);
        super.onStop();
    }

    private void bindDeviceArchitecture() {
        String abi = Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0
                ? TextUtils.join(", ", Build.SUPPORTED_ABIS)
                : Build.CPU_ABI;
        textDeviceArch.setText(getString(
                R.string.update_device_arch_format,
                abi + " · " + NativeAbi.get()
        ));
    }

    private void startSearchForUpdate() {
        String searchingText = getString(R.string.updates_status_searching);
        textUpdateState.setText(searchingText);
        announce(searchingText);
        buttonCheckUpdate.setEnabled(false);
        progressDownload.setVisibility(View.GONE);
        textDownloadProgress.setVisibility(View.GONE);
        buttonPrimaryUpdateAction.setVisibility(View.GONE);

        UpdateChecker.check(this, (info, errorMessage) -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            buttonCheckUpdate.setEnabled(true);
            if (UpdateChecker.hasReadyUpdate(this)) {
                showReadyToInstall();
                return;
            }
            if (info != null) {
                latestInfo = info;
            }
            if (hasPendingDownload()) {
                if (info != null) {
                    showUpdateDetails(info);
                } else {
                    showPendingUpdateDetails();
                }
                watchPendingDownload();
                return;
            }
            if (errorMessage != null && info == null) {
                if (!UpdateChecker.ERROR_CHECKING.equals(errorMessage)) {
                    showStatus(R.string.updates_status_error);
                }
                return;
            }
            if (info != null) {
                showUpdateDetails(info);
                watchPendingDownload();
            } else if (errorMessage == null) {
                showStatus(R.string.updates_status_up_to_date);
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

    private void showUpdateDetails(UpdateInfo info) {
        String available = getString(
                R.string.updates_status_available_format,
                info.versionName
        );
        textUpdateState.setText(available);
        announce(available);
        textTargetVersion.setText(getString(
                R.string.update_target_version_format,
                info.versionName,
                info.versionCode
        ));
        UpdateInfo.Asset asset = UpdateChecker.selectAsset(info);
        String architecture = asset == null
                ? getString(R.string.not_available)
                : UpdateChecker.selectedAbi(info) + " (" + asset.name + ")";
        textDownloadArch.setText(getString(
                R.string.update_download_arch_format,
                architecture
        ));
        textChangelog.setText(TextUtils.isEmpty(info.notes)
                ? getString(R.string.app_name) + " " + info.versionName
                : UpdateChecker.plainNotes(info.notes));
        buttonPrimaryUpdateAction.setText(R.string.update_action_update);
        buttonPrimaryUpdateAction.setVisibility(View.VISIBLE);
    }

    private void startDownload(UpdateInfo info) {
        if (UpdateChecker.selectAsset(info) == null) {
            showStatus(R.string.update_no_compatible_asset);
            return;
        }
        downloadId = -1L;
        lastAnnouncedPercent = -10;
        progressDownload.setVisibility(View.VISIBLE);
        progressDownload.setIndeterminate(true);
        textDownloadProgress.setVisibility(View.VISIBLE);
        textDownloadProgress.setText(getString(R.string.update_download_progress_waiting));
        buttonPrimaryUpdateAction.setEnabled(false);
        if (!UpdateChecker.download(this, info)) {
            showDownloadFailed();
            return;
        }
        watchPendingDownload();
    }

    private void watchPendingDownload() {
        handler.removeCallbacks(progressPoll);
        if (UpdateChecker.hasReadyUpdate(this)) {
            showReadyToInstall();
            return;
        }
        downloadId = UpdateChecker.pending(this).getLong(UpdateChecker.KEY_DOWNLOAD_ID, -1L);
        if (downloadId < 0) {
            return;
        }
        textUpdateState.setText(R.string.update_downloading_title);
        if (latestInfo == null) {
            showPendingUpdateDetails();
        }
        buttonPrimaryUpdateAction.setEnabled(false);
        progressDownload.setVisibility(View.VISIBLE);
        textDownloadProgress.setVisibility(View.VISIBLE);
        if (TextUtils.isEmpty(textDownloadProgress.getText())) {
            textDownloadProgress.setText(R.string.update_download_progress_waiting);
        }
        readDownloadProgress();
    }

    private boolean hasPendingDownload() {
        return UpdateChecker.pending(this)
                .getLong(UpdateChecker.KEY_DOWNLOAD_ID, -1L) >= 0;
    }

    private void showPendingUpdateDetails() {
        SharedPreferences preferences = UpdateChecker.pending(this);
        String version = preferences.getString(UpdateChecker.KEY_VERSION, "");
        int versionCode = preferences.getInt(UpdateChecker.KEY_VERSION_CODE, 0);
        if (!TextUtils.isEmpty(version)) {
            textTargetVersion.setText(getString(
                    R.string.update_target_version_format,
                    version,
                    versionCode
            ));
        }
        String abi = preferences.getString(
                UpdateChecker.KEY_ABI,
                getString(R.string.not_available)
        );
        textDownloadArch.setText(getString(R.string.update_download_arch_format, abi));
        textChangelog.setText(preferences.getString(UpdateChecker.KEY_NOTES, ""));
    }

    private void readDownloadProgress() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (UpdateChecker.hasReadyUpdate(this)) {
            showReadyToInstall();
            return;
        }
        if (downloadId < 0) {
            downloadId = UpdateChecker.pending(this)
                    .getLong(UpdateChecker.KEY_DOWNLOAD_ID, -1L);
        }
        if (downloadId < 0) {
            return;
        }
        DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (manager == null) {
            showDownloadFailed();
            return;
        }
        try (Cursor cursor = manager.query(
                new DownloadManager.Query().setFilterById(downloadId))) {
            if (cursor == null || !cursor.moveToFirst()) {
                handler.postDelayed(progressPoll, 1000L);
                return;
            }
            int status = cursor.getInt(
                    cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
            );
            if (status == DownloadManager.STATUS_FAILED) {
                showDownloadFailed();
                return;
            }
            long downloaded = Math.max(0L, cursor.getLong(cursor.getColumnIndexOrThrow(
                    DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR
            )));
            long total = Math.max(0L, cursor.getLong(cursor.getColumnIndexOrThrow(
                    DownloadManager.COLUMN_TOTAL_SIZE_BYTES
            )));
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                progressDownload.setIndeterminate(false);
                progressDownload.setProgress(100);
                textDownloadProgress.setText(getString(
                        R.string.update_progress_label_format,
                        100,
                        formatSize(downloaded),
                        formatSize(total)
                ));
            } else if (total > 0) {
                int percent = (int) Math.min(100L, downloaded * 100L / total);
                progressDownload.setIndeterminate(false);
                progressDownload.setProgress(percent);
                progressDownload.setContentDescription(getString(
                        R.string.updates_status_downloading_format,
                        percent
                ));
                if (percent >= lastAnnouncedPercent + 10 || percent == 100) {
                    lastAnnouncedPercent = percent;
                    textUpdateState.setText(getString(
                            R.string.updates_status_downloading_format,
                            percent
                    ));
                    textDownloadProgress.setText(getString(
                            R.string.update_progress_label_format,
                            percent,
                            formatSize(downloaded),
                            formatSize(total)
                    ));
                }
            } else {
                progressDownload.setIndeterminate(true);
                textUpdateState.setText(R.string.update_downloading_title);
                textDownloadProgress.setText(getString(
                        R.string.update_download_progress_indeterminate,
                        formatSize(downloaded)
                ));
            }
        } catch (RuntimeException error) {
            showDownloadFailed();
            return;
        }
        handler.postDelayed(progressPoll, 1000L);
    }

    private void showReadyToInstall() {
        handler.removeCallbacks(progressPoll);
        progressDownload.setVisibility(View.VISIBLE);
        progressDownload.setIndeterminate(false);
        progressDownload.setProgress(100);
        textDownloadProgress.setVisibility(View.VISIBLE);
        String version = UpdateChecker.pending(this)
                .getString(UpdateChecker.KEY_READY_VERSION, "");
        String message = TextUtils.isEmpty(version)
                ? getString(R.string.updates_status_completed_format, BuildConfig.VERSION_NAME)
                : getString(R.string.updates_status_completed_format, version);
        textUpdateState.setText(message);
        textDownloadProgress.setText(message);
        announce(message);
        buttonPrimaryUpdateAction.setText(R.string.update_action_install);
        buttonPrimaryUpdateAction.setEnabled(true);
        buttonPrimaryUpdateAction.setVisibility(View.VISIBLE);
    }

    private void showDownloadFailed() {
        handler.removeCallbacks(progressPoll);
        buttonPrimaryUpdateAction.setText(R.string.update_action_update);
        buttonPrimaryUpdateAction.setEnabled(true);
        buttonPrimaryUpdateAction.setVisibility(latestInfo == null ? View.GONE : View.VISIBLE);
        textDownloadProgress.setVisibility(View.VISIBLE);
        textDownloadProgress.setText(R.string.update_download_failed);
        showStatus(R.string.updates_status_error);
    }

    private void showStatus(int resourceId) {
        String message = getString(resourceId);
        textUpdateState.setText(message);
        announce(message);
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.getDefault(), "%.1f KB", kb);
        }
        return String.format(Locale.getDefault(), "%.1f MB", kb / 1024.0);
    }
}
