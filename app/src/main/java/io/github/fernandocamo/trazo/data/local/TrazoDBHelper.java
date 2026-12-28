package io.github.fernandocamo.trazo.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import io.github.fernandocamo.trazo.data.local.Contrato.Catalogo;
import io.github.fernandocamo.trazo.data.local.Contrato.Favoritos;
import io.github.fernandocamo.trazo.data.local.Contrato.MeteoCache;
import io.github.fernandocamo.trazo.data.local.Contrato.Multimedia;
import io.github.fernandocamo.trazo.data.local.Contrato.Puntos;
import io.github.fernandocamo.trazo.data.local.Contrato.Rutas;

/**
 * Crea y versiona trazo.db. Una única instancia en toda la app (Singleton): SQLite serializa
 * los accesos de una misma conexión y así no hay bloqueos entre hilos.
 */
public final class TrazoDBHelper extends SQLiteOpenHelper {

    public static final String DB_NOMBRE = "trazo.db";
    /** v1: fases 2–7. v2 (fase 8): portada de las rutas, vídeo del catálogo y tabla multimedia. */
    public static final int DB_VERSION = 2;

    private static volatile TrazoDBHelper instancia;

    public static TrazoDBHelper getInstancia(Context context) {
        if (instancia == null) {
            synchronized (TrazoDBHelper.class) {
                if (instancia == null) {
                    instancia = new TrazoDBHelper(context.getApplicationContext(), DB_NOMBRE);
                }
            }
        }
        return instancia;
    }

    /** Para los tests: con {@code nombre == null} la BD vive solo en memoria. */
    @VisibleForTesting
    public TrazoDBHelper(Context context, @Nullable String nombre) {
        super(context, nombre, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // SQLite no comprueba las claves foráneas si no se activan en cada conexión.
        db.setForeignKeyConstraintsEnabled(true);
    }

    /**
     * Una instalación nueva pasa por el mismo camino que una actualización: esquema v1 y después
     * cada migración. Así la v2 recién creada y la v2 migrada son idénticas.
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        crearV1(db);
        migrarAV2(db);
    }

    /** Esquema de la versión 1 tal como se publicó (no se cambia: lo usa el test de migración). */
    @VisibleForTesting
    static void crearV1(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + Rutas.TABLA + " ("
                + Rutas.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Rutas.NOMBRE + " TEXT NOT NULL, "
                + Rutas.ORIGEN + " TEXT NOT NULL CHECK (" + Rutas.ORIGEN
                + " IN ('GRABADA','IMPORTADA','RECIBIDA','CATALOGO')), "
                + Rutas.ID_REMOTO + " TEXT, "
                + Rutas.FECHA_INICIO + " INTEGER NOT NULL, "
                + Rutas.DURACION_MS + " INTEGER NOT NULL DEFAULT 0, "
                + Rutas.DISTANCIA_M + " REAL NOT NULL DEFAULT 0, "
                + Rutas.DESNIVEL_POS_M + " REAL NOT NULL DEFAULT 0, "
                + Rutas.DESNIVEL_NEG_M + " REAL NOT NULL DEFAULT 0, "
                + Rutas.PASOS + " INTEGER NOT NULL DEFAULT 0, "
                + Rutas.DIFICULTAD + " TEXT, "
                + Rutas.NOTAS + " TEXT)");
        db.execSQL("CREATE TABLE " + Puntos.TABLA + " ("
                + Puntos.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Puntos.RUTA_ID + " INTEGER NOT NULL REFERENCES " + Rutas.TABLA + "(" + Rutas.ID + ") ON DELETE CASCADE, "
                + Puntos.ORDEN + " INTEGER NOT NULL, "
                + Puntos.LAT + " REAL NOT NULL, "
                + Puntos.LON + " REAL NOT NULL, "
                + Puntos.ALTITUD + " REAL, "
                + Puntos.PRECISION_M + " REAL, "
                + Puntos.TIEMPO + " INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_puntos_ruta ON " + Puntos.TABLA + "(" + Puntos.RUTA_ID + ", " + Puntos.ORDEN + ")");
        db.execSQL("CREATE TABLE " + Catalogo.TABLA + " ("
                + Catalogo.ID_REMOTO + " TEXT PRIMARY KEY, "
                + Catalogo.NOMBRE + " TEXT NOT NULL, "
                + Catalogo.PROVINCIA + " TEXT NOT NULL, "
                + Catalogo.MUNICIPIO + " TEXT, "
                + Catalogo.DIFICULTAD + " TEXT NOT NULL, "
                + Catalogo.DISTANCIA_KM + " REAL, "
                + Catalogo.DESNIVEL_M + " INTEGER, "
                + Catalogo.DURACION_MIN + " INTEGER, "
                + Catalogo.CIRCULAR + " INTEGER NOT NULL DEFAULT 0, "
                + Catalogo.LAT_INICIO + " REAL NOT NULL, "
                + Catalogo.LON_INICIO + " REAL NOT NULL, "
                + Catalogo.GPX_URL + " TEXT, "
                + Catalogo.DESCRIPCION + " TEXT, "
                + Catalogo.ACTUALIZADO + " INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_catalogo_provincia ON " + Catalogo.TABLA + "(" + Catalogo.PROVINCIA + ")");
        db.execSQL("CREATE TABLE " + Favoritos.TABLA + " ("
                + Favoritos.ID_REMOTO + " TEXT PRIMARY KEY REFERENCES " + Catalogo.TABLA + "(" + Catalogo.ID_REMOTO + "), "
                + Favoritos.FECHA_ALTA + " INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE " + MeteoCache.TABLA + " ("
                + MeteoCache.CLAVE + " TEXT PRIMARY KEY, "
                + MeteoCache.JSON + " TEXT NOT NULL, "
                + MeteoCache.DESCARGADO + " INTEGER NOT NULL)");
    }

