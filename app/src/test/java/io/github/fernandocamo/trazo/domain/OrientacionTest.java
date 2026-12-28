package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class OrientacionTest {

    @Test
    public void rumbosDeLosPuntosCardinales() {
        assertEquals(0, Orientacion.rumboGrados(37, -3.5, 37.01, -3.5), 0.1);   // norte
        assertEquals(90, Orientacion.rumboGrados(37, -3.5, 37, -3.49), 0.1);    // este
        assertEquals(180, Orientacion.rumboGrados(37, -3.5, 36.99, -3.5), 0.1); // sur
        assertEquals(270, Orientacion.rumboGrados(37, -3.5, 37, -3.51), 0.1);   // oeste
    }

    @Test
    public void laFlechaSeGiraSegunHaciaDondeMiraElMovil() {
        // El inicio está al este (90°) y el móvil apunta al norte: flecha a la derecha.
        assertEquals(90, Orientacion.anguloFlecha(90, 0), 1e-9);
        // El móvil ya apunta al este: flecha de frente.
        assertEquals(0, Orientacion.anguloFlecha(90, 90), 1e-9);
        // Inicio al norte (10°) y móvil al 350°: 20° a la derecha, pasando por el norte.
        assertEquals(20, Orientacion.anguloFlecha(10, 350), 1e-9);
        assertEquals(-20, Orientacion.giro(Orientacion.anguloFlecha(350, 10)), 1e-9);
    }

    @Test
    public void puntosCardinales() {
        assertEquals(0, Orientacion.puntoCardinal(0));
        assertEquals(0, Orientacion.puntoCardinal(359));
        assertEquals(1, Orientacion.puntoCardinal(45));
        assertEquals(2, Orientacion.puntoCardinal(100));
        assertEquals(4, Orientacion.puntoCardinal(181));
        assertEquals(7, Orientacion.puntoCardinal(-40));
    }

    @Test
    public void elFiltroDeLaBrujulaNoSeVaAlSurAlPasarPorElNorte() {
        FiltroAngulo f = new FiltroAngulo(0.5);
        f.filtrar(350);
        double a = f.filtrar(10);
        assertEquals(0, Orientacion.giro(a), 0.5); // la media de 350 y 10 es 0, no 180
    }

    @Test
    public void elFiltroDeLaBrujulaSuaviza() {
        FiltroAngulo f = new FiltroAngulo(0.15);
        f.filtrar(0);
        double tras1 = f.filtrar(90);
        assertEquals(true, tras1 > 0 && tras1 < 30); // no salta de golpe
        for (int i = 0; i < 60; i++) f.filtrar(90);
        assertEquals(90, f.filtrar(90), 0.5);        // y llega
    }

    /** Fase 8 (RM-16): la flecha gira por el camino más corto, sin dar la vuelta al pasar por el norte. */
    @Test
    public void elGiroDeLaFlechaVaPorElCaminoMasCorto() {
        assertEquals(20, Orientacion.giroMasCorto(350, 10), 1e-9);
        assertEquals(-20, Orientacion.giroMasCorto(10, 350), 1e-9);
        assertEquals(180, Orientacion.giroMasCorto(0, 180), 1e-9);
        assertEquals(0, Orientacion.giroMasCorto(90, 450), 1e-9);  // la rotación de una vista puede pasar de 360
        assertEquals(-90, Orientacion.giroMasCorto(720, 270), 1e-9);
    }
}
