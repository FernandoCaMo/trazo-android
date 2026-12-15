package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

public class DetectorPasosTest {

    private static final double G = 9.81;
    private static final long PERIODO_NS = 20_000_000L; // 50 Hz, como SENSOR_DELAY_GAME

    /** Móvil en el bolsillo: gravedad en el eje Y más un vaivén vertical de la frecuencia de paso. */
    private static int caminar(DetectorPasos d, double pasosPorSegundo, double amplitud, double segundos, long t0) {
        int muestras = (int) (segundos * 1e9 / PERIODO_NS);
        Random ruido = new Random(7);
        for (int i = 0; i < muestras; i++) {
            double t = i * PERIODO_NS / 1e9;
            double y = G + amplitud * Math.sin(2 * Math.PI * pasosPorSegundo * t) + ruido.nextGaussian() * 0.15;
            d.anadir(0.3f, (float) y, 0.5f, t0 + i * PERIODO_NS);
        }
        return d.getPasos();
    }

    @Test
    public void cuentaLosPasosAlCaminar() {
        DetectorPasos d = new DetectorPasos();
        int pasos = caminar(d, 1.8, 3.0, 20, 0); // 36 pasos en 20 s
        assertEquals(36, pasos, 3);
    }

    @Test
    public void elMovilQuietoNoDaPasos() {
        DetectorPasos d = new DetectorPasos();
        assertEquals(0, caminar(d, 1.8, 0.0, 20, 0));
    }

    @Test
    public void unaVibracionRapidaNoPasaDeTresPasosPorSegundo() {
        DetectorPasos d = new DetectorPasos();
        int pasos = caminar(d, 12, 4.0, 10, 0); // traqueteo de 12 Hz durante 10 s
        assertTrue("pasos = " + pasos, pasos <= 10 * 1000 / DetectorPasos.INTERVALO_MINIMO_MS + 1);
    }

    @Test
    public void funcionaConMuestrasEspaciadasComoEnElEmulador() {
        // A 10 Hz y con la señal cuadrada (cada lectura se repite hasta la siguiente).
        DetectorPasos d = new DetectorPasos();
        long periodo = 100_000_000L;
        for (int i = 0; i < 200; i++) { // 20 s, un paso cada 0,6 s (3 muestras arriba, 3 abajo)
            float y = (float) (i % 6 < 3 ? G + 3 : G - 3);
            d.anadir(0, y, 0, i * periodo);
        }
        assertEquals(33, d.getPasos(), 3);
    }
}
