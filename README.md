# Trazo

App Android para grabar, seguir y compartir rutas de senderismo, **también sin cobertura**.
Proyecto del módulo PMDM (Programación Multimedia y Dispositivos Móviles) de 2.º DAM, de Fernando Camino Mora.

<p>
<img src="docs/capturas/readme/01-explorar.png" width="160" alt="Explorar: catálogo de rutas con buscador y filtros">
<img src="docs/capturas/readme/02-ficha.png" width="160" alt="Ficha de una ruta con mapa, datos y previsión">
<img src="docs/capturas/readme/04-grabar.png" width="160" alt="Grabando una ruta con estadísticas en vivo">
<img src="docs/capturas/readme/05-volver-al-inicio.png" width="160" alt="Brújula «Volver al inicio»">
<img src="docs/capturas/readme/06-mis-rutas.png" width="160" alt="Mis rutas: grabadas e importadas">
</p>
<p>
<img src="docs/capturas/readme/03-filtros.png" width="160" alt="Filtros del catálogo">
<img src="docs/capturas/readme/07-compartir-bluetooth.png" width="160" alt="Enviar una ruta por Bluetooth">
<img src="docs/capturas/readme/08-perfil.png" width="160" alt="Perfil y contacto de emergencia">
<img src="docs/capturas/readme/09-explorar-oscuro.png" width="160" alt="Explorar con el tema oscuro">
<img src="docs/capturas/readme/10-ficha-oscuro.png" width="160" alt="Ficha con el tema oscuro">
</p>
<p>
<img src="docs/capturas/readme/11-fotos-de-la-ruta.png" width="160" alt="Fotos, notas y vídeos de una ruta">
<img src="docs/capturas/readme/12-nota-de-voz.png" width="160" alt="Escuchando una nota de voz, con su lugar en el mapa">
<img src="docs/capturas/readme/13-recuerdo.png" width="160" alt="Recuerdo con el filtro blanco y negro y los datos de la ruta">
<img src="docs/capturas/readme/14-grabar-nota.png" width="160" alt="Grabando una nota de voz durante la ruta">
<img src="docs/capturas/readme/15-video.png" width="160" alt="Vídeo de la ruta en el reproductor">
</p>

## Qué hace

- **Explorar**: catálogo de rutas de Andalucía descargado por HTTPS y guardado en SQLite (se consulta sin red),
  con buscador y filtros por provincia, dificultad, distancia, circulares y favoritas.
- **Ficha**: mapa de OpenStreetMap con el trazado, datos de la ruta y previsión de Open-Meteo para el punto de inicio.
- **Grabar**: servicio en primer plano con GPS; distancia, tiempo, ritmo, desnivel (barómetro si lo hay), pasos y
  calorías. Pausar, reanudar, seguir una ruta del catálogo (aviso a más de 100 m) y **SOS** por mensaje.
- **Volver al inicio**: brújula con la dirección y la distancia hasta el punto de salida.
- **Mis rutas**: renombrar, notas, borrar, exportar e importar GPX.
- **Compartir sin Internet**: enviar una ruta a otro móvil por **Bluetooth clásico (RFCOMM)** y abrir rutas con
  **etiquetas NFC** (`trazo://ruta/{id}`).
- **Multimedia** (fase 8): fotos de la ruta con la cámara o la galería (reducidas y en WebP), notas de voz durante la
  grabación, vídeos cortos convertidos a 720p, un **recuerdo** cuadrado con filtro y los datos de la ruta para compartir
  o guardar en la galería, el vídeo de presentación de las rutas del catálogo, sonidos de aviso y animaciones.
- **Accesibilidad**: TalkBack en todas las pantallas, letra grande del sistema, botones de 48 dp, temas claro y oscuro.

## Compilar y probar

Hace falta Android Studio (trae el JDK 17). Desde la carpeta del proyecto:

```bash
./gradlew assembleDebug                 # APK de depuración en app/build/outputs/apk/debug/
./gradlew test                          # 115 pruebas unitarias (dominio, red, Bluetooth, GPX, imagen)
./gradlew connectedDebugAndroidTest     # 54 pruebas instrumentadas: BD, migración a v2 y multimedia (emulador o móvil)
./gradlew lint                          # informe en app/build/reports/
```

