# Mega Equalizer 2.0.3

Publicación de mantenimiento y estabilidad para la versión `2.0.3` (`versionCode` `2003`).

## Lo más importante

- **Versión 2.0.3 (`2003`)**: metadatos de compilación, versión y release alineados en `version.properties`, notas de versión y novedades.
- **Resolución de conflictos y limpieza de código**: se eliminaron marcadores de conflicto pendientes y se consolidó la estructura de presets de 20 bandas (`-12,0 dB` a `+12,0 dB` en pasos de `0,5 dB`) con migración automática de presets de 10 bandas.
- **Evaluación de múltiples salidas**: se corrigió la detección de presets distintos entre salidas de audio activas en el servicio para evitar dobles ecualizaciones cuando cada salida tiene asignaciones diferentes.
- **Importación y exportación `.ppq`**: mantiene compatibilidad completa con archivos `.ppq` / JSON, importación desde el portapapeles y gestión múltiple de presets.

## APK incluidos

| Archivo | Arquitectura |
| --- | --- |
| `mega-equalizer-2.0.3-arm64-v8a.apk` | ARM de 64 bits (recomendado) |
| `mega-equalizer-2.0.3-armeabi-v7a.apk` | ARM de 32 bits |
| `mega-equalizer-2.0.3-universal.apk` | ARM64, ARMv7 y x86_64 |

El release incluye además `version.json` con los SHA-256 de los tres APK.

## Verificación de firma

Huella SHA-256 del certificado:

```text
4E:51:69:88:53:8B:3D:20:A8:FE:9B:F4:0A:14:ED:D4:E2:77:FE:EE:97:27:5A:AC:87:4F:0D:E4:95:57:87:17
```
