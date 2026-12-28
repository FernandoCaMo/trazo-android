# Progreso de Trazo

## 2026-12-28 · Fase 8 · Zoom del mapa al volver a Grabar y letras de la rúbrica en el código
- Hecho:
  - Corregido: al volver de «Volver al inicio» a Grabar, el mapa salía muy alejado. Ahora conserva el zoom y la posición que tenía; también al cambiar de pestaña. Si no había vista guardada, se abre con el zoom de calle en el último punto.
  - Letras e) (eventos, tipos de media y excepciones) y g) (reproducir contenidos multimedia) corregidas en los comentarios de 7 clases y pruebas.
- Archivos clave: `ui/grabar/GrabarFragment.java`, `ui/grabar/GrabarViewModel.java`; comentarios en `multimedia/` (`ProcesadorFotos`, `ReproductorNotas`, `Sonidos`), `VideoFragment`, `TipoMedioTest`, `NotasDeVozTest` y `ProcesadorFotosTest`.
- Cómo probarlo: grabar, pausar, mover y ampliar el mapa, abrir la flecha y volver: el mapa está igual. Comprobado en el emulador comparando los píxeles del mapa antes y después (sin diferencias), también al pasar por Mis rutas. `./gradlew lint test`: 0 errores, 7 advertencias de versiones, 115 unitarias sin fallos. Las instrumentadas no se han repetido (compilan).
- Pendiente / dudas: con la grabación en marcha, cada punto GPS nuevo vuelve a centrar el mapa en la posición, como antes; el zoom no cambia. El vídeo de demostración se grabó antes de este arreglo: hacia 1:08 todavía se ve el mapa alejado.
- Requisitos cubiertos: RS-02 (mapa), criterios e, g y h de la UD5 (documentación).

## 2026-12-28 · Fase 8 · Letras e) y g) de la rúbrica y vídeo de demostración
- Hecho:
  - Letras corregidas según la rúbrica oficial: **e)** eventos, tipos de media y excepciones; **g)** reproducir contenidos multimedia. En la tabla a–h del README, en `docs/rubrica-ud5.md` (sin la nota sobre el intercambio) y en la tabla 7.3 de `docs/diseno-ud5.md`, que ahora coincide con la 1.1.
  - Vídeo de demostración `docs/demo/trazo-multimedia.mp4`: 1 min 35 s, 5,8 MB, 720 × 1560, grabado en el emulador con `adb screenrecord` en una sola toma. Sale el vídeo de Río Chíllar, la foto, la nota de voz, el recuerdo con los tres filtros y las animaciones (latido de «Grabando», micrófono, aviso de desvío, flecha y transiciones). Enlazado en el README con una tabla de minutos y criterios.
- Archivos clave: `README.md`, `docs/rubrica-ud5.md`, `docs/diseno-ud5.md` (7.3), `docs/demo/trazo-multimedia.mp4`.
- Cómo probarlo: abrir el vídeo y comparar las letras e) y g) en los tres documentos. No cambia el código, así que no se han repetido las pruebas.
- Pendiente / dudas:
  - El vídeo no tiene sonido (`screenrecord` no lo graba): la nota se ve reproducirse, pero no se oye. La cámara y el GPS son los simulados del emulador.
  - Los comentarios de algunas clases y pruebas, y las entradas antiguas de este archivo, siguen con las letras e) y g) de antes.
  - Visto al grabar, sin corregir: al volver de «Volver al inicio» a Grabar, el mapa sale muy alejado.
  - La tabla de resultados de `docs/pruebas-movil-real.md` no se ha tocado: la rellena Fernando.
- Requisitos cubiertos: criterios e, g y h de la UD5 (documentación).

## 2026-12-28 · Fase 8 · Vídeo del catálogo en trazo-data y resultado de las pruebas A-01..A-13
- Hecho:
  - `trazo-data`: Río Chíllar tiene vídeo de presentación: «Riachuelo en las montañas de Tejeda» (Santamarcanda, CC BY-SA 4.0, Wikimedia Commons), versión de 480p de Commons (VP9, 4,5 MB). `video_licencia`: «Santamarcanda, CC BY-SA 4.0 (Wikimedia Commons). Sierra de Tejeda (mismo parque natural)». README de `trazo-data` con los campos nuevos y el crédito. GitHub Pages ya sirve el `rutas.json` nuevo (comprobado a los 40 s del push).
  - Corregido: el vídeo de Commons no se reproducía. Tiene el índice al final; para leerlo, ExoPlayer hacía tres peticiones en un segundo, y Commons contestaba 429 (demasiadas peticiones) y 416 sin `Content-Range`. Ahora `VideoFragment` usa `MatroskaExtractor.FLAG_DISABLE_SEEK_FOR_CUES`: una sola petición seguida. En ese vídeo no se puede saltar a mitad (dura 23 s; «Ver otra vez» funciona). El reproductor manda el id y la versión de la app en el User-Agent.
  - Repetidas las capturas 21–24 con el vídeo real.
  - `docs/capturas/fase-8/README.md`: tabla con el resultado de A-01 a A-13 (emulador / móvil real). `docs/pruebas-movil-real.md`: la prueba 23 ya apunta a Río Chíllar.
- Resultado A-01..A-13 (✔ en emulador / pendiente en móvil real):
  - A-01 ✔ / pendiente foto de 12 Mpx (prueba 19).
  - A-02 ✔ solo en prueba instrumentada / pendiente HEIF real (prueba 19).
  - A-03 ✔ / pendiente (prueba 20).
  - A-04 ✔ guardar en la galería / pendiente compartir con otra app (prueba 20).
  - A-05 ✔ / pendiente (prueba 21).
  - A-06 ✔ / pendiente (prueba 21).
  - A-07 no se puede en el emulador / pendiente llamada y auriculares (prueba 21).
  - A-08 ✔ conversión y reproducción / pendiente reducción de 1080p a 720p (prueba 22).
  - A-09 ✔ con el vídeo real de Commons / pendiente (prueba 23).
  - A-10 ✔ latido de «Grabando» / pendiente flecha y aviso de desvío (prueba 24).
  - A-11 ✔ 0 fugas / pendiente (prueba 24).
  - A-12 ✔ / pendiente (prueba 18).
  - A-13 ✔ borrar una ruta / pendiente «Borrar mis datos» con multimedia (prueba 24).
- Archivos clave: `ui/multimedia/VideoFragment.java`, `docs/capturas/fase-8/` (21–24 y `README.md`), `docs/decisiones.md`, `docs/pruebas-movil-real.md`; en `trazo-data`: `rutas.json`, `README.md`.
- Cómo probarlo: `./gradlew lint test` (0 errores, las 7 advertencias de versiones de siempre; 115 unitarias sin fallos) y `./gradlew connectedDebugAndroidTest` (54 instrumentadas sin fallos). En la app: Explorar → deslizar hacia abajo para actualizar → Río Chíllar → «Ver vídeo de presentación».
- Pendiente / dudas: las pruebas 16 y 18–24 en un móvil real. Commons limita las peticiones por IP: tras muchas pruebas seguidas desde la misma conexión devolvió 429 durante unos minutos. Con una reproducción normal no debería pasar, y si pasa sale el aviso con «Reintentar».
- Requisitos cubiertos: RM-12, RM-13 (vídeo del catálogo por streaming con licencia), RM-15 (errores del reproductor), criterios e y h de la UD5.

## 2026-12-28 · Fase 8 · Capturas, dos correcciones y vídeos de Commons
- Hecho:
  - 25 capturas en `docs/capturas/fase-8/`, con un índice (`README.md`) que dice qué prueba A-xx muestra cada una: grabar con foto y nota, permiso del micrófono (pedido, denegado con nota de texto y explicación), nota grabando y reproduciendo, foto durante la grabación, pantalla «Fotos, notas y vídeos», conversión y reproducción del vídeo, recuerdo con los tres filtros y guardado, portada en Mis rutas, vídeo del catálogo por streaming y sin conexión, LeakCanary sin fugas.
  - Corregido: con la ficha abierta, al quitar la red el botón «Ver vídeo de presentación» seguía activo (usaba una consulta puntual en vez del valor del `NetworkCallback`). Comprobado en el emulador: se desactiva con su explicación y vuelve a activarse al volver la red.
  - Corregido: TalkBack decía «Foto 1 de 1» en la primera foto después de añadir la segunda (`AdaptadorFotos.onCurrentListChanged`).
  - Búsqueda en Wikimedia Commons de vídeos de senderos de Andalucía con CC BY o CC BY-SA (resultado en el informe; no se ha subido nada a `trazo-data`).
