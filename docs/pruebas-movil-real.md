# Pruebas que necesitan un móvil real

El emulador no tiene podómetro, no se puede llevar de paseo y sus sensores se mueven a mano
(`adb emu sensor set …`). Estas pruebas quedan para un móvil Android 8 o superior. Anota en cada una
el resultado en la tabla de abajo.

## Resultados

Rellena una fila por prueba y móvil (si haces una prueba en dos móviles, duplica la fila). En
«Observaciones» apunta lo que falle o sorprenda, con la hora para buscarlo en Logcat si estaba
conectado. Los fallos se arreglan en la rama `fix-pruebas-reales`.

| Prueba | Móvil y versión de Android | Resultado (✔/✘) | Observaciones |
| --- | --- | --- | --- |
| 1 · Grabar 1 km real | | | |
| 2 · Podómetro del sistema | | | |
| 3 · Pasos estimados con el acelerómetro | | | |
| 4 · Pasos con la pantalla apagada | | | |
| 5 · Brújula «Volver al inicio» | | | |
| 6 · Aviso de calibración | | | |
| 7 · Mapa nocturno | | | |
| 8 · Desnivel con el barómetro | | | |
| 9 · Móvil sin sensores | | | |
| 10 · Enviar una ruta por Bluetooth (A → B) | | | |
| 11 · Bluetooth: fallos y cancelación | | | |
| 12 · Bluetooth sin permiso / Android ≤ 11 | | | |
| 13 · Abrir una ruta con una etiqueta NFC | | | |
| 14 · Escribir una etiqueta NFC | | | |
| 15 · Bloquear una etiqueta | | | |
| 16 · Recorrido con TalkBack | | | |
| 17 · Versión de producción (R8) instalada | | | |

Ejemplo: `| 10 · Enviar una ruta por Bluetooth (A → B) | A: Pixel 6, Android 15 · B: Redmi Note 11, Android 13 | ✔ | Pidió vincular la primera vez |`

## 0. Instalar la app desde Android Studio por USB

1. En el móvil: **Ajustes → Información del teléfono** y pulsa 7 veces en **Número de compilación**
   (en Xiaomi es «Versión de MIUI/HyperOS»; en Samsung está en «Información de software»).
   Aparece «Ya eres desarrollador».
2. **Ajustes → Sistema → Opciones para desarrolladores**: activa **Depuración por USB**.
   En Xiaomi activa también «Instalar vía USB».
3. Conecta el móvil al PC con un cable de datos (no solo de carga). En el móvil, acepta
   **«¿Permitir depuración por USB?»** y marca «Permitir siempre desde este ordenador».
4. En Android Studio, abre el proyecto `Trazo`. En la barra superior, elige tu móvil en la lista
   de dispositivos (sale con su modelo) y pulsa **Run ▶** (Mayús+F10).
5. Para ver los registros de las pruebas: pestaña **Logcat**, filtro `tag:Trazo`. Los mensajes
   `Sensor … registrado / liberado` solo salen en la versión debug, que es la que instala Run.

Si el móvil no aparece: cambia el modo USB a «Transferencia de archivos», prueba otro cable y,
en Windows, instala el controlador USB del fabricante.

## 0b. Instalar el APK en un segundo móvil (sin cable)

Para las pruebas 10 a 12 hacen falta dos móviles con Trazo. El segundo no necesita Android Studio:

1. **Generar el APK** (en el PC, desde la carpeta del proyecto): `./gradlew assembleDebug` y copiar
   `app/build/outputs/apk/debug/app-debug.apk` a `docs/apk/trazo-debug.apk`. Ese archivo no se sube
   a git (está en `.gitignore`): genéralo de nuevo cada vez que cambie la app.
2. **Pasar el archivo** al móvil: por cable USB (modo «Transferencia de archivos», a la carpeta
   Descargas), por Google Drive o enviándotelo por correo o mensajería a ti mismo.
