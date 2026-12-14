package io.github.fernandocamo.trazo.data.local;

import android.database.sqlite.SQLiteDatabase;

/**
 * «Borrar mis datos» en la BD (RP-13, RL-02): todo lo que es del usuario o revela por dónde ha
 * estado. Se conserva el catálogo, que es público.
 */
public final class DatosUsuarioDao {

    private final TrazoDBHelper helper;
    private final RutaDao rutaDao;
    private final FavoritoDao favoritoDao;
    private final MeteoCacheDao meteoCacheDao;

    public DatosUsuarioDao(TrazoDBHelper helper) {
        this.helper = helper;
        rutaDao = new RutaDao(helper);
        favoritoDao = new FavoritoDao(helper);
        meteoCacheDao = new MeteoCacheDao(helper);
    }

    /**
     * Vacía rutas (y sus puntos, en cascada), favoritos y la caché del tiempo, que guarda las
     * coordenadas de las rutas consultadas. En una transacción: o se borra todo o nada.
     */
    public void borrarTodo() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            rutaDao.borrarTodas();
            favoritoDao.borrarTodos();
            meteoCacheDao.borrarTodas();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
