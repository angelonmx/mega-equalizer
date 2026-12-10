# Mega Equalizer 2.0.15

Versión `2.0.15` (`versionCode` `2015`).

## Lo que cambia

- **La vibración va dentro de cada preset**: la casilla **Vibración con este preset** está ahora en la configuración de cada preset, en el editor, después del ecualizador. Viene **apagada en todos**.
- Como los presets se asignan a cada salida, la vibración sigue al preset: el que tienes en los auriculares puede vibrar y el del altavoz del teléfono no.
- Se mantiene lo demás: con un altavoz Bluetooth nunca vibra, durante las llamadas se apaga sola y usa `HapticGenerator` sobre la misma sesión global del ecualizador (Android 12 o superior). Si el teléfono no lo trae, el interruptor aparece deshabilitado con la explicación.
- La lista de presets marca con **Vibración activada** los presets que la tienen encendida.
- La casilla por dispositivo de 2.0.14 ya no está en la pantalla Dispositivos: si tenías la vibración encendida en alguna salida, se pasa al preset asignado a esa salida.

## Cómo se usa

1. Abre un preset (o crea uno nuevo) y baja hasta **Vibración con este preset**.
2. Enciéndelo y guarda. Ese preset hará vibrar el teléfono cuando suene en una salida que no sea Bluetooth.
3. Asigna el preset a la salida que quieras desde **Dispositivos**, como siempre.
