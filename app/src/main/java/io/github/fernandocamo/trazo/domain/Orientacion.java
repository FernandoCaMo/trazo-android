package io.github.fernandocamo.trazo.domain;

/** Rumbos y puntos cardinales para «Volver al inicio» (RF-14). Ángulos en grados desde el norte, en sentido horario. */
public final class Orientacion {

    /** Número de puntos cardinales que se nombran: N, NE, E, SE, S, SO, O, NO. */
    public static final int PUNTOS_CARDINALES = 8;

    private Orientacion() { }

    /** Lleva un ángulo cualquiera a [0, 360). */
    public static double normalizar(double grados) {
        double r = grados % 360;
        return r < 0 ? r + 360 : r;
    }

    /** Rumbo inicial (respecto al norte geográfico) para ir de 1 a 2 por el círculo máximo. */
    public static double rumboGrados(double lat1, double lon1, double lat2, double lon2) {
        double f1 = Math.toRadians(lat1);
        double f2 = Math.toRadians(lat2);
        double dl = Math.toRadians(lon2 - lon1);
        double y = Math.sin(dl) * Math.cos(f2);
        double x = Math.cos(f1) * Math.sin(f2) - Math.sin(f1) * Math.cos(f2) * Math.cos(dl);
        return normalizar(Math.toDegrees(Math.atan2(y, x)));
    }

    /**
     * Giro de la flecha en pantalla: hacia dónde está el destino respecto a donde apunta el móvil.
     * 0 = de frente; 90 = a la derecha.
     *
     * @param rumbo        rumbo al destino (norte geográfico)
     * @param azimutMovil  hacia dónde apunta el móvil (norte geográfico)
     */
    public static double anguloFlecha(double rumbo, double azimutMovil) {
        return normalizar(rumbo - azimutMovil);
    }

    /** Giro con signo en (−180, 180]: negativo a la izquierda, positivo a la derecha. */
    public static double giro(double anguloFlecha) {
        double a = normalizar(anguloFlecha);
        return a > 180 ? a - 360 : a;
    }

    /** Índice del punto cardinal (0 = N, 1 = NE, … 7 = NO). */
    public static int puntoCardinal(double grados) {
        return (int) Math.round(normalizar(grados) / (360.0 / PUNTOS_CARDINALES)) % PUNTOS_CARDINALES;
    }

    /**
     * Cuánto girar para ir de {@code desde} a {@code hasta} por el camino más corto, en (−180, 180]
     * (RM-16): de 350° a 10° son +20°, no −340°, y la flecha no da la vuelta entera.
     */
    public static double giroMasCorto(double desde, double hasta) {
        double d = normalizar(hasta - desde);
        return d > 180 ? d - 360 : d;
    }
}
