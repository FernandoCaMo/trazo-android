# CLAUDE.md — Trazo (app Android de rutas y senderismo)

Eres el agente de desarrollo de **Trazo**, el proyecto del módulo PMDM (Programación Multimedia y
Dispositivos Móviles) de 2.º DAM de Fernando Camino Mora. Fernando te pasa las tareas; a veces te
llegarán instrucciones redactadas por otro asistente que revisa tu trabajo y hace de tutor. Las
decisiones de producto las toma Fernando: si algo no está aquí y cambia el alcance, pregunta.

## 1. Qué es Trazo

Trazo graba, sigue y comparte rutas de senderismo, **también sin cobertura**.

- Catálogo de rutas destacadas descargado por HTTPS y guardado en SQLite (se consulta sin red).
- Ficha de ruta con mapa OpenStreetMap (OSMDroid), datos de la ruta y previsión meteorológica (Open-Meteo).
- Grabación de rutas con GPS en un servicio en primer plano: distancia, tiempo, ritmo, desnivel, pasos.
- Sensores: podómetro (TYPE_STEP_COUNTER), brújula (TYPE_ROTATION_VECTOR) para «volver al inicio»;
  opcionales: sensor de luz (mapa nocturno) y barómetro (desnivel).
- Comunicación inalámbrica: compartir una ruta con otro móvil por **Bluetooth clásico (RFCOMM)** sin
  Internet, y **etiquetas NFC** (URI `trazo://ruta/{id}`) en paneles de inicio de sendero.
- Aviso de conectividad con `NetworkCallback`; la descarga de mapas para uso sin red solo con Wi-Fi.
- SOS: compartir la ubicación actual con el contacto de emergencia mediante un Intent (sin permiso SEND_SMS).
- Exportar e importar GPX.

Público: senderistas aficionados, clubes de montaña y salidas escolares de Educación Física.

## 2. Stack (no cambiar sin preguntar)

| Elemento | Elección |
| --- | --- |
| IDE / build | Android Studio, Gradle (Kotlin DSL para los `.gradle.kts`), catálogo de versiones `libs.versions.toml` |
| Lenguaje | **Java 17** (nada de Kotlin en `src/`) |
| Interfaz | **Vistas XML** + Material Components (tema Material 3), **ViewBinding** |
| Navegación | Una `MainActivity` con `BottomNavigationView` + Navigation Component (`nav_graph.xml`) y Fragments |
| Arquitectura | MVVM: Fragment → ViewModel (`LiveData`) → Repositorio → DAO / API |
| Persistencia | **SQLite con `SQLiteOpenHelper`** (patrón de los apuntes, sin Room) · SharedPreferences para el perfil |
| Asincronía | `ExecutorService` para la BD, `enqueue` de Retrofit para la red, `postValue` hacia la UI |
| Red | Retrofit 2 + Gson + OkHttp (timeouts, logging solo en debug) |
| Mapa | OSMDroid (OpenStreetMap, sin clave) |
| Ubicación | `FusedLocationProviderClient` (play-services-location) |
| minSdk / targetSdk | 26 / 35 |
| Paquete | `io.github.fernandocamo.trazo` |
| Repositorio | `github.com/FernandoCaMo/trazo-android` |

APIs externas (HTTPS, sin clave):
- Catálogo: `https://fernandocamo.github.io/trazo-data/rutas.json` (repositorio aparte `trazo-data`, GitHub Pages;
  créalo en la fase 3 con 10–15 rutas reales de Andalucía con datos aproximados y GPX propios o de licencia libre).
- Previsión: `https://api.open-meteo.com/v1/forecast` (`hourly=temperature_2m,precipitation_probability,wind_speed_10m`,
  `daily=sunrise,sunset`, `timezone=Europe/Madrid`).
- Elevación de rutas importadas: `https://api.open-meteo.com/v1/elevation` (hasta 100 coordenadas por petición).
- Teselas OSM: configura `Configuration.getInstance().setUserAgentValue(BuildConfig.APPLICATION_ID)` (política de uso de OSM).

## 3. Estructura de paquetes

```
io.github.fernandocamo.trazo
├─ ui/            explorar/ ficha/ grabar/ misrutas/ perfil/ brujula/ compartir/ comun/
├─ data/
│  ├─ local/      TrazoDBHelper, RutaDao, PuntoDao, CatalogoDao, FavoritoDao, MeteoCacheDao, Contrato (nombres de tablas/columnas)
│  ├─ remote/     CatalogoApi, MeteoApi, ElevacionApi, ClienteHttp (Retrofit/OkHttp), dto/
│  └─ repo/       RutasRepositorio, CatalogoRepositorio, MeteoRepositorio
├─ domain/        modelos (Ruta, Punto, RutaCatalogo, Prevision…), CalculosRuta (distancia, desnivel, ritmo), Gpx (lectura/escritura)
├─ servicio/      GrabacionService (primer plano, tipo location), Notificaciones
├─ sensores/      Podometro, Brujula, SensorLuz, Barometro (cada uno libera su listener)
├─ inalambrico/   BluetoothCompartir (estados), NfcEtiquetas, Conectividad (NetworkCallback)
└─ permisos/      GestorPermisos (launchers, explicación, alternativa si se deniega)
```

