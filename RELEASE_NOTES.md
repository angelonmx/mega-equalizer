# Mega Equalizer 2.0.1

Esta versión amplía el ecualizador a 20 bandas y añade importación, exportación y gestión múltiple de presets en formato `.ppq`.

## Lo más importante

- **20 bandas de 20 Hz a 20 kHz**: el ecualizador cubre ahora 20, 30, 45, 65, 100, 150, 220, 320, 470, 700, 1 000, 1 500, 2 200, 3 200, 4 700, 6 800, 10 000, 13 500, 17 000 y 20 000 Hz.
- **Pasos de 0,5 dB**: las bandas y el preamp se ajustan entre −12,0 dB y +12,0 dB en incrementos de medio decibelio. Los botones `−` / `+` y TalkBack usan el mismo paso.
- **Migración automática**: los presets de 10 bandas guardados en versiones anteriores se convierten a las 20 bandas mediante interpolación logarítmica. Se conservan sus valores, asignaciones y nombres.
- **Formato `.ppq`**: exporta los presets seleccionados a un archivo `.ppq` con `format`, `version`, `exported_at` y la lista de presets. Cada preset incluye `id`, `name`, `preamp_db` y `bands` con `freq_hz` y `gain_db`.
- **Importación completa**: el selector del sistema acepta archivos `.ppq` o JSON. La app valida la estructura, importa todos los presets y resuelve nombres e identificadores duplicados.
- **Importar desde el portapapeles**: nuevo botón en el editor, junto a **Cargar plantillas**. Acepta un preset individual o el contenedor completo y carga los valores inmediatamente.
- **Selección múltiple**: el menú **Más opciones** de la lista permite seleccionar presets, seleccionar o deseleccionar todos, exportar o compartir los seleccionados y eliminarlos tras confirmar.
- **Preamp y limitador**: se mantiene la ganancia previa y el limitador del motor para reducir la distorsión cuando se suben varias bandas.

## Cómo migrar tus presets

No hay que hacer nada. Al abrir la app, cada preset de 10 bandas se convierte a las 20 bandas la primera vez que se lee. Las frecuencias antiguas se interpolan de forma logarítmica sobre las nuevas, y los valores se redondean al paso de 0,5 dB. Después puedes editar cualquier banda o exportar el preset a `.ppq`.

## Formato `.ppq`

Ejemplo abreviado:

```json
{
  "format": "ppq",
  "version": 1,
  "exported_at": "2026-11-29T12:00:00Z",
  "presets": [
    {
      "id": "…",
      "name": "Auriculares",
      "preamp_db": 0.0,
      "bands": [
        { "freq_hz": 20, "gain_db": 0.0 },
        { "freq_hz": 30, "gain_db": 0.0 }
      ]
    }
  ]
}
```

La importación también acepta un único objeto de preset, sin el contenedor. Si el archivo contiene varios presets con el mismo nombre que uno existente, se renombran automáticamente con un número entre paréntesis.

## Actualización desde 2.0

`versionCode` 2001. La app comprueba la actualización al abrirse, elige el APK de la arquitectura real del dispositivo y verifica el SHA-256, el nombre del paquete y el `versionCode` antes de ofrecer la instalación. Los presets, asignaciones, dispositivos y ajustes existentes se conservan. La firma es la misma que en versiones anteriores.

## APK incluidos

| Archivo | Arquitectura |
| --- | --- |
| `mega-equalizer-2.0.1-arm64-v8a.apk` | ARM de 64 bits (recomendado) |
| `mega-equalizer-2.0.1-armeabi-v7a.apk` | ARM de 32 bits |
| `mega-equalizer-2.0.1-universal.apk` | ARM64, ARMv7 y x86_64 |

El release incluye además `version.json` con los SHA-256 de los tres APK.

## Notas

- La instalación de una actualización siempre la confirma el usuario mediante el instalador de Android.
- El servicio de accesibilidad es opcional y no lee la pantalla ni el contenido: solo recibe el nombre del paquete en primer plano y mantiene activo el motor.
- Para que TalkBack anuncie el progreso, el lector de pantalla debe estar activo durante la descarga.
- Los avisos de licencias de terceros están disponibles dentro de la app, en **Ajustes → Licencias**. Mega Equalizer se distribuye bajo **GNU GPL v3 o posterior**.

## Verificación de firma

Huella SHA-256 del certificado:

```text
4E:51:69:88:53:8B:3D:20:A8:FE:9B:F4:0A:14:ED:D4:E2:77:FE:EE:97:27:5A:AC:87:4F:0D:E4:95:57:87:17
```
