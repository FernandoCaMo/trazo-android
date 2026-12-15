package io.github.fernandocamo.trazo.inalambrico;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class ProtocoloRutaTest {

    private static final byte[] GPX = "<gpx version=\"1.1\"><trk><trkseg/></trk></gpx>".getBytes(StandardCharsets.UTF_8);

    @Test
    public void loEnviadoSeRecibeIgual() throws IOException {
        ByteArrayOutputStream canal = new ByteArrayOutputStream();
        ProtocoloRuta.enviar(canal, GPX);
        assertArrayEquals(GPX, ProtocoloRuta.recibir(new ByteArrayInputStream(canal.toByteArray())));
    }

    @Test
    public void funcionaEntreDosHilosComoUnSocket() throws Exception {
        PipedOutputStream emisor = new PipedOutputStream();
        PipedInputStream receptor = new PipedInputStream(emisor, 64); // búfer pequeño: llega en trozos
        byte[] grande = new byte[100_000];
        Arrays.fill(grande, (byte) 'x');
        Thread hilo = new Thread(() -> {
            try {
                ProtocoloRuta.enviar(emisor, grande);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        hilo.start();
        assertArrayEquals(grande, ProtocoloRuta.recibir(receptor));
        hilo.join();
    }

    @Test
    public void confirmacion() throws IOException {
        ByteArrayOutputStream canal = new ByteArrayOutputStream();
        ProtocoloRuta.confirmar(canal, true);
        ProtocoloRuta.confirmar(canal, false);
        ByteArrayInputStream entrada = new ByteArrayInputStream(canal.toByteArray());
        assertTrue(ProtocoloRuta.leerConfirmacion(entrada));
        assertFalse(ProtocoloRuta.leerConfirmacion(entrada));
    }

    @Test(expected = EOFException.class)
    public void sinConfirmacionEsUnError() throws IOException {
        ProtocoloRuta.leerConfirmacion(new ByteArrayInputStream(new byte[0]));
    }

    @Test(expected = ProtocoloRuta.FormatoNoValidoException.class)
    public void rechazaOtrasCabeceras() throws IOException {
        ByteArrayOutputStream canal = new ByteArrayOutputStream();
        new DataOutputStream(canal).writeUTF("HOLA");
        ProtocoloRuta.recibir(new ByteArrayInputStream(canal.toByteArray()));
    }

    @Test
    public void rechazaLongitudesImposiblesSinReservarMemoria() throws IOException {
        for (int longitud : new int[] {0, -5, ProtocoloRuta.TAMANO_MAXIMO + 1, Integer.MAX_VALUE}) {
            ByteArrayOutputStream canal = new ByteArrayOutputStream();
            DataOutputStream d = new DataOutputStream(canal);
            d.writeUTF(ProtocoloRuta.MAGIA);
            d.writeByte(ProtocoloRuta.VERSION);
            d.writeInt(longitud);
            try {
                ProtocoloRuta.recibir(new ByteArrayInputStream(canal.toByteArray()));
                fail("Aceptó la longitud " + longitud);
            } catch (ProtocoloRuta.FormatoNoValidoException esperado) {
                // bien
            }
        }
    }

    @Test(expected = ProtocoloRuta.FormatoNoValidoException.class)
    public void rechazaOtraVersion() throws IOException {
        ByteArrayOutputStream canal = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(canal);
        d.writeUTF(ProtocoloRuta.MAGIA);
        d.writeByte(99);
        d.writeInt(3);
        d.write(new byte[3]);
        ProtocoloRuta.recibir(new ByteArrayInputStream(canal.toByteArray()));
    }

    @Test(expected = EOFException.class)
    public void unEnvioCortadoAMitadEsUnError() throws IOException {
        ByteArrayOutputStream canal = new ByteArrayOutputStream();
        ProtocoloRuta.enviar(canal, GPX);
        byte[] cortado = Arrays.copyOf(canal.toByteArray(), canal.size() - 10);
        ProtocoloRuta.recibir(new ByteArrayInputStream(cortado));
    }
}
