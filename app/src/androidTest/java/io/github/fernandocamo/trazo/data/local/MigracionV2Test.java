package io.github.fernandocamo.trazo.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.domain.TipoMedio;

/**
 * A-12 (docs/diseno-ud5.md 7.4): al actualizar desde la versión 1, las rutas anteriores siguen y
 * se crea la tabla {@code multimedia}. Se crea en disco una BD v1 de verdad (el esquema publicado)
 * y se abre con el helper de la v2, como pasa al instalar la versión nueva encima.
 */
@RunWith(AndroidJUnit4.class)
public class MigracionV2Test {

    private static final String NOMBRE = "migracion-v1-test.db";
    private final Context contexto = ApplicationProvider.getApplicationContext();
    private TrazoDBHelper helper;

    @Before
    public void crearBdV1() {
        contexto.deleteDatabase(NOMBRE);
        File archivo = contexto.getDatabasePath(NOMBRE);
        if (archivo.getParentFile() != null) archivo.getParentFile().mkdirs();
        try (SQLiteDatabase v1 = SQLiteDatabase.openOrCreateDatabase(archivo, null)) {
            TrazoDBHelper.crearV1(v1);
            ContentValues ruta = new ContentValues();
            ruta.put("nombre", "Cahorros con la clase");
            ruta.put("origen", "GRABADA");
            ruta.put("fecha_inicio", 1_797_206_400_000L);
            ruta.put("distancia_m", 7_480.0);
            ruta.put("notas", "Llevar agua");
            long id = v1.insertOrThrow("rutas", null, ruta);
            ContentValues punto = new ContentValues();
            punto.put("ruta_id", id);
            punto.put("orden", 0);
            punto.put("lat", 37.1336);
            punto.put("lon", -3.5372);
            punto.put("tiempo", 1_797_206_400_000L);
            v1.insertOrThrow("puntos", null, punto);
            RutaCatalogo r = CatalogoDePrueba.catalogo().get(0);
            ContentValues cat = new ContentValues();
            cat.put("id_remoto", r.getIdRemoto());
            cat.put("nombre", r.getNombre());
            cat.put("provincia", r.getProvincia());
            cat.put("dificultad", r.getDificultad().name());
            cat.put("lat_inicio", r.getLatInicio());
            cat.put("lon_inicio", r.getLonInicio());
            cat.put("actualizado", 1);
            v1.insertOrThrow("catalogo", null, cat);
            v1.setVersion(1);
        }
        helper = new TrazoDBHelper(contexto, NOMBRE);
    }

    @After
    public void borrar() {
        helper.close();
        contexto.deleteDatabase(NOMBRE);
    }

    @Test
    public void lasRutasDeLaV1SiguenConSusPuntosYNotas() {
        SQLiteDatabase db = helper.getReadableDatabase(); // aquí se ejecuta onUpgrade(1 → 2)
        assertEquals(2, db.getVersion());
        Ruta r = new RutaDao(helper).listar().get(0);
        assertEquals("Cahorros con la clase", r.getNombre());
        assertEquals("Llevar agua", r.getNotas());
        assertEquals(7_480.0, r.getDistanciaM(), 1e-9);
        assertNull(r.getFotoUri()); // la columna nueva empieza vacía
        assertEquals(1, new PuntoDao(helper).contar(r.getId()));
        RutaCatalogo cat = new CatalogoDao(helper).obtener(CatalogoDePrueba.catalogo().get(0).getIdRemoto());
        assertNotNull(cat);
        assertNull(cat.getVideoUrl());
    }

    @Test
    public void seCreaLaTablaMultimediaConSuIndiceYSuCascada() {
        SQLiteDatabase db = helper.getWritableDatabase();
        Set<String> objetos = new HashSet<>();
        try (Cursor c = db.rawQuery("SELECT name FROM sqlite_master WHERE type IN ('table','index')", null)) {
            while (c.moveToNext()) objetos.add(c.getString(0));
        }
        assertTrue(objetos.contains("multimedia"));
        assertTrue(objetos.contains("idx_multimedia_ruta"));

        Ruta r = new RutaDao(helper).listar().get(0);
        MultimediaDao dao = new MultimediaDao(helper);
        dao.insertar(new Multimedia(0, r.getId(), TipoMedio.FOTO, "file:///foto.webp", "image/webp",
                null, null, null, 100L, 10, 10, 1));
        assertTrue(new RutaDao(helper).actualizarFoto(r.getId(), "file:///foto.webp"));
        assertTrue(new RutaDao(helper).borrar(r.getId()));
        assertEquals(0, DatabaseUtils.queryNumEntries(db, "multimedia")); // ON DELETE CASCADE
        assertEquals(0, DatabaseUtils.queryNumEntries(db, "puntos"));
    }

    @Test
    public void unaInstalacionNuevaYUnaMigradaTienenElMismoEsquema() {
        String migrada = esquema(helper.getReadableDatabase());
        TrazoDBHelper nueva = BdEnMemoria.crear();
        try {
            assertEquals(esquema(nueva.getReadableDatabase()), migrada);
        } finally {
            nueva.close();
        }
    }

    private static String esquema(SQLiteDatabase db) {
        StringBuilder sb = new StringBuilder();
        try (Cursor c = db.rawQuery("SELECT name, sql FROM sqlite_master WHERE name NOT LIKE 'sqlite_%' "
                + "AND name != 'android_metadata' ORDER BY name", null)) {
            while (c.moveToNext()) sb.append(c.getString(0)).append(':').append(c.getString(1)).append('\n');
        }
        return sb.toString();
    }
}
