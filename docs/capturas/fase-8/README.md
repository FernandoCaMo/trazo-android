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

Capturas 21–24: ninguna ruta de `trazo-data` tiene todavía vídeo de presentación. Para hacerlas, se
puso un vídeo de prueba público (*Big Buck Bunny*, Blender Foundation, CC BY 3.0) solo en la base de
datos del emulador, y se quitó después. Cuando se elija el vídeo real, habrá que repetirlas.
