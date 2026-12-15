package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Locale;

public class MensajeSosTest {

    @Test
    public void lasCoordenadasLlevanPuntoDecimalAunqueElMovilEsteEnEspanol() {
        Locale anterior = Locale.getDefault();
        Locale.setDefault(new Locale("es", "ES"));
        try {
            assertEquals("37.13035, -3.53586", MensajeSos.coordenadas(37.130348, -3.535862));
            assertEquals("https://www.openstreetmap.org/?mlat=37.13035&mlon=-3.53586#map=17/37.13035/-3.53586",
                    MensajeSos.enlaceMapa(37.130348, -3.535862));
        } finally {
            Locale.setDefault(anterior);
        }
    }

    @Test
    public void laPrecisionSeRedondeaYNuncaEsCero() {
        assertEquals(12, MensajeSos.precisionM(11.6f));
        assertEquals(1, MensajeSos.precisionM(0.2f));
    }
}