`connectedDebugAndroidTest` desinstala la app al terminar: después, `./gradlew installDebug`.
La versión de depuración trae **LeakCanary** (avisa de fugas de memoria con una notificación) y **StrictMode**
(avisa en Logcat, tag `StrictMode`, de disco o red en el hilo principal). Los tamaños y tiempos de las fotos y los
vídeos salen en Logcat con el tag `TrazoMedia`.
Las pruebas que el emulador no puede hacer (Bluetooth entre dos móviles, NFC, sensores reales, TalkBack con gestos,
cámara y vídeo 1080p de verdad) están en [docs/pruebas-movil-real.md](docs/pruebas-movil-real.md).

### Versión de producción (R8)

```bash
./gradlew assembleRelease
```

La versión release activa **R8** (`isMinifyEnabled`) y la reducción de recursos (`isShrinkResources`). El APK pasa
de unos 11 MB (depuración) a unos 3 MB. Las reglas propias están en `app/proguard-rules.pro`: solo hace falta conservar
los DTO que Gson rellena por reflexión (Retrofit, OkHttp y AndroidX traen sus propias reglas).

Para firmarla, crea una clave **fuera del repositorio** y un archivo `keystore.properties` en la raíz del proyecto.
Los dos están en `.gitignore`, así que nunca se suben:

```bash
keytool -genkeypair -v -keystore ../trazo-release.jks -alias trazo -keyalg RSA -keysize 2048 -validity 10000
```

```properties
# keystore.properties (no se sube a git)
storeFile=../trazo-release.jks
storePassword=…
keyAlias=trazo
keyPassword=…
```

Sin `keystore.properties`, `assembleRelease` genera `app-release-unsigned.apk`. Guarda
`app/build/outputs/mapping/release/mapping.txt` de cada versión publicada: con él se traducen las trazas de error ofuscadas.

## Arquitectura

Java 17, vistas XML con ViewBinding, una `MainActivity` con barra inferior y Navigation Component, y **MVVM**:
Fragment → ViewModel (`LiveData`) → Repositorio → DAO (SQLite con `SQLiteOpenHelper`) o API (Retrofit).

```
io.github.fernandocamo.trazo
├─ ui/            explorar/ ficha/ grabar/ brujula/ misrutas/ compartir/ perfil/ multimedia/ comun/
├─ data/local/    TrazoDBHelper, Contrato, DAOs, EjecutorBD
├─ data/remote/   ClienteHttp, CatalogoApi, MeteoApi, ElevacionApi, dto/
├─ data/repo/     RutasRepositorio, CatalogoRepositorio, MeteoRepositorio, PerfilRepositorio
├─ domain/        modelos y lógica pura con pruebas unitarias (CalculosRuta, Gpx, MaquinaCompartir…)
├─ multimedia/    ProcesadorFotos, Recuerdo, Filtro, GrabadoraNotas, ReproductorNotas, ConversorVideo, Sonidos…
├─ servicio/      GrabacionService (primer plano, tipo location), Notificaciones
├─ sensores/      Podometro, Brujula, SensorLuz, Barometro
├─ inalambrico/   BluetoothCompartir, MaquinaCompartir, ProtocoloRuta, NfcEtiquetas, Conectividad
└─ permisos/      GestorPermisos
```

Las decisiones de diseño, con su motivo, están en [docs/decisiones.md](docs/decisiones.md), y el diario de cada fase
en [docs/progreso.md](docs/progreso.md).

## Dónde está cada criterio de la rúbrica

Esta guía sigue las «reglas de oro» que evalúa el profesor, el criterio de hecho de cada fase y los códigos de
requisitos de [docs/requisitos.md](docs/requisitos.md). Las rutas de código son relativas a
`app/src/main/java/io/github/fernandocamo/trazo/`.

### Reglas de oro

