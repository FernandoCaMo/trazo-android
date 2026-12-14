# Requisitos de Trazo (lista de códigos)

Resumen de los documentos de requisitos de los temas 3 y 4. Prioridad: A = imprescindible, M = importante, B = deseable.
Usa estos códigos en «Requisitos cubiertos» de `docs/progreso.md`.

## Funcionales (RF)
| ID | Nombre | Prior. | Fase |
| --- | --- | --- | --- |
| RF-01 | Catálogo de rutas | A | 1 (ejemplo) → 3 |
| RF-02 | Búsqueda por nombre o municipio | A | 1 → 2 |
| RF-03 | Filtros (provincia, dificultad, distancia, circular) | A | 1 → 2 |
| RF-04 | Ficha de la ruta (mapa, datos, descripción) | A | 1 → 4 |
| RF-05 | Previsión del tiempo | A | 3 |
| RF-06 | Grabar ruta (iniciar, pausar, reanudar, finalizar) | A | 4 |
| RF-07 | Estadísticas en vivo | A | 4 |
| RF-08 | Seguir una ruta (aviso a más de 100 m) | M | 4 |
| RF-09 | Mis rutas (listar, renombrar, notas, borrar) | A | 2 |
| RF-10 | Exportar GPX | M | 2 |
| RF-11 | Importar GPX | M | 2 |
| RF-12 | Favoritos | M | 2 |
| RF-13 | Podómetro | A | 5 |
| RF-14 | Brújula «Volver al inicio» | M | 5 |
| RF-15 | Compartir por Bluetooth | A | 6 |
| RF-16 | Etiquetas NFC | M | 6 |
| RF-17 | Aviso de conexión | A | 3 |
| RF-18 | Mapas sin conexión (solo Wi-Fi) | M | 4 |
| RF-19 | Perfil local y borrar mis datos | M | 1 → 2 |
| RF-20 | SOS por Intent | A | 4 |
| RF-21 | Mapa nocturno (sensor de luz) | B | 5 |
| RF-22 | Desnivel con barómetro | B | 5 |

## Persistencia (RP) — fase 2
RP-01 Caché del catálogo · RP-02 Consulta sin conexión · RP-03 Guardar la grabación (lotes de 10 en transacción) ·
RP-04 No perder la grabación · RP-05 Favoritos locales · RP-06 CRUD con DAO · RP-07 La interfaz no accede a la BD ·
RP-08 Consultas con `?` · RP-09 BD fuera del hilo principal · RP-10 Versionado sin DROP TABLE ·
RP-11 Borrado en cascada · RP-12 Caché del tiempo 60 min · RP-13 Datos personales y «borrar mis datos» ·
RP-14 Cerrar Cursor y una sola instancia del helper

## Comunicaciones (RC) — fases 3 y 6
RC-01 Detectar la red · RC-02 Aviso al perder la red · RC-03 Distinguir Wi-Fi / móvil · RC-04 Liberar el callback ·
RC-05 Reintento al volver la red · RC-06 Catálogo remoto · RC-07 Previsión Open-Meteo · RC-08 Elevación ·
RC-09 Solo HTTPS · RC-10 Sin bloquear la interfaz (enqueue) · RC-11 Errores de red tipificados ·
RC-12 User-Agent y tiempos de espera (10 s / 15 s) · RC-13 Caché (tiempo 60 min, catálogo 24 h) ·
RC-14 Comprobar y activar Bluetooth · RC-15 Hacerse visible 120 s · RC-16 Descubrir y vincular ·
RC-17 Transferir el GPX por RFCOMM · RC-18 Estados de la conexión · RC-19 Errores y cierre de sockets ·
RC-20 Leer etiqueta NFC · RC-21 Escribir etiqueta NFC · RC-22 Estados de NFC

## Ubicación y sensores (RS) — fases 4 y 5
RS-01 Posición actual · RS-02 Mapa OSMDroid con atribución · RS-03 Servicio en primer plano ·
RS-04 Un punto cada 5 s / 5 m, descartar precisión > 30 m · RS-05 removeLocationUpdates al pausar ·
RS-06 Pedir activar la ubicación del sistema · RS-07 Podómetro · RS-08 Pasos con acelerómetro si no hay podómetro ·
RS-09 Brújula con filtro · RS-10 Aviso de calibración · RS-11 Sensor de luz · RS-12 Barómetro ·
RS-13 Ciclo de vida de los sensores · RS-14 Ahorro de batería · RS-15 Sensores opcionales (`required="false"`)

## Permisos (RPM) — fases 4 a 6
RPM-01 Declarar en el manifiesto · RPM-02 Pedir en contexto · RPM-03 Explicar antes de pedir ·
RPM-04 Alternativa si se deniega · RPM-05 Denegación permanente → Ajustes · RPM-06 Ubicación aproximada ·
RPM-07 Mínimo necesario · RPM-08 Revisar al volver a la app

## No funcionales (RNF) y legales (RL)
RNF-01 Explorar < 1 s desde SQLite · RNF-02 Listas fluidas · RNF-03 Batería en grabación · RNF-04 Máx. 3 toques ·
RNF-05 Uso en exterior (cifras ≥ 28 sp, botones ≥ 48 dp) · RNF-06 Accesibilidad · RNF-07 Compatibilidad
(API 26+, claro/oscuro, vertical/horizontal) · RNF-08 Usable sin red · RNF-09 Solo HTTPS y sin secretos ·
RNF-10 MVVM y pruebas · RNF-11 R8 en release
RL-01 Datos solo en el móvil · RL-02 Borrar mis datos · RL-03 Atribución OSM · RL-04 Atribución Open-Meteo ·
RL-05 Licencia de las rutas · RL-06 Aviso de responsabilidad (112) · RL-07 Política de privacidad
