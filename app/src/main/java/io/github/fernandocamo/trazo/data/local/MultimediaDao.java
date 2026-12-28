package io.github.fernandocamo.trazo.data.local;

import static io.github.fernandocamo.trazo.data.local.Contrato.Multimedia.*;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import io.github.fernandocamo.trazo.data.local.Contrato.Rutas;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.TipoMedio;

/**
 * Registro de las fotos, notas de voz y vídeos de cada ruta (criterio b, docs/diseno-ud5.md 3.2).
 * Aquí solo están las filas; los archivos los borra el repositorio (RM-19). Siempre con {@code ?}.
 */
public final class MultimediaDao {

    private static final String POR_ID = ID + " = ?";
    private static final String POR_RUTA = RUTA_ID + " = ?";

    private final TrazoDBHelper helper;

    public MultimediaDao(TrazoDBHelper helper) {
        this.helper = helper;
    }

    /** @return el id nuevo */
    public long insertar(Multimedia m) {
        ContentValues v = new ContentValues();
        v.put(RUTA_ID, m.getRutaId());
        v.put(TIPO, m.getTipo().name());
        v.put(URI, m.getUri());
        v.put(MIME, m.getMime());
        v.put(LAT, m.getLat());
        v.put(LON, m.getLon());
        v.put(DURACION_MS, m.getDuracionMs());
        v.put(BYTES, m.getBytes());
        v.put(ANCHO, m.getAncho());
        v.put(ALTO, m.getAlto());
        v.put(FECHA, m.getFecha());
        return helper.getWritableDatabase().insertOrThrow(TABLA, null, v);
    }

    /** Los contenidos de una ruta, en el orden en que se hicieron. */
    public List<Multimedia> listarPorRuta(long rutaId) {
        List<Multimedia> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(TABLA, null, POR_RUTA,
                new String[]{String.valueOf(rutaId)}, null, null, FECHA + ", " + ID)) {
            while (c.moveToNext()) lista.add(leer(c));
        }
        return lista;
    }

    @Nullable
    public Multimedia obtener(long id) {
        try (Cursor c = helper.getReadableDatabase().query(TABLA, null, POR_ID,
                new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? leer(c) : null;
        }
    }

    /** URIs de los archivos de una ruta, para borrarlos con ella (RM-19). */
    public List<String> urisDeRuta(long rutaId) {
        List<String> uris = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(TABLA, new String[]{URI},
                POR_RUTA, new String[]{String.valueOf(rutaId)}, null, null, null)) {
            while (c.moveToNext()) uris.add(c.getString(0));
        }
        return uris;
    }

    public int contar(long rutaId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + TABLA
                + " WHERE " + POR_RUTA, new String[]{String.valueOf(rutaId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /**
     * Borra un contenido. Si era la portada de su ruta, la ruta se queda sin portada. En una
     * transacción para que no quede una portada que apunta a un archivo borrado.
     */
    public boolean borrar(Multimedia m) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues sinPortada = new ContentValues();
            sinPortada.putNull(Rutas.FOTO_URI);
            db.update(Rutas.TABLA, sinPortada, Rutas.ID + " = ? AND " + Rutas.FOTO_URI + " = ?",
                    new String[]{String.valueOf(m.getRutaId()), m.getUri()});
            boolean borrado = db.delete(TABLA, POR_ID, new String[]{String.valueOf(m.getId())}) == 1;
            db.setTransactionSuccessful();
            return borrado;
        } finally {
            db.endTransaction();
        }
    }

    private static Multimedia leer(Cursor c) {
        return new Multimedia(
                c.getLong(c.getColumnIndexOrThrow(ID)),
                c.getLong(c.getColumnIndexOrThrow(RUTA_ID)),
                TipoMedio.valueOf(c.getString(c.getColumnIndexOrThrow(TIPO))),
                c.getString(c.getColumnIndexOrThrow(URI)),
                c.getString(c.getColumnIndexOrThrow(MIME)),
                doble(c, LAT), doble(c, LON),
                largo(c, DURACION_MS), largo(c, BYTES),
                entero(c, ANCHO), entero(c, ALTO),
                c.getLong(c.getColumnIndexOrThrow(FECHA)));
    }

    @Nullable
    private static Double doble(Cursor c, String columna) {
        int i = c.getColumnIndexOrThrow(columna);
        return c.isNull(i) ? null : c.getDouble(i);
    }

    @Nullable
    private static Long largo(Cursor c, String columna) {
        int i = c.getColumnIndexOrThrow(columna);
        return c.isNull(i) ? null : c.getLong(i);
    }

    @Nullable
    private static Integer entero(Cursor c, String columna) {
        int i = c.getColumnIndexOrThrow(columna);
        return c.isNull(i) ? null : c.getInt(i);
    }
}
