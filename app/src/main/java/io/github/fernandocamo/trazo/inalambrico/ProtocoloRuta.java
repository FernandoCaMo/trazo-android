package io.github.fernandocamo.trazo.inalambrico;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Formato de una ruta enviada por Bluetooth (RC-17). Java puro: se prueba con JUnit sobre
 * tuberías en memoria.
 * <pre>
 *  emisor → receptor:  "TRAZO-RUTA" (UTF modificado) · versión (byte) · longitud (int) · GPX (bytes)
 *  receptor → emisor:  1 si la ruta se guardó, 0 si no
 * </pre>
 * El GPX es el mismo que se exporta en Mis rutas, así que el receptor lo lee con el lector de GPX
 * de siempre. La longitud va delante para que el receptor sepa cuándo ha llegado todo y pueda
 * rechazar envíos enormes sin leerlos.
 */
public final class ProtocoloRuta {

    public static final String MAGIA = "TRAZO-RUTA";
    public static final int VERSION = 1;
    /** El mismo límite que al importar un GPX (una ruta de un día ocupa alrededor de 1 MB). */
    public static final int TAMANO_MAXIMO = 20 * 1024 * 1024;
    private static final int CONFIRMADO = 1;
    private static final int RECHAZADO = 0;

    /** Lo recibido no sigue el formato. */
    public static final class FormatoNoValidoException extends IOException {
        public FormatoNoValidoException(String mensaje) {
            super(mensaje);
        }
    }

    private ProtocoloRuta() { }

    public static void enviar(OutputStream salida, byte[] gpx) throws IOException {
        if (gpx.length == 0 || gpx.length > TAMANO_MAXIMO) throw new IllegalArgumentException("Tamaño: " + gpx.length);
        DataOutputStream datos = new DataOutputStream(salida);
        datos.writeUTF(MAGIA);
        datos.writeByte(VERSION);
        datos.writeInt(gpx.length);
        datos.write(gpx);
        datos.flush();
    }

    /** Lee una ruta completa. Bloquea hasta que llega o se corta la conexión. */
    public static byte[] recibir(InputStream entrada) throws IOException {
        DataInputStream datos = new DataInputStream(entrada);
        String magia;
        try {
            magia = datos.readUTF();
        } catch (java.io.UTFDataFormatException e) {
            throw new FormatoNoValidoException("Cabecera no válida");
        }
        if (!MAGIA.equals(magia)) throw new FormatoNoValidoException("No es una ruta de Trazo");
        int version = datos.readUnsignedByte();
        if (version != VERSION) throw new FormatoNoValidoException("Versión no admitida: " + version);
        int longitud = datos.readInt();
        if (longitud <= 0 || longitud > TAMANO_MAXIMO) throw new FormatoNoValidoException("Longitud no válida: " + longitud);
        byte[] gpx = new byte[longitud];
        datos.readFully(gpx); // EOFException si se corta a mitad
        return gpx;
    }

    public static void confirmar(OutputStream salida, boolean guardada) throws IOException {
        salida.write(guardada ? CONFIRMADO : RECHAZADO);
        salida.flush();
    }

    /** @return {@code true} si el receptor guardó la ruta */
    public static boolean leerConfirmacion(InputStream entrada) throws IOException {
        int b = entrada.read();
        if (b < 0) throw new EOFException("Sin confirmación");
        return b == CONFIRMADO;
    }
}
