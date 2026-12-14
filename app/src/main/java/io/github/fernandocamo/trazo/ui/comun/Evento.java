package io.github.fernandocamo.trazo.ui.comun;

import androidx.annotation.Nullable;

/**
 * Aviso de un solo uso a través de LiveData (un Snackbar, por ejemplo). Al girar la pantalla
 * el observador recibe el último valor otra vez; con {@link #consumir()} solo se muestra una vez.
 */
public final class Evento<T> {

    private final T contenido;
    private boolean consumido;

    public Evento(T contenido) {
        this.contenido = contenido;
    }

    /** El contenido la primera vez; después, {@code null}. */
    @Nullable
    public synchronized T consumir() {
        if (consumido) return null;
        consumido = true;
        return contenido;
    }
}
