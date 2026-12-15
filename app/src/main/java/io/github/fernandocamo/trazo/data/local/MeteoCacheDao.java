package io.github.fernandocamo.trazo.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;

import java.util.Locale;

import io.github.fernandocamo.trazo.data.local.Contrato.MeteoCache;

/** Caché de la previsión (RP-12). La fase 3 la usa desde MeteoRepositorio. */
public final class MeteoCacheDao {

    /** Una previsión se considera válida durante 60 minutos. */
    public static final long VALIDEZ_MS = 60L * 60 * 1000;

    private final TrazoDBHelper helper;

    public MeteoCacheDao(TrazoDBHelper helper) {
        this.helper = helper;
    }

    /** Clave «lat,lon» redondeada a 2 decimales (≈ 1 km): rutas cercanas comparten previsión. */
    public static String clave(double lat, double lon) {
        return String.format(Locale.ROOT, "%.2f,%.2f", lat, lon);
    }

    public void guardar(String clave, String json, long descargado) {
        ContentValues v = new ContentValues();
        v.put(MeteoCache.CLAVE, clave);
        v.put(MeteoCache.JSON, json);
        v.put(MeteoCache.DESCARGADO, descargado);
        // La clave es la PRIMARY KEY y nadie la referencia: REPLACE sustituye la previsión antigua.
        helper.getWritableDatabase().insertWithOnConflict(MeteoCache.TABLA, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** El JSON guardado si se descargó hace menos de 60 minutos; si no, {@code null}. */
    @Nullable
    public String obtenerVigente(String clave, long ahora) {
        try (Cursor c = helper.getReadableDatabase().query(MeteoCache.TABLA, new String[]{MeteoCache.JSON},
                MeteoCache.CLAVE + " = ? AND " + MeteoCache.DESCARGADO + " > ?",
                new String[]{clave, String.valueOf(ahora - VALIDEZ_MS)}, null, null, null)) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    /** Una previsión guardada y cuándo se descargó. */
    public static final class Entrada {
        public final String json;
        public final long descargado;

        Entrada(String json, long descargado) {
            this.json = json;
            this.descargado = descargado;
        }
    }

    /**
     * La última previsión guardada para esa clave, tenga la edad que tenga: sin red se muestra
     * indicando la hora a la que se descargó.
     */
    @Nullable
    public Entrada obtenerUltima(String clave) {
        try (Cursor c = helper.getReadableDatabase().query(MeteoCache.TABLA,
                new String[]{MeteoCache.JSON, MeteoCache.DESCARGADO},
                MeteoCache.CLAVE + " = ?", new String[]{clave}, null, null, null)) {
            return c.moveToFirst() ? new Entrada(c.getString(0), c.getLong(1)) : null;
        }
    }

    public int borrarTodas() {
        return helper.getWritableDatabase().delete(MeteoCache.TABLA, null, null);
    }

    public int borrarCaducadas(long ahora) {
        return helper.getWritableDatabase().delete(MeteoCache.TABLA, MeteoCache.DESCARGADO + " <= ?",
                new String[]{String.valueOf(ahora - VALIDEZ_MS)});
    }
}
