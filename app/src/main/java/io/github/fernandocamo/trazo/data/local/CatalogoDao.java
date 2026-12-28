package io.github.fernandocamo.trazo.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import java.util.ArrayList;
import java.util.List;

import io.github.fernandocamo.trazo.data.local.Contrato.Catalogo;
import io.github.fernandocamo.trazo.data.local.Contrato.Favoritos;
import io.github.fernandocamo.trazo.domain.Dificultad;
import io.github.fernandocamo.trazo.domain.FiltroCatalogo;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/** Copia local del catálogo (RP-01, RP-02): se consulta sin red. */
public final class CatalogoDao {

    /** Columna calculada: 1 si la ruta está en favoritos. */
    private static final String ES_FAVORITA = "es_favorita";
    private static final String SELECT = "SELECT c.*, (f." + Favoritos.ID_REMOTO + " IS NOT NULL) AS " + ES_FAVORITA
            + " FROM " + Catalogo.TABLA + " c LEFT JOIN " + Favoritos.TABLA + " f"
            + " ON f." + Favoritos.ID_REMOTO + " = c." + Catalogo.ID_REMOTO;

    private final TrazoDBHelper helper;

    public CatalogoDao(TrazoDBHelper helper) {
        this.helper = helper;
    }

    public long contar() {
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), Catalogo.TABLA);
    }

    /**
     * Inserta o actualiza cada ruta en una transacción. No se usa REPLACE: borraría la fila y
     * rompería la clave foránea de los favoritos que apuntan a ella.
     */
    public void guardarTodas(List<RutaCatalogo> rutas, long actualizado) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (RutaCatalogo r : rutas) {
                ContentValues v = valores(r, actualizado);
                int filas = db.update(Catalogo.TABLA, v, Catalogo.ID_REMOTO + " = ?", new String[]{r.getIdRemoto()});
                if (filas == 0) db.insertOrThrow(Catalogo.TABLA, null, v);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Deja el catálogo igual que la descarga (fase 3): inserta o actualiza cada ruta y borra las
     * que ya no se publican, salvo las favoritas (su clave foránea las protege y el usuario no
     * las pierde). Todo en una transacción.
     */
    public void sincronizar(List<RutaCatalogo> rutas, long ahora) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            guardarTodas(rutas, ahora);
            db.delete(Catalogo.TABLA, Catalogo.ACTUALIZADO + " < ? AND " + Catalogo.ID_REMOTO
                            + " NOT IN (SELECT " + Favoritos.ID_REMOTO + " FROM " + Favoritos.TABLA + ")",
                    new String[]{String.valueOf(ahora)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Fecha de la última descarga (ms), o 0 si el catálogo está vacío. */
    public long ultimaActualizacion() {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT MAX(" + Catalogo.ACTUALIZADO + ") FROM " + Catalogo.TABLA, null)) {
            return c.moveToFirst() && !c.isNull(0) ? c.getLong(0) : 0;
        }
    }

    /**
     * Rutas que cumplen el filtro, por nombre. Provincia, dificultad, distancia, circular y
     * favoritas se filtran en SQL con {@code ?}; el texto, en Java (SQLite no ignora tildes).
     */
    public List<RutaCatalogo> buscar(FiltroCatalogo filtro) {
        Consulta consulta = consulta(filtro);
        List<RutaCatalogo> rutas = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(consulta.sql, consulta.argumentos)) {
            while (c.moveToNext()) rutas.add(leer(c));
        }
        return filtro.filtrarTexto(rutas);
    }

    @Nullable
    public RutaCatalogo obtener(String idRemoto) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                SELECT + " WHERE c." + Catalogo.ID_REMOTO + " = ?", new String[]{idRemoto})) {
            return c.moveToFirst() ? leer(c) : null;
        }
    }

    /** SQL y argumentos de una búsqueda. Los valores nunca se concatenan: van en {@code argumentos}. */
    @VisibleForTesting
    static final class Consulta {
        final String sql;
        final String[] argumentos;

        Consulta(String sql, String[] argumentos) {
            this.sql = sql;
            this.argumentos = argumentos;
        }
    }

    @VisibleForTesting
    static Consulta consulta(FiltroCatalogo f) {
        List<String> condiciones = new ArrayList<>();
        List<String> argumentos = new ArrayList<>();
        if (f.getProvincia() != null) {
            condiciones.add("c." + Catalogo.PROVINCIA + " = ?");
            argumentos.add(f.getProvincia());
        }
        if (!f.getDificultades().isEmpty()) {
            StringBuilder huecos = new StringBuilder();
            for (Dificultad d : f.getDificultades()) {
                huecos.append(huecos.length() == 0 ? "?" : ", ?");
                argumentos.add(d.name());
            }
            condiciones.add("c." + Catalogo.DIFICULTAD + " IN (" + huecos + ")");
        }
        if (f.getDistanciaMinKm() != null) {
            condiciones.add("c." + Catalogo.DISTANCIA_KM + " >= ?");
            argumentos.add(String.valueOf(f.getDistanciaMinKm()));
        }
        if (f.getDistanciaMaxKm() != null) {
            condiciones.add("c." + Catalogo.DISTANCIA_KM + " <= ?");
            argumentos.add(String.valueOf(f.getDistanciaMaxKm()));
        }
        if (f.isSoloCirculares()) condiciones.add("c." + Catalogo.CIRCULAR + " = 1");
        if (f.isSoloFavoritas()) condiciones.add("f." + Favoritos.ID_REMOTO + " IS NOT NULL");

        StringBuilder sql = new StringBuilder(SELECT);
        if (!condiciones.isEmpty()) sql.append(" WHERE ").append(String.join(" AND ", condiciones));
        // LOCALIZED: orden alfabético español («Á» junto a «A»).
        sql.append(" ORDER BY c.").append(Catalogo.NOMBRE).append(" COLLATE LOCALIZED");
        return new Consulta(sql.toString(), argumentos.toArray(new String[0]));
    }

    private static ContentValues valores(RutaCatalogo r, long actualizado) {
        ContentValues v = new ContentValues();
        v.put(Catalogo.ID_REMOTO, r.getIdRemoto());
        v.put(Catalogo.NOMBRE, r.getNombre());
        v.put(Catalogo.PROVINCIA, r.getProvincia());
        v.put(Catalogo.MUNICIPIO, r.getMunicipio());
        v.put(Catalogo.DIFICULTAD, r.getDificultad().name());
        v.put(Catalogo.DISTANCIA_KM, r.getDistanciaKm());
        v.put(Catalogo.DESNIVEL_M, r.getDesnivelM());
        v.put(Catalogo.DURACION_MIN, r.getDuracionMin());
        v.put(Catalogo.CIRCULAR, r.isCircular() ? 1 : 0);
        v.put(Catalogo.LAT_INICIO, r.getLatInicio());
        v.put(Catalogo.LON_INICIO, r.getLonInicio());
        v.put(Catalogo.DESCRIPCION, r.getDescripcion());
        v.put(Catalogo.GPX_URL, r.getGpxUrl());
        v.put(Catalogo.VIDEO_URL, r.getVideoUrl());
        v.put(Catalogo.VIDEO_LICENCIA, r.getVideoLicencia());
        v.put(Catalogo.ACTUALIZADO, actualizado);
        return v;
    }

    private static RutaCatalogo leer(Cursor c) {
        return new RutaCatalogo(
                c.getString(c.getColumnIndexOrThrow(Catalogo.ID_REMOTO)),
                c.getString(c.getColumnIndexOrThrow(Catalogo.NOMBRE)),
                c.getString(c.getColumnIndexOrThrow(Catalogo.PROVINCIA)),
                c.getString(c.getColumnIndexOrThrow(Catalogo.MUNICIPIO)),
                Dificultad.valueOf(c.getString(c.getColumnIndexOrThrow(Catalogo.DIFICULTAD))),
                c.getDouble(c.getColumnIndexOrThrow(Catalogo.DISTANCIA_KM)),
                c.getInt(c.getColumnIndexOrThrow(Catalogo.DESNIVEL_M)),
                c.getInt(c.getColumnIndexOrThrow(Catalogo.DURACION_MIN)),
                c.getInt(c.getColumnIndexOrThrow(Catalogo.CIRCULAR)) == 1,
                c.getDouble(c.getColumnIndexOrThrow(Catalogo.LAT_INICIO)),
                c.getDouble(c.getColumnIndexOrThrow(Catalogo.LON_INICIO)),
                c.getString(c.getColumnIndexOrThrow(Catalogo.DESCRIPCION)),
                c.getInt(c.getColumnIndexOrThrow(ES_FAVORITA)) == 1,
                c.getString(c.getColumnIndexOrThrow(Catalogo.GPX_URL)),
                c.getString(c.getColumnIndexOrThrow(Catalogo.VIDEO_URL)),
                c.getString(c.getColumnIndexOrThrow(Catalogo.VIDEO_LICENCIA)));
    }
}
