package io.github.fernandocamo.trazo.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import io.github.fernandocamo.trazo.data.local.Contrato.Catalogo;
import io.github.fernandocamo.trazo.data.local.Contrato.Favoritos;
import io.github.fernandocamo.trazo.data.local.Contrato.MeteoCache;
import io.github.fernandocamo.trazo.data.local.Contrato.Puntos;
import io.github.fernandocamo.trazo.data.local.Contrato.Rutas;

/**
 * Crea y versiona trazo.db. Una única instancia en toda la app (Singleton): SQLite serializa
 * los accesos de una misma conexión y así no hay bloqueos entre hilos.
 */
public final class TrazoDBHelper extends SQLiteOpenHelper {

    public static final String DB_NOMBRE = "trazo.db";
    public static final int DB_VERSION = 1;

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

    @Override
    public void onCreate(SQLiteDatabase db) {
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
     * Migraciones por versión, nunca DROP TABLE: se pierden las rutas del usuario.
     * Prevista para v2 (cuando Fernando la apruebe):
     * <pre>if (vieja &lt; 2) db.execSQL("ALTER TABLE rutas ADD COLUMN foto_uri TEXT");</pre>
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int vieja, int nueva) {
        // DB_VERSION = 1: todavía no hay migraciones.
    }
}
