# Fase 2 · Contenido de trazo.db en el emulador

Consultas hechas con `sqlite3` dentro del emulador (`adb shell run-as io.github.fernandocamo.trazo sqlite3 databases/trazo.db`), con los mismos datos que se ven en las capturas de la app. Las capturas del Database Inspector de Android Studio irán en esta misma carpeta como `inspector-rutas.png`, `inspector-puntos.png` e `inspector-favoritos.png`.

## rutas

```
id  nombre                         origen     fecha_inicio   duracion_ms  distancia_m  desnivel_pos_m  desnivel_neg_m  pasos  notas                                         
--  -----------------------------  ---------  -------------  -----------  -----------  --------------  --------------  -----  ----------------------------------------------
1   Vuelta al Torcal con la clase  IMPORTADA  1797067800000  2863000      3150.0       113.5           113.2           0      Con la clase de 4 B. Mucho barro en la bajada.
2   Cahorros con Lucía             IMPORTADA  1796464800000  6836000      7520.0       184.6           185.1           0                                                    
3   Integral del Chillar           IMPORTADA  1795248900000  12636000     13899.9      325.5           324.1           0                                                    
```

## puntos (primeros 3 de cada ruta y total)

```
id   ruta_id  orden  lat        lon        altitud  tiempo       
---  -------  -----  ---------  ---------  -------  -------------
1    1        0      36.953889  -4.544019  1200.0   1797067800000
2    1        1      36.954225  -4.543644  1207.2   1797067845000
3    1        2      36.954493  -4.543192  1212.8   1797067890000
65   2        0      37.13324   -3.536418  880.0    1796464800000
66   2        1      37.132798  -3.535707  887.7    1796464872000
67   2        2      37.132282  -3.535078  893.8    1796464945000
160  3        0      36.755386  -3.873805  120.0    1795248900000
161  3        1      36.756253  -3.873507  128.9    1795248990000
162  3        2      36.757094  -3.873109  136.3    1795249081000

ruta_id  puntos
-------  ------
1        64    
2        95    
3        140   
```

## favoritos

```
id_remoto          fecha_alta     nombre                         
-----------------  -------------  -------------------------------
cahorros-monachil  1797289763691  Los Cahorros de Monachil       
genoveses-monsul   1797289778275  Playa de los Genoveses a Mónsul
torcal-verde       1797289800840  Torcal de Antequera: ruta verde
rio-chillar        1797289837390  Río Chíllar                    
```

## Claves foráneas y esquema

```
id  seq  table  from     to  on_update  on_delete  match
--  ---  -----  -------  --  ---------  ---------  -----
0   0    rutas  ruta_id  id  NO ACTION  CASCADE    NONE 

user_version
------------
1           
```
