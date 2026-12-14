package io.github.fernandocamo.trazo.data.local;

import android.content.ContentValues;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import io.github.fernandocamo.trazo.data.local.Contrato.Favoritos;

/** Favoritos locales (RF-12, RP-05). La clave foránea exige que la ruta exista en el catálogo. */
public final class FavoritoDao {

    private final TrazoDBHelper helper;

    public FavoritoDao(TrazoDBHelper helper) {
        this.helper = helper;
    }

    /** Marcar dos veces no es un error: la segunda se ignora. */
    public void agregar(String idRemoto, long fechaAlta) {
        ContentValues v = new ContentValues();
        v.put(Favoritos.ID_REMOTO, idRemoto);
        v.put(Favoritos.FECHA_ALTA, fechaAlta);
        helper.getWritableDatabase().insertWithOnConflict(Favoritos.TABLA, null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void quitar(String idRemoto) {
        helper.getWritableDatabase().delete(Favoritos.TABLA, Favoritos.ID_REMOTO + " = ?", new String[]{idRemoto});
    }

    public boolean esFavorita(String idRemoto) {
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), Favoritos.TABLA,
                Favoritos.ID_REMOTO + " = ?", new String[]{idRemoto}) > 0;
    }

    public long contar() {
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), Favoritos.TABLA);
    }

    public int borrarTodos() {
        return helper.getWritableDatabase().delete(Favoritos.TABLA, null, null);
    }
}
