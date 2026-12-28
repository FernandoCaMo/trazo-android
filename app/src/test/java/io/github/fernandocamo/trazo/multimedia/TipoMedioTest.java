package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import io.github.fernandocamo.trazo.domain.TipoMedio;

/** RM-14 (criterio e): qué tipos MIME se aceptan de cada contenido que entra. */
public class TipoMedioTest {

    @Test
    public void cadaTipoAceptaSuFamiliaDeMime() {
        assertTrue(TipoMedio.FOTO.acepta("image/jpeg"));
        assertTrue(TipoMedio.FOTO.acepta("image/heif"));
        assertTrue(TipoMedio.FOTO.acepta("IMAGE/PNG"));
        assertTrue(TipoMedio.AUDIO.acepta(TipoMedio.MIME_NOTA));
        assertTrue(TipoMedio.VIDEO.acepta("video/hevc"));
        assertFalse(TipoMedio.FOTO.acepta("application/pdf"));
        assertFalse(TipoMedio.FOTO.acepta("video/mp4"));
        assertFalse(TipoMedio.VIDEO.acepta(null));
    }

    @Test
    public void elTipoSeDeduceDelMime() {
        assertEquals(TipoMedio.FOTO, TipoMedio.de("image/webp"));
        assertEquals(TipoMedio.AUDIO, TipoMedio.de("audio/mp4"));
        assertEquals(TipoMedio.VIDEO, TipoMedio.de("video/mp4"));
        assertNull(TipoMedio.de("application/gpx+xml"));
        assertNull(TipoMedio.de(null));
    }
}
