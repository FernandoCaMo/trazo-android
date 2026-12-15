package io.github.fernandocamo.trazo.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;

@RunWith(AndroidJUnit4.class)
public class RutaDaoTest {

    private TrazoDBHelper helper;
    private RutaDao rutaDao;
    private PuntoDao puntoDao;

    @Before
    public void crearBd() {
        helper = BdEnMemoria.crear();
        rutaDao = new RutaDao(helper);
        puntoDao = new PuntoDao(helper);
    }

    @After
    public void cerrarBd() {
        helper.close();
    }

    private static Ruta ruta(String nombre, long fecha) {
        return new Ruta(Ruta.SIN_ID, nombre, Origen.GRABADA, null, fecha, 3_600_000, 5_000, 300, 280, 6_000, null);
    }

    private static List<Punto> puntos(int n) {
        List<Punto> lista = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            lista.add(new Punto(37 + i * 0.0001, -3.5, 1000.0 + i, 4.0, 1_000L * i));
        }
        return lista;
    }

    @Test
    public void insertaYLeeUnaRutaConTodosSusCampos() {
        Ruta original = new Ruta(Ruta.SIN_ID, "Cahorros", Origen.IMPORTADA, "cahorros-monachil", 1_797_206_400_000L,
                5_400_000, 7_610.5, 361.2, 350.8, 0, "Con Lucía");
        long id = rutaDao.insertar(original);

        Ruta leida = rutaDao.obtener(id);
        assertEquals(new Ruta(id, "Cahorros", Origen.IMPORTADA, "cahorros-monachil", 1_797_206_400_000L,
                5_400_000, 7_610.5, 361.2, 350.8, 0, "Con Lucía"), leida);
    }

    @Test
    public void listaLasMasRecientesPrimero() {
        rutaDao.insertar(ruta("Antigua", 1_000));
        rutaDao.insertar(ruta("Nueva", 3_000));
        rutaDao.insertar(ruta("Media", 2_000));

        List<Ruta> rutas = rutaDao.listar();
        assertEquals("Nueva", rutas.get(0).getNombre());
        assertEquals("Media", rutas.get(1).getNombre());
        assertEquals("Antigua", rutas.get(2).getNombre());
    }

    @Test
    public void renombraYGuardaNotas() {
        long id = rutaDao.insertar(ruta("Sin nombre", 1));
        assertTrue(rutaDao.renombrar(id, "Vuelta al Torcal"));
        assertTrue(rutaDao.actualizarNotas(id, "  Mucho barro  "));
        Ruta r = rutaDao.obtener(id);
        assertEquals("Vuelta al Torcal", r.getNombre());
        assertEquals("Mucho barro", r.getNotas());

        assertTrue(rutaDao.actualizarNotas(id, "   "));
        assertNull(rutaDao.obtener(id).getNotas());
        assertFalse(rutaDao.renombrar(999, "No existe"));
    }

    /** RP-08: el texto del usuario va como parámetro; una comilla o un intento de inyección se guarda tal cual. */
    @Test
    public void elTextoDelUsuarioNoSeInterpretaComoSql() {
        long a = rutaDao.insertar(ruta("A", 1));
        long b = rutaDao.insertar(ruta("B", 2));
        String malicioso = "x'; DELETE FROM rutas; --";
        assertTrue(rutaDao.renombrar(a, malicioso));
        assertEquals(malicioso, rutaDao.obtener(a).getNombre());
        assertEquals("B", rutaDao.obtener(b).getNombre());
        assertEquals(2, rutaDao.listar().size());
    }

    /** RP-03: la ruta y sus puntos se guardan juntos; los puntos conservan el orden. */
    @Test
    public void guardaLaRutaConSusPuntosEnOrden() {
        List<Punto> track = puntos(25); // 3 lotes: 10 + 10 + 5
        long id = rutaDao.insertarConPuntos(ruta("Con track", 1), track);

        assertEquals(25, puntoDao.contar(id));
        assertEquals(track, puntoDao.listarPorRuta(id));
    }

    @Test
    public void unPuntoSinAltitudNiPrecisionSeLeeConNulos() {
        long id = rutaDao.insertarConPuntos(ruta("Sin altitud", 1),
                Collections.singletonList(new Punto(37, -3, null, null, 5)));
        Punto p = puntoDao.listarPorRuta(id).get(0);
        assertNull(p.getAltitud());
        assertNull(p.getPrecisionM());
    }

    /** RP-11: al borrar la ruta se borran sus puntos (ON DELETE CASCADE con claves foráneas activas). */
    @Test
    public void borrarUnaRutaBorraSusPuntosYNoLosDeOtras() {
        long borrada = rutaDao.insertarConPuntos(ruta("Se borra", 1), puntos(12));
        long queda = rutaDao.insertarConPuntos(ruta("Se queda", 2), puntos(7));

        assertTrue(rutaDao.borrar(borrada));
        assertNull(rutaDao.obtener(borrada));
        assertEquals(0, puntoDao.contar(borrada));
        assertEquals(7, puntoDao.contar(queda));
        assertFalse(rutaDao.borrar(borrada));
    }

    @Test
    public void unPuntoDeUnaRutaQueNoExisteSeRechaza() {
        assertThrows(SQLiteConstraintException.class,
                () -> puntoDao.insertarLote(12345, 0, puntos(1)));
    }

    /** El CHECK de la tabla solo admite los cuatro orígenes conocidos. */
    @Test
    public void unOrigenDesconocidoSeRechaza() {
        ContentValues mala = new ContentValues();
        mala.put(Contrato.Rutas.NOMBRE, "x");
        mala.put(Contrato.Rutas.ORIGEN, "INVENTADO");
        mala.put(Contrato.Rutas.FECHA_INICIO, 1);
        assertThrows(SQLiteConstraintException.class,
                () -> helper.getWritableDatabase().insertOrThrow(Contrato.Rutas.TABLA, null, mala));
    }

    /** Los lotes se anidan en la transacción de quien llama: si esta no se confirma, no queda nada. */
    @Test
    public void siLaTransaccionExteriorNoSeConfirmaNoQuedaNiRutaNiPuntos() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long id = rutaDao.insertarConPuntos(ruta("A medias", 1), puntos(15));
            assertEquals(15, puntoDao.contar(id));
            // Sin setTransactionSuccessful(): simula un fallo antes de confirmar.
        } finally {
            db.endTransaction();
        }
        assertTrue(rutaDao.listar().isEmpty());
        assertEquals(0, DatabaseUtils.queryNumEntries(db, Contrato.Puntos.TABLA));
    }

    @Test
    public void borrarTodasDejaLasTablasVacias() {
        rutaDao.insertarConPuntos(ruta("Una", 1), puntos(3));
        rutaDao.insertarConPuntos(ruta("Otra", 2), puntos(3));
        assertEquals(2, rutaDao.borrarTodas());
        assertTrue(rutaDao.listar().isEmpty());
        assertEquals(0, DatabaseUtils.queryNumEntries(helper.getReadableDatabase(),
                Contrato.Puntos.TABLA));
    }

    @Test
    public void losTotalesDeLaGrabacionSeActualizanConCadaLote() {
        long id = rutaDao.insertar(new Ruta(Ruta.SIN_ID, "En curso", Origen.GRABADA, null, 1_000, 0, 0, 0, 0, 0, null));
        puntoDao.insertarLote(id, 0, puntos(PuntoDao.TAMANO_LOTE));
        assertTrue(rutaDao.actualizarTotales(id, 60_000, 111.2, 9, 0, 0));
        puntoDao.insertarLote(id, PuntoDao.TAMANO_LOTE, puntos(3));
        assertTrue(rutaDao.actualizarTotales(id, 90_000, 150.5, 12, 1, 0));

        Ruta r = rutaDao.obtener(id);
        assertEquals(90_000, r.getDuracionMs());
        assertEquals(150.5, r.getDistanciaM(), 1e-9);
        assertEquals(12, r.getDesnivelPosM(), 1e-9);
        assertEquals(1, r.getDesnivelNegM(), 1e-9);
        assertEquals(PuntoDao.TAMANO_LOTE + 3, puntoDao.contar(id));
    }

    @Test
    public void lasImportadasSinAltitudSeDetectanYSeCompletan() {
        List<Punto> sinAltitud = new ArrayList<>();
        for (int i = 0; i < 3; i++) sinAltitud.add(new Punto(37 + i * 0.001, -3.5, null, null, 0));
        long importadaSin = rutaDao.insertarConPuntos(new Ruta(Ruta.SIN_ID, "GPX sin ele", Origen.IMPORTADA, null,
                1_000, 0, 333, 0, 0, 0, null), sinAltitud);
        rutaDao.insertarConPuntos(new Ruta(Ruta.SIN_ID, "GPX con ele", Origen.IMPORTADA, null,
                1_000, 0, 333, 0, 0, 0, null), puntos(3));
        rutaDao.insertarConPuntos(new Ruta(Ruta.SIN_ID, "Grabada sin ele", Origen.GRABADA, null,
                1_000, 0, 333, 0, 0, 0, null), sinAltitud);

        assertEquals(Collections.singletonList(importadaSin), puntoDao.rutasImportadasSinAltitud());

        puntoDao.actualizarAltitudes(importadaSin, 0, Arrays.asList(700.0, 710.0, 705.0));
        List<Punto> leidos = puntoDao.listarPorRuta(importadaSin);
        assertEquals(700.0, leidos.get(0).getAltitud(), 1e-9);
        assertEquals(705.0, leidos.get(2).getAltitud(), 1e-9);
        assertTrue(rutaDao.actualizarDesnivel(importadaSin, 10, 5));
        assertEquals(10, rutaDao.obtener(importadaSin).getDesnivelPosM(), 1e-9);
        assertTrue(puntoDao.rutasImportadasSinAltitud().isEmpty());
    }
}
