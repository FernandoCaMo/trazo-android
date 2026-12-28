package io.github.fernandocamo.trazo.ui.comun;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** RM-09: el tiempo de las notas de voz y los vídeos, m:ss. */
public class FormatosTest {

    @Test
    public void minutosYSegundos() {
        assertEquals("0:00", Formatos.minutosSegundos(0));
        assertEquals("0:09", Formatos.minutosSegundos(9_999));
        assertEquals("1:05", Formatos.minutosSegundos(65_000));
        assertEquals("2:00", Formatos.minutosSegundos(120_000));
        assertEquals("0:00", Formatos.minutosSegundos(-500));
    }
}
