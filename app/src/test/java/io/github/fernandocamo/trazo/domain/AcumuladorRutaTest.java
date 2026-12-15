package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AcumuladorRutaTest {

    /** 0,001° de latitud ≈ 111,2 m. */
    private static Punto p(double lat, Double alt, Double precision) {
        return new Punto(lat, -3.5, alt, precision, 0);
    }

    @Test
    public void sumaLaDistanciaEntrePuntosAceptados() {
        AcumuladorRuta a = new AcumuladorRuta();
        a.anadir(p(37.000, null, 5.0));
        a.anadir(p(37.001, null, 5.0));
        a.anadir(p(37.002, null, 5.0));
        assertEquals(222.4, a.getDistanciaM(), 0.5);
        assertEquals(3, a.getAceptados());
    }

    @Test
    public void descartaLosPuntosConPrecisionPeorQue30m() {
        AcumuladorRuta a = new AcumuladorRuta();
        assertTrue(a.anadir(p(37.000, null, 30.0)));
        assertFalse(a.anadir(p(37.010, null, 30.1)));
        assertEquals(0, a.getDistanciaM(), 0);
        assertEquals(1, a.getAceptados());
    }

    @Test
    public void elRuidoDeAltitudPorDebajoDelUmbralNoSumaDesnivel() {
        AcumuladorRuta a = new AcumuladorRuta();
        double[] alturas = {700, 703, 698, 702, 699, 703, 700};
        for (double h : alturas) a.anadir(p(37, h, 5.0));
        assertEquals(0, a.getSubidaM(), 0);
        assertEquals(0, a.getBajadaM(), 0);
    }

    @Test
    public void subidaYBajadaRealesSeSuman() {
        AcumuladorRuta a = new AcumuladorRuta();
        double[] alturas = {700, 706, 712, 720, 714, 705};
        for (double h : alturas) a.anadir(p(37, h, 5.0));
        assertEquals(20, a.getSubidaM(), 0.001);
        assertEquals(15, a.getBajadaM(), 0.001);
    }

    @Test
    public void trasUnaPausaNoSeSumaLaLineaRectaHastaElSiguientePunto() {
        AcumuladorRuta a = new AcumuladorRuta();
        a.anadir(p(37.000, null, 5.0));
        a.anadir(p(37.001, null, 5.0));
        a.cortarTramo();
        a.anadir(p(37.010, null, 5.0)); // 1 km más allá: no cuenta
        a.anadir(p(37.011, null, 5.0));
        assertEquals(222.4, a.getDistanciaM(), 0.5);
    }

    @Test
    public void unPuntoSinPrecisionSeAcepta() {
        AcumuladorRuta a = new AcumuladorRuta();
        assertTrue(a.anadir(p(37, null, null)));
    }

    @Test
    public void unSaltoDeAltitudImposibleNoSumaDesnivel() {
        // Los primeros fixes del emulador llegaron con 5 m y luego 816 m, cada 5 s.
        AcumuladorRuta a = new AcumuladorRuta();
        long t = 1_000_000;
        double[] alturas = {5, 5, 816, 816, 827, 835};
        for (int i = 0; i < alturas.length; i++) {
            a.anadir(new Punto(37, -3.5, alturas[i], 5.0, t + i * 5_000L));
        }
        assertEquals(19, a.getSubidaM(), 0.001); // solo 816 → 835
        assertEquals(0, a.getBajadaM(), 0.001);
    }

    @Test
    public void unPicoAisladoDeAltitudTampocoSuma() {
        AcumuladorRuta a = new AcumuladorRuta();
        long t = 1_000_000;
        double[] alturas = {700, 702, 760, 703, 709};
        for (int i = 0; i < alturas.length; i++) {
            a.anadir(new Punto(37, -3.5, alturas[i], 5.0, t + i * 5_000L));
        }
        assertEquals(6, a.getSubidaM(), 0.001); // 703 → 709
        assertEquals(0, a.getBajadaM(), 0.001);
    }
}