    /**
     * Migraciones por versión, nunca DROP TABLE: se perderían las rutas del usuario (A-12).
     * SQLiteOpenHelper ya ejecuta onUpgrade dentro de una transacción.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int vieja, int nueva) {
        if (vieja < 2) migrarAV2(db);
    }

    /** v1 → v2 (docs/diseno-ud5.md, apartado 3.2). */
    @VisibleForTesting
    static void migrarAV2(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE " + Rutas.TABLA + " ADD COLUMN " + Rutas.FOTO_URI + " TEXT");
        db.execSQL("ALTER TABLE " + Catalogo.TABLA + " ADD COLUMN " + Catalogo.VIDEO_URL + " TEXT");
        db.execSQL("ALTER TABLE " + Catalogo.TABLA + " ADD COLUMN " + Catalogo.VIDEO_LICENCIA + " TEXT");
        db.execSQL("CREATE TABLE " + Multimedia.TABLA + " ("
                + Multimedia.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Multimedia.RUTA_ID + " INTEGER NOT NULL REFERENCES " + Rutas.TABLA + "(" + Rutas.ID + ") ON DELETE CASCADE, "
                + Multimedia.TIPO + " TEXT NOT NULL CHECK (" + Multimedia.TIPO + " IN ('FOTO','AUDIO','VIDEO')), "
                + Multimedia.URI + " TEXT NOT NULL, "
                + Multimedia.MIME + " TEXT NOT NULL, "
                + Multimedia.LAT + " REAL, "
                + Multimedia.LON + " REAL, "
                + Multimedia.DURACION_MS + " INTEGER, "
                + Multimedia.BYTES + " INTEGER, "
                + Multimedia.ANCHO + " INTEGER, "
                + Multimedia.ALTO + " INTEGER, "
                + Multimedia.FECHA + " INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_multimedia_ruta ON " + Multimedia.TABLA + "(" + Multimedia.RUTA_ID + ")");
    }
}
