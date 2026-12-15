package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

public class AltimetroBarometricoTest {

    /** Presión de la atmósfera estándar a una altitud (inversa de altitudM). */
    private static double presion(double altitudM) {
        return AltimetroBarometrico.PRESION_ESTANDAR_HPA * Math.pow(1 - altitudM / 44330.0, 5.255);
    }

    @Test
    public void laAltitudEstandarCuadra() {
        assertEquals(0, AltimetroBarometrico.altitudM(1013.25), 0.01);
        assertEquals(1000, AltimetroBarometrico.altitudM(presion(1000)), 0.01);
    }

    @Test
    public void mideUnaSubidaYUnaBajadaConRuido() {
        AltimetroBarometrico a = new AltimetroBarometrico();
        Random ruido = new Random(3);
        // Sube de 800 a 900 m y baja a 850 m, 5 lecturas por segundo con ±0,05 hPa de ruido.
        for (int i = 0; i <= 1000; i++) a.anadir(presion(800 + i * 0.1) + ruido.nextGaussian() * 0.05);
        for (int i = 0; i <= 500; i++) a.anadir(presion(900 - i * 0.1) + ruido.nextGaussian() * 0.05);
        assertEquals(100, a.getSubidaM(), 6);
        assertEquals(50, a.getBajadaM(), 6);
    }

    @Test
    public void elRuidoEnLlanoNoSumaDesnivel() {
        AltimetroBarometrico a = new AltimetroBarometrico();
        Random ruido = new Random(5);
        for (int i = 0; i < 3000; i++) a.anadir(presion(500) + ruido.nextGaussian() * 0.05);
        assertEquals(0, a.getSubidaM(), 0.001);
        assertEquals(0, a.getBajadaM(), 0.001);
    }

    @Test
    public void loQueCambiaDuranteLaPausaNoCuenta() {
        AltimetroBarometrico a = new AltimetroBarometrico();
        for (int i = 0; i < 100; i++) a.anadir(presion(500));
        a.cortarTramo();
        for (int i = 0; i < 100; i++) a.anadir(presion(560)); // en coche durante la pausa
        assertEquals(0, a.getSubidaM(), 0.001);
    }

    @Test
    public void ignoraLecturasImposibles() {
        AltimetroBarometrico a = new AltimetroBarometrico();
        a.anadir(Double.NaN);
        a.anadir(0);
        a.anadir(5000);
        assertFalse(a.tieneDatos());
        a.anadir(1000);
        assertTrue(a.tieneDatos());
    }
}
