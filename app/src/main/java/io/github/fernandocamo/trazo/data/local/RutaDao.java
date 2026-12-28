package io.github.fernandocamo.trazo.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import io.github.fernandocamo.trazo.data.local.Contrato.Rutas;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;

/** CRUD de la tabla {@code rutas} (RP-06). Siempre con parámetros {@code ?} (RP-08). */
public final class RutaDao {

    private static final String POR_ID = Rutas.ID + " = ?";

    private final TrazoDBHelper helper;
    private final PuntoDao puntoDao;

    public RutaDao(TrazoDBHelper helper) {
        this.helper = helper;
        this.puntoDao = new PuntoDao(helper);
    }

    /** Guarda la ruta y su track de forma atómica: o se guarda todo o nada. Devuelve el id nuevo. */
    public long insertarConPuntos(Ruta ruta, List<Punto> puntos) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long id = db.insertOrThrow(Rutas.TABLA, null, valores(ruta));
            for (int inicio = 0; inicio < puntos.size(); inicio += PuntoDao.TAMANO_LOTE) {
                int fin = Math.min(inicio + PuntoDao.TAMANO_LOTE, puntos.size());
                puntoDao.insertarLote(id, inicio, puntos.subList(inicio, fin));
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public long insertar(Ruta ruta) {
        return helper.getWritableDatabase().insertOrThrow(Rutas.TABLA, null, valores(ruta));
    }

    /** Las más recientes primero. */
    public List<Ruta> listar() {
        List<Ruta> rutas = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(Rutas.TABLA, null, null, null, null, null,
                Rutas.FECHA_INICIO + " DESC, " + Rutas.ID + " DESC")) {
            while (c.moveToNext()) rutas.add(leer(c));
        }
        return rutas;
    }

    @Nullable
    public Ruta obtener(long id) {
        try (Cursor c = helper.getReadableDatabase().query(Rutas.TABLA, null, POR_ID,
                new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? leer(c) : null;
        }
    }

    /** @return {@code true} si existía la ruta */
    public boolean renombrar(long id, String nombre) {
        ContentValues v = new ContentValues();
        v.put(Rutas.NOMBRE, nombre);
        return helper.getWritableDatabase().update(Rutas.TABLA, v, POR_ID, new String[]{String.valueOf(id)}) == 1;
    }

    /**
     * Totales de una grabación. Se actualizan con cada lote de puntos, así que si el sistema cierra
     * la app a mitad de ruta lo guardado es coherente con sus puntos (RP-04).
     */
    public boolean actualizarTotales(long id, long duracionMs, double distanciaM, double desnivelPosM,
                                     double desnivelNegM, int pasos) {
        ContentValues v = new ContentValues();
        v.put(Rutas.DURACION_MS, duracionMs);
        v.put(Rutas.DISTANCIA_M, distanciaM);
        v.put(Rutas.DESNIVEL_POS_M, desnivelPosM);
        v.put(Rutas.DESNIVEL_NEG_M, desnivelNegM);
        v.put(Rutas.PASOS, pasos);
        return helper.getWritableDatabase().update(Rutas.TABLA, v, POR_ID, new String[]{String.valueOf(id)}) == 1;
    }

    /** Desnivel recalculado tras completar las altitudes de una ruta importada (RC-08). */
    public boolean actualizarDesnivel(long id, double desnivelPosM, double desnivelNegM) {
        ContentValues v = new ContentValues();
        v.put(Rutas.DESNIVEL_POS_M, desnivelPosM);
        v.put(Rutas.DESNIVEL_NEG_M, desnivelNegM);
        return helper.getWritableDatabase().update(Rutas.TABLA, v, POR_ID, new String[]{String.valueOf(id)}) == 1;
    }

    /** Notas vacías se guardan como NULL. */
    public boolean actualizarNotas(long id, @Nullable String notas) {
        ContentValues v = new ContentValues();
        if (notas == null || notas.trim().isEmpty()) v.putNull(Rutas.NOTAS);
        else v.put(Rutas.NOTAS, notas.trim());
        return helper.getWritableDatabase().update(Rutas.TABLA, v, POR_ID, new String[]{String.valueOf(id)}) == 1;
    }

    /** RM-04: foto de portada ({@code null} para quitarla). */
    public boolean actualizarFoto(long id, @Nullable String fotoUri) {
        ContentValues v = new ContentValues();
        if (fotoUri == null) v.putNull(Rutas.FOTO_URI);
        else v.put(Rutas.FOTO_URI, fotoUri);
        return helper.getWritableDatabase().update(Rutas.TABLA, v, POR_ID, new String[]{String.valueOf(id)}) == 1;
    }

    /** Borra la ruta; sus puntos se borran solos (ON DELETE CASCADE, RP-11). */
    public boolean borrar(long id) {
        return helper.getWritableDatabase().delete(Rutas.TABLA, POR_ID, new String[]{String.valueOf(id)}) == 1;
    }

    public int borrarTodas() {
        return helper.getWritableDatabase().delete(Rutas.TABLA, null, null);
    }

    private static ContentValues valores(Ruta r) {
        ContentValues v = new ContentValues();
        v.put(Rutas.NOMBRE, r.getNombre());
        v.put(Rutas.ORIGEN, r.getOrigen().name());
        v.put(Rutas.ID_REMOTO, r.getIdRemoto());
        v.put(Rutas.FECHA_INICIO, r.getFechaInicio());
        v.put(Rutas.DURACION_MS, r.getDuracionMs());
        v.put(Rutas.DISTANCIA_M, r.getDistanciaM());
        v.put(Rutas.DESNIVEL_POS_M, r.getDesnivelPosM());
        v.put(Rutas.DESNIVEL_NEG_M, r.getDesnivelNegM());
        v.put(Rutas.PASOS, r.getPasos());
        v.put(Rutas.NOTAS, r.getNotas());
        v.put(Rutas.FOTO_URI, r.getFotoUri());
        return v;
    }

    private static Ruta leer(Cursor c) {
        int notas = c.getColumnIndexOrThrow(Rutas.NOTAS);
        int idRemoto = c.getColumnIndexOrThrow(Rutas.ID_REMOTO);
        int foto = c.getColumnIndexOrThrow(Rutas.FOTO_URI);
        return new Ruta(
                c.getLong(c.getColumnIndexOrThrow(Rutas.ID)),
                c.getString(c.getColumnIndexOrThrow(Rutas.NOMBRE)),
                Origen.valueOf(c.getString(c.getColumnIndexOrThrow(Rutas.ORIGEN))),
                c.isNull(idRemoto) ? null : c.getString(idRemoto),
                c.getLong(c.getColumnIndexOrThrow(Rutas.FECHA_INICIO)),
                c.getLong(c.getColumnIndexOrThrow(Rutas.DURACION_MS)),
                c.getDouble(c.getColumnIndexOrThrow(Rutas.DISTANCIA_M)),
                c.getDouble(c.getColumnIndexOrThrow(Rutas.DESNIVEL_POS_M)),
                c.getDouble(c.getColumnIndexOrThrow(Rutas.DESNIVEL_NEG_M)),
                c.getInt(c.getColumnIndexOrThrow(Rutas.PASOS)),
                c.isNull(notas) ? null : c.getString(notas),
                c.isNull(foto) ? null : c.getString(foto));
    }
}
