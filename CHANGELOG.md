# Historial de cambios

Todas las versiones publicadas de Mega Equalizer.

## 2.1.3 - 2026-12-16

### Editar un preset abre el editor, sin un segundo diálogo

- Antes, al elegir **Editar** en el diálogo de acciones de un preset aparecía otro diálogo con las mismas opciones (activar, editar, eliminar), y había que elegir Editar otra vez. Ahora **Editar abre el editor directamente**, tanto desde el diálogo como desde la acción **Editar** del menú de acciones de TalkBack.
- El resto de las acciones del diálogo no cambia: activar, duplicar, copiar al portapapeles, compartir y eliminar siguen igual.
- Al volver del editor, la lista se actualiza y no se vuelve a abrir ningún diálogo.

## 2.1.2 - 2026-12-13

### Nombre del archivo al exportar y compartir

- Antes de exportar o compartir un grupo de presets, la app pide el nombre del archivo en un diálogo, con **mega-equalizer** escrito por omisión. Al aceptar se crea el archivo con ese nombre y su extensión `.bpbmeq`; antes el nombre se armaba solo con la fecha.
- La copia de configuración completa también pide nombre antes de exportar, y **se puede compartir** desde **Ajustes → Datos y respaldo** con el botón nuevo **Compartir copia de seguridad (.stnmeq)**.
- La lista de presets gana **Compartir todos los presets** y **Compartir seleccionados** en el menú de más opciones; los dos piden el nombre primero.
- Un preset individual no pregunta nada: ya trae su nombre, así que se exporta y se comparte como antes.

## 2.1.1 - 2026-12-11

### Permisos con una fila por permiso

- Cada permiso ocupa una sola fila con el texto resuelto y la acción en la misma frase ("Notificaciones permitidas. Haz clic para cambiar."); al tocar la fila se hace lo mismo que antes hacía el botón aparte.
- Cada fila se lee entera con TalkBack, con su estado y su acción, y anuncia "doble toque para activar".
- La fila de Shizuku se quita de Permisos porque su permiso se concede en Cobertura total. Shizuku y su permiso no cambian: se siguen gestionando desde Cobertura total.
- Los permisos que la app no puede cambiar abren los ajustes de la app, y el texto de introducción de la pantalla se actualiza.

## 2.1.0 - 2026-12-11

### Extensiones correctas, presets que no se recortan y Ajustes por categorías

- **Extensión correcta al exportar**: cada formato tiene su propio tipo MIME, así que el archivo queda como `.pbmeq`, `.bpbmeq` o `.stnmeq` en lugar de terminar en `.json` pegado. Los archivos viejos se siguen importando.
- **Cada preset conserva sus bandas y su rango** al exportar, copiar e importar; la cantidad de bandas de Ajustes pasa a ser el valor por omisión de los presets nuevos.
- **Bandas guardadas por frecuencia**: las conversiones entre cantidad de bandas usan la frecuencia real de cada banda.
- **Aumento de decibelios** configurable de 0.1 a 1 dB, aplicado al editor, al deslizador y a las acciones de TalkBack.
- **Copia de seguridad completa**: el respaldo lleva los presets con sus frecuencias y todas las preferencias, incluidas las asignaciones de preset a salida.
- **Ajustes en cuatro categorías** (General, Apariencia, Ecualización, Datos y respaldo), con el estado de permisos y cobertura total en la fila.
- **Cobertura total sin ADB inalámbrico**: el método de conexión se elige en un diálogo de opción única, Shizuku o root.
- **Lista de presets** de una sola fila con un diálogo de acciones al tocar el preset, y **Dispositivos** mostrando solo las asignaciones que existen.

## 2.0.15 - 2026-12-10

### La vibración va dentro de cada preset

- La casilla **Vibración con este preset** ahora vive en la configuración de cada preset, en el editor, después del ecualizador. Cada preset tiene la suya y viene **apagada en todos**.
- Como los presets se asignan a cada salida, la vibración sigue al preset: el de los auriculares puede vibrar y el del altavoz del teléfono no.
- Se mantiene todo lo demás: nunca vibra con un altavoz Bluetooth ni durante las llamadas, usa `HapticGenerator` (Android 12 o superior) sobre la misma sesión global del ecualizador, y si el teléfono no lo trae el interruptor aparece deshabilitado con su explicación.
- La lista de presets marca con **Vibración activada** los presets que la tienen encendida.
- La casilla por dispositivo de 2.0.14 desaparece de la pantalla Dispositivos. Si tenías la vibración encendida en alguna salida, se pasa al preset asignado a esa salida para no perder el ajuste.
- El efecto se crea solo mientras el preset con vibración está sonando y se libera al cambiar de preset, al apagarla o al cerrar el servicio.