- Archivos clave: `ui/ficha/FichaRutaFragment.java`, `ui/multimedia/AdaptadorFotos.java`, `docs/capturas/fase-8/`, `docs/decisiones.md`.
- Cómo probarlo: `./gradlew lint test` (0 errores, las 7 advertencias de versiones de siempre; 115 pruebas unitarias sin fallos). En el emulador: abrir una ficha con vídeo y poner el modo avión sin salir de ella.
- Pendiente / dudas: elegir el vídeo del catálogo; con él habrá que repetir las capturas 21–24, que ahora usan un vídeo de prueba puesto solo en el emulador. Las instrumentadas no se han vuelto a pasar porque los cambios son solo de interfaz (borran los datos del emulador).
- Requisitos cubiertos: RM-13 (vídeo sin conexión), RNF-06 (etiqueta de las fotos), criterio h (capturas de la entrega).

## 2026-12-28 · Fase 8 · Multimedia (UD5): fotos, notas de voz, vídeo, recuerdo y animaciones
- Hecho (según `docs/diseno-ud5.md`; lo que no encaja con el diseño va en `docs/decisiones.md`, sección «Fase 8»):
  - **Fotos de la ruta** (RM-01 a RM-04, criterios b, c y d): nueva pantalla «Fotos, notas y vídeos» en el menú ⋮ de cada ruta de Mis rutas (mapa con dónde se hizo cada cosa, fotos, notas, vídeos). «Hacer foto» con la cámara del sistema (sin permiso `CAMERA`) y «De la galería» con el selector de fotos. Cada foto se comprueba por tipo MIME, se decodifica con muestreo, se endereza según el EXIF, se reduce a 1.600 px y se guarda en **WebP** (Android 11+) o JPEG, calidad 80. Una foto puede ser la **portada** de la ruta y sale en su tarjeta de Mis rutas. También se puede hacer foto **durante la grabación** (pestaña Grabar), con la posición actual.
  - **Recuerdo** (RM-05 a RM-07, criterio d): imagen cuadrada de 1.080 px con la foto recortada, filtro (Original, Blanco y negro, Cálido con `ColorMatrix`) y una banda con el nombre, los km, el desnivel y la fecha. Se comparte con `FileProvider` o se guarda en la galería (`MediaStore`, carpeta Trazo; en Android 8–9 con el permiso de almacenamiento y alternativa si se deniega).
  - **Notas de voz** (RM-08 a RM-10, RPM-09, criterios b, c y e): «Nota de voz» en Grabar, hasta 2 min, AAC en `.m4a`, con su posición. Se piden el micrófono en el momento, con explicación, y si se deniega se ofrece una nota de texto (la ruta sigue grabando). Se escuchan con `MediaPlayer`: reproducir y pausar, barra para saltar y tiempos; pausan si otra app toma el audio o se quitan los auriculares.
  - **Vídeo** (RM-12, RM-13, criterios b, c y e): «Grabar vídeo» (máx. 60 s) con la cámara del sistema y conversión con **Media3 Transformer** a H.264/AAC con el lado corto en 720 px. Reproducción con **ExoPlayer**, local o por streaming HTTPS para el «vídeo de presentación» de las rutas del catálogo (campos nuevos `video_url` y `video_licencia` en `rutas.json`, opcionales), con indicador de carga, licencia y avisos sin conexión.
  - **Sonidos** (RM-11): `SoundPool` al iniciar, al finalizar y al salirse de la ruta (tonos propios en `res/raw/`).
  - **Animaciones** (RM-16, RM-17, criterio f): «Grabando» late mientras se graba, el aviso de desvío entra desde arriba, la flecha de «Volver al inicio» gira por el camino más corto, micrófono con vector animado mientras graba y transiciones entre pantallas. Si el sistema tiene las animaciones quitadas, no se anima nada.
  - **Errores y tipos** (RM-14, RM-15, criterio g): cada fallo lleva un motivo (`FalloMedio`) con un mensaje claro (formato no soportado, sin espacio, sin memoria, vídeo no convertido, ruta borrada) y va a Logcat con el tag `TrazoMedia`, solo en depuración.
  - **BD versión 2** (criterio b): `rutas.foto_uri`, tabla `multimedia` (tipo, URI, MIME, posición, duración, tamaño, resolución, fecha; borrado en cascada) y `catalogo.video_url`/`video_licencia`. Migración con `ALTER TABLE`/`CREATE TABLE` por versión, sin `DROP`.
  - **Borrado** (RM-19): borrar una ruta o «Borrar mis datos» borra también sus archivos.
  - **Depuración** (RM-18, criterio h): **StrictMode** (solo debug) y **LeakCanary** (`debugImplementation`). StrictMode encontró que el archivo temporal de la cámara se creaba en el hilo principal (corregido: se prepara en segundo plano). LeakCanary encontró una fuga: al abrir «Crear recuerdo» la pantalla anterior retenía su vista a través de los adaptadores (corregido en `onDestroyView`).
  - Rúbrica: `docs/rubrica-ud5.md` enlaza cada criterio a–h con su apartado del diseño; el README tiene la tabla a–h con los archivos de cada uno, la sección de multimedia y 5 capturas nuevas.
- Archivos clave: `multimedia/` (ProcesadorFotos, CalculosImagen, FormatoFoto, Recuerdo, Filtro, GaleriaRecuerdos, GrabadoraNotas, ReproductorNotas, ConversorVideo, Sonidos, Miniaturas, AlmacenMultimedia, FalloMedio), `ui/multimedia/` (RutaMultimediaFragment, RecuerdoFragment, VideoFragment, adaptadores y ViewModels), `data/local/MultimediaDao.java`, `TrazoDBHelper.java` (v2), `data/repo/MultimediaRepositorio.java`, `domain/TipoMedio.java`, `domain/Multimedia.java`, `ui/comun/Animaciones.java`, `ui/grabar/GrabarFragment.java`, `ui/ficha/FichaRutaFragment.java`, `servicio/GrabacionService.java`, `permisos/GestorPermisos.java`, `AndroidManifest.xml`, `res/raw/`, `res/anim/`, `res/drawable/avd_microfono_grabando.xml`, `docs/decisiones.md`, `docs/pruebas-movil-real.md` (pruebas 18–24), `README.md`.
- Cómo probarlo:
  - `./gradlew lint test`: 0 errores (quedan las 7 advertencias de versiones: las 6 aceptadas y `androidx.activity` 1.13.1, que no se actualiza). Pruebas: **115 unitarias** y **54 instrumentadas**, sin fallos (nuevas: cálculos de imagen, formato, filtros, tipos MIME, giro corto, duración, vídeo del catálogo en el mapeador; migración v1 → v2, DAO multimedia, procesado de fotos con EXIF, recuerdo píxel a píxel, grabar y reproducir una nota, almacén de archivos).
  - En el emulador (Android 17 de prueba), comprobado: **A-12** instalando esta versión encima de la de `main` con una ruta guardada (la ruta sigue y se crea la tabla); **A-01** foto con la cámara virtual (1440 × 1920 JPEG → 1200 × 1600 WebP, de 63 KB a 6 KB, 290 ms en segundo plano); **A-03/A-04** recuerdo en blanco y negro guardado en Pictures/Trazo; **A-05** permiso del micrófono denegado (nota de texto guardada) y concedido (nota de 6,5 s, 58 KB, con posición); **A-06** reproducción con barra y tiempos; **A-08** vídeo grabado y convertido (H.264/AAC, 4 s, 829 KB) y reproducido; **A-09** vídeo por streaming con su licencia, y en modo avión el botón se desactiva con su explicación; **A-10** el latido de «Grabando» con animaciones y sin ellas (el giro de la flecha y el aviso de desvío quedan para la prueba 24); **A-02** solo en prueba instrumentada (PNG aceptado y un archivo que no es imagen rechazado); **A-11** 10 giros y navegación de ida y vuelta: LeakCanary vigiló 176 objetos y no retuvo ninguno; **A-13** al borrar una ruta desaparecen su fila y su `.m4a`. También la **release con R8** (4,2 MB): foto, conversión y reproducción de vídeo sin errores.
  - En un móvil real: pruebas **18–24** de `docs/pruebas-movil-real.md` (cámara de verdad y HEIF, llamada y auriculares durante una nota, vídeo 1080p, Android 10 o anterior).
