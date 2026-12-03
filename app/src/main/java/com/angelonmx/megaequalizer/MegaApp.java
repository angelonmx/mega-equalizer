package com.angelonmx.megaequalizer;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.service.ServiceWatchdog;

public class MegaApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        applySavedTheme(this);
        ServiceWatchdog.schedule(this);
    }

    /** Applies the saved system/light/dark/AMOLED theme to the whole process. */
    public static void applySavedTheme(android.content.Context context) {
        String mode = PresetRepository.get(context).getThemeMode();
        int nightMode;
        if (PresetRepository.THEME_LIGHT.equals(mode)) {
            nightMode = AppCompatDelegate.MODE_NIGHT_NO;
        } else if (PresetRepository.THEME_DARK.equals(mode)
                || PresetRepository.THEME_AMOLED.equals(mode)) {
            nightMode = AppCompatDelegate.MODE_NIGHT_YES;
        } else {
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        if (AppCompatDelegate.getDefaultNightMode() != nightMode) {
            AppCompatDelegate.setDefaultNightMode(nightMode);
        }
    }

    /**
     * Applies the saved accent color and the AMOLED black overlay to one
     * activity. Must run before super.onCreate() so inflation sees it.
     */
    public static void applyActivityAppearance(android.app.Activity activity) {
        PresetRepository repository = PresetRepository.get(activity);
        String accent = repository.getAccentTheme();
        int accentOverlay = 0;
        if ("green".equals(accent)) {
            accentOverlay = R.style.ThemeOverlay_MegaEqualizer_AccentGreen;
        } else if ("orange".equals(accent)) {
            accentOverlay = R.style.ThemeOverlay_MegaEqualizer_AccentOrange;
        } else if ("pink".equals(accent)) {
            accentOverlay = R.style.ThemeOverlay_MegaEqualizer_AccentPink;
        } else if ("purple".equals(accent)) {
            accentOverlay = R.style.ThemeOverlay_MegaEqualizer_AccentPurple;
        }
        if (accentOverlay != 0) {
            activity.getTheme().applyStyle(accentOverlay, true);
        }
        if (PresetRepository.THEME_AMOLED.equals(repository.getThemeMode())) {
            activity.getTheme().applyStyle(R.style.ThemeOverlay_MegaEqualizer_Amoled, true);
        }
    }
}
