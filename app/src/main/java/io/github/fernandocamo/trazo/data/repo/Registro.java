package io.github.fernandocamo.trazo.data.repo;

import android.util.Log;

import io.github.fernandocamo.trazo.BuildConfig;

/** Errores al Log solo en debug (regla 9): en la versión publicada no se escribe nada. */
public final class Registro {

    private static final String ETIQUETA = "Trazo";
    /** RM-15: todo lo multimedia se filtra en Logcat con {@code tag:TrazoMedia}. */
    public static final String ETIQUETA_MEDIA = "TrazoMedia";

    private Registro() { }

    /** Trazas de funcionamiento (p. ej. registrar y liberar sensores), para comprobarlo con logcat. */
    public static void info(String mensaje) {
        if (BuildConfig.DEBUG) Log.i(ETIQUETA, mensaje);
    }

    public static void aviso(String mensaje) {
        if (BuildConfig.DEBUG) Log.w(ETIQUETA, mensaje);
    }

    public static void error(String mensaje, Throwable causa) {
        if (BuildConfig.DEBUG) Log.e(ETIQUETA, mensaje, causa);
    }

    /** Estados del reproductor, tiempos y tamaños de las conversiones (criterio h). */
    public static void medio(String mensaje) {
        if (BuildConfig.DEBUG) Log.i(ETIQUETA_MEDIA, mensaje);
    }

    public static void errorMedio(String mensaje, Throwable causa) {
        if (BuildConfig.DEBUG) Log.e(ETIQUETA_MEDIA, mensaje, causa);
    }

    public static void errorMedio(String mensaje) {
        if (BuildConfig.DEBUG) Log.e(ETIQUETA_MEDIA, mensaje);
    }
}
