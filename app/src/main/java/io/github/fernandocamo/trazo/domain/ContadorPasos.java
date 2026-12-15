package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

/**
 * Pasos de una grabación a partir del contador del sistema (TYPE_STEP_COUNTER), que da el total
 * de pasos desde que se encendió el móvil. La primera lectura (y la primera tras una pausa) solo
 * fija la base: no se cuentan los pasos dados antes de iniciar ni durante la pausa. Si el total
 * baja (el móvil se ha reiniciado), se toma como nueva base.
 */
public final class ContadorPasos {

    @Nullable private Float base;
    private int pasos;

    /** Añade una lectura del contador del sistema y devuelve los pasos nuevos que aporta. */
    public int anadirLectura(float totalSistema) {
        if (base == null || totalSistema < base) {
            base = totalSistema;
            return 0;
        }
        int nuevos = Math.round(totalSistema - base);
        base = totalSistema;
        pasos += nuevos;
        return nuevos;
    }

    /** Tras una pausa: la siguiente lectura es la nueva base. */
    public void cortarTramo() {
        base = null;
    }

    public int getPasos() {
        return pasos;
    }
}
