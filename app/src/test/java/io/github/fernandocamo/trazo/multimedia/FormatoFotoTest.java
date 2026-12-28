package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** RM-03 (criterio c): WebP desde Android 11 y JPEG en Android 8, 9 y 10, siempre con calidad 80. */
public class FormatoFotoTest {

    @Test
    public void elFormatoDependeDeLaVersionDeAndroid() {
        assertEquals(FormatoFoto.JPEG, FormatoFoto.para(26)); // Android 8.0, minSdk
        assertEquals(FormatoFoto.JPEG, FormatoFoto.para(29)); // Android 10: WEBP_LOSSY no existe
        assertEquals(FormatoFoto.WEBP, FormatoFoto.para(30)); // Android 11
        assertEquals(FormatoFoto.WEBP, FormatoFoto.para(35));
    }

    @Test
    public void cadaFormatoTieneSuTipoMimeYSuExtension() {
        assertEquals("image/webp", FormatoFoto.WEBP.getMime());
        assertEquals(".webp", FormatoFoto.WEBP.getExtension());
        assertEquals("image/jpeg", FormatoFoto.JPEG.getMime());
        assertEquals(".jpg", FormatoFoto.JPEG.getExtension());
        assertEquals(80, FormatoFoto.CALIDAD);
    }
}
