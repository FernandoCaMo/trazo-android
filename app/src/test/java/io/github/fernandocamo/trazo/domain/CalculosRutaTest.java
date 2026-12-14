package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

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
}
