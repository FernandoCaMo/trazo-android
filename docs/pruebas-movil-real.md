# Pruebas que necesitan un móvil real

El emulador no tiene podómetro, no se puede llevar de paseo y sus sensores se mueven a mano
(`adb emu sensor set …`). Estas pruebas quedan para un móvil Android 8 o superior. Anota en cada una
el resultado (✔ / ✘ y qué pasó) y el modelo del móvil.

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
