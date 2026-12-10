package com.angelonmx.megaequalizer.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.usb.UsbManager;
import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.annotation.RequiresApi;

import com.angelonmx.megaequalizer.MainActivity;
import com.angelonmx.megaequalizer.R;
import com.angelonmx.megaequalizer.audio.AudioRouteManager;
import com.angelonmx.megaequalizer.audio.EqualizerEngine;
import com.angelonmx.megaequalizer.coverage.CoverageController;
import com.angelonmx.megaequalizer.data.AudioRoute;
import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.util.AccessibilityUtils;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Foreground service that keeps the audio effects and device profiles alive. */
public class EqualizerService extends Service {

    private static final String TAG = "EqualizerService";
    public static final String ACTION_START = "com.angelonmx.megaequalizer.action.START";
    public static final String ACTION_STOP = "com.angelonmx.megaequalizer.action.STOP";
    public static final String ACTION_DISABLE = "com.angelonmx.megaequalizer.action.DISABLE";
    public static final String ACTION_REFRESH = "com.angelonmx.megaequalizer.action.REFRESH";
    public static final String ACTION_PREVIEW = "com.angelonmx.megaequalizer.action.PREVIEW";
    public static final String ACTION_PREVIEW_STOP = "com.angelonmx.megaequalizer.action.PREVIEW_STOP";
    public static final String ACTION_EFFECT_SESSION = "com.angelonmx.megaequalizer.action.EFFECT_SESSION";
    public static final String ACTION_STATE_CHANGED = "com.angelonmx.megaequalizer.action.STATE_CHANGED";
    public static final String EXTRA_SESSION_OPEN = "com.angelonmx.megaequalizer.extra.SESSION_OPEN";
    public static final String EXTRA_PREVIEW_JSON = "com.angelonmx.megaequalizer.extra.PREVIEW_JSON";

    private static final String CHANNEL_ID = "mega_equalizer_status";
    private static final int NOTIFICATION_ID = 1001;
    private static final long HEALTH_INTERVAL_MS = 20000L;

    private static volatile EqualizerService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<Integer, String> sessionPackages = new ConcurrentHashMap<>();
    private final Runnable evaluateRunnable = this::evaluateAndApply;
    private final Runnable healthRunnable = new Runnable() {
        @Override
        public void run() {
            if (destroyed) {
                return;
            }

            try {
                if (repository.isEnabled() || previewPreset != null) {
                    AudioRoute activeNow = AudioRouteManager.getPreferredConnectedRoute(EqualizerService.this);
                    AudioRoute known = currentPrimaryRoute;
                    if (known != null && !known.targetKey().equals(activeNow.targetKey())) {
                        // La salida en uso cambió sin aviso de dispositivos.
                        evaluateAndApply();
                    }
                    // La vibración también depende del modo de audio (llamadas),
                    // que puede cambiar sin que cambien los dispositivos.
                    engine.setHapticsEnabled(shouldVibrate(currentPrimaryRoute, currentPrimaryPreset));
                    boolean changed = engine.ensureApplied();
                    if (changed) {
                        AudioRoute route = AudioRouteManager.getPreferredConnectedRoute(EqualizerService.this);
                        repository.updateServiceStatus(
                                true,
                                engine.getCurrentPreset(),
                                route,
                                engine.getEngineLabel(),
                                engine.getLastError()
                        );
                        sendStateBroadcast();
                    }
                }

            } catch (Throwable error) {
                Log.w(TAG, "La comprobación periódica del motor falló", error);
            }
            handler.postDelayed(this, HEALTH_INTERVAL_MS);
        }
    };

    private PresetRepository repository;
    private EqualizerEngine engine;
    private CoverageController coverageController;
    private Preset previewPreset;
    private Preset currentPrimaryPreset;
    private AudioRoute currentPrimaryRoute;
    private AudioManager audioManager;
    private boolean foregroundStarted;
    private boolean destroyed;

    private Object audioDeviceCallback;

