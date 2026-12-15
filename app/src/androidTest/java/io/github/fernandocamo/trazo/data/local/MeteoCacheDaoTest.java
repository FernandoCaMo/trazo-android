package io.github.fernandocamo.trazo.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MeteoCacheDaoTest {

    private TrazoDBHelper helper;
    private MeteoCacheDao dao;

    @Before
    public void crearBd() {
        helper = BdEnMemoria.crear();
        dao = new MeteoCacheDao(helper);
    }

    @After
    public void cerrarBd() {
        helper.close();
    }

    @Test
    public void laClaveRedondeaADosDecimales() {
        assertEquals("36.95,-4.54", MeteoCacheDao.clave(36.9535, -4.5443));
        assertEquals(MeteoCacheDao.clave(37.1336, -3.5372), MeteoCacheDao.clave(37.1301, -3.5401));
    }

    @Test
    public void laPrevisionValeSesentaMinutos() {
        String clave = MeteoCacheDao.clave(37.13, -3.54);
        long ahora = 1_000_000_000L;
        dao.guardar(clave, "{\"a\":1}", ahora);

        assertEquals("{\"a\":1}", dao.obtenerVigente(clave, ahora + MeteoCacheDao.VALIDEZ_MS - 1));
        assertNull(dao.obtenerVigente(clave, ahora + MeteoCacheDao.VALIDEZ_MS));
        assertNull(dao.obtenerVigente("0.00,0.00", ahora));
    }

    @Test
    public void guardarOtraVezSustituyeLaPrevisionYBorrarCaducadasLimpia() {
        String clave = MeteoCacheDao.clave(37.13, -3.54);
        dao.guardar(clave, "vieja", 0);
        dao.guardar(clave, "nueva", 100);
        assertEquals("nueva", dao.obtenerVigente(clave, 100));

        dao.guardar(MeteoCacheDao.clave(36, -4), "caducada", 0);
        assertEquals(1, dao.borrarCaducadas(100 + MeteoCacheDao.VALIDEZ_MS - 1));
        assertEquals("nueva", dao.obtenerVigente(clave, 100));
    }

    @Test
    public void borrarTodasVaciaLaCache() {
        dao.guardar("37.13,-3.54", "a", 1);
        dao.guardar("36.95,-4.54", "b", 1);
        assertEquals(2, dao.borrarTodas());
        assertNull(dao.obtenerVigente("37.13,-3.54", 1));
    }

    /** Sin red se muestra la última previsión aunque haya caducado (con su hora de descarga). */
    @Test
    public void laUltimaPrevisionSeObtieneAunqueHayaCaducado() {
        dao.guardar("37.13,-3.54", "vieja", 5);
        MeteoCacheDao.Entrada e = dao.obtenerUltima("37.13,-3.54");
        assertEquals("vieja", e.json);
        assertEquals(5, e.descargado);
        assertNull(dao.obtenerVigente("37.13,-3.54", 5 + MeteoCacheDao.VALIDEZ_MS));
        assertNull(dao.obtenerUltima("0.00,0.00"));
    }
}
