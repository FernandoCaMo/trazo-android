# Capturas de la fase 8 · Multimedia (UD5)

Hechas el 28/12/2026 en el emulador Pixel 5 (Android 17 de prueba) con la versión debug de la rama
`fase-8-multimedia`. La posición es simulada (GPS del emulador) y las fotos y el vídeo salen de la
cámara virtual del emulador. La columna «Prueba» remite a los criterios de aceptación A-xx de
`docs/diseno-ud5.md` (apartado 7.4).

| Captura | Qué se ve | Prueba |
| --- | --- | --- |
| `01-grabar-botones-foto-y-nota.png` | Grabando una ruta: botones «Foto» y «Nota de voz» | A-01, A-05 |
| `02-permiso-microfono.png` | Primera vez: el sistema pide el micrófono justo al pulsar «Nota de voz» | A-05 |
| `03-microfono-denegado-nota-de-texto.png` | Micrófono denegado: se ofrece una nota de texto y la ruta sigue grabando | A-05 |
| `04-nota-de-texto-guardada.png` | La nota de texto queda en las notas de la ruta | A-05 |
| `05-microfono-explicacion.png` | Segunda vez: explicación antes de volver a pedir el permiso | A-05 |
| `06-grabando-nota-de-voz.png` | Nota de voz grabando: micrófono animado, tiempo y límite de 2 min | A-05, A-10 |
| `07-foto-durante-la-grabacion.png` | Foto hecha durante la grabación, con la posición actual | A-01 |
| `08-menu-fotos-notas-y-videos.png` | Menú de una ruta de Mis rutas con «Fotos, notas y vídeos» | A-01 |
| `09-fotos-notas-y-videos.png` | Pantalla de la ruta: mapa con dónde se hizo cada cosa y las fotos | A-01 |
| `10-convirtiendo-video.png` | Vídeo recién grabado convirtiéndose con Media3 Transformer | A-08 |
| `11-notas-y-videos-de-la-ruta.png` | Nota de voz y vídeo convertido (H.264, 720 × 1280, 750 kB) | A-06, A-08 |
| `12-escuchando-nota-de-voz.png` | Reproducción de la nota con barra y tiempos | A-06 |
| `13-video-reproduciendo.png` | Vídeo local en ExoPlayer | A-08 |
| `14-video-terminado.png` | Fin del vídeo con «Ver otra vez» | A-08 |
| `15-recuerdo-original.png` | Recuerdo: foto cuadrada con la banda de datos de la ruta | A-03 |
| `16-recuerdo-blanco-y-negro.png` | Filtro blanco y negro (`ColorMatrix`) | A-03 |
| `17-recuerdo-calido.png` | Filtro cálido | A-03 |
| `18-recuerdo-guardado.png` | Recuerdo guardado en la galería (carpeta Trazo) | A-04 |
| `19-opciones-de-la-foto.png` | Opciones de una foto: crear recuerdo, usar como portada, borrar | A-01 |
| `20-mis-rutas-con-portada.png` | La foto de portada en la tarjeta de Mis rutas | A-01 |
| `21-ficha-boton-video.png` | Ficha de una ruta del catálogo con vídeo de presentación | A-09 |
| `22-video-streaming-cargando.png` | Streaming: indicador de carga | A-09 |
| `23-video-streaming-con-licencia.png` | Streaming reproduciendo, con la licencia debajo | A-09 |
| `24-ficha-video-sin-conexion.png` | Modo avión con la ficha abierta: botón desactivado y explicación | A-09 |
| `25-leakcanary-sin-fugas.png` | LeakCanary tras girar la pantalla y entrar y salir: 0 fugas | A-11 |

Capturas 21–24: vídeo de presentación de **Río Chíllar** en `trazo-data` («Riachuelo en las montañas
de Tejeda», Santamarcanda, CC BY-SA 4.0, Wikimedia Commons), por streaming desde Commons.

## Resultado de las pruebas de aceptación (28/12/2026)

✔ = comprobado en el emulador. «Móvil real» = la parte que falta y la prueba de
`docs/pruebas-movil-real.md` que la cubre.

| Prueba | Emulador | Móvil real |
| --- | --- | --- |
| A-01 Foto con la cámara | ✔ 1440 × 1920 JPEG → 1200 × 1600 WebP (63 KB → 6 KB, 290 ms, en segundo plano). Capturas 07, 09 | Pendiente: foto de 12 Mpx de una cámara real (prueba 19) |
| A-02 Foto de la galería (HEIF o PNG) | ✔ solo en prueba instrumentada: PNG aceptado y un archivo que no es imagen rechazado con mensaje | Pendiente: HEIF real desde la galería (prueba 19) |
| A-03 Recuerdo con cada filtro | ✔ 1080 × 1080 con los tres filtros y el texto legible. Capturas 15–17 | Pendiente (prueba 20) |
| A-04 Compartir y guardar en la galería | ✔ guardar: aparece en Pictures/Trazo. Captura 18 | Pendiente: compartir con otra app (prueba 20) |
| A-05 Nota de voz con permiso concedido y denegado | ✔ denegado: nota de texto y la ruta sigue; concedido: `.m4a` con posición. Capturas 02–06 | Pendiente (prueba 21) |
| A-06 Reproducir, pausar y saltar en una nota | ✔ barra y tiempos; al salir se libera (LeakCanary sin fugas). Captura 12 | Pendiente (prueba 21) |
| A-07 Llamada o auriculares durante una nota | — (el emulador no tiene llamadas ni auriculares de verdad) | Pendiente (prueba 21) |
| A-08 Vídeo 1080p grabado | ✔ conversión a H.264/AAC y reproducción. Capturas 10, 11, 13, 14. La cámara del emulador ya graba en 720p, así que no se ve la reducción | Pendiente: vídeo 1080p que baje a 720p (prueba 22) |
| A-09 Vídeo del catálogo con y sin conexión | ✔ streaming de Commons con indicador y licencia; modo avión con la ficha abierta: botón desactivado y explicación. Capturas 21–24 | Pendiente (prueba 23) |
| A-10 Animaciones activadas y desactivadas | ✔ el latido de «Grabando» con animaciones y sin ellas | Pendiente: giro de la flecha y aviso de desvío, que necesitan caminar (prueba 24) |
| A-11 Pantallas multimedia y 10 giros | ✔ LeakCanary: 0 fugas. Captura 25 | Pendiente (prueba 24) |
| A-12 Actualizar desde la base de datos v1 | ✔ instalando encima de la versión de `main` con una ruta guardada: la ruta sigue y se crea la tabla; también en prueba instrumentada | Pendiente (prueba 18) |
| A-13 Borrar una ruta y «Borrar mis datos» | ✔ borrar una ruta quita su fila y su `.m4a` | Pendiente: «Borrar mis datos» con fotos, notas y vídeos (prueba 24) |
