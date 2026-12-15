package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

/**
 * Desnivel con el barómetro (RF-22, RS-12). La altitud absoluta depende del tiempo que haga, pero
 * los cambios de presión a lo largo de una ruta sí dan bien el desnivel (0,12 hPa ≈ 1 m), mucho
 * mejor que la altitud del GPS. Las lecturas se suavizan (media exponencial) y solo se suman
 * cambios de {@value #UMBRAL_M} m o más (histéresis). Tras una pausa no se cuenta lo que haya
 * cambiado la presión mientras tanto.
 */
public final class AltimetroBarometrico {

    /** Presión estándar al nivel del mar (hPa). */
    public static final double PRESION_ESTANDAR_HPA = 1013.25;
    public static final double UMBRAL_M = 3;
    /** Peso de cada lectura nueva (a unos 5 lecturas por segundo, ~2 s de memoria). */
    public static final double ALFA = 0.1;
    private static final double PRESION_MINIMA_HPA = 300;
    private static final double PRESION_MAXIMA_HPA = 1100;

    @Nullable private Double suavizada;
    @Nullable private Double referencia;
    private double subidaM;
    private double bajadaM;

    /** Altitud de la atmósfera estándar (la fórmula de {@code SensorManager.getAltitude}). */
    public static double altitudM(double presionHpa) {
        return 44330.0 * (1.0 - Math.pow(presionHpa / PRESION_ESTANDAR_HPA, 1 / 5.255));
    }

    /** Añade una lectura en hPa; las imposibles (sensor roto) se ignoran. */
    public void anadir(double presionHpa) {
        if (Double.isNaN(presionHpa) || presionHpa < PRESION_MINIMA_HPA || presionHpa > PRESION_MAXIMA_HPA) return;
        double altitud = altitudM(presionHpa);
        suavizada = suavizada == null ? altitud : suavizada + ALFA * (altitud - suavizada);
        if (referencia == null) {
            referencia = suavizada;
            return;
        }
        double diferencia = suavizada - referencia;
        if (diferencia >= UMBRAL_M) {
            subidaM += diferencia;
            referencia = suavizada;
        } else if (diferencia <= -UMBRAL_M) {
            bajadaM -= diferencia;
            referencia = suavizada;
        }
    }

    /** Tras una pausa: la siguiente lectura es la nueva referencia. */
    public void cortarTramo() {
        suavizada = null;
        referencia = null;
    }

    public double getSubidaM() {
        return subidaM;
    }

    public double getBajadaM() {
        return bajadaM;
    }

    /** ¿Ha llegado alguna lectura válida? */
    public boolean tieneDatos() {
        return suavizada != null || subidaM > 0 || bajadaM > 0;
    }
}
