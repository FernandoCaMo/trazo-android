package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/** A-03 (criterio d): recuerdo de 1.080 × 1.080 con el filtro aplicado y la banda de la marca de agua. */
@RunWith(AndroidJUnit4.class)
public class RecuerdoTest {

    /** Foto apaisada: mitad izquierda azul, centro naranja, mitad derecha verde. */
    private static Bitmap foto() {
        Bitmap b = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.rgb(200, 120, 60)); // naranja
        for (int y = 0; y < 1200; y++) {
            for (int x = 0; x < 200; x++) b.setPixel(x, y, Color.BLUE);             // se recorta
            for (int x = 1400; x < 1600; x++) b.setPixel(x, y, Color.GREEN);        // se recorta
        }
        return b;
    }

    @Test
    public void elRecuerdoEsCuadradoYSoloTieneElCentroDeLaFoto() {
        Bitmap r = Recuerdo.dibujar(foto(), Filtro.ORIGINAL, "Los Cahorros de Monachil", "7,5 km · +350 m · 14/12/2026", 1080);
        assertEquals(1080, r.getWidth());
        assertEquals(1080, r.getHeight());
        // Los laterales azul y verde quedan fuera del cuadrado central (x de 200 a 1400).
        assertEquals(Color.rgb(200, 120, 60), r.getPixel(5, 100) | 0xFF000000);
        assertEquals(Color.rgb(200, 120, 60), r.getPixel(1074, 100) | 0xFF000000);
    }

    @Test
    public void blancoYNegroDejaLaFotoEnGris() {
        Bitmap r = Recuerdo.dibujar(foto(), Filtro.BLANCO_Y_NEGRO, "Torcal", "3,1 km · +80 m · 1/1/2027", 1080);
        int p = r.getPixel(540, 300);
        assertEquals(Color.red(p), Color.green(p), 1);
        assertEquals(Color.green(p), Color.blue(p), 1);
    }

    @Test
    public void calidoSubeElRojoYBajaElAzul() {
        Bitmap r = Recuerdo.dibujar(foto(), Filtro.CALIDO, "Torcal", "3,1 km", 1080);
        int p = r.getPixel(540, 300);
        assertEquals(220, Color.red(p), 1);   // 200 · 1,1
        assertEquals(120, Color.green(p), 1);
        assertEquals(54, Color.blue(p), 1);   // 60 · 0,9
    }

    @Test
    public void laBandaDeLaMarcaDeAguaOscureceLaParteDeAbajo() {
        Bitmap r = Recuerdo.dibujar(foto(), Filtro.ORIGINAL, "Torcal", "3,1 km", 1080);
        int arriba = r.getPixel(1070, 300);
        int banda = r.getPixel(1070, 1075); // borde derecho de la banda: sin texto
        assertTrue(Color.red(banda) < Color.red(arriba) * 0.6);
    }
}