- Pendiente / dudas:
  1. **Desviaciones del diseño** (anotadas en `docs/decisiones.md`; el documento no se ha tocado): (a) la BD v2 añade también `catalogo.video_url` y `video_licencia`, porque RM-13 necesita guardar el vídeo de las rutas del catálogo; (b) `Presentation.createForShortSide(720)` en vez de `createForHeight(720)`, porque con vídeo vertical `createForHeight` lo dejaría en 405 × 720; (c) las rutas propias no tenían ficha: la foto «desde la ficha de una ruta propia» (RM-01) está en la pantalla nueva «Fotos, notas y vídeos»; (d) late la etiqueta «Grabando» y no el botón de grabar (RM-16), que está oculto mientras se graba; (e) el recuerdo se guarda en JPEG y no en WebP, para que lo abra cualquier app.
  2. He tomado el documento de diseño como tu visto bueno para las dependencias (Media3, LeakCanary), la BD v2 y los permisos (`RECORD_AUDIO`, `WRITE_EXTERNAL_STORAGE` hasta Android 9). Si no era así, dímelo antes de fusionar.
  3. **Vídeo de presentación del catálogo**: la app ya lo lee de `rutas.json`, pero ninguna ruta de `trazo-data` lo tiene, porque no he encontrado vídeos de esos senderos con licencia libre comprobada (no he subido nada a `trazo-data`). ¿Grabas tú alguno, o busco vídeos CC concretos para que los revises? Sin eso, A-09 en el móvil no se puede hacer.
  4. En el emulador no se pudo comprobar que un vídeo 1080p **se reduce** (la cámara virtual graba ya en 720p): queda para la prueba 22.
  5. Sigue pendiente la prueba 16 (RangeSlider con TalkBack) y no se ha tocado `androidx.activity`.
- Requisitos cubiertos: RM-01 a RM-19, RPM-09, RPM-10, RPM-11; criterios a–h de la UD5 (`docs/rubrica-ud5.md`); se mantienen RP-xx (migración sin `DROP`), RNF-06 (etiquetas y acciones con nombre en las pantallas nuevas, revisadas con el árbol de accesibilidad, no con gestos) y RNF-11 (release con R8).

## 2026-12-28 · Fase 7 · Accesibilidad, README y versión de producción con R8
- Hecho:
  - **TalkBack en todas las pantallas**: se revisó lo que lee en Explorar, Filtros, Ficha, Grabar (parada, grabando y en pausa), Volver al inicio, Mis rutas y su menú, diálogos, Enviar y Recibir por Bluetooth, y Perfil. Arreglado:
    - Las cifras de la grabación se leían tal cual («0:01:09», «--:--», «—», «Ritmo (min/km)»). Ahora se leen como frases: «Tiempo: 1 minuto y 9 segundos», «Ritmo: 2 minutos y 11 segundos por kilómetro», «Calorías: sin datos».
    - Los datos de la ficha se leen juntos: «Distancia: 3,9 km», «Duración: 1 hora y 15 minutos», «Dificultad: Fácil».
    - Las tarjetas dicen qué hace el doble toque: «abrir la ficha», «ver las opciones», «enviarle la ruta».
    - Las ayudas de «Recibir por Bluetooth» y del permiso de ubicación tenían «→» y «⋮»: ahora están escritas con palabras.
  - **Letra grande del sistema** (probado al 200 %): en la ficha se cortaban «Distancia» y «1 h 15 min», y en la grabación «0:00:0» y «Pasos (es/timados)». A partir del 130 % los datos pasan a dos columnas y las cifras se autoajustan en una línea.
  - **Ruta no encontrada**: un enlace o etiqueta de una ruta que no está en el catálogo mostraba datos vacíos y «Previsión no disponible sin conexión». Ahora solo sale el aviso, con el título «Ruta no encontrada».
  - **README** con 10 capturas nuevas (claro y oscuro), cómo compilar y probar, la versión de producción, la arquitectura y una sección **«Dónde está cada criterio de la rúbrica»**: reglas de oro, criterio de cada fase y requisitos por bloque, con los archivos de cada uno. Incluye la política de privacidad (RL-07).
  - **Versión de producción con R8**: `isMinifyEnabled` e `isShrinkResources` en `release`. La firma se lee de `keystore.properties` (fuera de git); sin él, sale un APK sin firmar. El APK baja de 11,2 MB a 3,0 MB.
  - **Release comprobada instalada** en el emulador (firmada con la clave de depuración, fuera del proyecto). Se probó todo lo que depende de reflexión o del sistema:
    - Catálogo descargado y ficha con trazado y previsión.
    - Previsión desde la caché en modo avión.
    - Favorita.
    - Grabación con el servicio en primer plano y la brújula.
    - Exportar GPX e importarlo; importar un GPX sin altitudes rellena el desnivel con la API de elevación.
    - Enviar el GPX con otra app (FileProvider).
    - Búsqueda Bluetooth.
    - Enlaces `trazo://ruta/…` válido e inexistente.
    - Perfil y SOS (abre Mensajes con el número).
    - Resultado: ningún cierre, sin errores de clases ni de Gson en Logcat.
- Archivos clave: `ui/comun/Accesibilidad.java` (nuevo), `ui/grabar/GrabarFragment.java`, `ui/ficha/FichaRutaFragment.java`, los tres adaptadores, `res/layout/item_dato_ficha.xml`, `item_dato_grabacion.xml`, `res/values/strings.xml`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `.gitignore`, `README.md`, `docs/capturas/readme/`, `docs/decisiones.md`, `docs/pruebas-movil-real.md` (pruebas 16 y 17).
- Cómo probarlo:
  - `./gradlew lint test`: 0 errores. Pruebas: 97 unitarias y 32 instrumentadas, sin fallos.
  - Activar TalkBack y recorrer la app (prueba 16).
  - En Ajustes, poner la letra al máximo y abrir una ficha y Grabar: los datos salen en dos columnas, sin cortes.
  - `./gradlew assembleRelease` con `keystore.properties` (README) e instalar el APK (prueba 17).
- Pendiente / dudas:
  - **Los resultados de las pruebas en móviles reales (1–15) siguen sin llegar.** Esta fase se empezó a petición de Fernando antes de tenerlos. Los fallos que salgan irán en `fix-pruebas-reales`.
  - **TalkBack con gestos no se pudo probar en el emulador**: no reconoce los gestos simulados con `adb`. Lo que lee se revisó con el árbol de accesibilidad, que es lo que recorre TalkBack. Queda la prueba 16 en un móvil.
  - **Control de distancia de los filtros** (RangeSlider de Material): en el emulador (Android 17 de prueba) sale como «no visible» para la accesibilidad. No se ha podido confirmar si TalkBack lo salta en un móvil normal (prueba 16). Si lo salta, la alternativa sería sustituirlo por un desplegable de rangos.
  - **La rúbrica oficial no está en el repositorio.** La sección del README sigue las reglas de oro de CLAUDE.md, los criterios de fase y `docs/requisitos.md`. Si la del profesor tiene otros apartados, pásamela y la adapto.
  - **Lint tiene 7 avisos (antes 6).** El nuevo es que hay una versión más nueva de `androidx.activity` (1.13.1): ha salido ahora, no viene de un cambio de código. No la he actualizado sin preguntar.
- Requisitos cubiertos: RNF-06 (TalkBack, letra grande, acciones con nombre), RNF-05 (cifras legibles con letra grande), RNF-07 (claro/oscuro en capturas), RNF-11 (R8 y reducción de recursos), RNF-09 (firma fuera del repositorio), RL-07 (privacidad en el README), RC-20 (enlace de ruta inexistente).

## 2026-12-15 · Tras la fase 6 · Preparar las pruebas en móviles reales
- Hecho:
  - PR #7 (fase 6) fusionado en `main`.
  - APK de depuración generado en `docs/apk/trazo-debug.apk` y excluido de git (`/docs/apk/` en `.gitignore`).
  - `docs/pruebas-movil-real.md`:
    - Al principio, una **tabla de resultados** (prueba, móvil y versión de Android, ✔/✘, observaciones) con las pruebas 1 a 15.
    - Nueva sección **0b**: instalar el APK en un segundo móvil sin cable (generarlo, pasar el archivo, permitir «instalar apps desconocidas», instalar, aviso de Play Protect y firma distinta).
- Archivos clave: `.gitignore`, `docs/pruebas-movil-real.md`.
- Cómo probarlo: `git check-ignore -v docs/apk/trazo-debug.apk` muestra la regla; instalar el APK en el segundo móvil siguiendo la sección 0b.
- Pendiente / dudas: hacer las pruebas 1 a 15 en móviles reales y rellenar la tabla. Si salen fallos, se arreglan en la rama `fix-pruebas-reales`. No se empieza la fase 7.
- Requisitos cubiertos: ninguno nuevo (preparación de las pruebas de RF-13 a RF-16, RF-21, RF-22, RS, RC-14 a RC-22).