| # | Criterio | Dónde se ve |
| --- | --- | --- |
| 1 | Ninguna Activity ni Fragment escribe SQL ni abre la BD | Los Fragments solo hablan con su ViewModel (`ui/*/…ViewModel.java`); el SQL está en `data/local/*Dao.java` |
| 2 | Consultas con parámetros `?` | `data/local/RutaDao.java`, `CatalogoDao.java` (búsqueda y filtros con `selectionArgs`) |
| 3 | Sin `DROP TABLE` en `onUpgrade()` | `data/local/TrazoDBHelper.java` (`onUpgrade` por versión; prueba en `androidTest/…/TrazoDBHelperTest.java`) |
| 4 | Cerrar `Cursor` y un solo helper | try-with-resources en todos los DAO; `TrazoDBHelper.getInstancia()` (Singleton) |
| 5 | Nada de red ni BD en el hilo principal | `data/local/EjecutorBD.java` (`ExecutorService`); Retrofit con `enqueue` en `data/repo/*Repositorio.java` |
| 6 | Sensores registrados y liberados con el ciclo de vida | Pantalla: `sensores/Brujula.java`, `SensorLuz.java` (onResume/onPause). Grabación: `servicio/GrabacionService.java` (podómetro, acelerómetro, barómetro) |
| 7 | Permisos en contexto, con explicación y alternativa | `permisos/GestorPermisos.java`; usos en `ui/grabar/GrabarFragment.java` y `ui/compartir/CompartirFragment.java` |
| 8 | Sin secretos y solo HTTPS | `res/xml/network_security_config.xml` (sin tráfico en claro); APIs sin clave; firma fuera de git |
| 9 | Mensajes claros, `Log` solo en depuración | `data/remote/ErrorRed.java` (errores tipificados → textos de `strings.xml`); `data/repo/Registro.java` |
| 10 | Accesibilidad | `ui/comun/Accesibilidad.java`, `contentDescription` en layouts, `@dimen/tactil_minimo` (48 dp), encabezados en `values-v28/styles.xml` |

### Criterio de hecho de cada fase

| Fase | Criterio | Cómo comprobarlo |
| --- | --- | --- |
| 0 | Compila y navega entre las 4 pestañas | `MainActivity.java`, `res/navigation/nav_graph.xml`, `res/menu/menu_navegacion_principal.xml` |
| 1 | Explorar → Ficha → Grabar navegable | Capturas en `docs/capturas/` (claro y oscuro) |
| 2 | BD en Database Inspector y tests de DAO | `androidTest/…/data/local/*Test.java` (32 pruebas) |
| 3 | Modo avión: catálogo y fichas siguen; banner sin red | `inalambrico/Conectividad.java`, `data/repo/CatalogoRepositorio.java`, `MeteoRepositorio.java` (caché 60 min) |
| 4 | Grabar 1 km real y verlo en Mis rutas | `servicio/GrabacionService.java`; prueba 1 de `docs/pruebas-movil-real.md` |
| 5 | Listeners liberados y alternativa sin sensor | `sensores/*.java`, `domain/DetectorPasos.java` (pasos con acelerómetro); pruebas 5–9 |
| 6 | Ruta entre 2 móviles y etiqueta NFC | `inalambrico/BluetoothCompartir.java`, `MaquinaCompartir.java`, `NfcEtiquetas.java`; pruebas 10–15 |
| 7 | `./gradlew lint test` sin errores y release con R8 | `app/build.gradle.kts` (bloque `release`), `app/proguard-rules.pro` |
| 8 | Multimedia: pruebas de aceptación A-01 a A-13 | Tabla «UD5 · Multimedia» de abajo; pruebas 18–24 de `docs/pruebas-movil-real.md` |

### Requisitos por bloque