3. **Abrirlo** en el móvil: app **Archivos** (o «Mis archivos» en Samsung) → Descargas →
   `trazo-debug.apk`, o tócalo en el correo o el chat.
4. **Permitir «instalar apps desconocidas»**: la primera vez Android dice que no puede instalar
   apps de ese origen y ofrece **Ajustes**. Activa **Permitir de esta fuente** para la app desde la
   que lo abriste (Archivos, Chrome, Gmail…) y vuelve atrás. La ruta manual es **Ajustes → Apps →
   Acceso especial → Instalar apps desconocidas**.
5. Pulsa **Instalar**. Si Google Play Protect avisa de una app desconocida, elige **Más detalles →
   Instalar de todos modos** (es tu propia app, firmada con la clave de depuración).

Si ya tenías Trazo instalado desde otro PC, Android dice «La app no se ha instalado» porque la firma
de depuración es distinta: desinstálala antes (se borran sus rutas). Cuando acabes las pruebas puedes
volver a desactivar el permiso de instalar apps desconocidas. Sin cable no hay Logcat: si algo falla
en este móvil, apunta la hora y repítelo con el cable puesto.

## 1. Grabar 1 km real (criterio de la fase 4)

1. Sal a la calle, abre **Grabar** y pulsa **Iniciar**. Concede la ubicación **precisa**, las
   notificaciones y la **actividad física**.
2. Camina 1 km con la pantalla apagada y el móvil en el bolsillo. A mitad, pausa 1 minuto y reanuda.
3. **Finalizar**. Abre **Mis rutas**.

Comprueba: la distancia está entre 0,95 y 1,1 km (compárala con Google Maps); el trazado sigue las
calles sin saltos; el tiempo no cuenta la pausa; el desnivel es razonable (en llano, menos de 15 m);
la notificación se vio mientras grababas.

## 2. Podómetro del sistema (RF-13, RS-07)

1. Antes de iniciar, comprueba en Ajustes → Apps → Trazo → Permisos que «Actividad física» **no** está
   concedido (si lo está, quítalo).
2. Inicia una grabación: tras las notificaciones aparece la petición de **actividad física** (en
   Android 10 o superior). Concédela.
3. Camina **100 pasos contados** con el móvil en la mano y otros 100 en el bolsillo.

Comprueba: la etiqueta dice **«Pasos»** (no «estimados»); la cifra queda a ±5 % de 200; Logcat muestra
`Sensor podómetro (CONTADOR): registrado`. Muchos podómetros esperan unos 10 pasos antes de contar
y entregan los pasos por lotes: que la cifra avance a saltos es normal.

## 3. Pasos estimados con el acelerómetro (RS-08, RPM-04)

1. Quita el permiso de actividad física y vuelve a iniciar una grabación. Cuando lo pida, pulsa
   **No permitir**.
2. Camina otros 100 pasos contados.

Comprueba: aparece el aviso «Se graba igual; los pasos se estimarán con el acelerómetro»; la etiqueta
dice **«Pasos (estimados)»**; la cifra queda a ±15 % de 100; Logcat muestra
`Sensor podómetro (ACELEROMETRO)`. Sentado y quieto con el móvil en la mano, los pasos no deben subir.

## 4. Pasos con la pantalla apagada y liberación del sensor (RS-13)

1. Graba, apaga la pantalla y camina 50 pasos. Enciende la pantalla.
2. Pulsa **Pausar** y camina 30 pasos. Pulsa **Reanudar**.
3. **Finalizar**.

Comprueba: los 50 pasos con la pantalla apagada cuentan; los 30 de la pausa **no**; Logcat muestra
`liberado` al pausar y al finalizar, y `registrado` al reanudar.

## 5. Brújula «Volver al inicio» (RF-14, RS-09)

