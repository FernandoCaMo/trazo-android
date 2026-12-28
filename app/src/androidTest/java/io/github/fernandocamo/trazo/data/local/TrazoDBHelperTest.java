package io.github.fernandocamo.trazo.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashSet;
import java.util.Set;

@RunWith(AndroidJUnit4.class)
public class TrazoDBHelperTest {

    /** RP-14: una sola instancia del helper en toda la app. */
    @Test
    public void elHelperEsUnico() {
        assertSame(TrazoDBHelper.getInstancia(ApplicationProvider.getApplicationContext()),
                TrazoDBHelper.getInstancia(ApplicationProvider.getApplicationContext()));
    }

    @Test
    public void creaLasSeisTablasYLosIndicesConLasClavesForaneasActivas() {
        TrazoDBHelper helper = BdEnMemoria.crear();
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            Set<String> objetos = new HashSet<>();
            try (Cursor c = db.rawQuery("SELECT name FROM sqlite_master WHERE type IN ('table','index')", null)) {
                while (c.moveToNext()) objetos.add(c.getString(0));
            }
            for (String nombre : new String[]{"rutas", "puntos", "catalogo", "favoritos", "meteo_cache", "multimedia",
                    "idx_puntos_ruta", "idx_catalogo_provincia", "idx_multimedia_ruta"}) {
                assertTrue("Falta " + nombre, objetos.contains(nombre));
            }
            try (Cursor c = db.rawQuery("PRAGMA foreign_keys", null)) {
                assertTrue(c.moveToFirst());
                assertEquals(1, c.getInt(0));
            }
            assertEquals(TrazoDBHelper.DB_VERSION, db.getVersion());
        } finally {
            helper.close();
        }
    }
}
