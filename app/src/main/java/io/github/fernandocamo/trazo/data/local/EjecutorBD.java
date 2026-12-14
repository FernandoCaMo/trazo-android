package io.github.fernandocamo.trazo.data.local;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hilo único para todas las operaciones de base de datos (regla 5: nada de BD en el hilo
 * principal). Al ser uno solo, las escrituras se ejecutan en el orden en que se piden.
 */
public final class EjecutorBD {

    private static final ExecutorService EJECUTOR = Executors.newSingleThreadExecutor();

    private EjecutorBD() { }

    public static void ejecutar(Runnable tarea) {
        EJECUTOR.execute(tarea);
    }
}