1. En un sitio abierto, inicia una grabación y camina unos 200 m en línea recta.
2. Pulsa el botón de la flecha (junto a SOS). Sujeta el móvil **plano**, con la pantalla hacia arriba.
3. Gira sobre ti mismo despacio.

Comprueba: la flecha apunta hacia donde empezaste (el punto de partida a la vista o comparado con
el mapa), con un error de unos 15° como mucho; el texto cambia entre «Gira … a la izquierda/derecha»,
«Sigue recto» y «Date la vuelta»; la flecha se mueve suave, sin temblar; la distancia baja al volver
y a menos de 20 m sale «Estás en el punto de inicio». Repite con el móvil en **horizontal**.
Al salir de la pantalla, Logcat muestra `Sensor brújula: liberada`.

## 6. Aviso de calibración (RS-10)

1. Con la pantalla de la brújula abierta, acerca el móvil a un altavoz, un imán o la puerta de un
   coche.

Comprueba: aparece la tarjeta «La brújula no es fiable ahora mismo…». Aléjate y mueve el móvil
dibujando un ocho: la tarjeta desaparece. (Algunos móviles no informan de la precisión; si no
aparece nunca, anótalo con el modelo).

## 7. Mapa nocturno con el sensor de luz (RF-21, RS-11)

1. Abre la ficha de una ruta con el mapa a la vista.
2. Tapa con el dedo el sensor de luz (arriba, junto a la cámara frontal) o entra en una habitación
   a oscuras.
3. Destápalo o vuelve a la luz.

Comprueba: con poca luz el mapa se oscurece (agua azulada, trazado verde claro bien visible); al
volver a la luz el mapa se aclara, pero no parpadea en una sombra pasajera. Haz lo mismo en
**Grabar**. Al ir a Inicio, Logcat muestra `Sensor de luz: liberado`.

## 8. Desnivel con el barómetro (RF-22, RS-12)

Solo si el móvil tiene barómetro. Ajustes no lo dice, pero sí la app «Sensor Test» o «CPU-Z»; y si
al iniciar una grabación Logcat muestra `Sensor barómetro: registrado`, lo tiene.

1. Inicia una grabación en la planta baja de un edificio. Espera 20 s quieto.
2. Sube 3 pisos por la escalera (unos 9 m), espera 20 s y vuelve a bajar.
3. Pausa, sube en ascensor 3 pisos, reanuda y finaliza.

Comprueba: el «Desnivel +» queda entre +6 y +12 m (el GPS daría una cifra mucho peor); el ascensor
durante la pausa no suma; la ruta guardada en Mis rutas tiene ese desnivel; Logcat muestra el
barómetro `liberado` al pausar y al finalizar. En un móvil sin barómetro el desnivel sale del GPS,
como antes.

## 9. Móvil sin sensores (RS-15)

Si tienes un móvil barato sin brújula o sin podómetro, instala también ahí. Comprueba: la app se
instala; sin brújula la pantalla «Volver al inicio» da la dirección en texto («El inicio está hacia
el suroeste…»); sin podómetro se usan los pasos estimados.

## 10. Enviar una ruta entre dos móviles por Bluetooth (RF-15, RC-14 a RC-19) — criterio de la fase 6

El emulador tiene Bluetooth, pero no hay un segundo móvil con el que conectar: la transferencia
solo se puede probar con dos móviles reales con Trazo instalado (A envía, B recibe).

1. En B: **Mis rutas** → icono de Bluetooth (arriba) → **Esperar una ruta**. Acepta el permiso de
   «Dispositivos cercanos» y la petición de hacerse visible 120 s.
2. En A: **Mis rutas** → ⋮ de una ruta grabada → **Enviar por Bluetooth** → **Buscar móviles**.
   Acepta el permiso. B tiene que aparecer en la lista (como «Encontrado», o «Vinculado» si ya lo estaba).
3. Pulsa B. Si no estaban vinculados, Android muestra en los dos el código de vinculación:
   acéptalo en ambos.