## 2026-12-15 · Fase 6 · Bluetooth RFCOMM y etiquetas NFC
- Hecho:
  - **Enviar y recibir rutas por Bluetooth clásico (RFCOMM)**, sin Internet:
    - Mis rutas → ⋮ → «Enviar por Bluetooth»: lista de móviles vinculados y búsqueda de los cercanos.
    - Mis rutas → icono de Bluetooth → «Recibir por Bluetooth»: se hace visible 120 s y espera.
    - La ruta viaja como GPX con una cabecera propia («TRAZO-RUTA», versión y longitud) y el receptor confirma.
    - La ruta recibida se guarda con origen RECIBIDA.
  - **Máquina de estados** pura (`MaquinaCompartir`): apagado, listo, buscando, esperando, conectando, transfiriendo, completado y error con motivo. La pantalla solo la refleja.
  - **Permisos** al pulsar cada botón y solo los de esa acción (CONNECT, SCAN `neverForLocation` y ADVERTISE en Android 12+; ubicación solo para buscar en Android ≤ 11):
    - Explicación previa y Ajustes si la denegación es permanente.
    - Alternativa si se deniega o no hay Bluetooth: «Enviar el GPX con otra app» (FileProvider + `ACTION_SEND`).
  - **NFC**:
    - Una etiqueta con `trazo://ruta/{id}` abre la ficha aunque Trazo esté cerrado (NDEF_DISCOVERED). El mismo enlace también funciona desde otra app (VIEW).
    - Ficha → icono de NFC (solo si el móvil tiene NFC) → «Escribir etiqueta NFC»: usa el modo lector en onResume/onPause, permite varias etiquetas seguidas y bloquearlas (con confirmación). Da un mensaje para cada caso: bloqueada, sin espacio, no compatible, NFC apagado.
  - **Fallos encontrados y corregidos en el emulador**:
    - La búsqueda no terminaba nunca. Las difusiones FOUND y DISCOVERY_FINISHED las envía el módulo de Bluetooth (otro UID) y no llegaban a un receptor `NOT_EXPORTED`. Ahora el receptor está exportado; son difusiones protegidas.
    - La ficha abierta desde un enlace salía sin título.
    - El mensaje «se ha apagado el Bluetooth» no se mostraba nunca.
- Archivos clave:
  - `inalambrico/`: `MaquinaCompartir`, `ProtocoloRuta`, `BluetoothCompartir`, `NfcEtiquetas`.
  - `domain/EnlaceRuta`.
  - `ui/compartir/`: `CompartirFragment`, `CompartirViewModel`, `AdaptadorDispositivos`, `EscribirEtiquetaFragment`.
  - `permisos/GestorPermisos` (`pedirVarios`), `RutasRepositorio` (`gpxDe`, `guardarRecibida`, `archivoParaCompartir`), `MainActivity` (enlaces).
  - `AndroidManifest.xml`, `res/xml/archivos_compartidos.xml`.
  - Tests: `MaquinaCompartirTest`, `ProtocoloRutaTest`, `EnlaceRutaTest`, `GpxTest`.
- Cómo probarlo:
  - Tests unitarios: `./gradlew testDebugUnitTest` (97 tests). El protocolo se prueba de punta a punta entre dos hilos con tuberías.
  - Emulador (tiene Bluetooth pero no NFC):
    - `adb shell am start -a android.nfc.action.NDEF_DISCOVERED -d trazo://ruta/cerrada-utrero` con la app cerrada → ficha de Cerrada de Utrero.
    - `… -a android.intent.action.VIEW -d "trazo://ruta/Rio%20Chillar"` → aviso «no es de una ruta de Trazo».
    - Enviar: permiso (denegar → alternativa; reintentar → explicación), buscar y fin de búsqueda, «Enviar el GPX con otra app».
    - Recibir: visibilidad 120 s, esperar, cancelar, apagar el Bluetooth a mitad (`adb shell cmd bluetooth_manager disable`), «Activar Bluetooth» y tiempo agotado a los 2 minutos.
    - Capturas en `docs/capturas/fase-6/`.
  - Con dos móviles reales: pruebas 10 a 15 de `docs/pruebas-movil-real.md` (envío entre dos móviles, cortes, Android ≤ 11, leer, escribir y bloquear etiquetas).
- Pendiente / dudas:
  - **Criterio de hecho de la fase 6** («ruta enviada entre 2 móviles reales; etiqueta NFC abre la ruta»): no se puede comprobar en el emulador. Falta hacer las pruebas 10 y 13 con dos móviles y una etiqueta NTAG.
  - La conexión usa RFCOMM seguro, así que la primera vez hay que vincular los móviles (código en los dos). Es más seguro; con el modo inseguro no haría falta vincular, pero cualquiera cerca podría enviar.
  - Las etiquetas solo enlazan rutas del catálogo (tienen id remoto); las rutas grabadas se comparten por Bluetooth.
- Requisitos cubiertos: RF-15, RF-16, RC-14, RC-15, RC-16, RC-17, RC-18, RC-19, RC-20, RC-21, RC-22, RP-06, RP-07, RP-09, RPM-01, RPM-02, RPM-03, RPM-04, RPM-05, RPM-07, RNF-06, RNF-10.

## 2026-12-15 · Fase 5 · Barómetro conectado, regla 6 y rutas de Borosa y Pinsapar
- Hecho:
  - **Barómetro conectado a la grabación**: si el móvil lo tiene, el desnivel sale del barómetro y, si no, del GPS. La fuente se elige al iniciar. Se registra y se libera igual que el podómetro, y los cambios de presión durante una pausa no cuentan.
  - **CLAUDE.md**: regla 6 con el texto de Fernando (sensores de pantalla con onResume/onPause; podómetro, acelerómetro de pasos estimados y barómetro en `GrabacionService`).
  - **trazo-data** (commit 9e83882, publicado):
    - Borosa: la descripción dice hasta dónde llega el trazado (Cerrada de Elías y central de los Órganos; Valdeazores no) y pasa de DIFICIL a MODERADA.
    - Pinsapar: se describe como lineal de bajada desde la CA-9104 hasta Benamahoma (+300/−910 m).
- Archivos clave: `servicio/GrabacionService.java`, `CLAUDE.md`, `docs/decisiones.md`, `docs/pruebas-movil-real.md` (prueba 8 nueva), `trazo-data/rutas.json`.
- Cómo probarlo:
  - En el emulador, que tiene barómetro: iniciar una grabación y bajar la presión de 1000 a 996,4 hPa en pasos de 0,12 (`adb emu sensor set pressure …`). Desnivel = +31 m.
  - Pausar, poner 990 hPa (unos +85 m) y reanudar: no suma. Al finalizar se guardan +30,5 m en `rutas.desnivel_pos_m`.
  - En el log, el barómetro se registra y se libera con el podómetro.
  - En el móvil real: prueba 8 de `docs/pruebas-movil-real.md`.
- Pendiente / dudas: ninguna nueva.
- Requisitos cubiertos: RF-22 y RS-12 (completos), RS-13.

## 2026-12-15 · Fase 5 · Sensores: podómetro, brújula «Volver al inicio», mapa nocturno y barómetro
- Hecho:
  - **Podómetro** en `GrabacionService`:
    - Usa TYPE_STEP_COUNTER si el móvil lo tiene y hay permiso de actividad física. Si no, estima los pasos con el acelerómetro y la etiqueta dice «Pasos (estimados)». Sin ninguno de los dos, «—».
    - Se registra al iniciar o reanudar y se libera al pausar, al finalizar y en `onDestroy`. Los pasos de las pausas no cuentan y se guardan con la ruta.
  - **Permiso ACTIVITY_RECOGNITION**: se pide al pulsar Iniciar, después del de notificaciones y solo si hay podómetro, con explicación previa y alternativa si se deniega. `GestorPermisos` unifica notificaciones y actividad física en `pedirSimple`.
  - **«Volver al inicio»** (`ui/brujula/`): botón de flecha junto a SOS mientras se graba.
    - Muestra una flecha hacia el punto de partida, la distancia, el giro («Gira 30° a la derecha», «Sigue recto», «Date la vuelta») y el rumbo con su punto cardinal.
    - Usa el vector de rotación (o acelerómetro + magnetómetro), con filtro, corrección por el giro de pantalla y declinación magnética.
    - Avisa cuando hay que calibrar. Sin brújula, da la dirección en texto. Tiene layout propio en horizontal.
  - **Mapa nocturno** (`MapaNocturno` + `SensorLuz`) en Grabar y en la ficha. Con poca luz oscurece las teselas, conservando el tono y apagando los colores, y aclara el trazado. Tiene histéresis de 10/50 lx; sin sensor de luz, sigue al tema.
  - **Barómetro**: `Barometro` y `AltimetroBarometrico` (desnivel por presión, con suavizado y umbral de 3 m) están listos y probados, pero **sin conectar** a la grabación (ver dudas).
  - Lógica pura con 18 tests nuevos: `ContadorPasos`, `DetectorPasos`, `FiltroAngulo`, `Orientacion`, `ModoNocturno` y `AltimetroBarometrico`.
  - Cada sensor deja en Logcat (solo en debug) `Sensor … registrado / liberado`.
  - `docs/pruebas-movil-real.md`: cómo instalar por USB y las 9 pruebas que necesitan un móvil real.
