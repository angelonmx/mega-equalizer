# Mega Equalizer 2.0.9

Limpieza de la interfaz para la versión `2.0.9` (`versionCode` `2009`): se quitan elementos duplicados y la elección de dispositivos se vuelve más práctica, conservando todas las funciones.

## Lo que cambia

- **Dispositivos en una sola lista**: salidas conectadas primero (la que está en uso va marcada), luego Bluetooth vinculados y al final los recordados. Cada fila es un solo elemento accionable con TalkBack, con su estado y su preset actual.
- **Tipos de salida en un solo lugar**: los presets generales por tipo (altavoz, cableado, Bluetooth, USB, AUX, HDMI, otro, todos) se eligen desde un botón que abre el listado, en lugar de ocho filas siempre visibles.
- **Confirmación al elegir preset**: el selector ahora tiene Aceptar y Cancelar; ya no se aplica un cambio con un toque accidental.
- **Editor de presets sin sección de dispositivos**: las asignaciones se gestionan solo desde la pantalla Dispositivos. Guardar un preset ya no modifica sus asignaciones.
- **Lista de presets**: se quita el botón Editar redundante; tocar la tarjeta abre el editor.
- **Ajustes por categorías**: General, Ecualizador, Apariencia, Actualizaciones y Datos. Se quitan los accesos que duplicaban las pantallas Acerca de y Actualizaciones del menú.
- **Exportar todos**: guarda un archivo como la exportación por selección; antes abría Compartir.
- **Añadir asignación paso a paso**: un botón guía por tres pasos: tipo de salida, dispositivo (o toda la categoría) y preset, con Guardar al final.
- **Acciones de TalkBack**: en cada preset, Activar, Editar y Eliminar (con confirmación); en cada dispositivo, Cambiar preset y Quitar asignación. Se abren desde el menú de acciones de TalkBack (gesto de tres dedos, luego deslizar arriba/abajo y doble toque).
- **Más personalización en Ajustes**: interruptor para iniciar el ecualizador al encender el teléfono; tema negro puro (AMOLED); colores de acento (verde, naranja, rosa, morado); y anuncios hablados completos o reducidos. Guardar un preset, crear una asignación y terminar una descarga siempre se anuncian en voz alta.
- **Efectos por separado en el editor**: al crear un preset todo empieza desactivado; cada interruptor (Ecualizador, Refuerzo de graves, Reverberación) muestra solo sus propios ajustes al activarlo y los oculta al apagarlo. El refuerzo de graves tiene control de intensidad (0-100%) y la reverberación ofrece seis ambientes: sala pequeña, mediana y grande, salón mediano y grande, y placa.
- **Nuevos efectos de audio reales**: refuerzo de graves y reverberación por preset, aplicados a la salida principal y al audio de cada app. En dispositivos sin soporte para estos efectos, la ecualización sigue funcionando igual.
- **Vista previa siempre activa**: todo lo que modificas en el editor se escucha al momento; si sales sin guardar, el sonido vuelve al estado guardado.
- **Doble toque con acciones**: sobre un preset se abre un menú con Activar, Editar y Eliminar (las mismas acciones del menú de TalkBack); sobre una asignación, Cambiar preset y Quitar asignación (con confirmación).
- **Ajustes más ordenados**: tema y color de acento en la categoría General junto a los permisos; al abrir la app se verifican los permisos necesarios y se ofrece revisarlos si falta alguno; pantalla Acerca de renovada.
- **Ecualizador más configurable**: rango de ganancia elegible (±6, ±9, ±12 o ±15 dB, según lo que soporte el dispositivo), botón para restablecer cada efecto en el editor y búsqueda de presets por nombre.

Se mantiene todo lo anterior: presets de 3 a 32 bandas, vista previa al editar, asignaciones por dispositivo, por tipo y por app, respaldo completo, actualizaciones dentro de la app y soporte de TalkBack en toda la interfaz.