Comprueba:
- A pasa por «Conectando…» y «Enviando…» y termina en «Ruta enviada a …».
- B pasa por «Recibiendo…» y termina en «Ruta "…" guardada en Mis rutas».
- En B, la ruta aparece en Mis rutas con la etiqueta **Recibida**, con la misma distancia, desnivel y
  trazado que en A.
- Repite el envío ya vinculados: B sale arriba como «Vinculado» sin buscar y no se pide código.

## 11. Bluetooth: fallos y cancelación (RC-18, RC-19)

Con los dos móviles de la prueba 10:
- **Cancelar**: en B pulsa Cancelar mientras espera; en A, intenta enviar → «No se pudo conectar…».
- **Nadie envía**: deja B esperando 2 minutos → «Nadie ha enviado una ruta. Puedes volver a esperar.»
  (Esto se ha probado también en el emulador.)
- **Fuera de alcance**: con A enviando una ruta larga (importa un GPX grande), aléjate con B unos 30 m
  o detrás de varias paredes → los dos muestran «Se ha cortado la conexión…» y B no guarda
  nada a medias.
- **Bluetooth apagado a mitad**: apaga el Bluetooth de A mientras conecta → «Se ha apagado el
  Bluetooth y se ha cortado la conexión» y el botón «Activar Bluetooth».
- **Salir de la pantalla**: pulsa atrás mientras espera o envía. Logcat muestra `Bluetooth: liberado`
  y en el otro móvil la conexión termina con error, sin colgarse.

## 12. Bluetooth sin permiso y en Android 11 o anterior (RPM-02 a RPM-05, RPM-07)

- Deniega «Dispositivos cercanos» dos veces: la segunda vez Trazo ofrece abrir Ajustes, y siempre
  queda el botón **Enviar el GPX con otra app** (correo, mensajería, Quick Share…).
- **Android 8 a 11** (si tienes uno): ahí no existe el permiso de «Dispositivos cercanos». Al buscar,
  Trazo pide la **ubicación** (el sistema la exige para descubrir dispositivos Bluetooth); para
  recibir no pide nada. Comprueba que la búsqueda encuentra el otro móvil tras concederla.

## 13. Abrir una ruta con una etiqueta NFC (RF-16, RC-20)

El emulador no tiene NFC. Se ha probado con `adb shell am start -a android.nfc.action.NDEF_DISCOVERED
-d trazo://ruta/…`, que es el intent que genera Android al leer la etiqueta, pero falta la lectura
física. Necesitas una etiqueta NFC regrabable (NTAG213/215/216: llaveros o pegatinas baratas).

1. Escríbela antes con la prueba 14 (o con la app «NFC Tools», registro URI `trazo://ruta/rio-chillar`).
2. Con Trazo **cerrado** (quítalo de recientes) y la pantalla desbloqueada, acerca la etiqueta a la
   parte trasera del móvil.

Comprueba: se abre Trazo directamente en la ficha de Río Chíllar, con su nombre en la barra. Repite
con Trazo abierto en otra pestaña: salta a la ficha. Con una etiqueta de otra cosa (una tarjeta de
transporte, un enlace web) Trazo no se abre.

## 14. Escribir una etiqueta NFC (RF-16, RC-21, RC-22)

1. Explorar → una ruta → icono de NFC de la barra superior → «Escribir etiqueta NFC».
2. Acerca una etiqueta regrabable y mantenla quieta 1 s.

Comprueba:
- «Etiqueta escrita…». Lee la etiqueta (prueba 13) y abre esa ruta.
- Acerca otra etiqueta sin salir de la pantalla: también se escribe (varios paneles seguidos).
- Retira la etiqueta demasiado pronto: «No se pudo escribir. Mantén el móvil quieto…».
- Acerca una tarjeta bancaria o de transporte: «Esta tarjeta no admite NDEF…».
- Apaga el NFC en Ajustes y vuelve: «El NFC está desactivado…» y el botón **Abrir ajustes de NFC**.
  Al activarlo y volver, la pantalla vuelve a esperar la etiqueta.
