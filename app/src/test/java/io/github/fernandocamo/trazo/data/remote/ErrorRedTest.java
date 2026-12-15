package io.github.fernandocamo.trazo.data.remote;

import static org.junit.Assert.assertEquals;

import com.google.gson.JsonSyntaxException;

import org.junit.Test;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLHandshakeException;

public class ErrorRedTest {

    @Test
    public void clasificaLasExcepcionesHabitualesDeOkHttpYGson() {
        assertEquals(ErrorRed.TIEMPO_AGOTADO, ErrorRed.de(new SocketTimeoutException("read timed out")));
        assertEquals(ErrorRed.TIEMPO_AGOTADO, ErrorRed.de(new InterruptedIOException("timeout")));
        assertEquals(ErrorRed.SIN_RED, ErrorRed.de(new UnknownHostException("fernandocamo.github.io")));
        assertEquals(ErrorRed.SIN_RED, ErrorRed.de(new ConnectException("failed to connect")));
        assertEquals(ErrorRed.SIN_RED, ErrorRed.de(new IOException("connection reset")));
        assertEquals(ErrorRed.SERVIDOR, ErrorRed.de(new SSLHandshakeException("bad certificate")));
        assertEquals(ErrorRed.DATOS_NO_VALIDOS, ErrorRed.de(new JsonSyntaxException("Expected BEGIN_OBJECT")));
        assertEquals(ErrorRed.DATOS_NO_VALIDOS, ErrorRed.de(new IllegalStateException("Expected a string")));
    }
}