## 2.0.14 - 2026-12-10

### Vibración ligada al dispositivo de salida

- Nueva casilla **Vibración con este dispositivo** en la pantalla Dispositivos, dentro de las acciones de cada salida (doble toque o menú de acciones de TalkBack). Se guarda por dispositivo, igual que el preset, y viene **apagada en todos**.
- La vibración sigue al dispositivo que está sonando: se puede encender con el altavoz del teléfono o con auriculares, y queda siempre apagada con un altavoz Bluetooth y durante las llamadas.
- Usa `HapticGenerator` (Android 12 o superior) sobre la misma sesión global donde vive el ecualizador. Si el teléfono no lo trae, la casilla aparece deshabilitada con su explicación.
- El efecto se crea solo mientras el interruptor está encendido y se libera al apagarlo o al cerrar el servicio, así que no queda consumiendo batería de fondo.
- No cambia nada del ecualizador ni de la lógica de presets por dispositivo: esto se suma.

## 2.0.13 - 2026-12-05

### Mejor compatibilidad con "Sonido de aplicación independiente" de Samsung

- Con ese modo activo, el audio de una app puede salir por otra salida y el ecualizador global no lo alcanza. Para ecualizar la salida Bluetooth en ese modo hay que activar Cobertura total con Shizuku o root: la app aplica entonces un efecto a cada sesión de audio activa, con el preset de la salida donde suena.
- Sin Cobertura total, el ecualizador solo se aplica a la salida Bluetooth mientras el dispositivo está conectado, no con el sonido de aplicación independiente.
- Con Cobertura total desactivada, todo funciona igual que en 2.0.12: la salida Bluetooth conectada se sigue ecualizando como antes.

## 2.0.12 - 2026-12-05

### Corrección: la salida Bluetooth conectada siempre tiene prioridad

- Si hay una salida Bluetooth conectada, el ecualizador la prioriza y le aplica su preset aunque Android también reproduzca audio por otra salida, como el altavoz del teléfono con "Sonido de aplicación independiente" de Samsung. Antes, al activar esa función el altavoz pasaba a ser la salida en uso y el altavoz Bluetooth dejaba de ecualizarse.
- Sin Bluetooth conectado, todo sigue igual: decide la salida que está sonando.

## 2.0.11 - 2026-12-04

### Corrección: el preset sigue a la salida que está sonando

- La salida principal ahora es la que Android usa de verdad para reproducir medios, no la primera conectada que tenga preset. Un altavoz o auriculares Bluetooth sin preset ya no heredan el preset del altavoz del teléfono: sin preset en la salida en uso, no se aplica ecualización.
- Si la salida en uso cambia sin conectar ni desconectar nada, el servicio lo detecta en su comprobación periódica y reaplica.
- No cambia el modo "Sonido de aplicación independiente" de Samsung: el ecualizador global sigue siendo uno solo.

### Se quitan el refuerzo de graves y la reverberación

- Android no permite que una app aplique estos efectos al audio de otras apps: la reverberación es un efecto auxiliar que solo recibe audio de reproductores que se conecten a él, y el refuerzo de graves global depende del fabricante. En la práctica no sonaban, y el refuerzo de graves se logra con el propio ecualizador.
- El editor de presets ya no muestra esos controles. Los presets, archivos importados y respaldos que traen esos datos se siguen abriendo sin problema: los campos viejos se ignoran.

## 2.0.9 - 2026-12-03

### Interfaz: sin duplicados y selección de dispositivos más práctica