    private final BroadcastReceiver deviceReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            handleAudioDevicesChanged();
        }
    };

    private final SharedPreferences.OnSharedPreferenceChangeListener preferencesListener =
            (sharedPreferences, key) -> {
                if (key == null) {
                    return;
                }
                if (key.equals(PresetRepository.KEY_ENABLED)
                        || key.equals(PresetRepository.KEY_PRESETS)
                        || key.equals(PresetRepository.KEY_ASSIGNMENTS)
                        || key.equals(PresetRepository.KEY_BAND_COUNT)
                        || key.equals(PresetRepository.KEY_APP_OVERRIDES)
                        || key.equals(PresetRepository.KEY_PER_APP_ENABLED)
                        || key.equals(PresetRepository.KEY_FOREGROUND_PACKAGE)
                        || key.equals(PresetRepository.KEY_TOTAL_COVERAGE)
                        || key.equals(PresetRepository.KEY_COVERAGE_MODE)
                        || key.equals(PresetRepository.KEY_COVERAGE_BACKEND)
                        || key.equals(PresetRepository.KEY_ADB_CONNECT_PORT)
                        || key.equals(PresetRepository.KEY_ADB_PAIRED)) {
                    if (coverageController != null) {
                        coverageController.requestRefresh();
                    }
                    handler.removeCallbacks(evaluateRunnable);
                    handler.postDelayed(evaluateRunnable, 180L);
                }
            };

    public static EqualizerService getInstance() {
        return instance;
    }

    public static boolean isRunning() {
        return instance != null;
    }

    public static void start(Context context) {
        try {
            ContextCompat.startForegroundService(
                    context,
                    new Intent(context, EqualizerService.class).setAction(ACTION_START)
            );
        } catch (RuntimeException error) {
            Log.w(TAG, "No se pudo iniciar el servicio en segundo plano", error);
        }
    }

    public static void requestRefresh(Context context) {
        EqualizerService service = instance;
        if (service != null) {
            service.handler.removeCallbacks(service.evaluateRunnable);
            service.handler.postDelayed(service.evaluateRunnable, 60L);
            return;
        }
        if (PresetRepository.get(context).isEnabled()) {
            start(context);
        }
    }

    public static void previewPreset(Context context, Preset preset) {
        if (preset == null) {
            return;
        }
        EqualizerService service = instance;
        if (service != null) {
            service.previewPreset = preset.copy();
            service.scheduleEvaluate();
            return;
        }
        try {
            Intent intent = new Intent(context, EqualizerService.class)
                    .setAction(ACTION_PREVIEW)
                    .putExtra(EXTRA_PREVIEW_JSON, preset.toJson().toString());
            ContextCompat.startForegroundService(context, intent);
        } catch (Exception error) {
            Log.w(TAG, "No se pudo iniciar la vista previa del preset", error);
        }
    }

    public static void clearPreview(Context context) {
        EqualizerService service = instance;
        if (service != null) {
            service.previewPreset = null;
            if (service.repository.isEnabled()) {
                service.scheduleEvaluate();
            } else {
                service.shutdown();
            }
            return;
        }
        try {
            ContextCompat.startForegroundService(
                    context,
                    new Intent(context, EqualizerService.class).setAction(ACTION_PREVIEW_STOP)
            );
        } catch (RuntimeException error) {
            Log.w(TAG, "No se pudo detener la vista previa del preset", error);
        }
    }

    public static void requestStop(Context context) {
        PresetRepository.get(context).setEnabled(false);
        EqualizerService service = instance;
        if (service != null) {
            try {
                context.startService(
                        new Intent(context, EqualizerService.class).setAction(ACTION_STOP)
                );
            } catch (RuntimeException error) {
                context.stopService(new Intent(context, EqualizerService.class));
            }
        } else {
            context.stopService(new Intent(context, EqualizerService.class));
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        repository = PresetRepository.get(this);
        engine = new EqualizerEngine(this);
        engine.setOnNeedsReapplyListener(this::scheduleEvaluate);
        coverageController = new CoverageController(this, repository, engine);
        coverageController.start();
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        createNotificationChannel();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && audioManager != null) {
            audioDeviceCallback = Api23AudioDeviceCallback.register(
                    audioManager,
                    handler,
                    this::handleAudioDevicesChanged
            );
        }
        IntentFilter deviceFilter = new IntentFilter();
        deviceFilter.addAction(AudioManager.ACTION_HEADSET_PLUG);
        deviceFilter.addAction(AudioManager.ACTION_HDMI_AUDIO_PLUG);
        deviceFilter.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        deviceFilter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        deviceFilter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        deviceFilter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        deviceFilter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        try {
            ContextCompat.registerReceiver(
                    this,
                    deviceReceiver,
                    deviceFilter,
                    ContextCompat.RECEIVER_EXPORTED
            );
        } catch (RuntimeException error) {
            Log.w(TAG, "No se pudo registrar el receptor de dispositivos", error);
        }
        repository.getPreferences().registerOnSharedPreferenceChangeListener(preferencesListener);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_REFRESH : intent.getAction();
        if (ACTION_PREVIEW_STOP.equals(action)) {
            previewPreset = null;
            if (repository.isEnabled()) {
                evaluateAndApply();
                scheduleHealthCheck();
            } else {
                shutdown();
            }
            return START_NOT_STICKY;
        }
        if (ACTION_PREVIEW.equals(action) && intent != null) {
            String json = intent.getStringExtra(EXTRA_PREVIEW_JSON);
            try {
                repository.getBandCount();
                previewPreset = json == null
                        ? null
                        : Preset.fromJson(new JSONObject(json));
            } catch (Exception error) {
                Log.w(TAG, "No se pudo leer el preset de vista previa", error);
                previewPreset = null;
            }
        }
        if (ACTION_STOP.equals(action) || ACTION_DISABLE.equals(action)) {
            repository.setEnabled(false);
            shutdown();
            return START_NOT_STICKY;
        }
        if (ACTION_START.equals(action)) {
            repository.setEnabled(true);
        }
        if (!repository.isEnabled() && previewPreset == null) {
            shutdown();
            return START_NOT_STICKY;
        }

        startForegroundSafely(buildNotification(getString(R.string.notification_text_initializing)));
        if (intent != null && ACTION_EFFECT_SESSION.equals(action)) {
            handleEffectSessionIntent(intent);
        }
        evaluateAndApply();
        scheduleHealthCheck();
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        if (repository != null && repository.isEnabled()) {
            ServiceWatchdog.schedule(this);
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        boolean shouldRestart = repository != null && repository.isEnabled();
        destroyed = true;
        handler.removeCallbacksAndMessages(null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && audioManager != null && audioDeviceCallback != null) {
            try {
                Api23AudioDeviceCallback.unregister(audioManager, audioDeviceCallback);
            } catch (RuntimeException ignored) {
            }
            audioDeviceCallback = null;
        }
        try {
            unregisterReceiver(deviceReceiver);
        } catch (RuntimeException ignored) {
        }
        if (repository != null) {
            repository.getPreferences().unregisterOnSharedPreferenceChangeListener(preferencesListener);
            repository.updateServiceStatus(false, null, null, "", "");
        }
        if (coverageController != null) {
            coverageController.stop();
            coverageController = null;
        }
        if (engine != null) {
            engine.releaseAll();
        }
        sessionPackages.clear();
        instance = null;
        sendStateBroadcast();
        foregroundStarted = false;
        if (shouldRestart) {
            ServiceWatchdog.schedule(this);
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public void handleEffectSessionIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        int sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0);
        if (sessionId < 0) {
            return;
        }
        boolean open;
        if (intent.hasExtra(EXTRA_SESSION_OPEN)) {
            open = intent.getBooleanExtra(EXTRA_SESSION_OPEN, true);
        } else {
            open = AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION.equals(intent.getAction());
        }
        if (open) {
            String packageName = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME);
            sessionPackages.put(sessionId, packageName == null ? "" : packageName);
            if (engine.isGlobalActive()) {
                return;
            }
            AudioRoute route = primaryRouteOrCurrent();
            Preset preset = previewPreset != null
                    ? previewPreset
                    : repository.resolvePresetForPackage(packageName, route);
            engine.applyToSession(sessionId, preset, route);
        } else {
            sessionPackages.remove(sessionId);
            engine.releaseSession(sessionId);
        }
    }

    public void handleEffectSession(int sessionId, String packageName, boolean open) {
        if (sessionId < 0) {
            return;
        }
        if (!open) {
            sessionPackages.remove(sessionId);
            engine.releaseSession(sessionId);
            return;
        }
        sessionPackages.put(sessionId, packageName == null ? "" : packageName);
        if (engine.isGlobalActive()) {
            return;
        }
        AudioRoute route = primaryRouteOrCurrent();
        Preset preset = previewPreset != null
                ? previewPreset
                : repository.resolvePresetForPackage(packageName, route);
        engine.applyToSession(sessionId, preset, route);
    }

    private void evaluateAndApply() {
        if (destroyed || (!repository.isEnabled() && previewPreset == null)) {
            if (!repository.isEnabled() && previewPreset == null) {
                shutdown();
            }
            return;
        }
        // Todas las salidas de audio conectadas (soporte para múltiples salidas,
        // p. ej. altavoz del teléfono + altavoz Bluetooth con sonido independiente).
        List<AudioRoute> allRoutes = AudioRouteManager.listConnectedOutputs(this);
        if (allRoutes.isEmpty()) {
            return;
        }
        for (AudioRoute route : allRoutes) {
            repository.rememberDevice(route);
        }

        boolean accessibilityEnabled = AccessibilityUtils.isServiceEnabled(this);
        boolean perApp = repository.isPerAppEnabled() && accessibilityEnabled;
        String foregroundPackage = perApp ? repository.getForegroundPackage() : "";

        // AudioManager lista dispositivos conectados, no el dispositivo que
        // cada pista está usando. El efecto global mantiene audio procesado;
        // el modo por sesión debe activarse explícitamente para perfiles distintos.
        AudioRoute primaryRoute = selectPrimaryRoute(allRoutes, foregroundPackage, perApp);
        currentPrimaryRoute = primaryRoute;
        Preset primaryPreset = previewPreset != null
                ? previewPreset
                : repository.resolvePreset(primaryRoute, foregroundPackage, perApp);

        engine.setGlobalAllowed(!(repository.isSessionOnlyCoverage()
                || com.angelonmx.megaequalizer.coverage.CoverageController
                        .useSessionEffectsForBluetooth(this, repository)));
        engine.applyPreset(primaryPreset, primaryRoute);
        currentPrimaryPreset = primaryPreset;
        // La vibración la decide el preset que suena en esa salida: nunca con
        // un altavoz Bluetooth, nunca en llamadas y apagada en todos los presets
        // hasta que se encienda dentro del preset.
        engine.setHapticsEnabled(shouldVibrate(primaryRoute, primaryPreset));

        String engineLabel = primaryPreset == null ? "" : engine.getEngineLabel();
        String error = primaryPreset == null ? "" : engine.getLastError();

        updateSessionEffects(allRoutes);
        if (coverageController != null && repository.isTotalCoverageEnabled()) {
            coverageController.requestRefresh();
        }

        repository.updateServiceStatus(true, primaryPreset, primaryRoute, engineLabel, error);
        Notification notification = buildNotification(null);
        if (foregroundStarted) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                    || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                try {
                    NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification);
                } catch (RuntimeException notificationError) {
                    Log.w(TAG, "No se pudo actualizar la notificación del servicio", notificationError);
                }
            }
        } else {
            startForegroundSafely(notification);
        }
        sendStateBroadcast();
    }

    /**
     * La vibración viene dentro del preset que se aplica a la salida en uso:
     * nunca con un altavoz Bluetooth ni durante una llamada, y apagada en todos
     * los presets hasta que se encienda en el suyo.
     */
    private boolean shouldVibrate(AudioRoute route, Preset preset) {
        if (preset == null || !preset.vibrationEnabled) {
            return false;
        }
        return route != null && !route.isBluetooth() && !isInCall();
    }

    private boolean isInCall() {
        if (audioManager == null) {
            return false;
        }
        int mode = audioManager.getMode();
        return mode == AudioManager.MODE_IN_CALL
                || mode == AudioManager.MODE_IN_COMMUNICATION
                || mode == AudioManager.MODE_RINGTONE;
    }

    /**
     * La salida principal es la que realmente reproduce el audio. Si no tiene
     * preset, no se aplica ecualización: ya no se hereda el preset de otra
     * salida conectada que no está en uso.
     */
    private AudioRoute selectPrimaryRoute(List<AudioRoute> routes, String foregroundPackage, boolean perApp) {
        AudioRoute active = AudioRouteManager.pickPrimary(AudioRouteManager.listActiveOutputs(this));
        Log.i(TAG, "Ruta activa: " + active.type + " " + active.category
                + " '" + active.name + "' clave=" + active.targetKey()
                + " conectadas=" + routes.size());
        return active;
    }

    /**
     * La salida principal de la última evaluación, o la ruta preferida si
     * aún no se ha evaluado. Mantiene coherentes los presets aplicados a
     * sesiones nuevas con los de la última evaluación.
     */
    private AudioRoute primaryRouteOrCurrent() {
        AudioRoute route = currentPrimaryRoute;
        return route != null ? route : AudioRouteManager.getPreferredConnectedRoute(this);
    }

    private void updateSessionEffects(List<AudioRoute> allRoutes) {
        if (com.angelonmx.megaequalizer.coverage.CoverageController
                .useSessionEffectsForBluetooth(this, repository)) {
            // El control de cobertura aplica el preset de cada sesión según
            // la salida donde suena; aquí no se sobrescribe.
            return;
        }
        if (engine.isGlobalActive()) {
            // El efecto global está activo: las sesiones de reproductores
            // reciben el ecualizador global. Se liberan las sesiones propias
            // para no aplicar el ecualizador dos veces.
            for (Integer sessionId : new ArrayList<>(sessionPackages.keySet())) {
                engine.releaseSession(sessionId);
            }
            return;
        }
        if (sessionPackages.isEmpty()) {
            return;
        }
        AudioRoute primaryRoute = primaryRouteOrCurrent();
        for (Map.Entry<Integer, String> entry
                : new ConcurrentHashMap<>(sessionPackages).entrySet()) {
            Preset appPreset = previewPreset != null
                    ? previewPreset
                    : repository.resolvePresetForPackage(entry.getValue(), primaryRoute);
            engine.applyToSession(entry.getKey(), appPreset, primaryRoute);
        }
    }

    private void scheduleEvaluate() {
        if (destroyed) {
            return;
        }
        handler.removeCallbacks(evaluateRunnable);
        handler.postDelayed(evaluateRunnable, 450L);
    }

    private void handleAudioDevicesChanged() {
        if (engine != null) {
            engine.releaseForRouteChange();
        }
        scheduleEvaluate();
    }

    private void stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private static final class Api23AudioDeviceCallback
            extends android.media.AudioDeviceCallback {

        private final Runnable onChange;

        private Api23AudioDeviceCallback(Runnable onChange) {
            this.onChange = onChange;
        }

        static Object register(AudioManager manager, Handler handler, Runnable onChange) {
            Api23AudioDeviceCallback callback = new Api23AudioDeviceCallback(onChange);
            manager.registerAudioDeviceCallback(callback, handler);
            return callback;
        }

        static void unregister(AudioManager manager, Object callback) {
            manager.unregisterAudioDeviceCallback((Api23AudioDeviceCallback) callback);
        }

        @Override
        public void onAudioDevicesAdded(android.media.AudioDeviceInfo[] addedDevices) {
            onChange.run();
        }

        @Override
        public void onAudioDevicesRemoved(android.media.AudioDeviceInfo[] removedDevices) {
            onChange.run();
        }
    }

    private void scheduleHealthCheck() {
        handler.removeCallbacks(healthRunnable);
        handler.postDelayed(healthRunnable, HEALTH_INTERVAL_MS);
    }

    private void shutdown() {
        previewPreset = null;
        handler.removeCallbacks(healthRunnable);
        if (coverageController != null) {
            coverageController.stop();
            coverageController = null;
        }
        if (engine != null) {
            engine.releaseAll();
        }
        sessionPackages.clear();
        if (repository != null) {
            repository.updateServiceStatus(false, null, null, "", "");
        }
        sendStateBroadcast();
        stopForegroundCompat();
        foregroundStarted = false;
        stopSelf();
    }

    private void sendStateBroadcast() {
        try {
            Intent update = new Intent(ACTION_STATE_CHANGED);
            update.setPackage(getPackageName());
            sendBroadcast(update);
        } catch (RuntimeException ignored) {
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_service),
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription(getString(R.string.notification_channel_service_description));
        channel.setShowBadge(false);
        channel.setSound(null, null);
        channel.enableVibration(false);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification(String overrideText) {
        String text = overrideText;
        if (text == null) {
            String presetName = repository.getActivePresetName();
            String deviceName = repository.getActiveDeviceName();
            if (presetName == null || presetName.isEmpty()) {
                if (deviceName == null || deviceName.isEmpty()) {
                    deviceName = AudioRouteManager.getPreferredConnectedRoute(this).displayName(this);
                }
                text = getString(R.string.notification_text_no_preset_format, deviceName);
            } else {
                text = getString(R.string.notification_text_format, presetName, deviceName);
            }
        }

        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPending = PendingIntent.getActivity(
                this,
                1,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent disableIntent = new Intent(this, EqualizerService.class).setAction(ACTION_DISABLE);
        PendingIntent disablePending = PendingIntent.getService(
                this,
                2,
                disableIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_equalizer_notification)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .addAction(
                        R.drawable.ic_equalizer_notification,
                        getString(R.string.notification_action_disable),
                        disablePending
                )
                .build();
    }

    private void startForegroundSafely(Notification notification) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                );
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
            foregroundStarted = true;
        } catch (RuntimeException error) {
            Log.e(TAG, "No se pudo iniciar el servicio en primer plano", error);
        }
    }
}
