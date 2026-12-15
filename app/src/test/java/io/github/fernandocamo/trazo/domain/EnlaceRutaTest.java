package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class EnlaceRutaTest {

    @Test
    public void creaYLeeElEnlace() {
        String enlace = EnlaceRuta.crear("rio-chillar");
        assertEquals("trazo://ruta/rio-chillar", enlace);
        assertEquals("rio-chillar", EnlaceRuta.idDe(enlace));
    }

    @Test
    public void aceptaMayusculasEnElEsquemaYBarraFinal() {
        assertEquals("cerrada-utrero", EnlaceRuta.idDe("TRAZO://Ruta/cerrada-utrero/"));
        assertEquals("torcal-verde", EnlaceRuta.idDe("  trazo://ruta/torcal-verde \n"));
    }

    @Test
    public void rechazaEnlacesQueNoSonDeTrazo() {
        assertNull(EnlaceRuta.idDe(null));
        assertNull(EnlaceRuta.idDe("https://ruta/rio-chillar"));
        assertNull(EnlaceRuta.idDe("trazo://ruta/"));
        assertNull(EnlaceRuta.idDe("trazo://otra/rio-chillar"));
        assertNull(EnlaceRuta.idDe("trazo://ruta/../../etc"));
        assertNull(EnlaceRuta.idDe("trazo://ruta/Rio Chillar"));
        assertNull(EnlaceRuta.idDe("trazo://ruta/a?b=1"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void noCreaEnlacesConIdsRaros() {
        EnlaceRuta.crear("x'; DROP TABLE rutas;--");
    }
}
