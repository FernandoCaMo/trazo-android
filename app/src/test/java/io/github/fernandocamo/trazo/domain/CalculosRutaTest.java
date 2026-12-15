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

    @Test
    public void caloriasEnLlanoYConSubida() {
        // 70 kg, 10 km llanos: 70 × 10 × 0,7 = 490 kcal.
        assertEquals(490, CalculosRuta.caloriasKcal(70, 10_000, 0));
        // 500 m de subida = 5 km más: 70 × 10 × 1,5 × 0,7 = 735 kcal.
        assertEquals(735, CalculosRuta.caloriasKcal(70, 10_000, 500));
    }

    @Test
    public void sinPesoOSinDistanciaNoHayCalorias() {
        assertEquals(-1, CalculosRuta.caloriasKcal(0, 10_000, 0));
        assertEquals(-1, CalculosRuta.caloriasKcal(70, 0, 0));
    }

    @Test
    public void distanciaAlTrazadoEsLaDelSegmentoMasCercano() {
        // Trazado recto hacia el norte por el meridiano -3.5.
        java.util.List<Punto> trazado = java.util.Arrays.asList(
                new Punto(37.000, -3.5, null, null, 0), new Punto(37.010, -3.5, null, null, 0));
        // A mitad de tramo, 0,001° al este (≈ 88,8 m a 37° de latitud).
        assertEquals(88.8, CalculosRuta.distanciaATrazadoM(37.005, -3.499, trazado), 1);
        // Más allá del final: la distancia es al extremo.
        assertEquals(111.2, CalculosRuta.distanciaATrazadoM(37.011, -3.5, trazado), 1);
        // Sobre el trazado.
        assertEquals(0, CalculosRuta.distanciaATrazadoM(37.003, -3.5, trazado), 0.01);
    }

    @Test
    public void sinTrazadoLaDistanciaEsInfinita() {
        assertEquals(Double.MAX_VALUE, CalculosRuta.distanciaATrazadoM(37, -3.5, java.util.Collections.emptyList()), 0);
    }
}
