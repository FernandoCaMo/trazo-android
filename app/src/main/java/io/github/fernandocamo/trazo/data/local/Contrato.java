package io.github.fernandocamo.trazo.data.local;

/** Nombres de tablas y columnas de trazo.db. Ninguna otra clase escribe estos nombres a mano. */
public final class Contrato {

    private Contrato() { }

    public static final class Rutas {
        public static final String TABLA = "rutas";
        public static final String ID = "id";
        public static final String NOMBRE = "nombre";
        public static final String ORIGEN = "origen";
        public static final String ID_REMOTO = "id_remoto";
        public static final String FECHA_INICIO = "fecha_inicio";
        public static final String DURACION_MS = "duracion_ms";
        public static final String DISTANCIA_M = "distancia_m";
        public static final String DESNIVEL_POS_M = "desnivel_pos_m";
        public static final String DESNIVEL_NEG_M = "desnivel_neg_m";
        public static final String PASOS = "pasos";
        public static final String DIFICULTAD = "dificultad";
        public static final String NOTAS = "notas";
        /** v2 (fase 8, RM-04): foto de portada, URI de un archivo de {@code multimedia}. */
        public static final String FOTO_URI = "foto_uri";

        private Rutas() { }
    }

    public static final class Puntos {
        public static final String TABLA = "puntos";
        public static final String ID = "id";
        public static final String RUTA_ID = "ruta_id";
        public static final String ORDEN = "orden";
        public static final String LAT = "lat";
        public static final String LON = "lon";
        public static final String ALTITUD = "altitud";
        public static final String PRECISION_M = "precision_m";
        public static final String TIEMPO = "tiempo";

        private Puntos() { }
    }

    public static final class Catalogo {
        public static final String TABLA = "catalogo";
        public static final String ID_REMOTO = "id_remoto";
        public static final String NOMBRE = "nombre";
        public static final String PROVINCIA = "provincia";
        public static final String MUNICIPIO = "municipio";
        public static final String DIFICULTAD = "dificultad";
        public static final String DISTANCIA_KM = "distancia_km";
        public static final String DESNIVEL_M = "desnivel_m";
        public static final String DURACION_MIN = "duracion_min";
        public static final String CIRCULAR = "circular";
        public static final String LAT_INICIO = "lat_inicio";
        public static final String LON_INICIO = "lon_inicio";
        public static final String GPX_URL = "gpx_url";
        public static final String DESCRIPCION = "descripcion";
        public static final String ACTUALIZADO = "actualizado";
        /** v2 (fase 8, RM-13): vídeo de presentación por HTTPS y su licencia. */
        public static final String VIDEO_URL = "video_url";
        public static final String VIDEO_LICENCIA = "video_licencia";

        private Catalogo() { }
    }

    public static final class Favoritos {
        public static final String TABLA = "favoritos";
        public static final String ID_REMOTO = "id_remoto";
        public static final String FECHA_ALTA = "fecha_alta";

        private Favoritos() { }
    }

    public static final class MeteoCache {
        public static final String TABLA = "meteo_cache";
        public static final String CLAVE = "clave";
        public static final String JSON = "json";
        public static final String DESCARGADO = "descargado";

        private MeteoCache() { }
    }

    /** v2 (fase 8): fotos, notas de voz y vídeos de las rutas propias. */
    public static final class Multimedia {
        public static final String TABLA = "multimedia";
        public static final String ID = "id";
        public static final String RUTA_ID = "ruta_id";
        public static final String TIPO = "tipo";
        public static final String URI = "uri";
        public static final String MIME = "mime";
        public static final String LAT = "lat";
        public static final String LON = "lon";
        public static final String DURACION_MS = "duracion_ms";
        public static final String BYTES = "bytes";
        public static final String ANCHO = "ancho";
        public static final String ALTO = "alto";
        public static final String FECHA = "fecha";

        private Multimedia() { }
    }
}
