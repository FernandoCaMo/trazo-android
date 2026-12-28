package io.github.fernandocamo.trazo.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.database.sqlite.SQLiteConstraintException;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;

import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.TipoMedio;

/** Criterio b: registro de las fotos, notas y vídeos de cada ruta (tabla multimedia, v2). */
@RunWith(AndroidJUnit4.class)
public class MultimediaDaoTest {

    private TrazoDBHelper helper;
    private MultimediaDao dao;
    private RutaDao rutas;
    private long idRuta;

    @Before
    public void crearBd() {
        helper = BdEnMemoria.crear();
        dao = new MultimediaDao(helper);
        rutas = new RutaDao(helper);
        idRuta = rutas.insertar(new Ruta(Ruta.SIN_ID, "Torcal", Origen.GRABADA, null, 1, 0, 0, 0, 0, 0, null));
    }

    @After
    public void cerrarBd() {
        helper.close();
    }

    private Multimedia nuevo(TipoMedio tipo, String uri, long fecha) {
        return new Multimedia(0, idRuta, tipo, uri, tipo == TipoMedio.AUDIO ? "audio/mp4" : "image/webp",
                37.0, -4.5, tipo == TipoMedio.AUDIO ? 12_000L : null, 2_048L, 1600, 1200, fecha);
    }

    @Test
    public void guardaYLeeCadaContenidoEnOrden() {
        Multimedia foto = nuevo(TipoMedio.FOTO, "file:///a.webp", 20);
        Multimedia nota = nuevo(TipoMedio.AUDIO, "file:///b.m4a", 10);
        long idFoto = dao.insertar(foto);
        long idNota = dao.insertar(nota);
        List<Multimedia> lista = dao.listarPorRuta(idRuta);
        assertEquals(Arrays.asList(nota.conId(idNota), foto.conId(idFoto)), lista); // por fecha
        assertEquals(foto.conId(idFoto), dao.obtener(idFoto));
        assertEquals(Arrays.asList("file:///a.webp", "file:///b.m4a"), dao.urisDeRuta(idRuta));
        assertEquals(2, dao.contar(idRuta));
    }

    @Test
    public void unaPosicionDesconocidaSeGuardaComoNull() {
        long id = dao.insertar(new Multimedia(0, idRuta, TipoMedio.VIDEO, "file:///v.mp4", "video/mp4",
                null, null, 42_000L, null, null, null, 5));
        Multimedia leido = dao.obtener(id);
        assertNull(leido.getLat());
        assertNull(leido.getBytes());
        assertEquals(Long.valueOf(42_000), leido.getDuracionMs());
    }

    @Test
    public void borrarLaPortadaDejaLaRutaSinPortada() {
        long id = dao.insertar(nuevo(TipoMedio.FOTO, "file:///portada.webp", 1));
        long otra = dao.insertar(nuevo(TipoMedio.FOTO, "file:///otra.webp", 2));
        rutas.actualizarFoto(idRuta, "file:///portada.webp");
        assertTrue(dao.borrar(dao.obtener(otra)));
        assertEquals("file:///portada.webp", rutas.obtener(idRuta).getFotoUri()); // otra foto: no cambia
        assertTrue(dao.borrar(dao.obtener(id)));
        assertNull(rutas.obtener(idRuta).getFotoUri());
    }

    @Test
    public void noSePuedeRegistrarEnUnaRutaQueNoExiste() {
        try {
            dao.insertar(new Multimedia(0, 999, TipoMedio.FOTO, "file:///x.webp", "image/webp",
                    null, null, null, null, null, null, 1));
            fail("La clave foránea debería impedirlo");
        } catch (SQLiteConstraintException esperado) {
            // el repositorio borra entonces el archivo (RUTA_NO_EXISTE)
        }
    }

    @Test
    public void alBorrarLaRutaSeBorranSusContenidos() {
        dao.insertar(nuevo(TipoMedio.FOTO, "file:///a.webp", 1));
        dao.insertar(nuevo(TipoMedio.AUDIO, "file:///b.m4a", 2));
        rutas.borrar(idRuta);
        assertEquals(0, dao.contar(idRuta));
    }
}
