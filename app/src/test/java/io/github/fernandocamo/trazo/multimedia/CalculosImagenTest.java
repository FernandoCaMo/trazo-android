package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Criterios c y d: cuentas del procesado de fotos (docs/diseno-ud5.md, apartados 2.3, 5.1 y 5.2). */
public class CalculosImagenTest {

    @Test
    public void elMuestreoEsLaMayorPotenciaDe2QueNoBajaDel_ladoMaximo() {
        // Foto de 12 Mpx (4032 × 3024): con 2 queda en 2016 px; con 4 bajaría a 1008, menos de 1600.
        assertEquals(2, CalculosImagen.calcularMuestreo(4032, 3024, 1600));
        assertEquals(2, CalculosImagen.calcularMuestreo(3024, 4032, 1600)); // vertical, igual
        // 50 Mpx (8160 × 6120): factor 4 → 2040 px, 16 veces menos memoria que sin muestreo.
        assertEquals(4, CalculosImagen.calcularMuestreo(8160, 6120, 1600));
        assertEquals(1, CalculosImagen.calcularMuestreo(3199, 2000, 1600));
        assertEquals(2, CalculosImagen.calcularMuestreo(3200, 2000, 1600));
    }

    @Test
    public void unaFotoPequenaNoSeMuestreaNiSeAgranda() {
        assertEquals(1, CalculosImagen.calcularMuestreo(800, 600, 1600));
        assertArrayEquals(new int[]{800, 600}, CalculosImagen.tamanoMaximo(800, 600, 1600));
        assertArrayEquals(new int[]{1600, 1200}, CalculosImagen.tamanoMaximo(1600, 1200, 1600));
    }

    @Test
    public void dimensionesImposiblesNoRompenLaCuenta() {
        assertEquals(1, CalculosImagen.calcularMuestreo(0, 0, 1600));
        assertEquals(1, CalculosImagen.calcularMuestreo(-1, 300, 1600));
        assertEquals(1, CalculosImagen.muestreoParaLadoMenor(0, 10, 1080));
    }

    @Test
    public void elTamanoFinalTieneElLadoMayorEn1600SinDeformar() {
        assertArrayEquals(new int[]{1600, 1200}, CalculosImagen.tamanoMaximo(2016, 1512, 1600));
        assertArrayEquals(new int[]{1200, 1600}, CalculosImagen.tamanoMaximo(1512, 2016, 1600));
        assertArrayEquals(new int[]{1600, 900}, CalculosImagen.tamanoMaximo(4000, 2250, 1600)); // 16:9
    }

    @Test
    public void elRecorteEsElCuadradoCentral() {
        assertArrayEquals(new int[]{500, 0, 3000}, CalculosImagen.recorteCuadrado(4000, 3000));
        assertArrayEquals(new int[]{0, 500, 3000}, CalculosImagen.recorteCuadrado(3000, 4000));
        assertArrayEquals(new int[]{0, 0, 1080}, CalculosImagen.recorteCuadrado(1080, 1080));
    }

    @Test
    public void paraElRecuerdoElLadoMenorNoBajaDe1080() {
        assertEquals(2, CalculosImagen.muestreoParaLadoMenor(4032, 3024, 1080)); // 1512 ≥ 1080
        assertEquals(1, CalculosImagen.muestreoParaLadoMenor(1600, 1200, 1080));
        assertEquals(4, CalculosImagen.muestreoParaLadoMenor(8160, 6120, 1080)); // 1530
    }

    @Test
    public void laOrientacionExifSeConvierteEnGrados() {
        assertEquals(0, CalculosImagen.gradosExif(1));
        assertEquals(180, CalculosImagen.gradosExif(3));
        assertEquals(90, CalculosImagen.gradosExif(6));
        assertEquals(270, CalculosImagen.gradosExif(8));
        assertEquals(0, CalculosImagen.gradosExif(0)); // sin dato
    }
}
