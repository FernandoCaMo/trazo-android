package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** RM-06 (criterio d): matrices de color de los filtros del recuerdo. */
public class FiltroTest {

    @Test
    public void lasMatricesSonDe4Por5() {
        for (Filtro f : Filtro.values()) assertEquals(20, f.matriz().length);
    }

    @Test
    public void originalNoCambiaElColor() {
        assertArrayEquals(new int[]{12, 130, 240}, Filtro.ORIGINAL.aplicar(12, 130, 240));
    }

    @Test
    public void blancoYNegroDejaLosTresCanalesIgualesYConservaElBlanco() {
        int[] gris = Filtro.BLANCO_Y_NEGRO.aplicar(200, 100, 50);
        assertEquals(gris[0], gris[1]);
        assertEquals(gris[1], gris[2]);
        // 0,213·200 + 0,715·100 + 0,072·50 = 117,7: el verde pesa más (como ColorMatrix.setSaturation(0)).
        assertEquals(118, gris[0]);
        assertArrayEquals(new int[]{255, 255, 255}, Filtro.BLANCO_Y_NEGRO.aplicar(255, 255, 255));
        assertArrayEquals(new int[]{0, 0, 0}, Filtro.BLANCO_Y_NEGRO.aplicar(0, 0, 0));
    }

    @Test
    public void calidoSubeUn10PorCientoElRojoYBajaElAzul() {
        assertArrayEquals(new int[]{110, 100, 90}, Filtro.CALIDO.aplicar(100, 100, 100));
        assertArrayEquals(new int[]{255, 50, 225}, Filtro.CALIDO.aplicar(250, 50, 250)); // el rojo se recorta a 255
    }
}