Nombres de clases, métodos y textos en **español** (como en Valoralo: `TarjetaRuta`, `RutaDao`). Todos los textos de la
UI en `res/values/strings.xml`; nada de cadenas literales en layouts ni en código.

## 4. Base de datos local (`trazo.db`, DB_VERSION = 1)

```sql
CREATE TABLE rutas (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  nombre TEXT NOT NULL,
  origen TEXT NOT NULL CHECK (origen IN ('GRABADA','IMPORTADA','RECIBIDA','CATALOGO')),
  id_remoto TEXT,
  fecha_inicio INTEGER NOT NULL,
  duracion_ms INTEGER NOT NULL DEFAULT 0,
  distancia_m REAL NOT NULL DEFAULT 0,
  desnivel_pos_m REAL NOT NULL DEFAULT 0,
  desnivel_neg_m REAL NOT NULL DEFAULT 0,
  pasos INTEGER NOT NULL DEFAULT 0,
  dificultad TEXT,
  notas TEXT);
CREATE TABLE puntos (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  ruta_id INTEGER NOT NULL REFERENCES rutas(id) ON DELETE CASCADE,
  orden INTEGER NOT NULL,
  lat REAL NOT NULL, lon REAL NOT NULL,
  altitud REAL, precision_m REAL,
  tiempo INTEGER NOT NULL);
CREATE INDEX idx_puntos_ruta ON puntos(ruta_id, orden);
CREATE TABLE catalogo (
  id_remoto TEXT PRIMARY KEY,
  nombre TEXT NOT NULL, provincia TEXT NOT NULL, municipio TEXT,
  dificultad TEXT NOT NULL, distancia_km REAL, desnivel_m INTEGER, duracion_min INTEGER,
  circular INTEGER NOT NULL DEFAULT 0,
  lat_inicio REAL NOT NULL, lon_inicio REAL NOT NULL,
  gpx_url TEXT, descripcion TEXT, actualizado INTEGER NOT NULL);
CREATE INDEX idx_catalogo_provincia ON catalogo(provincia);
CREATE TABLE favoritos (
  id_remoto TEXT PRIMARY KEY REFERENCES catalogo(id_remoto),
  fecha_alta INTEGER NOT NULL);
CREATE TABLE meteo_cache (
  clave TEXT PRIMARY KEY,          -- "lat,lon" redondeado a 2 decimales
  json TEXT NOT NULL,
  descargado INTEGER NOT NULL);    -- se considera válida 60 minutos
```

- Activa claves foráneas en `onConfigure()` con `db.setForeignKeyConstraintsEnabled(true)`.
- Migración prevista v1 → v2: `ALTER TABLE rutas ADD COLUMN foto_uri TEXT` (foto de la ruta guardada como URI).

## 5. Reglas de oro (las evalúa el profesor)

1. **Ninguna Activity ni Fragment escribe SQL ni abre la BD.** Todo pasa por DAO → Repositorio → ViewModel.
2. **Consultas siempre con parámetros `?`** (`selectionArgs`), nunca concatenando texto del usuario.
3. **Nunca `DROP TABLE` en `onUpgrade()`**: migraciones con `ALTER TABLE` por versión (`if (vieja < 2) …`).
4. Cerrar siempre `Cursor` (try-with-resources). Una única instancia de `TrazoDBHelper` (Singleton).
5. **Nada de red ni BD en el hilo principal.** Retrofit con `enqueue`; BD en `ExecutorService`.
6. **Los sensores de pantalla (brújula, luz) se registran en `onResume` y se liberan en `onPause`. Los que usa la
   grabación (podómetro, acelerómetro de pasos estimados y barómetro) viven en `GrabacionService`: se registran al
   iniciar o reanudar y se liberan al pausar, al finalizar y en `onDestroy`.** La ubicación se pide solo mientras se graba o se
   muestra la posición; al pausar se llama a `removeLocationUpdates`.
7. **Permisos**: cada permiso peligroso se pide justo cuando el usuario usa la función (`ActivityResultContracts`),
   con explicación previa si `shouldShowRequestPermissionRationale` y **una alternativa si se deniega** (nunca
   cerrar la app ni bloquear la pantalla). Sin `ACCESS_BACKGROUND_LOCATION`: se usa servicio en primer plano.
