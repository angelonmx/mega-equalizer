# Mega Equalizer 2.0.6

Corrección del manejo de varias salidas de audio conectadas a la vez, para la versión `2.0.6` (`versionCode` `2006`).

## Lo que se corrige

- **Salida principal arbitraria**: cuando había varios dispositivos conectados (por ejemplo, altavoz del teléfono y una bocina Bluetooth), la app elegía como salida principal el primer dispositivo que Android enumeraba, en un orden que podía cambiar. Si ese dispositivo no tenía preset asignado, la ecualización se apagaba por completo aunque la otra salida sí tuviera el suyo.
- **Elección estable y con preset**: ahora la salida principal es siempre una salida con preset asignado cuando existe alguna; en caso de empate se usa el orden de prioridad habitual (cableado, USB, Bluetooth, altavoz).
- **Una sola ruta de referencia**: las sesiones de audio nuevas y las ya activas usan la misma salida principal de la última evaluación, en vez de que cada parte del servicio calcule una ruta distinta.

Cuando varias salidas tienen presets diferentes, el efecto global se sigue desactivando para no ecualizar dos veces, y cada sesión se ecualiza por separado. Para aplicar a cada sesión el preset exacto de la salida por la que suena, usa la **Cobertura total**, que identifica el dispositivo de cada sesión.

## APK incluidos

| Archivo | Arquitectura |
| --- | --- |
| `mega-equalizer-2.0.6-arm64-v8a.apk` | ARM de 64 bits (recomendado) |
| `mega-equalizer-2.0.6-armeabi-v7a.apk` | ARM de 32 bits |
| `mega-equalizer-2.0.6-universal.apk` | ARM64, ARMv7 y x86_64 |

El release incluye además `version.json` con los SHA-256 de los tres APK.

## Verificación de firma

Huella SHA-256 del certificado:

```text
4E:51:69:88:53:8B:3D:20:A8:FE:9B:F4:0A:14:ED:D4:E2:77:FE:EE:97:27:5A:AC:87:4F:0D:E4:95:57:87:17
```
