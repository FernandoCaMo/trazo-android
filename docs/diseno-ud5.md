# Trazo · Documento final (UD5 Multimedia)

28 dic 2026 · @Fernando

Análisis y diseño del módulo multimedia de Trazo: fotos de la ruta, notas de voz, recuerdos con marca de agua, vídeo y animaciones. Módulo PMDM · RA3 · Repositorio github.com/FernandoCaMo/trazo-android

- [1. Introducción](#1-introducción)
  - [1.1. Criterios de evaluación que cubre](#11-criterios-de-evaluación-que-cubre)
- [2. Análisis de entornos, librerías y códecs (criterio a)](#2-análisis-de-entornos-librerías-y-códecs-criterio-a)
  - [2.1. APIs y librerías analizadas](#21-apis-y-librerías-analizadas)
  - [2.2. Formatos y códecs soportados](#22-formatos-y-códecs-soportados)
  - [2.3. Rendimiento](#23-rendimiento)
- [3. Captura, procesamiento y almacenamiento (criterio b)](#3-captura-procesamiento-y-almacenamiento-criterio-b)
  - [3.1. Clases por responsabilidad](#31-clases-por-responsabilidad)
  - [3.2. Base de datos: versión 2](#32-base-de-datos-versión-2)
  - [3.3. Ejemplo: foto de la ruta y nota de voz](#33-ejemplo-foto-de-la-ruta-y-nota-de-voz)
- [4. Requisitos multimedia](#4-requisitos-multimedia)
  - [4.1. Funcionales](#41-funcionales)
  - [4.2. Permisos](#42-permisos)
- [5. Diseño del módulo](#5-diseño-del-módulo)
  - [5.1. Conversión de formatos (criterio c)](#51-conversión-de-formatos-criterio-c)
  - [5.2. Procesamiento de imagen (criterio d)](#52-procesamiento-de-imagen-criterio-d)
  - [5.3. Reproducción, eventos, tipos de medio y excepciones (criterios e y g)](#53-reproducción-eventos-tipos-de-medio-y-excepciones-criterios-e-y-g)
  - [5.4. Animaciones (criterio f)](#54-animaciones-criterio-f)
- [6. Casos de uso](#6-casos-de-uso)
  - [CU-10. Hacer una foto de la ruta](#cu-10-hacer-una-foto-de-la-ruta)
  - [CU-11. Grabar y escuchar una nota de voz](#cu-11-grabar-y-escuchar-una-nota-de-voz)
  - [CU-12. Crear y compartir un recuerdo](#cu-12-crear-y-compartir-un-recuerdo)
  - [CU-13. Ver el vídeo de una ruta](#cu-13-ver-el-vídeo-de-una-ruta)
- [7. Depuración, documentación y aceptación (criterio h)](#7-depuración-documentación-y-aceptación-criterio-h)
  - [7.1. Depuración y rendimiento](#71-depuración-y-rendimiento)
  - [7.2. Documentación](#72-documentación)
  - [7.3. Trazabilidad](#73-trazabilidad)
  - [7.4. Criterios de aceptación](#74-criterios-de-aceptación)

## 1. Introducción

Este documento analiza y diseña el módulo multimedia de Trazo para la UD5, *Multimedia en Android* (RA3, criterios a–h). Trazo ya graba, sigue y comparte rutas; el módulo añade lo que un senderista quiere guardar de una salida: fotos, notas de voz en un punto del camino, un recuerdo para compartir y vídeos de las rutas.

La UD5 pide algo que capturar, algo que procesar y algo que reproducir. En Trazo:

| Bloque | Qué hace Trazo |
| --- | --- |
| Captura | Foto de la ruta con la cámara o la galería; nota de voz grabada en un punto del camino; vídeo corto con la cámara |
| Procesamiento | La foto se reduce, se convierte a WebP o JPEG y se le puede añadir una marca de agua con el nombre de la ruta, los km y el desnivel, y un filtro de color |
| Reproducción | Reproductor de notas de voz con barra de progreso; vídeo de la ruta local o en streaming; sonidos cortos de aviso |

### 1.1. Criterios de evaluación que cubre

| Criterio | Cómo lo cubre Trazo | Apartado |
| --- | --- | --- |
| a) Analizar entornos multimedia | Comparación de APIs y librerías, códecs soportados y elección justificada | 2 |
| b) Clases de captura, procesamiento y almacenamiento | Cámara, galería, `MediaRecorder`, `FileProvider` y base de datos | 3 |
| c) Conversión entre formatos | Fotos a WebP o JPEG con calidad y tamaño controlados; audio en AAC dentro de MPEG-4 | 5.1 |
| d) Procesar datos multimedia | Escalado, recorte, marca de agua con `Canvas` y filtro con `ColorMatrix` | 5.2 |
| e) Eventos, tipos de medio y excepciones | Listeners del reproductor, foco de audio, tipos MIME y excepciones controladas | 5.3 |
| f) Animaciones | Botón de grabar que late, aviso que entra deslizando, giro suave de la flecha y transiciones entre pantallas | 5.4 |
| g) Reproducir contenidos | `MediaPlayer` con `SeekBar`, Media3 ExoPlayer local y en streaming, `SoundPool` | 5.3 |
| h) Depurar y documentar | LeakCanary, StrictMode, Logcat con TAG propio, README y vídeo de demostración | 7 |

## 2. Análisis de entornos, librerías y códecs (criterio a)

Trazo es una app Java con vistas XML y `minSdk` 26, así que cada API se elige pensando en que funcione desde Android 8.0 y en no añadir dependencias que no aporten nada.

### 2.1. APIs y librerías analizadas

| API o librería | Para qué sirve | Ventajas | Limitaciones | En Trazo |
| --- | --- | --- | --- | --- |
| `MediaPlayer` | Reproducir audio y vídeo sencillos | Incluida en Android, control directo del estado | Máquina de estados estricta (`IllegalStateException` si se llama en el estado equivocado); poco soporte para streaming adaptativo | **Elegida** para las notas de voz |
| Media3 ExoPlayer | Reproducir audio y vídeo, local y en streaming (HLS, DASH) | Más formatos, listas, eventos de buffering, se actualiza como librería | Añade una dependencia | **Elegida** para el vídeo de las rutas |
| `SoundPool` | Sonidos cortos con poca latencia | Varios sonidos a la vez, se cargan una vez | Solo clips cortos, sin barra de progreso | **Elegida** para los avisos |
| `MediaRecorder` | Grabar audio o vídeo a un archivo | Sencilla, codifica directamente en AAC o H.264 | No permite procesar el sonido mientras se graba | **Elegida** para las notas de voz |
| `AudioRecord` | Capturar audio PCM sin comprimir | Procesado en tiempo real | Mucho más código y archivos grandes | Descartada: no hace falta procesar el audio en vivo |
| Intent de cámara (`TakePicture`, `CaptureVideo`) | Hacer una foto o un vídeo con la app de cámara del sistema | Poco código; si la app no declara `CAMERA`, no necesita ese permiso | Menos control de la resolución y de la interfaz | **Elegida** para fotos y vídeos |
| CameraX | Cámara propia dentro de la app | Vista previa propia y análisis de imagen | Necesita el permiso `CAMERA` y bastante más código | Descartada: Trazo no necesita una cámara propia |
| Selector de fotos (`PickVisualMedia`) | Elegir una foto de la galería | No necesita permisos de almacenamiento | Solo lectura de la foto elegida | **Elegido** para añadir fotos ya hechas |
| `BitmapFactory`, `Bitmap`, `Canvas`, `ColorMatrix` | Decodificar, escalar, dibujar y filtrar imágenes | Incluidas en Android y explicadas en la unidad | Con fotos grandes hay riesgo de `OutOfMemoryError` si no se reducen al cargar | **Elegidas** para procesar las fotos |
| `ImageDecoder` | Decodificar imágenes con redimensión | API más moderna, lee HEIF | Solo desde Android 9 (API 28) | Descartada por `minSdk` 26 |
| Media3 Transformer | Transcodificar y comprimir vídeo | Cambia resolución, códec y bitrate con poco código | Otra dependencia; tarda en móviles lentos | **Elegida** para reducir los vídeos a 720p |
| `MediaCodec`, `MediaExtractor`, `MediaMuxer` | Codificar y decodificar a bajo nivel | Control total | API muy compleja | Descartadas: Transformer las usa por debajo |
| Glide / Coil | Cargar imágenes con caché | Muy cómodas | Ocultan el procesado que pide la unidad; Coil es Kotlin | Descartadas |

### 2.2. Formatos y códecs soportados

Resumen de la tabla oficial de Android, con lo que importa para Trazo:

| Tipo | Formato | Codificar | Decodificar | Decisión en Trazo |
| --- | --- | --- | --- | --- |
| Imagen | JPEG | Sí | Sí | Formato de salida en Android 8, 9 y 10 |
| Imagen | WebP | Desde Android 4.0 (sin pérdida desde Android 10) | Sí | **Formato de salida** desde Android 11 (`WEBP_LOSSY`, calidad 80) |
| Imagen | PNG | Sí | Sí | Solo para el recuerdo con marca de agua si se pide sin pérdida |
| Imagen | HEIF | Android 10+, solo con `MediaCodec` o `HeifWriter`, no con `Bitmap.compress` | Android 9+ | Se lee si la galería la da; no se genera |
| Imagen | AVIF | Android 14+, no con `Bitmap.compress` | Android 12+ | No se usa |
| Audio | AAC LC | Sí | Sí | **Notas de voz** en contenedor MPEG-4 (`.m4a`) |
| Audio | Opus | Android 10+ | Android 5.0+ | Descartado para grabar por `minSdk` 26 |
| Audio | MP3 | No | Sí | Solo reproducción |
| Vídeo | H.264 AVC | Sí | Sí | **Códec de los vídeos** comprimidos a 720p |
| Vídeo | H.265 HEVC | No en todos los móviles | Android 5.0+ | Se reproduce si la cámara lo usa; se transcodifica a H.264 |
| Vídeo | AV1 | Android 14+ | Android 10+ | No se usa |

La regla es sencilla: se generan solo formatos que cualquier móvil desde Android 8 puede codificar y decodificar (JPEG, WebP, AAC y H.264), y se aceptan en la entrada los que el móvil sepa leer.

### 2.3. Rendimiento

- **Memoria**: una foto de 12 Mpx ocupa unos 48 MB como `Bitmap` ARGB (4 bytes por píxel). Se carga con `inSampleSize` para que el lado mayor quede cerca de 1.600 px, unas 16 veces menos memoria con un factor 4.
- **Hilo principal**: decodificar, comprimir y transcodificar se hace en un `ExecutorService`; Transformer trabaja en segundo plano y avisa con un listener.
- **Tamaño en disco**: las fotos y vídeos se guardan reducidos. El tamaño antes y después se medirá en las pruebas y se anotará en la entrega del proyecto.
- **Batería**: nada multimedia se ejecuta mientras se graba la ruta salvo la nota de voz, que el usuario inicia y para.

Fuente de la tabla de formatos: [Formatos multimedia admitidos, Android Developers](https://developer.android.com/media/platform/supported-formats).

## 3. Captura, procesamiento y almacenamiento (criterio b)

Cada contenido sigue el mismo camino: se captura, se procesa en segundo plano, se guarda como archivo privado de la app y su ruta (URI) se guarda en SQLite junto a la ruta de senderismo.

```
Cámara / galería / micrófono
        │  TakePicture · PickVisualMedia · CaptureVideo · MediaRecorder
        ▼
Archivo temporal (caché de la app, URI de FileProvider)
        │  ExecutorService: BitmapFactory + Bitmap.compress  ·  Media3 Transformer
        ▼
Archivo definitivo en filesDir/multimedia/  ──►  fila en la tabla multimedia (URI, tipo MIME, tamaño)
        │
        ▼
Reproducción: MediaPlayer · ExoPlayer · ImageView  ·  Compartir: FileProvider + ACTION_SEND
```

### 3.1. Clases por responsabilidad

| Fase | Clase | Responsabilidad en Trazo |
| --- | --- | --- |
| Captura de foto | `ActivityResultContracts.TakePicture` | Abre la cámara del sistema y guarda la foto en la URI que le da la app |
| Captura de foto | `ActivityResultContracts.PickVisualMedia` | Elige una foto de la galería sin permisos de almacenamiento |
| Captura de vídeo | `ActivityResultContracts.CaptureVideo` | Graba un vídeo corto con la cámara del sistema |
| Captura de audio | `MediaRecorder` | Graba la nota de voz desde el micrófono en AAC (MPEG-4, 44,1 kHz, mono, 64 kbps) |
| Acceso a archivos | `FileProvider` | Da URIs `content://` seguras a la cámara y a otras apps al compartir |
| Acceso a archivos | `ContentResolver` | Abre las URIs de la galería y lee su tipo MIME |
| Procesado de imagen | `BitmapFactory`, `Bitmap`, `Canvas`, `Paint`, `ColorMatrix` | Reduce, recorta, añade la marca de agua y aplica el filtro |
| Conversión | `Bitmap.compress` | Guarda la foto en WebP o JPEG con calidad 80 |
| Conversión de vídeo | Media3 `Transformer` | Pasa el vídeo a 720p, H.264 y AAC |
| Almacenamiento | `File` en `getFilesDir()` | Archivos privados: solo Trazo los ve y se borran con «Borrar mis datos» |
| Almacenamiento | `MediaStore` | Solo al pulsar «Guardar en la galería» en un recuerdo, para que el usuario lo tenga fuera de la app |
| Registro | `MultimediaDao` (SQLite) | Guarda URI, tipo, tamaño, duración y posición de cada contenido |

### 3.2. Base de datos: versión 2

El módulo aplica la migración prevista en la entrega del tema 3 y añade una tabla para los contenidos. Se hace en `onUpgrade()` sin `DROP TABLE`, así que las rutas guardadas se conservan.

```sql
-- TrazoDBHelper.onUpgrade(): if (vieja < 2) { … }
ALTER TABLE rutas ADD COLUMN foto_uri TEXT;          -- foto de portada de la ruta
CREATE TABLE multimedia (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  ruta_id INTEGER NOT NULL REFERENCES rutas(id) ON DELETE CASCADE,
  tipo TEXT NOT NULL CHECK (tipo IN ('FOTO','AUDIO','VIDEO')),
  uri TEXT NOT NULL, mime TEXT NOT NULL,
  lat REAL, lon REAL,                                -- dónde se hizo, si se sabe
  duracion_ms INTEGER, bytes INTEGER, ancho INTEGER, alto INTEGER,
  fecha INTEGER NOT NULL);
CREATE INDEX idx_multimedia_ruta ON multimedia(ruta_id);
```

Al borrar una ruta se borran sus filas por la cascada, y el repositorio borra también sus archivos.

### 3.3. Ejemplo: foto de la ruta y nota de voz

```java
// Foto: la cámara escribe en un archivo nuestro a través de FileProvider
private final ActivityResultLauncher<Uri> camara = registerForActivityResult(
    new ActivityResultContracts.TakePicture(),
    ok -> { if (ok) vm.procesarFoto(uriTemporal); else Avisos.corto(this, R.string.foto_cancelada); });

File tmp = File.createTempFile("foto_", ".jpg", requireContext().getCacheDir());
uriTemporal = FileProvider.getUriForFile(requireContext(),
    requireContext().getPackageName() + ".archivos", tmp);
camara.launch(uriTemporal);

// Nota de voz: AAC dentro de MPEG-4
MediaRecorder grabadora = new MediaRecorder();   // en API 31+: new MediaRecorder(context)
grabadora.setAudioSource(MediaRecorder.AudioSource.MIC);
grabadora.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
grabadora.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
grabadora.setAudioSamplingRate(44_100);
grabadora.setAudioEncodingBitRate(64_000);
grabadora.setOutputFile(archivoNota.getAbsolutePath());
try {
    grabadora.prepare();
    grabadora.start();
} catch (IOException | IllegalStateException e) {
    Log.e(TAG, "No se pudo grabar la nota", e);
    grabadora.release();
    mostrarError(R.string.nota_error);
}
```

## 4. Requisitos multimedia

Se añade la familia **RM** (multimedia) y tres requisitos de permisos. Prioridad: A = imprescindible, M = importante, B = deseable.

### 4.1. Funcionales

| ID | Nombre | Descripción | Prior. |
| --- | --- | --- | --- |
| RM-01 | Foto con la cámara | Hacer una foto desde la ficha de una ruta propia o durante la grabación, guardando dónde se hizo | A |
| RM-02 | Foto de la galería | Añadir una foto ya hecha con el selector de fotos del sistema | A |
| RM-03 | Reducir y convertir | Toda foto se guarda con el lado mayor en 1.600 px como máximo, en WebP (Android 11+) o JPEG (Android 8–10), con calidad 80 | A |
| RM-04 | Portada | Elegir una foto como portada de la ruta (`rutas.foto_uri`) y mostrarla en Mis rutas | M |
| RM-05 | Recuerdo con marca de agua | Generar una imagen cuadrada con la foto, el nombre de la ruta, los km, el desnivel y la fecha | A |
| RM-06 | Filtros | Aplicar al recuerdo un filtro (Original, Blanco y negro, Cálido) con `ColorMatrix` y vista previa | M |
| RM-07 | Guardar y compartir | Guardar el recuerdo en la galería (`MediaStore`) o compartirlo con otra app (`FileProvider`) | M |
| RM-08 | Nota de voz | Grabar una nota de voz durante la grabación de la ruta, con su posición, hasta 2 minutos | A |
| RM-09 | Reproductor de notas | Reproducir cada nota con botón de reproducir y pausar, `SeekBar` de progreso y tiempo transcurrido y total | A |
| RM-10 | Foco de audio | Pausar la nota si otra app toma el audio o se desconectan los auriculares | M |
| RM-11 | Sonidos de aviso | Sonido corto al iniciar y finalizar la grabación y al salirse de la ruta, con `SoundPool` | M |
| RM-12 | Vídeo de la salida | Grabar un vídeo corto y reducirlo a 720p, H.264 y AAC antes de guardarlo | M |
| RM-13 | Vídeo en streaming | Reproducir el vídeo de presentación de una ruta del catálogo por HTTPS, con indicador de carga y su licencia | M |
| RM-14 | Tipos MIME | Comprobar el tipo de cada archivo que entra (`image/*`, `audio/*`, `video/*`) y rechazar con un mensaje claro los que el móvil no puede leer | A |
| RM-15 | Excepciones | Ningún error multimedia cierra la app: se muestra un mensaje y se registra en Logcat con el TAG `TrazoMedia` | A |
| RM-16 | Animaciones | El botón de grabar late mientras se graba, el aviso de desvío entra deslizando, la flecha de la brújula gira por el camino más corto, el icono de nota de voz se anima y las pantallas cambian con transiciones | A |
| RM-17 | Animaciones accesibles | Si el sistema tiene las animaciones desactivadas, Trazo no anima | M |
| RM-18 | Liberar recursos | Reproductores, grabadora y `Bitmap` se liberan al salir de la pantalla; sin fugas de memoria | A |
| RM-19 | Borrado | Borrar una ruta o «Borrar mis datos» borra también sus archivos multimedia | A |

### 4.2. Permisos

| ID | Permiso | Cuándo se pide | Si se deniega |
| --- | --- | --- | --- |
| RPM-09 | `RECORD_AUDIO` (peligroso) | Al pulsar «Nota de voz» por primera vez | Se graba la ruta igual y se ofrece escribir una nota de texto |
| RPM-10 | Sin `CAMERA` | — | Trazo no declara `CAMERA`: la foto y el vídeo los hace la app de cámara del sistema |
| RPM-11 | `WRITE_EXTERNAL_STORAGE` con `maxSdkVersion="28"` | Solo al guardar un recuerdo en la galería en Android 8 o 9 | El recuerdo se puede compartir igualmente |

El selector de fotos y `MediaStore` desde Android 10 no necesitan permisos de almacenamiento.

## 5. Diseño del módulo

El código nuevo va en el paquete `multimedia/` (`ProcesadorFotos`, `Recuerdo`, `GrabadoraNotas`, `ReproductorNotas`, `ConversorVideo`, `Sonidos`) y en `ui/multimedia/`. Todo el trabajo pesado se hace en un `ExecutorService` y el resultado llega al ViewModel con `postValue()`, como en el resto de Trazo.

### 5.1. Conversión de formatos (criterio c)

**Fotos.** Se leen primero solo las dimensiones (`inJustDecodeBounds`), se calcula `inSampleSize` para que el lado mayor quede cerca de 1.600 px, se ajusta al tamaño exacto con `createScaledBitmap` y se guarda con calidad 80. Si la foto viene girada (EXIF), se endereza antes de guardar.

```java
BitmapFactory.Options o = new BitmapFactory.Options();
o.inJustDecodeBounds = true;
try (InputStream in = resolver.openInputStream(uri)) { BitmapFactory.decodeStream(in, null, o); }
o.inSampleSize = calcularMuestreo(o.outWidth, o.outHeight, 1600);   // potencia de 2
o.inJustDecodeBounds = false;
Bitmap foto;
try (InputStream in = resolver.openInputStream(uri)) { foto = BitmapFactory.decodeStream(in, null, o); }
if (foto == null) throw new FormatoNoSoportadoException(uri);           // RM-14

Bitmap.CompressFormat formato = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        ? Bitmap.CompressFormat.WEBP_LOSSY : Bitmap.CompressFormat.JPEG;
try (OutputStream out = new FileOutputStream(destino)) {
    foto.compress(formato, 80, out);
} finally {
    foto.recycle();                                                      // RM-18
}
```

**Vídeo.** El vídeo de la cámara suele venir en 1080p o 4K, a veces en HEVC. Media3 Transformer lo pasa a 720p, H.264 y AAC, que cualquier móvil reproduce, y avisa al terminar o si falla:

```java
Transformer conversor = new Transformer.Builder(contexto)
    .setVideoMimeType(MimeTypes.VIDEO_H264)
    .setAudioMimeType(MimeTypes.AUDIO_AAC)
    .addListener(new Transformer.Listener() {
        @Override public void onCompleted(Composition c, ExportResult r) { guardarVideo(salida, r); }
        @Override public void onError(Composition c, ExportResult r, ExportException e) {
            Log.e(TAG, "Fallo al convertir el vídeo", e);
            mostrarError(R.string.video_no_convertido);
        }
    }).build();
EditedMediaItem item = new EditedMediaItem.Builder(MediaItem.fromUri(uriOriginal))
    .setEffects(new Effects(List.of(), List.of(Presentation.createForHeight(720))))
    .build();
conversor.start(item, salida.getAbsolutePath());
```

**Audio.** Las notas se graban ya en AAC dentro de MPEG-4, así que no necesitan conversión.

### 5.2. Procesamiento de imagen (criterio d)

El recuerdo se dibuja en un `Bitmap` cuadrado de 1.080 × 1.080 px:

1. **Recorte**: se toma el cuadrado central de la foto con `Bitmap.createBitmap(foto, x, y, lado, lado)`.
2. **Escalado**: `createScaledBitmap` a 1.080 px con filtrado.
3. **Filtro**: se dibuja con un `Paint` que lleva un `ColorMatrixColorFilter`. Blanco y negro usa `setSaturation(0)`; Cálido sube un 10 % el rojo y baja un 10 % el azul.
4. **Marca de agua**: una banda inferior semitransparente con el nombre de la ruta, los km, el desnivel y la fecha, en blanco con sombra y con un tamaño de letra proporcional al ancho.

```java
Bitmap lienzo = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888);
Canvas c = new Canvas(lienzo);
Paint conFiltro = new Paint(Paint.FILTER_BITMAP_FLAG);
conFiltro.setColorFilter(new ColorMatrixColorFilter(filtro.matriz()));
c.drawBitmap(cuadrado, 0, 0, conFiltro);

Paint banda = new Paint();
banda.setColor(Color.argb(140, 0, 0, 0));
c.drawRect(0, 1080 - 220, 1080, 1080, banda);

Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
texto.setColor(Color.WHITE);
texto.setTextSize(1080 * 0.05f);
texto.setShadowLayer(4, 0, 2, Color.BLACK);
c.drawText(ruta.getNombre(), 48, 1080 - 140, texto);
c.drawText(Formatos.resumen(ruta), 48, 1080 - 70, texto);     // «7,5 km · +350 m · 14/12/2026»
```

La vista previa usa una copia reducida para que cambiar de filtro sea inmediato; la imagen final se genera solo al guardar o compartir.

### 5.3. Reproducción, eventos, tipos de medio y excepciones (criterios e y g)

**Notas de voz con `MediaPlayer`.** Se prepara de forma asíncrona y se sigue su máquina de estados con los tres listeners de la unidad. Una `SeekBar` muestra el progreso y permite saltar; el foco de audio pausa la nota si llega una llamada o se desconectan los auriculares.

```java
reproductor = new MediaPlayer();
reproductor.setAudioAttributes(new AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
reproductor.setOnPreparedListener(mp -> {                 // Prepared
    barra.setMax(mp.getDuration());
    if (pedirFocoDeAudio()) { mp.start(); actualizarProgreso(); }
});
reproductor.setOnCompletionListener(mp -> {               // fin
    barra.setProgress(0); boton.setIconResource(R.drawable.ic_play);
    soltarFocoDeAudio();
});
reproductor.setOnErrorListener((mp, what, extra) -> {     // error
    Log.e(TAG, "MediaPlayer error " + what + "/" + extra);
    mostrarError(R.string.nota_no_reproducible);
    liberar();
    return true;
});
try {
    reproductor.setDataSource(requireContext(), nota.getUri());
    reproductor.prepareAsync();
} catch (IOException | IllegalStateException e) {
    Log.e(TAG, "No se pudo abrir la nota", e);
    mostrarError(R.string.nota_no_reproducible);
}

@Override public void onStop() { super.onStop(); liberar(); }   // release() + soltar el foco
```

**Vídeo con Media3 ExoPlayer.** Reproduce los vídeos propios y el de presentación de las rutas del catálogo (`video_url` en `rutas.json`, por HTTPS). Un `Player.Listener` muestra el indicador mientras carga y explica los errores de red:

```java
jugador.addListener(new Player.Listener() {
    @Override public void onPlaybackStateChanged(int estado) {
        binding.cargando.setVisibility(estado == Player.STATE_BUFFERING ? View.VISIBLE : View.GONE);
        if (estado == Player.STATE_ENDED) binding.repetir.setVisibility(View.VISIBLE);
    }
    @Override public void onPlayerError(PlaybackException e) {
        boolean red = e.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED;
        mostrarError(red ? R.string.video_sin_conexion : R.string.video_no_reproducible);
    }
});
// onStop(): jugador.release(); jugador = null;
```

**Sonidos de aviso con `SoundPool`.** Tres sonidos cortos en `res/raw/` (inicio, fin y desvío) se cargan una vez en el servicio de grabación y se liberan en su `onDestroy()`.

**Tipos MIME.** Lo que entra desde fuera se comprueba con `ContentResolver.getType()`:

| Entrada | Tipos aceptados | Si no encaja |
| --- | --- | --- |
| Foto de la galería | `image/*` que el móvil decodifique | «Este formato de imagen no se puede abrir en este móvil» |
| Vídeo | `video/*` | «Este vídeo no se puede convertir» |
| Nota de voz guardada | `audio/mp4` | La nota se marca como dañada y se puede borrar |
| Ruta importada | GPX (`application/gpx+xml` o `.gpx`) | Igual que en la fase 2 |

**Excepciones.** Se capturan `IOException` (archivo o red), `IllegalStateException` (reproductor o grabadora en un estado equivocado), `SecurityException` (permiso retirado) y `OutOfMemoryError` al decodificar fotos enormes, que se reintenta con el doble de `inSampleSize`. Todas se registran con el TAG `TrazoMedia` y el usuario ve un mensaje claro.

### 5.4. Animaciones (criterio f)

| Animación | Clase | Sincronizada con |
| --- | --- | --- |
| El botón Grabar late mientras se graba (escala 1 → 1,12, 600 ms, repetición infinita en vaivén) | `ObjectAnimator` con `PropertyValuesHolder` | Empieza al iniciar, se para al pausar o finalizar |
| El aviso de desvío entra deslizando desde arriba y sale al volver a la ruta | `ViewPropertyAnimator` | El cálculo de distancia al trazado |
| La flecha de la brújula gira de forma suave por el camino más corto (sin dar la vuelta al pasar de 359° a 0°) | `ValueAnimator` con interpolador | Cada nueva lectura del sensor |
| El icono del micrófono cambia a «grabando» con ondas | `AnimatedVectorDrawable` (fotogramas de un vector) | Inicio y fin de la nota de voz |
| Las pantallas entran y salen con desplazamiento y fundido | Animaciones del grafo de navegación (`res/anim/`) | La navegación del usuario |

Si el usuario tiene las animaciones desactivadas en el sistema (`ValueAnimator.areAnimatorsEnabled()` devuelve `false`), se muestran los estados finales sin animar (RM-17).

## 6. Casos de uso

### CU-10. Hacer una foto de la ruta

| Campo | Contenido |
| --- | --- |
| Actor | Senderista |
| Precondición | Hay una ruta propia abierta o una grabación en curso |
| Flujo principal | 1. Pulsa el botón de cámara. 2. Elige «Hacer foto». 3. Se abre la cámara del sistema. 4. Hace la foto y la acepta. 5. Trazo la reduce y convierte en segundo plano. 6. La foto aparece en la galería de la ruta con su posición en el mapa. |
| Alternativo | 2a. Elige «De la galería» y escoge una foto con el selector del sistema. 4a. Cancela: no se guarda nada y se avisa. |
| Excepciones | El formato no se puede leer (RM-14), falta espacio o falla la conversión: mensaje claro y la ruta sigue intacta. |
| Requisitos | RM-01, RM-02, RM-03, RM-14, RM-15 |

### CU-11. Grabar y escuchar una nota de voz

| Campo | Contenido |
| --- | --- |
| Actor | Senderista |
| Precondición | Hay una grabación de ruta en curso |
| Flujo principal | 1. Pulsa «Nota de voz». 2. La primera vez se explica para qué se usa el micrófono y se pide `RECORD_AUDIO`. 3. El icono se anima y corre el tiempo. 4. Pulsa de nuevo para parar (o se para sola a los 2 minutos). 5. La nota queda en la ruta con su posición. 6. En la ficha de la ruta la reproduce con la barra de progreso. |
| Alternativo | 2a. Deniega el permiso: se ofrece una nota de texto y la grabación de la ruta sigue. 6a. Entra una llamada: la nota se pausa por el foco de audio. |
| Excepciones | La grabadora o el reproductor fallan: mensaje y registro en Logcat, sin cierre de la app. |
| Requisitos | RM-08, RM-09, RM-10, RM-15, RM-16, RM-18, RPM-09 |

### CU-12. Crear y compartir un recuerdo

| Campo | Contenido |
| --- | --- |
| Actor | Senderista |
| Precondición | La ruta está terminada y tiene al menos una foto |
| Flujo principal | 1. Pulsa «Crear recuerdo». 2. Elige la foto. 3. Ve la vista previa cuadrada con la marca de agua. 4. Prueba los filtros. 5. Pulsa «Compartir» y elige la app. |
| Alternativo | 5a. Pulsa «Guardar en la galería»: la imagen se guarda con `MediaStore`. |
| Excepciones | No hay app para compartir: se avisa. Falta memoria: se reintenta con la foto más reducida. |
| Requisitos | RM-05, RM-06, RM-07, RPM-11 |

### CU-13. Ver el vídeo de una ruta

| Campo | Contenido |
| --- | --- |
| Actor | Senderista |
| Precondición | La ruta del catálogo tiene `video_url`, o la ruta propia tiene un vídeo grabado |
| Flujo principal | 1. Abre la ficha y pulsa el vídeo. 2. ExoPlayer lo carga mostrando el indicador. 3. Se reproduce con los controles de Media3 y la licencia del vídeo debajo. 4. Al salir de la pantalla se libera el reproductor. |
| Alternativo | 1a. Sin conexión: el botón indica que el vídeo necesita Internet y no se intenta cargar. |
| Excepciones | Error de red a mitad: mensaje y botón de reintentar. |
| Requisitos | RM-12, RM-13, RM-15, RM-18 |

## 7. Depuración, documentación y aceptación (criterio h)

### 7.1. Depuración y rendimiento

| Herramienta | Para qué | Cómo se usa en Trazo |
| --- | --- | --- |
| Logcat con TAG `TrazoMedia` | Seguir estados del reproductor, tiempos de conversión y errores | Filtro `tag:TrazoMedia`; cada conversión registra tamaño antes y después y milisegundos |
| LeakCanary (solo `debugImplementation`) | Detectar fugas de `MediaPlayer`, `ExoPlayer`, `Bitmap` y fragments | Se abre la pantalla, se sale y se gira el móvil varias veces; no debe aparecer ninguna fuga |
| `StrictMode` (solo en debug) | Detectar disco o red en el hilo principal | `detectDiskReads()`, `detectDiskWrites()`, `detectNetwork()` con `penaltyLog()` |
| Android Studio Profiler | Memoria y CPU al procesar fotos y vídeo | Se mide el pico de memoria al cargar una foto de 12 Mpx con y sin `inSampleSize` |
| Pruebas unitarias | Partes que no necesitan dispositivo | `calcularMuestreo()`, elección de formato por versión, matrices de los filtros, formato del texto de la marca de agua |
| Pruebas instrumentadas | Flujo real en el emulador | Migración v1 → v2 sin perder rutas; foto de prueba convertida y registrada; nota de voz grabada y reproducida |

### 7.2. Documentación

- **README** del repositorio con una sección de multimedia: qué hace, qué APIs usa y por qué, permisos, formatos generados y cómo probarlo.
- **Javadoc** en las clases públicas del paquete `multimedia/`.
- **Vídeo de demostración** de 1 a 2 minutos: foto, recuerdo con filtro, nota de voz, vídeo de la ruta y animaciones.
- **Este documento** y la entrega final con capturas y resultados de las pruebas.

### 7.3. Trazabilidad

| Criterio | Requisitos | Pantallas o clases |
| --- | --- | --- |
| a) Entornos y librerías | Apartado 2 | — |
| b) Clases de captura, procesado y almacenamiento | RM-01, RM-02, RM-08, RM-12, RM-19 | `ProcesadorFotos`, `GrabadoraNotas`, `MultimediaDao` |
| c) Conversión de formatos | RM-03, RM-12 | `ProcesadorFotos`, `ConversorVideo` |
| d) Procesamiento de imagen | RM-05, RM-06, RM-07 | `Recuerdo`, pantalla Crear recuerdo |
| e) Eventos, tipos de media y excepciones | RM-14, RM-15, RM-18 | Todas las clases de `multimedia/` |
| f) Animaciones | RM-16, RM-17 | Grabar, Navegar, Brújula, navegación |
| g) Reproducción de contenidos multimedia | RM-09, RM-10, RM-11, RM-13 | `ReproductorNotas`, pantalla Vídeo, `Sonidos` |
| h) Depuración y documentación | Apartado 7 | README, vídeo, Logcat, LeakCanary |

### 7.4. Criterios de aceptación

El estado se completará en la entrega final del proyecto, cuando el módulo esté programado y probado.

| N.º | Prueba | Resultado esperado | Estado |
| --- | --- | --- | --- |
| A-01 | Foto de 12 Mpx desde la cámara | Se guarda con el lado mayor ≤ 1.600 px, en WebP (Android 11+) o JPEG, sin bloquear la interfaz | **Pendiente** |
| A-02 | Foto de la galería en HEIF o PNG | Se acepta y convierte; un archivo que no es imagen se rechaza con mensaje | **Pendiente** |
| A-03 | Recuerdo con cada filtro | Imagen 1.080 × 1.080 con texto legible y el filtro aplicado | **Pendiente** |
| A-04 | Compartir y guardar en la galería | Llega a otra app y aparece en Fotos | **Pendiente** |
| A-05 | Nota de voz con permiso concedido y denegado | Se graba en `.m4a`; si se deniega, la ruta sigue y se ofrece texto | **Pendiente** |
| A-06 | Reproducir, pausar y saltar en una nota | La barra y los tiempos coinciden; al salir se libera | **Pendiente** |
| A-07 | Llamada o auriculares desconectados durante una nota | La nota se pausa | **Pendiente** |
| A-08 | Vídeo 1080p grabado | Se guarda en 720p, H.264 y AAC, y pesa menos que el original | **Pendiente** |
| A-09 | Vídeo del catálogo con y sin conexión | Se reproduce con indicador; sin red se avisa sin cerrar | **Pendiente** |
| A-10 | Animaciones activadas y desactivadas en el sistema | Se animan o se muestran sin animar | **Pendiente** |
| A-11 | Abrir y cerrar pantallas multimedia y girar el móvil 10 veces | LeakCanary no detecta fugas | **Pendiente** |
| A-12 | Actualizar desde la versión 1 de la base de datos | Las rutas anteriores siguen y se crea la tabla `multimedia` | **Pendiente** |
| A-13 | Borrar una ruta y «Borrar mis datos» | Desaparecen sus filas y sus archivos | **Pendiente** |
