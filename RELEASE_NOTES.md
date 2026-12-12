# Mega Equalizer 2.1.0

Versión `2.1.0` (`versionCode` `2100`).

## Lo que cambia

- **Se corrige la extensión de los archivos exportados.** Antes quedaban como `Rock.pbmeq.json` o `mega-equalizer-backup.stnmeq.json` porque todas las exportaciones pedían el tipo `application/json`. Ahora cada formato tiene su propio tipo y el archivo queda con su extensión: `.pbmeq` un preset, `.bpbmeq` varios presets, `.stnmeq` el respaldo. Los archivos viejos con `.json` pegado se siguen importando.
- **Cada preset conserva sus bandas y su rango.** Exportar, copiar o importar ya no recorta ni reescala un preset: uno de 30 bandas de 5 Hz a 50 kHz se copia tal cual. El ajuste de cantidad de bandas de Ajustes pasa a ser el valor por omisión de los presets nuevos, no una regla que reescribe los que ya tienes.
- **Las bandas se guardan por frecuencia.** Las conversiones entre cantidad de bandas se hacen por la frecuencia real de cada banda, no repartiendo parejo. Antes un preset de 20 bandas pasado a 10 quedaba hasta 1 dB corrido en los agudos.
- **Aumento de decibelios configurable.** Nuevo ajuste en Ajustes de ecualización: cuánto sube o baja cada pulsación en el editor, de 0.1 a 1 dB (0.5 por omisión). Los botones, el deslizador y las acciones de TalkBack usan ese paso y lo anuncian.
- **Copia de seguridad completa.** El respaldo ya llevaba todas las preferencias, incluidas las asignaciones de presets a salidas; ahora además cada preset guarda sus frecuencias, así que restaurar en un teléfono con otra cantidad de bandas no mueve las ganancias.
- **Ajustes en cuatro categorías.** El panel de Ajustes es un índice con General, Apariencia, Ecualización y Datos y respaldo, cada una en su propia pantalla. Permisos y Cobertura total muestran su estado en la fila.
- **Cobertura total sin ADB inalámbrico.** La opción no estaba conectada a nada y guardaba en realidad el método automático. Ahora el método se elige en un diálogo de opción única: Shizuku o root.
- **Lista de presets más simple.** Cada preset es una sola fila: al tocarlo se abre un diálogo con todas sus acciones (activar, editar, duplicar, copiar, compartir, eliminar). Las acciones propias de TalkBack siguen igual.
- **Asignaciones solo las que existen.** La lista de Dispositivos ya no muestra todos los aparatos Bluetooth emparejados, solo los que tienen preset asignado. "Añadir asignación" elige primero el tipo de salida, después el dispositivo que aún no tiene asignación y al final el preset.

## Cómo se usa

1. Abre **Ajustes** y entra a la categoría que busques: General, Apariencia, Ecualización o Datos y respaldo.
2. En **Ecualización** puedes cambiar la cantidad de bandas de los presets nuevos, el rango de ganancia y cuántos dB sube cada pulsación.
3. En **Datos y respaldo** exporta tu respaldo `.stnmeq` cuando quieras: lleva los presets con sus frecuencias y todas las preferencias.
4. En **Dispositivos**, toca **Añadir asignación** para asignar un preset a una salida que todavía no tenga uno.
