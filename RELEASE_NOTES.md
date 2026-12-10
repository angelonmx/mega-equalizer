# Mega Equalizer 2.0.14

Versión `2.0.14` (`versionCode` `2014`).

## Lo que cambia

- **Vibración ligada al dispositivo de salida**: en la pantalla Dispositivos, cada salida tiene ahora una casilla **Vibración con este dispositivo**, junto al preset (doble toque en el dispositivo o menú de acciones de TalkBack). Se guarda por dispositivo y viene **apagada en todos**.
- La vibración sigue al dispositivo que está sonando: se puede encender con el altavoz del teléfono o con auriculares. Con un altavoz Bluetooth queda siempre apagada, y durante las llamadas también.
- Usa `HapticGenerator` sobre la misma sesión global del ecualizador, en Android 12 o superior. Si el teléfono no lo trae, la casilla aparece deshabilitada con la explicación.
- El efecto solo existe mientras el interruptor está encendido: se libera al apagarlo y al cerrar el servicio, sin gasto de batería de fondo.
- No cambia nada del ecualizador ni de la lógica de presets por dispositivo.
