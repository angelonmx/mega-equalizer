# Mega Equalizer 2.1.1

Versión `2.1.1` (`versionCode` `2101`).

## Lo que cambia

- **La pantalla de Permisos muestra un permiso por fila.** Antes cada permiso ocupaba tres elementos: la descripción, el estado y un botón aparte para actuar. Ahora es una sola fila con el texto resuelto, por ejemplo **"Notificaciones permitidas. Haz clic para cambiar."**, y se toca la fila para hacer lo mismo que hacía el botón.
- **Con TalkBack** cada fila se lee entera, con su estado y su acción, y anuncia "doble toque para activar". Ya no hay elementos sueltos que recorrer dentro de cada permiso.
- **Shizuku ya no aparece en Permisos.** Su permiso se concede en Cobertura total, así que estaba duplicado. Shizuku sigue funcionando igual: el método de conexión y su permiso se piden desde Cobertura total, como hasta ahora.

## Cómo se usa

1. Abre **Ajustes → General → Permisos**.
2. Cada fila dice cómo está ese permiso y qué hace el toque: "Notificaciones bloqueadas. Haz clic para permitirlas.".
3. Toca la fila. Si Android puede pedir el permiso lo pide en el momento; si ya no se puede pedir, abre la pantalla del sistema que corresponde.
4. Para Shizuku, entra a **Cobertura total** y elige ahí el método de conexión.
