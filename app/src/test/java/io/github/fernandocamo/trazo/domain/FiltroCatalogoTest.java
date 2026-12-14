package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

public class FiltroCatalogoTest {

    private static final RutaCatalogo CAHORROS = new RutaCatalogo("cahorros", "Los Cahorros de Monachil",
            "Granada", "Monachil", Dificultad.MODERADA, 7.0, 350, 180, true, 37.13, -3.53, "");
    private static final RutaCatalogo CHILLAR = new RutaCatalogo("chillar", "Río Chíllar",
            "Málaga", "Nerja", Dificultad.MODERADA, 14.0, 300, 300, false, 36.76, -3.87, "");
    private static final RutaCatalogo TORCAL = new RutaCatalogo("torcal", "Torcal de Antequera: ruta verde",
            "Málaga", "Antequera", Dificultad.FACIL, 3.0, 100, 90, true, 36.95, -4.54, "");
    private static final List<RutaCatalogo> TODAS = Arrays.asList(CAHORROS, CHILLAR, TORCAL);

    @Test
    public void sinFiltrosDevuelveTodas() {
        assertEquals(TODAS, new FiltroCatalogo().filtrar(TODAS));
    }

    @Test
    public void buscaPorNombreSinTildesNiMayusculas() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setTexto("chillar");
        assertEquals(List.of(CHILLAR), f.filtrar(TODAS));
    }

    @Test
    public void buscaPorMunicipioAunqueElTextoLleveTilde() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setTexto("  MONACHÍL ");
        assertEquals(List.of(CAHORROS), f.filtrar(TODAS));
    }

    @Test
    public void filtraPorProvincia() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setProvincia("Málaga");
        assertEquals(List.of(CHILLAR, TORCAL), f.filtrar(TODAS));
    }

    @Test
    public void filtraPorVariasDificultades() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setDificultades(EnumSet.of(Dificultad.FACIL, Dificultad.DIFICIL));
        assertEquals(List.of(TORCAL), f.filtrar(TODAS));
    }

    @Test
    public void filtraPorRangoDeDistanciaConLimitesIncluidos() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setDistancia(3.0, 7.0);
        assertEquals(List.of(CAHORROS, TORCAL), f.filtrar(TODAS));
        f.setDistancia(10.0, null);
        assertEquals(List.of(CHILLAR), f.filtrar(TODAS));
    }

    @Test
    public void filtraSoloCirculares() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setSoloCirculares(true);
        assertEquals(List.of(CAHORROS, TORCAL), f.filtrar(TODAS));
    }

    @Test
    public void combinaTextoYFiltros() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setProvincia("Málaga");
        f.setSoloCirculares(true);
        f.setTexto("antequera");
        assertEquals(List.of(TORCAL), f.filtrar(TODAS));
        f.setTexto("nerja");
        assertTrue(f.filtrar(TODAS).isEmpty());
    }

    @Test
    public void cuentaFiltrosActivosSinContarElTexto() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setTexto("algo");
        assertEquals(0, f.numFiltrosActivos());
        f.setProvincia("Granada");
        f.setDificultades(EnumSet.of(Dificultad.FACIL, Dificultad.MODERADA));
        f.setDistancia(null, 10.0);
        f.setSoloCirculares(true);
        assertEquals(4, f.numFiltrosActivos());
    }

    @Test
    public void limpiarFiltrosConservaElTexto() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setTexto("torcal");
        f.setProvincia("Granada");
        f.setSoloCirculares(true);
        f.limpiarFiltros();
        assertEquals(0, f.numFiltrosActivos());
        assertEquals("torcal", f.getTexto());
    }

    @Test
    public void laCopiaEsIndependiente() {
        FiltroCatalogo original = new FiltroCatalogo();
        FiltroCatalogo copia = new FiltroCatalogo(original);
        assertEquals(original, copia);
        copia.setDificultades(EnumSet.of(Dificultad.DIFICIL));
        assertFalse(original.equals(copia));
        assertTrue(original.getDificultades().isEmpty());
    }

    @Test
    public void soloFavoritasYTextoPorSeparado() {
        RutaCatalogo favorita = new RutaCatalogo("f", "Cerrada de Utrero", "Jaén", "Cazorla", Dificultad.FACIL,
                2.0, 80, 45, true, 37.9, -2.9, "", true);
        FiltroCatalogo f = new FiltroCatalogo();
        f.setSoloFavoritas(true);
        assertEquals(List.of(favorita), f.filtrar(Arrays.asList(CAHORROS, favorita)));
        assertEquals(1, f.numFiltrosActivos());

        f.setTexto("utrero");
        assertTrue(f.cumpleTexto(favorita));
        assertFalse(f.cumpleTexto(CAHORROS));
        assertEquals(List.of(favorita), f.filtrarTexto(Arrays.asList(CAHORROS, favorita)));
    }
}
