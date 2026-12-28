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
- **Accesibilidad**: TalkBack en todas las pantallas, letra grande del sistema, botones de 48 dp, temas claro y oscuro.

## Compilar y probar

Hace falta Android Studio (trae el JDK 17). Desde la carpeta del proyecto:

```bash
./gradlew assembleDebug                 # APK de depuración en app/build/outputs/apk/debug/
./gradlew test                          # 97 pruebas unitarias (dominio, red, Bluetooth, GPX)
./gradlew connectedDebugAndroidTest     # 32 pruebas instrumentadas de la base de datos (emulador o móvil)
./gradlew lint                          # informe en app/build/reports/
```

`connectedDebugAndroidTest` desinstala la app al terminar: después, `./gradlew installDebug`.
Las pruebas que el emulador no puede hacer (Bluetooth entre dos móviles, NFC, sensores reales, TalkBack con gestos)
están en [docs/pruebas-movil-real.md](docs/pruebas-movil-real.md).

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
├─ ui/            explorar/ ficha/ grabar/ brujula/ misrutas/ compartir/ perfil/ comun/
├─ data/local/    TrazoDBHelper, Contrato, DAOs, EjecutorBD
├─ data/remote/   ClienteHttp, CatalogoApi, MeteoApi, ElevacionApi, dto/
├─ data/repo/     RutasRepositorio, CatalogoRepositorio, MeteoRepositorio, PerfilRepositorio
├─ domain/        modelos y lógica pura con pruebas unitarias (CalculosRuta, Gpx, MaquinaCompartir…)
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

## Datos, licencias y privacidad

- Mapas: © colaboradores de [OpenStreetMap](https://www.openstreetmap.org/copyright) (ODbL), con OSMDroid.
- Previsión y elevación: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
- Catálogo de rutas: repositorio [trazo-data](https://github.com/FernandoCaMo/trazo-data) (CC BY 4.0); los trazados
  vienen de OpenStreetMap.
- **Privacidad**: Trazo no tiene cuentas ni servidor propio. El perfil, las rutas y las favoritas se guardan solo en el
  móvil, y «Borrar mis datos» los elimina. La ubicación solo sale del móvil cuando tú pulsas SOS y envías el mensaje, o
  cuando compartes una ruta.
