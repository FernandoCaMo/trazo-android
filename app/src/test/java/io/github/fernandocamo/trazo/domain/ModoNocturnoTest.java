package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ModoNocturnoTest {

    @Test
    public void seOscureceConPocaLuzYVuelveConMucha() {
        ModoNocturno m = new ModoNocturno(false);
        assertFalse(m.actualizar(800));
        assertTrue(m.actualizar(4));
        assertTrue(m.actualizar(30));   // entre los dos umbrales: sigue nocturno (sin parpadeo)
        assertFalse(m.actualizar(120));
        assertFalse(m.actualizar(30));  // y al revés: sigue claro
    }
}