- Pantalla Dispositivos reorganizada en una sola lista: primero las salidas conectadas (la que está en uso va marcada), luego los Bluetooth vinculados y al final los recordados. Cada fila es un solo elemento accionable con TalkBack.
- Los presets generales por tipo de salida se eligen desde un solo botón que abre el listado de tipos, en lugar de ocho filas siempre visibles.
- Elegir un preset ahora pide confirmación con Aceptar, en vez de aplicarse con un solo toque.
- El editor de presets ya no incluye la sección de dispositivos: las asignaciones se gestionan solo desde la pantalla Dispositivos, y guardar un preset ya no modifica sus asignaciones.
- Lista de presets: se quita el botón Editar redundante; tocar la tarjeta del preset abre el editor.
- Ajustes reorganizados por categorías (General, Ecualizador, Apariencia, Actualizaciones y Datos); se quitan los accesos repetidos de Acerca de y del estado de actualizaciones, que siguen disponibles en sus propias pantallas del menú.
- Exportar todos los presets ahora guarda un archivo de verdad, como la exportación por selección, en lugar de abrir Compartir.
- Nueva creación de asignaciones paso a paso con "Añadir asignación": primero el tipo de salida, luego el dispositivo (o toda la categoría) y al final el preset, con Guardar.
- Acciones de TalkBack en presets (Activar, Editar, Eliminar con confirmación) y en cada dispositivo (Cambiar preset, Quitar asignación), disponibles desde el menú de acciones de TalkBack.
- Nuevas opciones en Ajustes: iniciar el ecualizador al encender el teléfono; tema negro puro (AMOLED) y colores de acento (verde, naranja, rosa, morado); anuncios hablados completos o reducidos. Los guardados, las asignaciones y las descargas completadas siempre se anuncian.
- El editor de presets ahora trata cada efecto por separado: al crear un preset todo empieza desactivado y cada interruptor (Ecualizador, Refuerzo de graves, Reverberación) muestra solo sus propios ajustes al activarlo. El refuerzo de graves tiene control de intensidad y la reverberación ofrece seis ambientes (salas y salones).
- Nuevos efectos de audio reales: refuerzo de graves (BassBoost) y reverberación (PresetReverb) por preset, aplicados a la salida principal y a las sesiones de cada app. En dispositivos sin soporte para estos efectos, la ecualización sigue funcionando igual.
- Vista previa en vivo siempre activa en el editor: cada cambio (bandas, pre-amplificador, efectos) se escucha al momento; al descartar con Atrás vuelve el estado guardado sin guardar nada.
- Doble toque sobre un preset abre un diálogo con las mismas acciones del menú de TalkBack (Activar, Editar, Eliminar); doble toque sobre una asignación abre Cambiar preset y Quitar asignación, y quitar ahora pide confirmación. "Activar" asigna el preset a la salida en uso.
- Ajustes: el tema y el color de acento pasan a la categoría General junto a la gestión de permisos; al abrir la app se verifican los permisos necesarios y se ofrece revisarlos si falta alguno; la pantalla Acerca de tiene una cabecera con el icono, el nombre y la versión.
- Ajustes del ecualizador más configurables: rango de ganancia elegible entre ±6, ±9, ±12 (predeterminado) y ±15 dB, limitado siempre al rango real del dispositivo; botones para restablecer cada efecto por separado en el editor; búsqueda de presets por nombre en la lista.

## 2.0.8 - 2026-12-03

### Corrección: varias salidas conectadas a la vez

- Se corrige la elección de la salida principal cuando hay varios dispositivos conectados: antes ganaba la salida de mayor prioridad aunque no tuviera preset asignado, y al no resolver ninguno la ecualización se apagaba por completo, aunque otra salida conectada sí tuviera el suyo.
- Ahora la salida principal es siempre una salida con preset asignado cuando existe alguna; los empates se resuelven con el orden de prioridad habitual (cableado, USB, Bluetooth, altavoz).
- Las sesiones de audio nuevas y las ya activas usan la misma salida principal de la última evaluación, en lugar de recalcular una ruta distinta en cada punto del servicio.

## 2.0.5 - 2026-12-01

### Dispositivos y permisos

- Inicio simplificado: estado del servicio y salidas conectadas con sus presets asignados.
- Asignaciones de dispositivos organizadas en grupos para salidas conectadas, tipos generales, Bluetooth y dispositivos recordados.
- Nueva pantalla de Permisos con estados y accesos a los ajustes de accesibilidad, notificaciones, Bluetooth, batería e instalación de actualizaciones.
- Solicitud inicial de los permisos runtime de notificaciones y Bluetooth, con opciones para volver a concederlos desde Permisos.
- Las instalaciones nuevas activan la ecualización de forma predeterminada; se conserva el estado guardado de las instalaciones existentes.

