package io.github.fernandocamo.trazo.data.remote;

import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

/**
 * Errores de red tipificados (RC-11): cada uno tiene su mensaje para el usuario, sin códigos ni
 * trazas. Java puro: se prueba con JUnit.
 */
public enum ErrorRed {
    /** No hay conexión o no se encuentra el servidor (DNS). */
    SIN_RED,
    /** El servidor no responde a tiempo (RC-12: 10 s conexión, 15 s lectura). */
    TIEMPO_AGOTADO,
    /** El servidor responde con un error HTTP (4xx, 5xx). */
    SERVIDOR,
    /** La respuesta llega pero no se puede usar (JSON roto o sin datos válidos). */
    DATOS_NO_VALIDOS;

    /** Clasifica una excepción de Retrofit/OkHttp ({@code onFailure}). */
    public static ErrorRed de(Throwable t) {
        // SocketTimeoutException hereda de InterruptedIOException, igual que el timeout total de OkHttp.
        if (t instanceof InterruptedIOException) return TIEMPO_AGOTADO;
        if (t instanceof UnknownHostException || t instanceof ConnectException) return SIN_RED;
        if (t instanceof JsonParseException || t instanceof IllegalStateException) return DATOS_NO_VALIDOS;
        if (t instanceof SSLException) return SERVIDOR;
        if (t instanceof IOException) return SIN_RED;
        return DATOS_NO_VALIDOS;
    }
}
