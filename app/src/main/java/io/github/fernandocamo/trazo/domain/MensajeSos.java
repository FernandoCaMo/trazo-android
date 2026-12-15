package io.github.fernandocamo.trazo.domain;

import java.util.Locale;

/**
 * Partes del mensaje SOS (RF-20) que no dependen de Android: las coordenadas y el enlace al mapa.
 * Siempre con punto decimal ({@link Locale#ROOT}), porque un «37,1» con coma rompería el enlace.
 */
public final class MensajeSos {

    private MensajeSos() { }

    /** «37.13035, -3.53586»: 5 decimales ≈ 1 m, suficiente para que te encuentren. */
    public static String coordenadas(double lat, double lon) {
        return String.format(Locale.ROOT, "%.5f, %.5f", lat, lon);
    }

    /** Enlace que abre el punto en el mapa de OpenStreetMap con cualquier navegador. */
    public static String enlaceMapa(double lat, double lon) {
        return String.format(Locale.ROOT, "https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=17/%.5f/%.5f",
                lat, lon, lat, lon);
    }

    /** Precisión redondeada a metros (como mínimo 1). */
    public static int precisionM(float precision) {
        return Math.max(1, Math.round(precision));
    }
}
