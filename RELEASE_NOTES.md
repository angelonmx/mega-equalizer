# Mega Equalizer 2.0.7

Corrección del enrutamiento y del diagnóstico de audio en Android 5.0 (API 21) a Android 17 (API 37).

## Novedades

- **Se mantiene la ecualización global** aunque haya distintos presets asignados a varios dispositivos conectados. La lista de dispositivos no prueba reproducción simultánea ni identifica la salida física de cada pista.
- **Mejor selección de perfil** al resolver sesiones sin ruta identificable: usa el dispositivo conectado preferido, no el primer elemento arbitrario de la lista.
- **Detección heredada mejorada** en Android 5.0–5.1: reconoce HDMI y verifica que una interfaz USB de audio tenga un endpoint de reproducción antes de mostrarla como salida.
- **Estado más preciso**: confirma que el efecto Android esté habilitado y evita indicar que cada salida física está siendo ecualizada cuando el sistema no expone esa información.
- **Diagnóstico Bluetooth**: aclara que activar «Disable Bluetooth A2DP hardware offload» es la prueba para desactivar el offload A2DP; añade orientación sobre MusicFX, códecs y DAC externos.
- **Compatibilidad Android 17**: `compileSdk` y `targetSdk` 37.

## Límites conocidos

Android vincula los efectos a sesiones de audio, no ofrece a las aplicaciones normales una confirmación fiable de la ruta física de cada pista y obsoletiza el efecto global de sesión 0. Por ello, las asignaciones por dispositivo y la lectura de `getEnabled()` no garantizan procesamiento audible en rutas Bluetooth con offload, USB-DAC, HDMI o salidas directas. El resultado depende del reproductor y del firmware.

## APK incluidos

| Archivo | Arquitectura |
| --- | --- |
| `mega-equalizer-2.0.7-arm64-v8a.apk` | ARM de 64 bits (recomendado) |
| `mega-equalizer-2.0.7-armeabi-v7a.apk` | ARM de 32 bits |
| `mega-equalizer-2.0.7-universal.apk` | ARM64, ARMv7 y x86_64 |

El release incluye además `version.json` con los SHA-256 de los tres APK.