- Logcat muestra `NFC: modo lector activado` al entrar y `desactivado` al salir o ir a Inicio.
- En un móvil sin NFC, el icono de NFC no aparece en la ficha (comprobado en el emulador).

## 15. Bloquear una etiqueta (opcional, no se puede deshacer)

Usa una etiqueta que no te importe perder. Activa «Bloquear la etiqueta al escribirla», confirma y
escríbela. Comprueba: «Etiqueta escrita…»; al intentar escribirla otra vez, «Esta etiqueta está
bloqueada y no se puede escribir»; sigue abriendo la ruta al leerla. Si la etiqueta no admite
bloqueo, sale «Etiqueta escrita, pero esta etiqueta no se puede bloquear».

## 16. Recorrido con TalkBack (RNF-06) — fase 7

En el emulador se revisó lo que lee TalkBack en cada pantalla, pero los gestos de TalkBack no se
pueden simular con fiabilidad. Activa TalkBack (**Ajustes → Accesibilidad → TalkBack**; atajo: mantener
pulsadas las dos teclas de volumen 3 s) y recorre la app **solo con gestos**: deslizar a la derecha o a
la izquierda pasa al elemento siguiente o al anterior, y doble toque activa el elemento.

Comprueba en cada pestaña:

- **Explorar**: cada tarjeta se lee entera («Cañón del río Bailón. Zuheros, Córdoba. Dificultad
  Moderada…») y al final dice «toca dos veces para abrir la ficha». En **Filtros**, el control de
  **Distancia** se puede enfocar y se mueve con deslizar arriba o abajo (o con las teclas de volumen).
  En el emulador ese control salía como «no visible» para la accesibilidad: anota si en tu móvil
  TalkBack lo salta.
- **Ficha**: «Distancia: 3,9 km», «Duración: 1 hora y 15 minutos», «Dificultad: Fácil»; cada hora de
  la previsión se lee como una frase.
- **Grabar**: inicia una grabación y recorre las cifras: «Tiempo: 2 minutos y 5 segundos», «Ritmo: sin
  datos» al principio. Al pausar, TalkBack anuncia «En pausa». Botón SOS y su diálogo.
- **Volver al inicio**: la flecha se lee como «El inicio está a … m, hacia el …».
- **Mis rutas**: cada ruta dice «toca dos veces para ver las opciones» y abre el menú.
- **Compartir**: los estados («Buscando móviles cercanos…», «Esperando una ruta…») se anuncian solos.
- **Perfil**: cada campo dice su nombre y su ayuda.

Anota cualquier elemento que TalkBack lea en inglés, que no diga nada o que no se pueda activar.

## 17. Versión de producción (R8) instalada (RNF-11) — fase 7

R8 quita y renombra código, y lo que se usa por reflexión puede romperse **solo** en la versión de
producción. En el emulador se probó todo lo que no necesita hardware real. Aquí se repiten las
funciones de hardware con la release:

1. Crea la clave y `keystore.properties` como explica el README («Versión de producción») y genera
   el APK con `./gradlew assembleRelease` (`app/build/outputs/apk/release/app-release.apk`).
2. **Desinstala** antes la versión de depuración: la firma es distinta y Android no deja instalar
   una encima de la otra (se borran las rutas guardadas).
3. Instala `app-release.apk` como en la sección 0b y repite, en corto, las pruebas 1 (grabar unos
   minutos), 2 (pasos), 10 (Bluetooth entre dos móviles; los dos con la misma versión) y 13 (NFC).
4. Si algo se cierra, con el cable puesto busca en Logcat `FATAL EXCEPTION`: los nombres saldrán
   ofuscados (`a.b.c`). Pásame la traza junto con `app/build/outputs/mapping/release/mapping.txt`
   de esa misma compilación para traducirla.
