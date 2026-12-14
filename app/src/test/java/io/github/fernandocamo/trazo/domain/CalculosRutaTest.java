package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CalculosRutaTest {

    @Test
    public void ritmoDeUnKilometroEnSeisMinutos() {
        assertEquals(360, CalculosRuta.ritmoSegundosPorKm(1000, 6 * 60 * 1000));
    }

    @Test
    public void ritmoConDistanciaParcial() {
        // 2,5 km en 40 min → 16 min/km = 960 s/km
        assertEquals(960, CalculosRuta.ritmoSegundosPorKm(2500, 40 * 60 * 1000));
    }

    @Test
    public void sinDistanciaSuficienteNoHayRitmo() {
        assertEquals(-1, CalculosRuta.ritmoSegundosPorKm(5, 60_000));
        assertEquals(-1, CalculosRuta.ritmoSegundosPorKm(0, 0));
    }

    @Test
    public void sinTiempoNoHayRitmo() {
        assertEquals(-1, CalculosRuta.ritmoSegundosPorKm(1000, 0));
    }

    @Test
    public void unGradoDeLatitudSonUnos111Km() {
        assertEquals(111_195, CalculosRuta.distanciaM(37, -3, 38, -3), 50);
    }

    @Test
    public void distanciaDeUnTrackEsLaSumaDeSusTramos() {
        List<Punto> puntos = Arrays.asList(
                new Punto(37.0, -3.0, null, null, 0),
                new Punto(37.001, -3.0, null, null, 60_000),
                new Punto(37.002, -3.0, null, null, 120_000));
        assertEquals(2 * CalculosRuta.distanciaM(37.0, -3.0, 37.001, -3.0), CalculosRuta.distanciaM(puntos), 0.01);
        assertEquals(0, CalculosRuta.distanciaM(Collections.emptyList()), 0);
        assertEquals(120_000, CalculosRuta.duracionMs(puntos));
    }

    @Test
    public void desnivelSumaSubidasYBajadasSaltandoPuntosSinAltitud() {
        List<Punto> puntos = Arrays.asList(
                new Punto(0, 0, 100.0, null, 0),
                new Punto(0, 0, null, null, 1),
                new Punto(0, 0, 130.0, null, 2),
                new Punto(0, 0, 110.0, null, 3),
                new Punto(0, 0, 125.0, null, 4));
        double[] desnivel = CalculosRuta.desnivelM(puntos);
        assertEquals(45, desnivel[0], 1e-9);
        assertEquals(20, desnivel[1], 1e-9);
    }

    @Test
    public void conUnSoloPuntoNoHayDuracion() {
        assertEquals(0, CalculosRuta.duracionMs(Collections.singletonList(new Punto(0, 0, null, null, 5))));
    }
}