- Archivos clave: `sensores/` (Podometro, Brujula, SensorLuz, Barometro), `domain/` (ContadorPasos, DetectorPasos, FiltroAngulo, Orientacion, ModoNocturno, AltimetroBarometrico), `servicio/GrabacionService.java`, `servicio/GrabacionEnCurso.java`, `ui/brujula/` (BrujulaFragment, BrujulaViewModel), `ui/comun/MapaNocturno.java`, `permisos/GestorPermisos.java`, `ui/grabar/GrabarFragment.java`, `layout/fragment_brujula.xml` (+ `layout-land`), `nav_graph.xml`, `AndroidManifest.xml`, `docs/pruebas-movil-real.md`, `docs/capturas/fase-5/`.
- Cómo probarlo:
  - `./gradlew testDebugUnitTest` (75 tests, 0 fallos), `connectedDebugAndroidTest` (32/32) y `lintDebug` (0 errores; solo las 6 advertencias aceptadas).
  - **Emulador** (sin podómetro):
    - Iniciar una grabación y simular pasos con `adb emu sensor set acceleration 0:13:0` / `0:6.5:0` alternando: 20 golpes dan 20 «Pasos (estimados)», y se guardan 20 en `rutas.pasos`.
    - Pausar y reanudar: el log muestra el podómetro liberado y registrado.
    - Botón de flecha → brújula. Con `sensor set acceleration 0:0:9.81` (móvil plano) y `magnetic-field -22:0:-40` (móvil mirando al este), con el inicio a 218°, sale «Gira 130° a la derecha». En horizontal sale «Gira 30° a la derecha», como se espera.
    - `sensor set light 3` → mapa nocturno; `light 400` → vuelve a claro.
  - **Móvil real**: ver `docs/pruebas-movil-real.md`.
- Pendiente / dudas:
  - **Barómetro y regla 6**: para medir el desnivel durante la grabación, el barómetro tendría que vivir en el servicio, como el podómetro. La regla 6 solo exime al podómetro, así que lo he dejado preparado sin conectar. ¿Lo conecto al servicio (registrado y liberado igual que el podómetro, y con su desnivel en vez del del GPS cuando haya barómetro)?
  - El acelerómetro de los pasos estimados también vive en el servicio. Lo trato como parte de la excepción del podómetro (es su alternativa, RS-08); confírmalo.
  - El emulador no tiene podómetro ni permite simular la precisión del magnetómetro: el podómetro real, el permiso de actividad física y el aviso de calibración solo se pueden probar en un móvil real.
  - La brújula necesita el móvil plano. En vertical el azimut no vale (se ve en el emulador), y la pantalla lo indica con «Sujeta el móvil plano…».
  - Sigue pendiente lo de la fase 4: la descripción y la dificultad de Borosa (el trazado no llega a Valdeazores) y que Pinsapar es de bajada (+300/−910 m).
- Requisitos cubiertos: RF-13, RF-14, RF-21, RF-22 (parcial: lógica lista, sin conectar), RS-07, RS-08, RS-09, RS-10, RS-11, RS-12 (parcial), RS-13, RS-14, RS-15, RPM-01 a RPM-05 y RPM-07 (ACTIVITY_RECOGNITION).

## 2026-12-15 · Fase 4 · Ajustes tras la revisión: cifras desde el trazado, Garganta Verde, RC-03
- Hecho:
  - **trazo-data**:
    - Las 8 rutas con GPX toman distancia, desnivel (Open-Meteo, suavizado de 200 m y umbral de 10 m) y duración (MIDE) de su trazado. Por ejemplo, Cahorros pasa de 7,5 km/+350 m a 10,0 km/+450 m.
    - **Garganta Verde** tiene GPX de la relación `route=foot` 10364032 (SL-A 118).
    - El README explica el método y añade la atribución de Copernicus DEM.
  - **App**:
    - Las rutas importadas sin altitud calculan el desnivel con el mismo método (`CalculosRuta.desnivelModeloTerrenoM`, 3 tests nuevos). El Torcal importado da ahora una cifra coherente con el catálogo, en vez de +91 m.
    - En una ruta sin trazado, «Seguir esta ruta» explica por qué y ofrece «Grabar sin seguir».
    - **RC-03**: los trazados de las favoritas se descargan solo con Wi-Fi (`TRANSPORT_WIFI`). Se lanza al marcar una favorita y al abrir Explorar o cambiar la red; solo baja los que faltan o tienen más de 30 días.
    - **RF-18** queda en la caché de lo ya visto (política de OSM).
    - Borrados `DatosEjemplo.java` e `ic_mapa.xml`.
- Archivos clave: `inalambrico/Conectividad.java` (`hayWifi`), `data/repo/CatalogoRepositorio.java` (`precargarTrazadosFavoritas`), `data/repo/Resultado.java`, `domain/CalculosRuta.java`, `ui/ficha/`, `ui/explorar/`, `docs/decisiones.md`, `docs/capturas/fase-4/fase4-30…31`; trazo-data `rutas.json`, `README.md`, `gpx/garganta-verde.gpx`.
- Cómo probarlo:
  - `./gradlew testDebugUnitTest` (57), `connectedDebugAndroidTest` (32) y `lintDebug` (0 errores; solo quedan los 6 avisos aceptados).
  - Explorar → deslizar para actualizar → Garganta Verde muestra su trazado y 2,4 km / 70 m / 50 min. Cañón del río Bailón → «Seguir esta ruta» → explicación.
  - RC-03 en el emulador:
    1. Marcar Chíllar como favorita y borrar `files/trazados`.
    2. Con solo datos móviles (`svc wifi disable`) no se descarga nada.
    3. Al volver la Wi-Fi, logcat muestra `GET …/rio-chillar.gpx` → 200 y «Trazados de favoritas guardados con Wi-Fi: 1».
- Pendiente / dudas:
  1. **Sendero del río Borosa**: el trazado de OSM llega a unos 960 m (7,3 km), no a la Laguna de Valdeazores que cita la descripción. Además, «Difícil» y 2 h 10 min ya no casan. ¿Ajusto la descripción y la dificultad?
  2. **El Pinsapar** es un descenso (+300/−910 m): el catálogo solo guarda la subida.
- Requisitos cubiertos: RC-03 (Wi-Fi para los trazados de las favoritas), RF-18 (caché de lo visto, según la política de OSM), RC-08 (mismo cálculo de desnivel que el catálogo), RL-05.