| Bloque | Requisitos | Código principal |
| --- | --- | --- |
| Funcionales | RF-01 a RF-05 | `ui/explorar/`, `ui/ficha/`, `domain/FiltroCatalogo.java` |
| | RF-06 a RF-08, RF-20 | `servicio/GrabacionService.java`, `ui/grabar/`, `domain/MensajeSos.java` |
| | RF-09 a RF-12, RF-19 | `ui/misrutas/`, `domain/Gpx.java`, `data/repo/RutasRepositorio.java`, `ui/perfil/` |
| | RF-13, RF-14, RF-21, RF-22 | `sensores/`, `ui/brujula/`, `ui/comun/MapaNocturno.java`, `domain/AltimetroBarometrico.java` |
| | RF-15, RF-16 | `inalambrico/`, `ui/compartir/` |
| | RF-17, RF-18 | `inalambrico/Conectividad.java`; RF-18 limitado a la caché de lo ya visto (política de OSM, ver `docs/decisiones.md`) |
| Persistencia | RP-01 a RP-14 | `data/local/` (esquema en `Contrato.java`, lotes de 10 puntos en `PuntoDao.java`, cascada en `TrazoDBHelper.java`) |
| Comunicaciones | RC-01 a RC-13 | `inalambrico/Conectividad.java`, `data/remote/ClienteHttp.java` (tiempos de espera y User-Agent), `ErrorRed.java` |
| | RC-14 a RC-22 | `inalambrico/BluetoothCompartir.java` (estados y sockets), `ProtocoloRuta.java`, `NfcEtiquetas.java` |
| Ubicación y sensores | RS-01 a RS-15 | `servicio/GrabacionService.java` (5 s / 5 m, precisión ≤ 30 m), `sensores/`, `AndroidManifest.xml` (`required="false"`) |
| Permisos | RPM-01 a RPM-08 | `AndroidManifest.xml`, `permisos/GestorPermisos.java` |
| No funcionales | RNF-01 a RNF-11 | `res/dimen` (cifras ≥ 28 sp, 48 dp), `layout-land/`, `values-night/`, pruebas en `src/test` y `src/androidTest`, R8 en `app/build.gradle.kts` |
| Legales | RL-01 a RL-07 | Atribuciones OSM y Open-Meteo en el mapa y la ficha, «Borrar mis datos» en Perfil, aviso del 112 en SOS, privacidad (abajo) |

### UD5 · Multimedia (criterios a–h)

Diseño completo en [docs/diseno-ud5.md](docs/diseno-ud5.md) y rúbrica en [docs/rubrica-ud5.md](docs/rubrica-ud5.md).
Las desviaciones del diseño, con su motivo, están al final de [docs/decisiones.md](docs/decisiones.md).

**Vídeo de demostración** (1 min 35 s, 5,8 MB, sin sonido): [docs/demo/trazo-multimedia.mp4](docs/demo/trazo-multimedia.mp4).
Grabado en el emulador, con GPS y cámara simulados:

| Minuto | Qué se ve | Criterios |
| --- | --- | --- |
| 0:10 | Vídeo de Río Chíllar por streaming (Santamarcanda, CC BY-SA 4.0, Wikimedia Commons) | e, g |
| 0:30 | Grabar siguiendo la ruta: «Grabando» late | f |
| 0:37 | Foto con la cámara | b, c |
| 0:46 | Nota de voz, con el micrófono animado | b, f |
| 0:51 | Aviso de desvío, que entra desde arriba | f |
| 1:00 | Flecha de «Volver al inicio», que gira | f |
| 1:19 | Foto y nota en el mapa de la ruta; se escucha la nota | g |
| 1:23 | Recuerdo con los filtros Original, Blanco y negro y Cálido, guardado en la galería | c, d |