## 2.0.4 - 2026-12-01

### Audio, presets y accesibilidad

- Drawer de navegación y pantalla de inicio con estado, salidas, presets asignados y versión.
- Previsualización temporal de presets, edición por secciones y selección de 3 a 32 bandas.
- Formatos `.pbmeq`, `.bpbmeq` y respaldo completo `.stnmeq`; añadir compartir y copiar presets.
- Ajustes agrupados, restauración completa y mejor información accesible de actualizaciones.
- Se mantiene la compatibilidad de importación con los contenedores JSON anteriores.

## 2.0.3 - 2026-11-29

### Mantenimiento y estabilidad

- Versión y metadatos de compilación alineados con `versionCode` 2003.
- Resolución de conflictos y consolidación de presets de 20 bandas, con migración automática desde presets de 10 bandas.
- Corrección de asignaciones para varias salidas activas, evitando aplicar dos veces la ecualización.
- Compatibilidad de importación y exportación con `.ppq` y JSON, además de gestión múltiple de presets.
- APK firmados para ARM64, ARMv7 y universal.

## 2.0.1 - 2026-11-29

### Ecualizador de 20 bandas

- Nuevas bandas: 20, 30, 45, 65, 100, 150, 220, 320, 470, 700, 1 000, 1 500, 2 200, 3 200, 4 700, 6 800, 10 000, 13 500, 17 000 y 20 000 Hz.
- Ganancia de −12,0 dB a +12,0 dB en pasos de 0,5 dB, tanto en las bandas como en el preamp.
- Los botones `−` / `+` y las acciones de TalkBack cambian medio decibelio.
- Los presets de 10 bandas guardados por versiones anteriores se convierten automáticamente mediante interpolación logarítmica; no hay que volver a crearlos.
- Las plantillas se adaptan a las 20 bandas y el motor usa las nuevas frecuencias en `DynamicsProcessing` y en el ecualizador del sistema.

### Importar y exportar presets

- Nuevo formato `.ppq` con `format`, `version`, `exported_at` y una lista de presets con `id`, `name`, `preamp_db` y `bands` (`freq_hz`, `gain_db`).
- Exportación de uno o varios presets mediante el selector de archivos del sistema y opción para compartirlos.
- Importación de archivos `.ppq` o JSON desde el selector del sistema, con validación de estructura y carga de todos los presets.
- Los nombres duplicados se renombran automáticamente con un número; los identificadores repetidos reciben uno nuevo.
- El editor incorpora **Importar desde el portapapeles**, junto a **Cargar plantillas**. Acepta tanto un preset individual como el contenedor completo y carga los valores al instante.

### Gestión de presets

- Nuevo menú **Más opciones** en la lista de presets.
- Selección múltiple con casillas, seleccionar todos, deseleccionar todos y contador de seleccionados.
- Exportar o compartir los presets seleccionados y eliminarlos tras una confirmación.
- Los cambios se conservan al volver del editor y las asignaciones de los presets eliminados se limpian en bloque.

### Calidad y publicación

- Se mantienen exactamente tres APK: `arm64-v8a`, `armeabi-v7a` y universal, firmados con la misma clave.
- Notas de la versión, novedades dentro de la app y documentación actualizadas para 2.0.1.

## 2.0 - 2026-11-27

### Varias salidas de audio a la vez

- El motor detecta todas las salidas conectadas y aplica a cada una su preset asignado: altavoz, auriculares, USB, HDMI, auxiliar, Bluetooth y otras.
- Compatible con equipos que reproducen sonido independiente en dos salidas, como el altavoz del teléfono y un altavoz Bluetooth.
- Cuando dos salidas conectadas usan presets distintos, se desactiva el efecto global de la sesión 0 para evitar la doble ecualización y cada salida se procesa con su propio efecto por sesión.
- Si todas las salidas comparten el mismo preset, se mantiene el efecto global para toda la mezcla.

### Cobertura total por salida

- El analizador de `dumpsys audio` extrae ahora el tipo de dispositivo y una clave estable de la salida de cada sesión.
- Las claves Bluetooth usan la dirección MAC; el resto usa la categoría del dispositivo (altavoz, cableados, USB, auxiliar, HDMI u otros).
- Cada sesión recibe el preset de su salida real, con respaldo a la categoría y al altavoz.
- La estrategia de accesibilidad de TalkBack se ecualiza con el preset del altavoz.
- Los receptores de sesiones de reproductores eligen la primera salida conectada y usan el altavoz como respaldo.