## 2026-12-15 · Fase 4 · Ubicación y mapa: permisos, OSMDroid, GrabacionService, SOS, calorías y elevación
- Hecho:
  - **PR #4 (fase 3) fusionado** tras comprobar que compilaba y pasaban los tests.
  - **trazo-data**: 7 GPX sacados de relaciones `route=hiking` de OpenStreetMap, en `gpx/` y con `gpx_url` rellena. Las otras 5 rutas tienen `gpx_url` a `null`. Licencias: CC BY 4.0 para `rutas.json` y ODbL para los GPX, en el README y en la ficha (RL-05).
  - **Mapa OSMDroid** en la ficha (trazado de la ruta, pin de inicio, «Mi posición» con punto azul) y en Grabar. La atribución OSM siempre está visible y las teselas se guardan en la caché normal. El GPX del trazado se descarga una vez y funciona sin red.
  - **Permisos en contexto** al pulsar Iniciar: ubicación → activar la ubicación del sistema → notificaciones.
    - Se explica antes de volver a pedir.
    - Si se deniega, hay alternativa: la app sigue sin posición.
    - Denegación permanente → diálogo para ir a Ajustes.
    - Con ubicación aproximada, se explica y se ofrece pasar a precisa.
    - Sin notificaciones se graba igual, con aviso.
    - La tarjeta de permiso se revisa al volver a la app.
  - **`GrabacionService`** en primer plano (tipo `location`):
    - Un punto cada 5 s / 5 m. Pausar llama a `removeLocationUpdates` y reanudar a `requestLocationUpdates` (comprobado en logcat).
    - Guardado en lotes de 10 en transacción. Notificación con km y tiempo, y botón de pausa.
    - Filtros de GPS: precisión > 30 m, histéresis de 5 m en el desnivel y saltos de altitud imposibles.
  - **Estadísticas en vivo**: distancia, tiempo, ritmo, desnivel y **calorías** con la fórmula de Fernando.
  - **Seguir una ruta**: aviso en pantalla y notificación a más de 100 m del trazado; se quita al volver.
  - **SOS** sin permiso SEND_SMS: abre Mensajes con el contacto, coordenadas, precisión, hora y enlace OSM. «Llamar al 112» marca el número.
  - **Elevación** (Open-Meteo, en peticiones de hasta 100 puntos): las rutas importadas sin `<ele>` obtienen altitud y desnivel. Si no hay red, se completa sola al volver.
  - **Explorar**: «deslizar para actualizar» (`swiperefreshlayout`).
  - **Tests**: 54 unitarios (nuevos: `AcumuladorRuta` ×8, `MensajeSos` ×2, calorías y distancia al trazado ×4, `Mapeador` ×3) y 32 instrumentados (nuevos: totales por lote, importadas sin altitud, URL del trazado).
- Archivos clave:
  - Servicio y permisos: `servicio/` (`GrabacionService`, `GrabacionEnCurso`, `Notificaciones`, `UbicacionActual`), `permisos/GestorPermisos.java`.
  - Dominio: `domain/` (`AcumuladorRuta`, `MensajeSos`, `CalculosRuta`).
  - Datos: `data/remote/` (`ElevacionApi`, `dto/ElevacionDto`, `CatalogoApi.descargarGpx`, `Mapeador`), `data/repo/` (`RutasRepositorio`, `CatalogoRepositorio.obtenerTrazado`), `data/local/` (`RutaDao`, `PuntoDao`, `CatalogoDao`).
  - Interfaz: `ui/comun/` (`Mapas`, `BotonMiPosicion`, `Avisos`), `ui/grabar/`, `ui/ficha/`, `ui/explorar/`, `ui/misrutas/`.
  - Recursos: `res/layout/` y `res/layout-land/fragment_grabar.xml`, `marcador_mapa.xml`, `res/drawable/marcador_*.xml`, `res/values-land/dimens.xml`.
  - Configuración: `AndroidManifest.xml`, `libs.versions.toml`.
  - Documentación y datos: `docs/capturas/fase-4/` (29 capturas), `docs/decisiones.md`; repositorio `trazo-data` (`gpx/`, `rutas.json`, `README.md`).
- Cómo probarlo:
  - Tests: `./gradlew testDebugUnitTest` (54), `./gradlew connectedDebugAndroidTest` (32) y `./gradlew lintDebug` (0 errores).
  - Permisos: borrar los datos de la app → Grabar → Iniciar, y recorrer el permiso (denegar, denegar otra vez → Ajustes, aproximada → precisa) y las notificaciones (capturas 02–13).
  - GPS: Explorar → Los Cahorros → «Seguir esta ruta» → Iniciar, y darle posiciones al emulador.
    - Lo más cómodo es Extended controls → Location → Routes con `trazo-data/gpx/cahorros-monachil.gpx`.
    - Yo no puedo manejar esa ventana, así que usé `adb emu geo fix lon lat alt` cada 5,5 s. Es el mismo GPS simulado que alimenta la reproducción de rutas.
    - Los puntos eran los primeros 1,2 km del trazado OSM, con altitudes de Open-Meteo y un desvío de unos 170 m al final.
  - Resultado de la grabación:
    - Cifras en vivo, pausa/reanudación, notificación, aviso de desvío a 135 m que desaparece al volver, y SOS con Mensajes abierto.
    - Al finalizar, «Ruta guardada» con 1,35 km, +19/−22 m y 37 puntos, visible en Mis rutas (capturas 14–24).
  - Elevación: Mis rutas → Importar GPX `torcal-verde.gpx`, que no trae `<ele>` → +91 m. En modo avión queda en +0 m y se completa al quitarlo (captura 25).
  - Sin fallos en logcat; probado también en horizontal.
- Pendiente / dudas:
  1. **Prueba real de 1 km con un móvil** (criterio de la fase): en el emulador está hecha con 1,35 km simulados; falta caminarla con un teléfono.
  2. **Cifras del catálogo frente a los trazados OSM**: no coinciden. Por ejemplo, Cahorros dice 7,5 km y el trazado OSM mide 10 km, y el Torcal dice 3 km y el trazado 1,4 km. ¿Las actualizo con las del trazado cuando lo haya?
  3. **Garganta Verde** está en OSM como `route=foot` (SL-A 118), no como `route=hiking`. ¿La incluyo?
  4. **Sin trazado OSM**: Mulhacén (la ruta de OSM empieza a 2576 m, no en la Hoya del Portillo), Cerro del Hierro, Genoveses–Mónsul y Bailón.
  5. **RF-18 (mapas sin conexión, solo con Wi-Fi)**: la política de OSM prohíbe descargar teselas en bloque desde sus servidores. Opciones: otro proveedor con licencia para ello, mapas offline tipo MBTiles generados aparte, o dejarlo en «la caché de lo ya visto». ¿Qué prefieres? Con esto va RC-03 (distinguir Wi-Fi y datos).
  6. ¿Borro `DatosEjemplo.java` y `ic_mapa.xml`? Ya no se usan; lint avisa de `ic_mapa`.
  7. La notificación sale como «silenciada» (canal de prioridad baja, para que no suene cada 10 s); el aviso de desvío sí suena.
  8. El sistema del emulador quedó en español para las capturas de los diálogos.
- Requisitos cubiertos:
  - Mapa y grabación: RS-01, RS-02, RS-03, RS-04, RS-05, RS-06.
  - Funciones: RF-04 (mapa en la ficha), RF-06, RF-07, RF-08, RF-20; RF-11 ampliado con altitud.
  - Permisos: RPM-01 a RPM-08.
  - Persistencia: RP-03, RP-04.
  - Comunicaciones: RC-08 (elevación).
  - Licencias: RL-03 (atribución OSM), RL-05 (licencias de rutas y trazados), RL-06 (112 en el SOS).
  - No funcionales: RNF-03 (ubicación solo al grabar y liberada en pausa), RNF-05 (28–32 sp, botones ≥ 48 dp), RNF-07 (vertical y horizontal).
  - Pendientes: RF-18 y RC-03 (ver dudas); RS-07 a RS-12 en la fase 5.

