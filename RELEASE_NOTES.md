# Mega Equalizer 2.0.11

Versión `2.0.11` (`versionCode` `2011`).

## Lo que cambia

- **El preset sigue a la salida que está sonando**: un altavoz o auriculares Bluetooth sin preset ya no heredan el preset del altavoz del teléfono; sin preset en la salida en uso, no se aplica ecualización.
- **Cambios de salida sin aviso**: si la salida en uso cambia sin conectar ni desconectar nada, se detecta y se reaplica en pocos segundos.
- **Se quitan el refuerzo de graves y la reverberación**: Android no permite aplicarlos al audio de otras apps, así que no sonaban. Los presets y archivos que los incluyen se siguen abriendo; esos datos se ignoran.
- Sin cambios en el modo "Sonido de aplicación independiente" de Samsung: el ecualizador global sigue siendo uno solo.
