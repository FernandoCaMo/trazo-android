package io.github.fernandocamo.trazo.data.repo;

import androidx.annotation.Nullable;

/**
 * Respuesta de una operación en segundo plano. Se llama desde el hilo de la BD: el ViewModel
 * la pasa a la interfaz con {@code postValue}.
 */
public interface Resultado<T> {

    void exito(@Nullable T valor);

    /** Algo ha fallado. El detalle ya está en el Log (solo en debug); la interfaz da un mensaje claro. */
    void error();

    /** Para tareas de fondo cuyo resultado no cambia la pantalla (p. ej. guardar trazados con Wi-Fi). */
    static <T> Resultado<T> ignorar() {
        return new Resultado<>() {
            @Override
            public void exito(@Nullable T valor) { }

            @Override
            public void error() { }
        };
    }
}