### Sistema y permisos

- Nuevo permiso `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` para solicitar la exención de optimizaciones de batería desde Ajustes.
- Actualizados README, notas de la versión, novedades dentro de la app y avisos de terceros para 2.0.

## 1.3 - 2026-11-10

### Cobertura total de canales

- Nueva pantalla **Cobertura total** para ecualizar también llamadas, alarmas, notificaciones y canales que el efecto global del fabricante deja fuera.
- La app descubre las sesiones de audio activas del sistema y les añade un ecualizador propio, sin grabar el audio ni enviar datos a Internet.
- Modo **Automático**: conserva el efecto global para toda la mezcla y añade efectos por sesión solo a llamadas y canales de voz.
- Modo **Solo por sesión** (avanzado): libera el efecto global y aplica un ecualizador a cada sesión activa descubierta. Avisa de que los sonidos sin sesión propia y los sonidos muy cortos pueden quedar sin cubrir.
- El efecto por sesión usa `DynamicsProcessing` cuando el equipo lo permite y recurre al `Equalizer` del sistema cuando el primero no está disponible.
- Las sesiones se consultan cada 5 segundos mientras el servicio está encendido; los efectos se reutilizan y se liberan cuando la sesión termina.

### Acceso sin root mediante ADB

- Nuevo método **ADB inalámbrico**: la app se empareja con la depuración inalámbrica del propio equipo a través de la interfaz local (`127.0.0.1`), sin PC ni cable.
- Emparejamiento dentro de la app con el puerto y el código de 6 dígitos que muestra Android; también se indica el puerto de conexión.
- Identidad ADB RSA generada en el dispositivo con BouncyCastle y guardada en el almacenamiento privado de la app.
- Una sola conexión persistente y un flujo de shell de larga duración entregan las instantáneas de `dumpsys audio`; la app reconecta sola tras errores o reinicios de la depuración.
- Requiere Android 11 o superior para el emparejamiento inalámbrico. En Android 8–10 se puede usar root o un puerto 5555 ya autorizado.

### Acceso root opcional

- Nuevo método **Root (avanzado)** que ejecuta `su -c dumpsys audio` para descubrir sesiones. No instala nada ni modifica archivos del sistema.
- El superusuario puede pedir permiso la primera vez; la app no lo solicita automáticamente en cada consulta.

### Accesibilidad y documentación

- Toda la pantalla de cobertura está en español y es compatible con TalkBack: pasos, estados, advertencias y anuncios hablados.
- La cobertura se detiene al apagar el servicio y se reanuda al reactivarlo.
- README, política de privacidad, registro de cambios y novedades actualizados; avisos de terceros añadidos a la app.
- Se mantienen exactamente tres APK: `arm64-v8a`, `armeabi-v7a` y universal, firmados con la misma clave.

## 1.2 - 2026-11-09

### Ecualización de todo el dispositivo

- El motor global sigue procesando la mezcla completa: multimedia, notificaciones, llamadas y el canal de accesibilidad que usa TalkBack, cuando el fabricante permite efectos globales.
- Nuevo bucle de salud del motor cada 20 segundos: vuelve a aplicar el efecto si Android lo pierde, lo bloquea o lo libera.
- El servicio de accesibilidad refresca el motor cada 15 segundos mientras está activo.
- El servicio en primer plano es persistente (`START_STICKY`) y se recupera tras reinicios, actualizaciones de la app o cierres agresivos mediante `JobScheduler` y un receptor de arranque.
- Se mantiene la regla: si la salida actual no tiene preset, no se aplica ningún efecto.

### Presets persistentes por salida concreta

- Cada salida de audio identificable tiene ahora su propia clave: altavoz, auriculares, USB, HDMI, auxiliar y cualquier otro dispositivo, además de Bluetooth.
- La asignación guarda el nombre, el tipo, la categoría, la dirección y la última vez visto del dispositivo.
- Nueva sección **Dispositivos recordados** en la pantalla Dispositivos: muestra las salidas desconectadas que conservan su preset y permite reasignarlas.
- El editor de presets incluye un selector de **dispositivos concretos** para todas las salidas, no solo Bluetooth.
- Nueva prioridad de resolución: salida concreta → categoría → «Cualquier dispositivo» → sin efecto.

