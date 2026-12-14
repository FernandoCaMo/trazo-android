package io.github.fernandocamo.trazo.domain;

/** Cálculos sobre rutas. En la fase 4 se añaden distancia entre puntos y desnivel. */
public final class CalculosRuta {

    /** Por debajo de esta distancia el ritmo no tiene sentido (saldría enorme o infinito). */
    public static final double DISTANCIA_MINIMA_RITMO_M = 10;

    private CalculosRuta() { }

    /**
     * Ritmo en segundos por kilómetro.
     *
     * @return el ritmo, o -1 si la distancia es demasiado corta para calcularlo
     */
    public static long ritmoSegundosPorKm(double distanciaM, long duracionMs) {
        if (distanciaM < DISTANCIA_MINIMA_RITMO_M || duracionMs <= 0) {
            return -1;
        }
        return Math.round((duracionMs / 1000.0) / (distanciaM / 1000.0));
    }
}
