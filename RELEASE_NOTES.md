# Mega Equalizer 2.0.8

Corrección del manejo de varias salidas de audio conectadas a la vez, para la versión `2.0.8` (`versionCode` `2008`).

## Lo que se corrige

- **Salida principal sin preset**: cuando había varios dispositivos conectados (por ejemplo, audífonos cableados y una bocina Bluetooth con su preset), la app elegía como salida principal la de mayor prioridad aunque no tuviera preset asignado. Al no resolver ningún preset, la ecualización se apagaba por completo, aunque la otra salida sí tuviera el suyo.
- **Elección con preset**: ahora la salida principal es siempre una salida con preset asignado cuando existe alguna; en caso de empate se usa el orden de prioridad habitual (cableado, USB, Bluetooth, altavoz).
- **Una sola ruta de referencia**: las sesiones de audio nuevas y las ya activas usan la misma salida principal de la última evaluación, en vez de que cada parte del servicio calcule una ruta distinta.

Se mantiene el comportamiento de la 2.0.7: el efecto global sigue activo aunque haya presets distintos asignados a varios dispositivos, y la **Cobertura total** permite ecualizar cada sesión según la salida por la que suena.

## APK incluidos

| Archivo | Arquitectura |
| --- | --- |
| `mega-equalizer-2.0.8-arm64-v8a.apk` | ARM de 64 bits (recomendado) |
| `mega-equalizer-2.0.8-armeabi-v7a.apk` | ARM de 32 bits |
| `mega-equalizer-2.0.8-universal.apk` | ARM64, ARMv7 y x86_64 |

El release incluye además `version.json` con los SHA-256 de los tres APK.

## Verificación de firma

Huella SHA-256 del certificado:

```text
4E:51:69:88:53:8B:3D:20:A8:FE:9B:F4:0A:14:ED:D4:E2:77:FE:EE:97:27:5A:AC:87:4F:0D:E4:95:57:87:17
```
