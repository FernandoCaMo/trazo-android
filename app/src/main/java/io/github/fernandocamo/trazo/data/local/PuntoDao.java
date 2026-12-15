package io.github.fernandocamo.trazo.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import io.github.fernandocamo.trazo.data.local.Contrato.Puntos;
import io.github.fernandocamo.trazo.data.local.Contrato.Rutas;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Punto;

/** Track de las rutas (tabla {@code puntos}). */
public final class PuntoDao {

    /** RP-03: durante la grabación los puntos se guardan de 10 en 10, cada lote en una transacción. */
    public static final int TAMANO_LOTE = 10;

    private final TrazoDBHelper helper;

    public PuntoDao(TrazoDBHelper helper) {
        this.helper = helper;
    }

    /**
     * Inserta un lote en una transacción (si ya hay una abierta, se anida en ella).
     *
     * @param ordenInicial valor de {@code orden} del primer punto del lote
     */
    public void insertarLote(long rutaId, int ordenInicial, List<Punto> lote) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            int orden = ordenInicial;
            for (Punto p : lote) {
                ContentValues v = new ContentValues();
                v.put(Puntos.RUTA_ID, rutaId);
                v.put(Puntos.ORDEN, orden++);
                v.put(Puntos.LAT, p.getLat());
                v.put(Puntos.LON, p.getLon());
                v.put(Puntos.ALTITUD, p.getAltitud());
                v.put(Puntos.PRECISION_M, p.getPrecisionM());
                v.put(Puntos.TIEMPO, p.getTiempo());
                db.insertOrThrow(Puntos.TABLA, null, v);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Puntos de una ruta en orden (usa el índice idx_puntos_ruta). */
    public List<Punto> listarPorRuta(long rutaId) {
        List<Punto> puntos = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(Puntos.TABLA,
                new String[]{Puntos.LAT, Puntos.LON, Puntos.ALTITUD, Puntos.PRECISION_M, Puntos.TIEMPO},
                Puntos.RUTA_ID + " = ?", new String[]{String.valueOf(rutaId)}, null, null, Puntos.ORDEN)) {
            while (c.moveToNext()) {
                puntos.add(new Punto(c.getDouble(0), c.getDouble(1),
                        c.isNull(2) ? null : c.getDouble(2),
                        c.isNull(3) ? null : c.getDouble(3),
                        c.getLong(4)));
            }
        }
        return puntos;
    }

    /**
     * Pone la altitud a un tramo consecutivo de puntos (por {@code orden}), en una transacción.
     * Se usa para completar con Open-Meteo las rutas importadas sin altitud (RC-08).
     */
    public void actualizarAltitudes(long rutaId, int ordenInicial, List<Double> altitudes) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            String id = String.valueOf(rutaId);
            for (int i = 0; i < altitudes.size(); i++) {
                ContentValues v = new ContentValues();
                v.put(Puntos.ALTITUD, altitudes.get(i));
                db.update(Puntos.TABLA, v, Puntos.RUTA_ID + " = ? AND " + Puntos.ORDEN + " = ?",
                        new String[]{id, String.valueOf(ordenInicial + i)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Rutas importadas en las que ningún punto tiene altitud (el GPX no traía {@code <ele>}).
     * {@code COUNT(altitud)} solo cuenta los valores no nulos.
     */
    public List<Long> rutasImportadasSinAltitud() {
        List<Long> ids = new ArrayList<>();
        String sql = "SELECT p." + Puntos.RUTA_ID + " FROM " + Puntos.TABLA + " p"
                + " JOIN " + Rutas.TABLA + " r ON r." + Rutas.ID + " = p." + Puntos.RUTA_ID
                + " WHERE r." + Rutas.ORIGEN + " = ?"
                + " GROUP BY p." + Puntos.RUTA_ID
                + " HAVING COUNT(p." + Puntos.ALTITUD + ") = 0";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{Origen.IMPORTADA.name()})) {
            while (c.moveToNext()) ids.add(c.getLong(0));
        }
        return ids;
    }

    public long contar(long rutaId) {
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), Puntos.TABLA,
                Puntos.RUTA_ID + " = ?", new String[]{String.valueOf(rutaId)});
    }
}