## 2026-12-15 · Fase 3 · Red: catálogo de trazo-data, Open-Meteo con caché y aviso sin conexión
- Hecho: repositorio público **trazo-data** (`rutas.json` con 12 rutas de Andalucía, formato v1 documentado en su README) en GitHub Pages: https://fernandocamo.github.io/trazo-data/rutas.json. En la app: **Retrofit + Gson + OkHttp** (un cliente, timeouts, registro solo en debug, todo con `enqueue`). **Catálogo «primero local»**: Explorar siempre lee de SQLite y la descarga actualiza la tabla si hay red y la copia tiene más de 24 h (RC-13); una descarga rota no borra lo guardado; las rutas retiradas se borran salvo las favoritas. Barra de progreso durante la descarga, pantalla vacía que explica «sin conexión» o error (con «Reintentar»), y descarga automática al volver la red. **Open-Meteo** con caché de 60 min en `meteo_cache`; sin red se muestra la última previsión guardada con su hora, o «Previsión no disponible sin conexión»; atribución Open-Meteo (CC BY 4.0). **Aviso «Sin conexión»** en todas las pantallas con `NetworkCallback` (se registra y libera con el ciclo de vida). Permisos `INTERNET` y `ACCESS_NETWORK_STATE`. **Errores de red tipificados** (`ErrorRed`: sin red, tiempo agotado, servidor, datos no válidos), cada uno con su mensaje. **Tests**: 37 unitarios (nuevos: 8 del `Mapeador`, con validación del catálogo y previsión con la forma real de Open-Meteo, medianoche y nulos, y 1 de `ErrorRed`) y 29 instrumentados (nuevos: sincronización con favoritas, última actualización, última previsión caducada).
- Archivos clave: `data/remote/` (`ClienteHttp`, `CatalogoApi`, `MeteoApi`, `Mapeador`, `ErrorRed`, `dto/`), `data/repo/` (`CatalogoRepositorio`, `MeteoRepositorio`), `data/local/` (`CatalogoDao.sincronizar`, `MeteoCacheDao.obtenerUltima`), `inalambrico/Conectividad.java`, `MainActivity.java`, `ui/explorar/`, `ui/ficha/`, `res/layout/` y `res/layout-land/activity_main.xml` (aviso), `fragment_explorar.xml`, `fragment_ficha_ruta.xml`, `AndroidManifest.xml`, `app/proguard-rules.pro`, `app/src/test/.../data/remote/` (`MapeadorTest`, `ErrorRedTest`), `app/src/androidTest/.../data/local/CatalogoDePrueba.java`, `docs/capturas/fase-3/`; repositorio `trazo-data`.
- Cómo probarlo: `./gradlew testDebugUnitTest` (37) y `./gradlew connectedDebugAndroidTest` (29). En la app, con red: Explorar descarga el catálogo (en debug, logcat muestra `GET .../rutas.json` → 200); abrir una ficha descarga la previsión. Activar el **modo avión**: aparece el aviso «Sin conexión»; el catálogo, la búsqueda, los filtros y las fichas siguen; la ficha ya abierta conserva su previsión con «actualizada a las …» y una nueva dice «Previsión no disponible sin conexión». Quitar el modo avión: el aviso desaparece. Borrar los datos de la app en modo avión: Explorar explica que las rutas se descargarán al volver la red, y lo hace sola al quitar el modo avión. Todo probado en el emulador Pixel_5 (API 37) sin fallos en logcat; `./gradlew lintDebug`: 0 errores y los 6 avisos aceptados.
- Pendiente / dudas: (1) **GPX del catálogo**: `gpx_url` va a `null` en las 12 rutas porque no tengo tracks reales y no quiero publicar tracks inventados de rutas reales. ¿Los grabas tú, o buscamos GPX con licencia libre (por ejemplo de la Junta de Andalucía o de OpenStreetMap, ODbL)? (2) **Licencia de `rutas.json`** (RL-05): el README solo avisa de que los datos son aproximados; ¿qué licencia le ponemos (por ejemplo CC BY 4.0)? (3) La API de elevación de Open-Meteo para las rutas importadas no está en el criterio de esta fase; ¿la hago en la fase 4, junto con las calorías? (4) La descarga del catálogo no se puede forzar a mano (salvo «Reintentar» cuando falla): para «deslizar para actualizar» haría falta `swiperefreshlayout`, que no está en la tabla de dependencias. (5) La hora «actualizada a las …» sale en la zona del móvil y las horas de la previsión en la de Madrid; en Andalucía coinciden (el emulador estaba en UTC).
- Requisitos cubiertos: RC-01, RC-02, RC-04 (callback liberado con el ciclo de vida del LiveData), RC-05, RC-06, RC-07, RC-09, RC-10, RC-12 (User-Agent, 10 s / 15 s), RC-13 (tiempo 60 min, catálogo 24 h); RC-11 (sin red, tiempo agotado, servidor y datos no válidos; la clasificación está probada con tests unitarios; los mensajes de tiempo agotado y de servidor no se han forzado en el emulador); RP-01, RP-02 y RP-12 cerrados; RF-02 y RF-03 sobre el catálogo descargado; RF-04 con previsión real (sin mapa hasta la fase 4); RL-04 (atribución Open-Meteo); RNF-06 parcial (aviso y estados anunciados por TalkBack). Pendientes de otras fases: RC-03 (Wi-Fi o datos, para descargar mapas en la fase 4) y RC-08 (elevación).

## 2026-12-15 · Fase 2 · SQLite, Mis rutas, favoritos, GPX y perfil en SharedPreferences
- Hecho: **persistencia completa** con `SQLiteOpenHelper` según el esquema v1 de CLAUDE.md (5 tablas, 2 índices, claves foráneas activadas en `onConfigure`). Un `TrazoDBHelper` Singleton, una clase `Contrato` con los nombres, 5 DAO con parámetros `?` y `Cursor` en try-with-resources, y repositorios que trabajan en un único hilo de BD (`EjecutorBD`) y responden con callbacks; los ViewModels pasan a `AndroidViewModel` y usan `postValue`. **Explorar** consulta SQLite (filtros en `WHERE` con `?`, texto sin tildes en Java) y muestra un corazón en las favoritas; nuevo filtro «Solo mis favoritas». **Ficha**: botón «Añadir a / Quitar de favoritas». **Mis rutas** (CRUD): lista desde SQLite, menú por ruta con renombrar (no admite nombre vacío), notas, exportar GPX y borrar con confirmación (puntos en cascada), y botón «Importar GPX». **GPX**: lectura (SAX, con protección XXE y validación) y escritura GPX 1.1; importar calcula distancia, desnivel y duración con `CalculosRuta`; ida y vuelta comprobada. **Perfil**: «nombre» → **alias**, nuevo **peso (kg)** validado de 30 a 250 (admite «72,5»), guardado en SharedPreferences; «Borrar mis datos» borra perfil, rutas, favoritos y caché del tiempo (conserva el catálogo, que es público). **Tests**: 28 unitarios (GPX, cálculos, filtros) y 26 instrumentados de DAO en `androidTest` (CRUD, cascada, claves foráneas, CHECK, transacciones, inyección SQL, filtro SQL = filtro en memoria, caché del tiempo, borrar mis datos).
- Archivos clave: `data/local/` (`TrazoDBHelper`, `Contrato`, `EjecutorBD`, `RutaDao`, `PuntoDao`, `CatalogoDao`, `FavoritoDao`, `MeteoCacheDao`, `DatosUsuarioDao`), `data/repo/` (`RutasRepositorio`, `CatalogoRepositorio`, `PerfilRepositorio`, `Resultado`), `domain/` (`Gpx`, `Punto`, `Ruta`, `Perfil`, `CalculosRuta`, `FiltroCatalogo`), `ui/misrutas/`, `ui/perfil/`, `ui/ficha/`, `ui/explorar/`, `ui/comun/Evento.java`, `res/layout/` (`item_mi_ruta`, `fragment_mis_rutas`, `fragment_perfil`, `dialogo_texto`, `hoja_filtros`, `item_ruta_catalogo`), `res/menu/menu_mi_ruta.xml`, `app/src/androidTest/.../data/local/`, `app/src/test/.../domain/GpxTest.java`, `docs/capturas/fase-2/`.
- Cómo probarlo: `./gradlew testDebugUnitTest` (28 en verde) y, con el emulador abierto, `./gradlew connectedDebugAndroidTest` (26 en verde). En la app: Mis rutas → «Importar GPX» → elegir un `.gpx` (uno que no sea GPX da un aviso claro). Pulsar una ruta → Renombrar / Notas / Exportar GPX / Borrar. Explorar → una ruta → «Añadir a favoritas» → volver → corazón en la tarjeta; Filtros → «Solo mis favoritas». Perfil: peso 25 o 251 → error; 72,5 → «Perfil guardado»; cerrar la app y volver → los datos siguen. Database Inspector (App Inspection → Database Inspector → `trazo.db`): tablas `rutas`, `puntos` y `favoritos` con datos. Probado en el emulador Pixel_5 (API 37): importar 3 GPX, renombrar, notas, exportar y volver a importar (mismos datos), borrar (los 95 puntos desaparecen), 4 favoritas, filtro, perfil, «Borrar mis datos» (rutas, puntos, favoritos y caché del tiempo a 0, catálogo intacto) y reinicio de la app; sin fallos en logcat. `./gradlew lintDebug`: 0 errores y los 6 avisos aceptados.
- Pendiente / dudas: (1) **Capturas del Database Inspector**: no las he podido hacer porque es una ventana de Android Studio y no puedo manejar el escritorio. El emulador tiene los datos cargados (3 rutas, 299 puntos y 4 favoritas). Fernando: abre App Inspection → Database Inspector, elige `trazo.db` y captura `rutas`, `puntos` y `favoritos` en `docs/capturas/fase-2/` como `inspector-rutas.png`, `inspector-puntos.png` e `inspector-favoritos.png`. Mientras tanto está `docs/capturas/fase-2/tablas-sqlite3.md`, con el contenido de esas tablas sacado con `sqlite3` en el emulador, y 6 capturas de la app con esos datos. (2) El peso se guarda; las calorías se calcularán en la fase 4 con la grabación (peso × distancia × factor de desnivel, decidido por Fernando). (3) Resuelto: «Borrar mis datos» borra también `meteo_cache`, porque guarda las coordenadas de las rutas consultadas; el catálogo se conserva. (4) Grabar sigue con cifras de ejemplo y «Finalizar» no guarda; el guardado ya está hecho (`guardarGrabacion`, lotes de 10) y se conecta en la fase 4. (5) Pulsar una ruta de Mis rutas abre su menú; la vista con el mapa del track llega en la fase 4. (6) Los GPX de prueba son sintéticos y no están en el repositorio; los reales llegarán con `trazo-data` en la fase 3.
- Requisitos cubiertos: RF-09 (listar, renombrar, notas, borrar), RF-10, RF-11, RF-12, RF-19 (perfil guardado y borrar mis datos), RF-02 y RF-03 sobre SQLite; RP-03 (lotes de 10 en transacción, listo para la grabación), RP-05, RP-06, RP-07, RP-08, RP-09, RP-10 (sin DROP, migración v2 documentada), RP-11, RP-13, RP-14; RP-01 y RP-02 parciales (catálogo local sin red; la descarga es de la fase 3); RP-12 parcial (`MeteoCacheDao` con test, se usa en la fase 3); RL-01, RL-02; RNF-06 parcial (corazón y botón ⋮ con descripción para TalkBack, 48 dp), RNF-10 (DAO probados en `androidTest`).