| Criterio | Qué se pide | Dónde está |
| --- | --- | --- |
| a | Analizar entornos, librerías y códecs | [diseno-ud5.md, apartado 2](docs/diseno-ud5.md#2-análisis-de-entornos-librerías-y-códecs-criterio-a); versiones en `gradle/libs.versions.toml` (Media3 1.11.2, LeakCanary 2.14) |
| b | Capturar, procesar y guardar contenido multimedia | Cámara y galería en `ui/multimedia/RutaMultimediaFragment.java` y `ui/grabar/GrabarFragment.java` (`TakePicture`, `PickVisualMedia`, `CaptureVideo`); audio en `multimedia/GrabadoraNotas.java`; archivos en `multimedia/AlmacenMultimedia.java`; registro en `data/local/MultimediaDao.java` y la tabla `multimedia` (BD v2, `data/local/TrazoDBHelper.java`); `data/repo/MultimediaRepositorio.java` |
| c | Convertir formatos | Fotos a WebP (Android 11+) o JPEG, lado mayor 1.600 px: `multimedia/ProcesadorFotos.java`, `FormatoFoto.java`, `CalculosImagen.java`. Vídeo a H.264/AAC 720p: `multimedia/ConversorVideo.java` (Media3 Transformer). Audio AAC en MPEG-4 (`.m4a`) |
| d | Procesar imágenes | Muestreo, giro EXIF y escalado: `multimedia/ProcesadorFotos.java`; recorte cuadrado, filtros con `ColorMatrix` y marca de agua: `multimedia/Recuerdo.java`, `Filtro.java`; compartir y galería (MediaStore): `multimedia/GaleriaRecuerdos.java`, `ui/multimedia/RecuerdoFragment.java` |
| e | Eventos, tipos de media y excepciones | Tipos MIME: `domain/TipoMedio.java`; fallos con motivo y mensaje claro: `multimedia/FalloMedio.java`; eventos de `MediaPlayer`, `MediaRecorder`, ExoPlayer y Transformer en las clases de `multimedia/` y `ui/multimedia/` |
| f | Animaciones | `ui/comun/Animaciones.java` (latido, aviso que entra desde arriba, giro de la flecha por el camino corto), `res/drawable/avd_microfono_grabando.xml` (vector animado), `res/anim/` (transiciones de `nav_graph.xml`); sin animar si el sistema las desactiva |
| g | Reproducir contenidos multimedia | Notas con `MediaPlayer`, foco de audio y auriculares: `multimedia/ReproductorNotas.java`, `ui/multimedia/AdaptadorNotas.java`. Vídeo local y por streaming con ExoPlayer: `ui/multimedia/VideoFragment.java`. Sonidos con `SoundPool`: `multimedia/Sonidos.java` (desde `servicio/GrabacionService.java`) |
| h | Depurar, documentar y aceptar | StrictMode en `MainActivity.java` (solo debug), LeakCanary (`debugImplementation`), logs `TrazoMedia` en `data/repo/Registro.java`; pruebas `src/test/…/multimedia/` y `src/androidTest/…/multimedia/`, `MigracionV2Test.java`, `MultimediaDaoTest.java`; aceptación A-01…A-13 en `docs/pruebas-movil-real.md` (pruebas 18–24) y en `docs/progreso.md` |

## Datos, licencias y privacidad

- Mapas: © colaboradores de [OpenStreetMap](https://www.openstreetmap.org/copyright) (ODbL), con OSMDroid.
- Previsión y elevación: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
- Reproducción y conversión de vídeo: [AndroidX Media3](https://developer.android.com/media/media3) (Apache 2.0).
  Iconos de Material Icons (Apache 2.0). Los sonidos de aviso se generaron para el proyecto.
- Catálogo de rutas: repositorio [trazo-data](https://github.com/FernandoCaMo/trazo-data) (CC BY 4.0); los trazados
  vienen de OpenStreetMap. Vídeo de presentación de Río Chíllar: «Riachuelo en las montañas de Tejeda», de
  Santamarcanda, [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Riachuelo_en_las_monta%C3%B1as_de_Tejeda.webm)
  (CC BY-SA 4.0); se reproduce desde Commons y la app muestra el autor y la licencia.
- **Privacidad**: Trazo no tiene cuentas ni servidor propio. El perfil, las rutas y las favoritas se guardan solo en el
  móvil, y «Borrar mis datos» los elimina. La ubicación solo sale del móvil cuando tú pulsas SOS y envías el mensaje, o
  cuando compartes una ruta.
- Las **fotos, notas de voz y vídeos** se guardan en la carpeta privada de la app y se borran con la ruta o con
  «Borrar mis datos». El micrófono solo se usa mientras grabas una nota. Un recuerdo solo sale del móvil si tú lo
  compartes, y solo va a la galería si pulsas «Guardar en la galería» (ahí ya es tuyo y no lo borra Trazo).
