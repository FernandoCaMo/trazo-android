package io.github.fernandocamo.trazo.data.local;

import static org.junit.Assert.assertEquals;

import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;

import io.github.fernandocamo.trazo.data.ejemplo.DatosEjemplo;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/** «Borrar mis datos» (RP-13, RL-02). */
@RunWith(AndroidJUnit4.class)
public class DatosUsuarioDaoTest {

    private TrazoDBHelper helper;

    @Before
    public void crearBd() {
        helper = BdEnMemoria.crear();
    }

    @After
    public void cerrarBd() {
        helper.close();
    }

    private long filas(String tabla) {
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), tabla);
    }

    @Test
    public void borraRutasPuntosFavoritosYCacheDelTiempoPeroNoElCatalogo() {
        List<RutaCatalogo> catalogo = DatosEjemplo.catalogo();
        new CatalogoDao(helper).guardarTodas(catalogo, 1);
        FavoritoDao favoritos = new FavoritoDao(helper);
        favoritos.agregar(catalogo.get(0).getIdRemoto(), 1);
        favoritos.agregar(catalogo.get(1).getIdRemoto(), 1);
        RutaDao rutas = new RutaDao(helper);
        List<Punto> track = Arrays.asList(new Punto(37, -3, 900.0, 5.0, 0), new Punto(37.001, -3, 910.0, 5.0, 60_000));
        rutas.insertarConPuntos(new Ruta(Ruta.SIN_ID, "Una", Origen.GRABADA, null, 1, 0, 0, 0, 0, 0, null), track);
        rutas.insertarConPuntos(new Ruta(Ruta.SIN_ID, "Otra", Origen.IMPORTADA, null, 2, 0, 0, 0, 0, 0, null), track);
        MeteoCacheDao meteo = new MeteoCacheDao(helper);
        meteo.guardar(MeteoCacheDao.clave(37.13, -3.54), "{}", 1);
        meteo.guardar(MeteoCacheDao.clave(36.95, -4.54), "{}", 1);

        new DatosUsuarioDao(helper).borrarTodo();

        assertEquals(0, filas(Contrato.Rutas.TABLA));
        assertEquals(0, filas(Contrato.Puntos.TABLA));
        assertEquals(0, filas(Contrato.Favoritos.TABLA));
        assertEquals(0, filas(Contrato.MeteoCache.TABLA));
        assertEquals(catalogo.size(), filas(Contrato.Catalogo.TABLA));
    }

    /** Dentro de una transacción que no se confirma, no se borra nada: o todo o nada. */
    @Test
    public void siLaTransaccionNoSeConfirmaNoSeBorraNada() {
        new MeteoCacheDao(helper).guardar("37.13,-3.54", "{}", 1);
        new RutaDao(helper).insertar(new Ruta(Ruta.SIN_ID, "Una", Origen.GRABADA, null, 1, 0, 0, 0, 0, 0, null));
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            new DatosUsuarioDao(helper).borrarTodo();
        } finally {
            db.endTransaction();
        }
        assertEquals(1, filas(Contrato.Rutas.TABLA));
        assertEquals(1, filas(Contrato.MeteoCache.TABLA));
    }
}