## 2026-12-14 · Fase 1 · Pantallas XML con datos de ejemplo y flujo Explorar → Ficha → Grabar
- Hecho: las cinco pantallas con datos de ejemplo y MVVM completo (Fragment → ViewModel con LiveData → repositorio, que de momento sirve `DatosEjemplo`). **Explorar**: 12 rutas reales de Andalucía (datos aproximados) en `RecyclerView` + `MaterialCardView` (`ListAdapter` con `DiffUtil`); búsqueda por nombre o municipio sin distinguir tildes ni mayúsculas; hoja inferior de filtros (provincia, dificultad, rango de distancia, solo circulares) con contador «Filtros (n)», número de resultados y estado vacío. **Ficha**: hueco del mapa, ubicación, dificultad, 4 datos, descripción, previsión por horas y botón «Seguir esta ruta». **Grabar**: máquina de estados parada → grabando ⇄ en pausa → parada (con confirmación al finalizar), 5 cifras de 32 sp, tarjeta «Siguiendo: …» y layout horizontal propio (`layout-land`). **Mis rutas**: lista con origen (grabada, importada, recibida), fecha y estadísticas. **Perfil**: nombre y contacto de emergencia con validación del teléfono, y «Borrar mis datos» con confirmación. En horizontal la barra inferior pasa a ser una barra lateral (`NavigationRailView`) para que quepan todas las cifras de Grabar. Flujo completo: tarjeta → Ficha (título = nombre de la ruta) → «Seguir esta ruta» → Grabar con la ruta seguida; al volver a Explorar se recupera la ficha. 15 tests unitarios del dominio (filtros y ritmo). Capturas en claro y oscuro en `docs/capturas/`.
- Archivos clave: `domain/` (`RutaCatalogo`, `Ruta`, `FiltroCatalogo`, `CalculosRuta`, `EstadoGrabacion`…), `data/ejemplo/DatosEjemplo.java`, `data/repo/` (`CatalogoRepositorio`, `RutasRepositorio`, `MeteoRepositorio`), `ui/explorar/` (`ExplorarFragment`, `ExplorarViewModel`, `AdaptadorRutasCatalogo`, `FiltrosBottomSheet`), `ui/ficha/`, `ui/grabar/`, `ui/misrutas/`, `ui/perfil/`, `ui/comun/` (`Formatos`, `Avisos`), `res/layout/` y `res/layout-land/` (`activity_main.xml`, `fragment_grabar.xml`), `res/navigation/nav_graph.xml`, `res/values/strings.xml`, `app/src/test/.../domain/`.
- Cómo probarlo: `./gradlew testDebugUnitTest` (15 tests en verde) y ejecutar la app. Escribir «chillar» o «monachíl» en el buscador; abrir Filtros, elegir Málaga + Fácil + Solo circulares → solo queda el Torcal. Pulsar una ruta → Ficha → «Seguir esta ruta» → Grabar muestra «Siguiendo: …» → Iniciar, Pausar, Reanudar, Finalizar. Girar el móvil en Grabar: no se pierde el estado. Perfil: poner un contacto sin teléfono → aparece el error. Probado en el emulador Pixel_5 (API 37) en español, claro y oscuro, vertical y horizontal, sin fallos en logcat. `./gradlew lintDebug`: 0 errores y los mismos 6 avisos aceptados de la fase 0.
- Pendiente / dudas: (1) Perfil y grabación viven en memoria (ViewModel): se pierden al cerrar la app hasta la fase 2 (SharedPreferences y SQLite); el diálogo «La ruta se guardará en Mis rutas» todavía no guarda nada. (2) El mapa es un hueco hasta la fase 4 (OSMDroid) y la previsión son datos de ejemplo hasta la fase 3 (Open-Meteo, con su atribución, RL-04). (3) Pulsar una ruta de Mis rutas aún no abre nada (renombrar, notas y borrar son de la fase 2). (4) Solo probado en API 37; no hay emulador de API 26 instalado.
- Requisitos cubiertos: RF-01, RF-02 y RF-03 (con datos de ejemplo; búsqueda y filtros en memoria hasta la fase 2), RF-04 parcial (sin mapa), RF-05 solo interfaz, RF-06 y RF-07 solo interfaz y estados (sin GPS), RF-09 parcial (listar), RF-19 parcial (sin guardar), RL-02 parcial (botón y confirmación); RNF-02 (ListAdapter + DiffUtil), RNF-04 (seguir una ruta del catálogo y empezar a grabar: 3 toques), RNF-05 (cifras de 32 sp, botones de 64 dp), RNF-06 parcial (descripciones para TalkBack, encabezados, 48 dp), **RNF-07 cerrado** (API 26+, claro/oscuro, vertical/horizontal), RNF-10 parcial (MVVM y tests del dominio).

## 2026-12-14 · Fase 0 · Proyecto base, tema claro/oscuro y barra inferior
- Hecho: proyecto Android en Java 17 con vistas XML y ViewBinding (paquete `io.github.fernandocamo.trazo`, minSdk 26, targetSdk 35, compileSdk 36). Catálogo `gradle/libs.versions.toml` con todo el stack del apartado 2 (AppCompat, Material 3, ConstraintLayout, Navigation, Lifecycle ViewModel/LiveData, Retrofit 2 + Gson, OkHttp 4 + logging, OSMDroid, play-services-location, JUnit/Espresso). Tema `Theme.Material3.DayNight` con paleta verde propia en `values/` y `values-night/`. `MainActivity` con `MaterialToolbar` + `NavHostFragment` + `BottomNavigationView` (Explorar · Grabar · Mis rutas · Perfil), enlazados con `NavigationUI`; 4 Fragments vacíos con texto provisional. Pantalla de borde a borde (obligatoria con targetSdk 35) con márgenes de barras del sistema. `network_security_config` solo HTTPS. Icono adaptativo (montañas).
- Archivos clave: `.gitattributes` (gradlew con LF), `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `MainActivity.java`, `ui/{explorar,grabar,misrutas,perfil}/*Fragment.java`, `res/navigation/nav_graph.xml`, `res/menu/menu_navegacion_inferior.xml`, `res/layout/activity_main.xml`, `res/values/themes.xml`, `res/values{,-night}/colors.xml`, `res/xml/network_security_config.xml`.
- Cómo probarlo: abrir en Android Studio y ejecutar, o `./gradlew assembleDebug` e instalar el APK. Pulsar las 4 pestañas: cambia el título y el texto. Activar el tema oscuro del sistema: la app cambia de paleta. Probado en el emulador Pixel_5 (API 37): las 4 pestañas navegan, claro y oscuro correctos, sin fallos en logcat. `./gradlew lintDebug`: 0 errores, 6 avisos (ver «Pendiente»).
- Pendiente / dudas: (1) Lint avisa de targetSdk 35 < 36, AGP 9.x, Retrofit 3 y OkHttp 5: se mantienen a propósito (confirmado por Fernando: targetSdk 35, Retrofit 2 y OkHttp 4; compileSdk 36 aceptado). (2) Los permisos del manifiesto se añadirán en la fase que los usa.
- Requisitos cubiertos: RC-09 (solo HTTPS con `network_security_config`); RNF-09 (solo HTTPS y sin secretos en el repositorio); RNF-07 parcial (API 26+ y tema claro/oscuro; falta comprobar en horizontal). Ningún RF todavía: las pestañas son la base de RF-01, RF-06, RF-09 y RF-19, que empiezan en la fase 1.
