# Mega Equalizer 2.0.6

Compatibilidad ampliada de Android 5.0 (API 21) a Android 17 (API 37), con mejoras en el motor de audio multi-salida y multi-sesión.

## Novedades

- **Compatibilidad Android 17**: compilación y destino actualizados a API 37.
- **Salidas de audio**: detección de Bluetooth, USB, audífonos cableados y altavoz; actualización del motor cuando cambia la ruta de audio.
- **Sesiones de audio**: seguimiento de sesiones compatibles, liberación al cerrarse y efecto global como respaldo.
- **Ecualización**: 3–32 bandas configurables, remuestreo de presets, `DynamicsProcessing` en Android 9+ y `Equalizer` en Android 5–8.1. El preamp permanece en 0 dB de forma predeterminada.
- **Permisos y servicio**: solicitud de `BLUETOOTH_CONNECT` en Android 12+ y ajustes de compatibilidad para Android antiguos.
- **Diagnóstico**: nota sobre A2DP Hardware Offload y conflictos con efectos nativos del sistema.

## APK incluidos

| Archivo | Arquitectura |
| --- | --- |
| `mega-equalizer-2.0.6-arm64-v8a.apk` | ARM de 64 bits (recomendado) |
| `mega-equalizer-2.0.6-armeabi-v7a.apk` | ARM de 32 bits |
| `mega-equalizer-2.0.6-universal.apk` | ARM64, ARMv7 y x86_64 |

El release incluye además `version.json` con los SHA-256 de los tres APK.
