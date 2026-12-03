package com.angelonmx.megaequalizer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;

import com.angelonmx.megaequalizer.data.PpqFormat;
import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.EqualizerService;
import com.angelonmx.megaequalizer.ui.BandControlView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Creates and edits a twenty-band preset. Device assignment lives in the Devices screen. */
public class PresetEditorActivity extends BaseActivity {

    public static final String EXTRA_PRESET_ID = "preset_id";
    public static final String EXTRA_INITIAL_NAME = "initial_name";

    private static final int[] BAND_VISIBLE_LABELS = {
            R.string.band_short_20,
            R.string.band_short_30,
            R.string.band_short_45,
            R.string.band_short_65,
            R.string.band_short_100,
            R.string.band_short_150,
            R.string.band_short_220,
            R.string.band_short_320,
            R.string.band_short_470,
            R.string.band_short_700,
            R.string.band_short_1k,
            R.string.band_short_1500,
            R.string.band_short_2200,
            R.string.band_short_3200,
            R.string.band_short_4700,
            R.string.band_short_6800,
            R.string.band_short_10k,
            R.string.band_short_13500,
            R.string.band_short_17k,
            R.string.band_short_20k
    };

    private static final int[] BAND_ACCESSIBLE_LABELS = {
            R.string.frequency_20,
            R.string.frequency_30,
            R.string.frequency_45,
            R.string.frequency_65,
            R.string.frequency_100,
            R.string.frequency_150,
            R.string.frequency_220,
            R.string.frequency_320,
            R.string.frequency_470,
            R.string.frequency_700,
            R.string.frequency_1k,
            R.string.frequency_1500,
            R.string.frequency_2200,
            R.string.frequency_3200,
            R.string.frequency_4700,
            R.string.frequency_6800,
            R.string.frequency_10k,
            R.string.frequency_13500,
            R.string.frequency_17k,
            R.string.frequency_20k
    };

