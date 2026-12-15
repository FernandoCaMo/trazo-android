package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ContadorPasosTest {

    @Test
    public void laPrimeraLecturaSoloFijaLaBase() {
        ContadorPasos c = new ContadorPasos();
        assertEquals(0, c.anadirLectura(15_230));
        assertEquals(12, c.anadirLectura(15_242));
        assertEquals(3, c.anadirLectura(15_245));
        assertEquals(15, c.getPasos());
    }

    @Test
    public void losPasosDeLaPausaNoCuentan() {
        ContadorPasos c = new ContadorPasos();
        c.anadirLectura(100);
        c.anadirLectura(150);           // 50 pasos
        c.cortarTramo();                // pausa: se camina hasta 400 sin grabar
        assertEquals(0, c.anadirLectura(400));
        c.anadirLectura(420);           // 20 pasos más
        assertEquals(70, c.getPasos());
    }

    @Test
    public void siElMovilSeReiniciaElTotalBajaYNoSeRestan() {
        ContadorPasos c = new ContadorPasos();
        c.anadirLectura(5_000);
        c.anadirLectura(5_100);
        assertEquals(0, c.anadirLectura(10)); // reinicio: nueva base
        c.anadirLectura(40);
        assertEquals(130, c.getPasos());
    }
}
