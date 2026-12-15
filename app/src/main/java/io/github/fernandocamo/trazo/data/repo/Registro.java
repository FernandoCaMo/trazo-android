package io.github.fernandocamo.trazo.data.repo;

import android.util.Log;

import io.github.fernandocamo.trazo.BuildConfig;

/** Errores al Log solo en debug (regla 9): en la versión publicada no se escribe nada. */
public final class Registro {

    private static final String ETIQUETA = "Trazo";

    private Registro() { }

    public static void aviso(String mensaje) {
        if (BuildConfig.DEBUG) Log.w(ETIQUETA, mensaje);
    }

    public static void error(String mensaje, Throwable causa) {
        if (BuildConfig.DEBUG) Log.e(ETIQUETA, mensaje, causa);
    }
}