8. **Sin claves ni secretos en el repositorio.** Solo HTTPS (`network_security_config` sin tráfico en claro).
9. **Mensajes al usuario claros**, sin trazas ni códigos de error; los errores van a `Log` solo en debug.
10. Accesibilidad: `contentDescription` en iconos, tamaño táctil mínimo de 48 dp, contraste suficiente.

### Permisos del manifiesto

| Permiso | Tipo | Para qué | Si se deniega |
| --- | --- | --- | --- |
| INTERNET, ACCESS_NETWORK_STATE | normal | Catálogo, meteo, teselas; aviso de red | — |
| ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION | peligroso | Grabar ruta, «estás aquí», SOS | Ver rutas y mapa sin posición; si solo concede aproximada, grabación desactivada con explicación |
| FOREGROUND_SERVICE, FOREGROUND_SERVICE_LOCATION | normal (API 34) | Servicio de grabación | — |
| POST_NOTIFICATIONS | peligroso (API 33+) | Notificación del servicio | Se graba igual; aviso de que no verá la notificación |
| ACTIVITY_RECOGNITION | peligroso (API 29+) | Podómetro | Pasos estimados con acelerómetro o se ocultan |
| BLUETOOTH_SCAN (`neverForLocation`), BLUETOOTH_CONNECT, BLUETOOTH_ADVERTISE | peligroso (API 31+) | Compartir ruta (SCAN: buscar; CONNECT: conectar y vinculados; ADVERTISE: hacerse visible el receptor) | Ofrecer compartir GPX con Intent |
| BLUETOOTH, BLUETOOTH_ADMIN (`maxSdkVersion="30"`) | normal | Bluetooth en Android ≤ 11 | — |
| NFC | normal | Leer/escribir etiquetas | — |

En Android ≤ 11, buscar dispositivos Bluetooth exige ACCESS_FINE_LOCATION: pídelo antes de `startDiscovery()` en esas versiones.

`<uses-feature>` con `required="false"` para `bluetooth`, `nfc`, `sensor.stepcounter`, `sensor.compass`,
`location.gps`: la app debe instalarse y funcionar en móviles sin esos componentes.

## 6. Fases (una rama y un PR por fase; no empieces la siguiente sin el visto bueno de Fernando)

| Fase | Contenido | Tema | Criterio de hecho |
| --- | --- | --- | --- |
| 0 | Proyecto base Java + XML, dependencias, tema claro/oscuro, `MainActivity` con barra inferior (Explorar · Grabar · Mis rutas · Perfil) | 1–2 | Compila, navega entre las 4 pestañas |
| 1 | Pantallas XML con datos de ejemplo: listas (`RecyclerView` + `CardView`), ficha, grabar, perfil, búsqueda y filtros | 2 | Flujo Explorar → Ficha → Grabar navegable |
| 2 | SQLite: `TrazoDBHelper`, DAOs, repositorios, Mis rutas (CRUD), favoritos, GPX exportar/importar | 3 | Datos visibles en Database Inspector; tests de DAO en `androidTest` |
| 3 | Red: `trazo-data`, Retrofit, catálogo con caché «primero local», Open-Meteo con caché 60 min, `NetworkCallback` + banner sin red | 4 | Modo avión: catálogo y fichas siguen; banner aparece y desaparece |
| 4 | Ubicación y mapa: permisos, OSMDroid, `GrabacionService`, estadísticas en vivo, SOS | 4 | Grabar 1 km real y verlo en Mis rutas |
| 5 | Sensores: podómetro, brújula «volver al inicio», (luz, barómetro) | 4 | Listeners liberados (comprobar con logs); fallback sin sensor |
| 6 | Inalámbricas: Bluetooth RFCOMM (máquina de estados) y NFC (leer/escribir NDEF) | 4 | Ruta enviada entre 2 móviles reales; etiqueta NFC abre la ruta |
| 7 | Pulido: accesibilidad, iconos, README, capturas para la documentación, versión release con R8 | — | `./gradlew lint test` sin errores |

## 7. Cómo informar (importante)

Al terminar cada tarea, añade una entrada al principio de `docs/progreso.md` con este formato y muéstrala en tu
última respuesta, porque Fernando la copia para el tutor:

```
## AAAA-MM-DD · Fase N · <título>
- Hecho: …
- Archivos clave: …
- Cómo probarlo: …
- Pendiente / dudas: …
- Requisitos cubiertos: RF-xx, RP-xx (persistencia), RC-xx (comunicaciones), RS-xx (sensores), RPM-xx (permisos) …
```

Las decisiones de diseño importantes van en `docs/decisiones.md` (una línea por decisión y su motivo).
Si una tarea choca con estas reglas, para y explica el conflicto en vez de saltártelas.

## 8. Pregunta antes de

- Añadir una dependencia que no esté en la tabla del apartado 2.
- Cambiar el esquema de la BD (implica subir DB_VERSION y escribir la migración).
- Pedir un permiso nuevo.
- Borrar archivos o reescribir el historial de git.