### Actualizaciones accesibles

- El diálogo de actualización muestra el registro de cambios, la arquitectura del dispositivo, la arquitectura instalada y la arquitectura que se descargará, además del nombre y el número de versión.
- Nueva notificación de progreso de descarga en primer plano, con porcentaje, tamaño descargado y tamaño total.
- TalkBack anuncia el inicio de la descarga, el progreso (como mínimo cada 10 % o cada 20 segundos), la finalización, los errores y la cancelación.
- La descarga se puede cancelar desde la notificación.
- Al terminar y verificar el APK se muestra un diálogo para abrir el instalador de Android, además de la notificación de actualización lista.
- La primera vez que se abre una versión recién instalada se muestra una sola vez su registro de cambios. Las instalaciones nuevas no muestran este aviso.
- Se descarta automáticamente cualquier APK descargado que ya esté instalado o que pertenezca a una versión anterior.

### Persistencia y calidad

- Se guardan de forma definitiva presets, asignaciones, dispositivos, perfiles por app, ajustes, tema y estado de actualización.
- Los diálogos y anuncios de TalkBack se mantienen en español.
- Se publican exactamente tres APK: `arm64-v8a`, `armeabi-v7a` y universal con `x86_64` solo dentro del universal.
- Licencia GPLv3 sin cambios.

## 1.1 — 2026-11-08

### Licencia

- El proyecto adopta la **GNU General Public License, versión 3 o posterior**.
- El texto completo de la GPLv3 se incluye dentro del APK y en el archivo `LICENSE`.
- Nueva pantalla **Licencia GPL v3** en Ajustes, accesible con TalkBack.

### Accesibilidad y audio

- El servicio de accesibilidad ahora mantiene activo y refresca el motor global al conectarse.
- El motor global procesa la mezcla completa del dispositivo, incluido el canal de accesibilidad y la voz de TalkBack, cuando el fabricante permite efectos globales.
- Nuevas explicaciones en Ajustes, en la pantalla principal y en la descripción del servicio de accesibilidad.
- Se mantiene el comportamiento de no aplicar nada cuando la salida actual no tiene un preset asignado.

### Documentación y publicación

- README actualizado para la versión 1.1 y la licencia GPLv3.
- Registro de cambios y notas de la versión 1.1 actualizados.
- El workflow de release sigue publicando exactamente tres APK: `arm64-v8a`, `armeabi-v7a` y `universal`.

## 1.0 — 2026-11-08

Primera versión pública.

### Ecualización

- Ecualizador de 10 bandas con ganancia previa (preamp).
- Motor principal `DynamicsProcessing` global con 10 bandas (Android 9+).
- Respaldo con el ecualizador del sistema Android.
- Efectos por sesión de audio para reproductores compatibles cuando el efecto global no está disponible.
- Detección automática de cambios en la salida de audio.

### Presets y asignaciones

- Crear, editar, duplicar y eliminar presets.
- Plantillas: Plano, Más graves, Más agudos, Voz clara y Podcast.
- Asignación por altavoz, auriculares cableados, auxiliar, USB, HDMI, otros y «Cualquier dispositivo».
- Asignación a una categoría Bluetooth completa o a dispositivos Bluetooth concretos.
- Prioridad: dispositivo Bluetooth concreto → categoría Bluetooth → «Cualquier dispositivo».
- Sin preset asignado no se aplica ningún efecto.
- Perfiles por aplicación con el servicio de accesibilidad (opcionales y experimentales).

### Accesibilidad

- Interfaz completa en español.
- Compatible con TalkBack: etiquetas y descripciones de estado claras.
- Botones grandes de ganancia `−` / `+` y controles deslizantes con descripciones en decibelios.
- Anuncios hablados al guardar asignaciones y cambios.
- Navegación por encabezados y objetivos táctiles de tamaño adecuado.

### Sistema y actualizaciones

- Servicio en primer plano con notificación de estado y acción para desactivar.
- Comprobación de actualizaciones solo al abrir la app.
- Selección del APK según la arquitectura real del dispositivo.
- Verificación SHA-256, nombre de paquete y `versionCode` antes de instalar.
- Instalación mediante el instalador del sistema Android.
- Tema claro, oscuro o según el sistema.
- Registro de licencia y política de privacidad dentro de la app.