    private static final float[][] TEMPLATE_GAINS = {
            {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {8, 8, 7, 6.5f, 5.5f, 4.5f, 3, 2, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.5f, 1, 2, 3, 4, 5, 6, 6.5f, 7, 7},
            {-6, -5, -4, -3, -2, -1, 0, 1, 2, 3, 4, 4, 3.5f, 3, 2, 1, 0, -1, -2, -3},
            {-3, -2.5f, -2, -1.5f, -1, -0.5f, 0, 0.5f, 1, 1.5f, 2.5f, 3, 3.5f, 3, 2, 1, 0.5f, 0, -0.5f, -1}
    };

    private PresetRepository repository;
    private Preset preset;
    private String presetId;
    private boolean isNew;
    private boolean loading = true;
    private boolean dirty;
    private boolean saved;
    private boolean previewStarted;
    private final Handler previewHandler = new Handler(Looper.getMainLooper());
    private final Runnable previewRunnable = this::applyPreview;

    private TextInputLayout nameLayout;
    private TextInputEditText editName;
    private BandControlView preampControl;
    private final List<BandControlView> bandControls = new ArrayList<>();

    private MaterialSwitch switchEqualizer;
    private MaterialSwitch switchBassBoost;
    private MaterialSwitch switchReverb;
    private SeekBar seekBassBoost;
    private TextView textBassBoostValue;
    private MaterialButton buttonReverbPreset;
    private int currentReverbPreset = 1;

    private static final int[] REVERB_PRESET_VALUES = {1, 2, 3, 4, 5, 6};
    private static final int[] REVERB_PRESET_LABELS = {
            R.string.reverb_preset_small_room,
            R.string.reverb_preset_medium_room,
            R.string.reverb_preset_large_room,
            R.string.reverb_preset_medium_hall,
            R.string.reverb_preset_large_hall,
            R.string.reverb_preset_plate
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preset_editor);
        repository = PresetRepository.get(this);
        repository.getBandCount();

        MaterialToolbar toolbar = setupBackToolbar();
        toolbar.setOnMenuItemClickListener(this::onMenuItemClick);

        presetId = getIntent().getStringExtra(EXTRA_PRESET_ID);
        Preset existing = repository.getPreset(presetId);
        isNew = existing == null;
        preset = isNew ? new Preset() : existing.copy();
        if (isNew) {
            // Every effect starts deactivated; each switch expands its own settings.
            preset.equalizerEnabled = false;
            preset.bassBoostEnabled = false;
            preset.reverbEnabled = false;
        }
        preset.ensureBandCount(repository.getBandCount());
        if (isNew) {
            presetId = null;
        }
        toolbar.setTitle(isNew ? R.string.new_preset_title : R.string.edit_preset_title);

        nameLayout = findViewById(R.id.nameLayout);
        editName = findViewById(R.id.editName);
        if (isNew) {
            preset.name = getIntent().getStringExtra(EXTRA_INITIAL_NAME);
            if (preset.name == null) {
                preset.name = "";
            }
        }
        editName.setText(preset.name);
        switchEqualizer = findViewById(R.id.switchEqualizer);
        switchBassBoost = findViewById(R.id.switchBassBoost);
        switchReverb = findViewById(R.id.switchReverb);
        seekBassBoost = findViewById(R.id.seekBassBoost);
        textBassBoostValue = findViewById(R.id.textBassBoostValue);
        buttonReverbPreset = findViewById(R.id.buttonReverbPreset);

        switchEqualizer.setChecked(preset.equalizerEnabled);
        switchBassBoost.setChecked(preset.bassBoostEnabled);
        switchReverb.setChecked(preset.reverbEnabled);
        seekBassBoost.setProgress(preset.bassBoostStrength / 10);
        currentReverbPreset = preset.reverbPreset >= 1 ? preset.reverbPreset : 1;
        updateBassBoostLabel();
        updateReverbButton();
        updateEffectVisibility();

        buildControls();
        applyGainRange();

        editName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!loading) {
                    dirty = true;
                    nameLayout.setError(null);
                    schedulePreview();
                }
            }
        });

        switchEqualizer.setOnCheckedChangeListener((button, checked) -> {
            updateEffectVisibility();
            if (!loading) {
                dirty = true;
                announceEffect(getString(R.string.editor_equalizer_switch), checked);
                schedulePreview();
            }
        });
        switchBassBoost.setOnCheckedChangeListener((button, checked) -> {
            updateEffectVisibility();
            if (!loading) {
                dirty = true;
                announceEffect(getString(R.string.editor_bass_boost_switch), checked);
                schedulePreview();
            }
        });
        switchReverb.setOnCheckedChangeListener((button, checked) -> {
            updateEffectVisibility();
            if (!loading) {
                dirty = true;
                announceEffect(getString(R.string.editor_reverb_switch), checked);
                schedulePreview();
            }
        });
        seekBassBoost.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateBassBoostLabel();
                if (fromUser && !loading) {
                    dirty = true;
                    schedulePreview();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (!loading) {
                    announce(getString(R.string.editor_bass_boost_strength_format, seekBar.getProgress()));
                }
            }
        });
        buttonReverbPreset.setOnClickListener(view -> showReverbPresetPicker());
        findViewById(R.id.buttonResetEqualizer).setOnClickListener(view -> resetEqualizer());
        findViewById(R.id.buttonResetBassBoost).setOnClickListener(view -> {
            seekBassBoost.setProgress(50);
            dirty = true;
            announce(getString(R.string.effect_reset_format, getString(R.string.editor_bass_boost_switch)));
            schedulePreview();
        });
        findViewById(R.id.buttonResetReverb).setOnClickListener(view -> {
            currentReverbPreset = 1;
            updateReverbButton();
            dirty = true;
            announce(getString(R.string.effect_reset_format, getString(R.string.editor_reverb_switch)));
            schedulePreview();
        });
        findViewById(R.id.buttonTemplate).setOnClickListener(view -> showTemplates());
        findViewById(R.id.buttonImportClipboard).setOnClickListener(view -> importFromClipboard());
        findViewById(R.id.buttonSave).setOnClickListener(view -> savePreset());
        findViewById(R.id.buttonCategoryEqualizer).setOnClickListener(view ->
                scrollToSection(R.id.switchEqualizer));
        findViewById(R.id.buttonCategoryEffects).setOnClickListener(view ->
                scrollToSection(R.id.sectionEffects));

        MaterialButton deleteButton = findViewById(R.id.buttonDelete);
        deleteButton.setVisibility(isNew ? View.GONE : View.VISIBLE);
        deleteButton.setOnClickListener(view -> confirmDelete());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBack();
            }
        });

        loading = false;
        dirty = false;
    }

    @Override
    protected void onDestroy() {
        previewHandler.removeCallbacksAndMessages(null);
        if (previewStarted) {
            EqualizerService.clearPreview(this);
        }
        super.onDestroy();
    }

    private void scrollToSection(int sectionId) {
        View section = findViewById(sectionId);
        View scroll = findViewById(R.id.editorScroll);
        if (section != null && scroll != null) {
            ((android.widget.ScrollView) scroll).smoothScrollTo(0, section.getTop());
            if (section instanceof TextView) {
                announce(((TextView) section).getText());
            }
        }
    }

    private void updateEffectVisibility() {
        View equalizerSection = findViewById(R.id.containerEqualizerSection);
        if (equalizerSection != null) {
            equalizerSection.setVisibility(switchEqualizer.isChecked() ? View.VISIBLE : View.GONE);
        }
        View bassBoostSection = findViewById(R.id.containerBassBoost);
        if (bassBoostSection != null) {
            bassBoostSection.setVisibility(switchBassBoost.isChecked() ? View.VISIBLE : View.GONE);
        }
        View reverbSection = findViewById(R.id.containerReverb);
        if (reverbSection != null) {
            reverbSection.setVisibility(switchReverb.isChecked() ? View.VISIBLE : View.GONE);
        }
    }

    private void announceEffect(String effectName, boolean enabled) {
        announce(getString(
                R.string.editor_effect_announcement,
                effectName,
                enabled ? getString(R.string.yes) : getString(R.string.no)
        ));
    }

    private void updateBassBoostLabel() {
        textBassBoostValue.setText(getString(
                R.string.editor_bass_boost_strength_format,
                seekBassBoost.getProgress()
        ));
    }

    private void updateReverbButton() {
        buttonReverbPreset.setText(reverbPresetLabel(currentReverbPreset));
    }

    private String reverbPresetLabel(int value) {
        for (int i = 0; i < REVERB_PRESET_VALUES.length; i++) {
            if (REVERB_PRESET_VALUES[i] == value) {
                return getString(REVERB_PRESET_LABELS[i]);
            }
        }
        return getString(REVERB_PRESET_LABELS[0]);
    }

    private void showReverbPresetPicker() {
        String[] labels = new String[REVERB_PRESET_LABELS.length];
        int checked = 0;
        for (int i = 0; i < REVERB_PRESET_LABELS.length; i++) {
            labels[i] = getString(REVERB_PRESET_LABELS[i]);
            if (REVERB_PRESET_VALUES[i] == currentReverbPreset) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reverb_preset_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    currentReverbPreset = REVERB_PRESET_VALUES[which];
                    updateReverbButton();
                    dialog.dismiss();
                    if (!loading) {
                        dirty = true;
                        announce(reverbPresetLabel(currentReverbPreset));
                        schedulePreview();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Applies the configured ±dB range to every gain control. */
    private void applyGainRange() {
        float range = repository.getGainRangeDb();
        preampControl.setRangeDb(range);
        for (BandControlView control : bandControls) {
            control.setRangeDb(range);
        }
    }

    private void resetEqualizer() {
        preampControl.setGain(0f);
        for (BandControlView control : bandControls) {
            control.setGain(0f);
        }
        dirty = true;
        announce(getString(R.string.effect_reset_format, getString(R.string.editor_equalizer_switch)));
        schedulePreview();
    }

    private void buildControls() {
        LinearLayout preampContainer = findViewById(R.id.preampContainer);
        preampControl = new BandControlView(
                this,
                getString(R.string.preamp_short),
                getString(R.string.preamp_control_description),
                preset.preamp
        );
        preampControl.setOnGainChangedListener((gain, fromUser) -> {
            if (!loading) {
                dirty = true;
                schedulePreview();
            }
        });
        preampContainer.addView(preampControl);

        LinearLayout bandsContainer = findViewById(R.id.bandsContainer);
        float[] frequencies = Preset.getFrequencies(preset.gains.length);
        for (int band = 0; band < preset.gains.length; band++) {
            BandControlView control = new BandControlView(
                    this,
                    visibleFrequencyLabel(frequencies[band]),
                    accessibleFrequencyLabel(frequencies[band]),
                    preset.gains[band]
            );
            control.setOnGainChangedListener((gain, fromUser) -> {
                if (!loading) {
                    dirty = true;
                    schedulePreview();
                }
            });
            bandControls.add(control);
            bandsContainer.addView(control);
        }
    }

    private String visibleFrequencyLabel(float frequency) {
        if (frequency >= 1000f) {
            String value = String.format(Locale.getDefault(), "%.1f", frequency / 1000f)
                    .replaceAll("[,.]0$", "");
            return value + " kHz";
        }
        return Math.round(frequency) + " Hz";
    }

    private String accessibleFrequencyLabel(float frequency) {
        if (frequency >= 1000f) {
            String value = String.format(Locale.getDefault(), "%.1f", frequency / 1000f)
                    .replaceAll("[,.]0$", "");
            return value + " " + getString(R.string.kilohertz_accessible);
        }
        return Math.round(frequency) + " " + getString(R.string.hertz_accessible);
    }

    private void schedulePreview() {
        previewHandler.removeCallbacks(previewRunnable);
        previewHandler.postDelayed(previewRunnable, 120L);
    }

    private void applyPreview() {
        if (saved || isFinishing() || isDestroyed()) {
            return;
        }
        Preset preview = preset.copy();
        preview.name = editName.getText() == null ? preset.name : editName.getText().toString();
        preview.preamp = preampControl.getGain();
        preview.effectsEnabled = true;
        preview.equalizerEnabled = switchEqualizer.isChecked();
        preview.bassBoostEnabled = switchBassBoost.isChecked();
        preview.bassBoostStrength = seekBassBoost.getProgress() * 10;
        preview.reverbEnabled = switchReverb.isChecked();
        preview.reverbPreset = currentReverbPreset;
        for (int band = 0; band < bandControls.size(); band++) {
            preview.gains[band] = bandControls.get(band).getGain();
        }
        EqualizerService.previewPreset(this, preview);
        previewStarted = true;
    }


    private boolean onMenuItemClick(MenuItem item) {
        if (item.getItemId() == R.id.action_save) {
            savePreset();
            return true;
        }
        return false;
    }

    private void showTemplates() {
        String[] labels = {
                getString(R.string.template_flat),
                getString(R.string.template_bass),
                getString(R.string.template_treble),
                getString(R.string.template_voice),
                getString(R.string.template_podcast)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.template_title)
                .setItems(labels, (dialog, which) -> applyTemplate(which))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void applyTemplate(int which) {
        if (which < 0 || which >= TEMPLATE_GAINS.length) {
            return;
        }
        Preset template = Preset.fromBands(
                null,
                "",
                Preset.STANDARD_20_FREQUENCIES,
                TEMPLATE_GAINS[which],
                0f
        );
        float[] gains = template.gains;
        boolean previousLoading = loading;
        loading = true;
        switchEqualizer.setChecked(true);
        updateEffectVisibility();
        loading = previousLoading;
        for (int band = 0; band < bandControls.size() && band < gains.length; band++) {
            bandControls.get(band).setGain(gains[band]);
        }
        dirty = true;
        schedulePreview();
        announce(getString(R.string.template_applied_format, templateName(which)));
    }

    private String templateName(int which) {
        switch (which) {
            case 0:
                return getString(R.string.template_flat);
            case 1:
                return getString(R.string.template_bass);
            case 2:
                return getString(R.string.template_treble);
            case 3:
                return getString(R.string.template_voice);
            case 4:
            default:
                return getString(R.string.template_podcast);
        }
    }

    private void importFromClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()) {
            showClipboardError(getString(R.string.clipboard_import_empty));
            return;
        }
        ClipData clip = clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            showClipboardError(getString(R.string.clipboard_import_empty));
            return;
        }
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        if (text == null || TextUtils.isEmpty(text.toString().trim())) {
            showClipboardError(getString(R.string.clipboard_import_empty));
            return;
        }
        try {
            List<Preset> presets = PpqFormat.parse(this, text.toString());
            if (presets.isEmpty()) {
                showClipboardError(getString(R.string.ppq_error_no_presets));
            } else if (presets.size() == 1) {
                applyImportedPreset(presets.get(0));
            } else {
                showClipboardPresetPicker(presets);
            }
        } catch (PpqFormat.PpqException error) {
            showClipboardError(error.getMessage());
        }
    }

    private void showClipboardPresetPicker(List<Preset> presets) {
        String[] names = new String[presets.size()];
        for (int i = 0; i < presets.size(); i++) {
            names[i] = presets.get(i).name;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clipboard_import_pick_title)
                .setItems(names, (dialog, which) -> applyImportedPreset(presets.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void applyImportedPreset(Preset imported) {
        if (imported == null) {
            return;
        }
        boolean previousLoading = loading;
        loading = true;
        editName.setText(imported.name);
        preampControl.setGain(imported.preamp);
        switchEqualizer.setChecked(imported.equalizerEnabled);
        switchBassBoost.setChecked(imported.bassBoostEnabled);
        switchReverb.setChecked(imported.reverbEnabled);
        seekBassBoost.setProgress(imported.bassBoostStrength / 10);
        currentReverbPreset = imported.reverbPreset >= 1 ? imported.reverbPreset : 1;
        updateBassBoostLabel();
        updateReverbButton();
        updateEffectVisibility();
        for (int band = 0; band < bandControls.size() && band < imported.gains.length; band++) {
            bandControls.get(band).setGain(imported.gains[band]);
        }
        loading = previousLoading;
        nameLayout.setError(null);
        dirty = true;
        schedulePreview();
        String message = getString(R.string.clipboard_import_success_format, imported.name);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        announce(message);
    }

    private void showClipboardError(String message) {
        String text = TextUtils.isEmpty(message)
                ? getString(R.string.clipboard_import_empty)
                : message;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clipboard_import_error_title)
                .setMessage(text)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        announce(text);
    }




    private void savePreset() {
        String name = editName.getText() == null
                ? ""
                : editName.getText().toString().trim();
        if (TextUtils.isEmpty(name)) {
            nameLayout.setError(getString(R.string.preset_name_required));
            editName.requestFocus();
            announce(getString(R.string.preset_name_required));
            return;
        }
        nameLayout.setError(null);
        if (repository.isNameTaken(name, presetId)) {
            nameLayout.setError(getString(R.string.preset_name_duplicate));
            editName.requestFocus();
            announce(getString(R.string.preset_name_duplicate));
            return;
        }

        if (isNew) {
            preset.id = UUID.randomUUID().toString();
        }
        preset.name = name;
        preset.preamp = preampControl.getGain();
        for (int band = 0; band < bandControls.size(); band++) {
            preset.gains[band] = bandControls.get(band).getGain();
        }
        preset.effectsEnabled = true;
        preset.equalizerEnabled = switchEqualizer.isChecked();
        preset.bassBoostEnabled = switchBassBoost.isChecked();
        preset.bassBoostStrength = seekBassBoost.getProgress() * 10;
        preset.reverbEnabled = switchReverb.isChecked();
        preset.reverbPreset = currentReverbPreset;

        commitSave();
    }


    private void commitSave() {
        repository.savePreset(preset);
        isNew = false;
        presetId = preset.id;
        saved = true;
        dirty = false;
        previewHandler.removeCallbacks(previewRunnable);
        if (previewStarted) {
            EqualizerService.clearPreview(this);
            previewStarted = false;
        }
        EqualizerService.requestRefresh(this);
        Toast.makeText(this, R.string.preset_saved, Toast.LENGTH_SHORT).show();
        announceEssential(getString(R.string.preset_saved));
        finish();
    }

    private void confirmDelete() {
        if (isNew || TextUtils.isEmpty(presetId)) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_preset_title)
                .setMessage(getString(R.string.delete_preset_message, preset.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    repository.deletePreset(presetId);
                    saved = true;
                    dirty = false;
                    EqualizerService.requestRefresh(this);
                    Toast.makeText(this, R.string.preset_deleted, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }

    private void handleBack() {
        if (saved || !dirty) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.preset_discard_title)
                .setMessage(R.string.preset_discard_message)
                .setNegativeButton(R.string.keep_editing, null)
                .setPositiveButton(R.string.discard, (dialog, which) -> {
                    saved = true;
                    if (previewStarted) {
                        EqualizerService.clearPreview(this);
                        previewStarted = false;
                    }
                    finish();
                })
                .show();
    }

    @SuppressWarnings("unused")
    private String normalizedName(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.getDefault());
    }
}





