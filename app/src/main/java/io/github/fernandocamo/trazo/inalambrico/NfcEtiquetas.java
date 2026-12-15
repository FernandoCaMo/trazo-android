package io.github.fernandocamo.trazo.inalambrico;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.nfc.FormatException;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.nfc.tech.NdefFormatable;
import android.os.Build;
import android.os.Parcelable;

import androidx.annotation.Nullable;

import java.io.IOException;

import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.domain.EnlaceRuta;

/**
 * Etiquetas NFC de los paneles de inicio de sendero (RF-16, RC-20 a RC-22). Llevan un único registro NDEF
 * de tipo URI con {@code trazo://ruta/{id}}:
 * <ul>
 *   <li><b>Leer</b>: al acercar el móvil, Android abre Trazo por el intent-filter NDEF_DISCOVERED
 *       del manifiesto (no hace falta tener la app abierta) y {@link #idDesdeIntent} saca el id.</li>
 *   <li><b>Escribir</b>: la pantalla de escribir activa el modo lector ({@code enableReaderMode}) en
 *       onResume y lo quita en onPause; con la etiqueta, {@link #escribir} graba el mensaje.</li>
 * </ul>
 */
public final class NfcEtiquetas {

    public enum ResultadoEscritura {
        ESCRITA,
        /** Escrita, pero la etiqueta no se puede bloquear. */
        ESCRITA_SIN_BLOQUEAR,
        /** Está bloqueada (solo lectura). */
        SOLO_LECTURA,
        /** No cabe el mensaje. */
        SIN_ESPACIO,
        /** No admite NDEF (p. ej. una tarjeta de transporte). */
        NO_COMPATIBLE,
        /** Se apartó el móvil a mitad o falló la comunicación: hay que volver a acercarla. */
        ERROR
    }

    private NfcEtiquetas() { }

    /** ¿Tiene el móvil NFC? */
    public static boolean disponible(Context c) {
        return NfcAdapter.getDefaultAdapter(c) != null;
    }

    /** ¿Está el NFC activado en Ajustes? */
    public static boolean activado(Context c) {
        NfcAdapter nfc = NfcAdapter.getDefaultAdapter(c);
        return nfc != null && nfc.isEnabled();
    }

    public static NdefMessage mensaje(String idRemoto) {
        return new NdefMessage(NdefRecord.createUri(EnlaceRuta.crear(idRemoto)));
    }

    /**
     * Escribe el mensaje en la etiqueta. Se llama en el hilo del modo lector (no en el principal):
     * la escritura bloquea unos milisegundos.
     *
     * @param bloquear dejarla de solo lectura después (no se puede deshacer)
     */
    public static ResultadoEscritura escribir(Tag etiqueta, NdefMessage mensaje, boolean bloquear) {
        Ndef ndef = Ndef.get(etiqueta);
        if (ndef != null) {
            try {
                ndef.connect();
                if (!ndef.isWritable()) return ResultadoEscritura.SOLO_LECTURA;
                if (ndef.getMaxSize() < mensaje.getByteArrayLength()) return ResultadoEscritura.SIN_ESPACIO;
                ndef.writeNdefMessage(mensaje);
                if (!bloquear) return ResultadoEscritura.ESCRITA;
                return ndef.canMakeReadOnly() && ndef.makeReadOnly()
                        ? ResultadoEscritura.ESCRITA : ResultadoEscritura.ESCRITA_SIN_BLOQUEAR;
            } catch (IOException | FormatException | RuntimeException e) {
                Registro.error("NFC: error al escribir", e);
                return ResultadoEscritura.ERROR;
            } finally {
                cerrar(ndef);
            }
        }
        NdefFormatable formateable = NdefFormatable.get(etiqueta);
        if (formateable != null) { // etiqueta nueva sin formato NDEF
            try {
                formateable.connect();
                if (bloquear) formateable.formatReadOnly(mensaje);
                else formateable.format(mensaje);
                return ResultadoEscritura.ESCRITA;
            } catch (IOException | FormatException | RuntimeException e) {
                Registro.error("NFC: error al formatear", e);
                return ResultadoEscritura.ERROR;
            } finally {
                try {
                    formateable.close();
                } catch (IOException ignorada) {
                    // ya cerrada
                }
            }
        }
        return ResultadoEscritura.NO_COMPATIBLE;
    }

    /**
     * Id de la ruta de un intent que abre la app: una etiqueta NFC (NDEF_DISCOVERED) o un enlace
     * {@code trazo://ruta/…} (VIEW). {@code null} si no es de Trazo.
     */
    @Nullable
    public static String idDesdeIntent(@Nullable Intent intent) {
        if (intent == null) return null;
        String accion = intent.getAction();
        if (!NfcAdapter.ACTION_NDEF_DISCOVERED.equals(accion) && !Intent.ACTION_VIEW.equals(accion)) return null;
        Uri datos = intent.getData();
        String id = datos == null ? null : EnlaceRuta.idDe(datos.toString());
        if (id != null || !NfcAdapter.ACTION_NDEF_DISCOVERED.equals(accion)) return id;
        // Por si el sistema no rellena getData(): se lee el primer registro URI del mensaje.
        for (Parcelable p : mensajes(intent)) {
            if (!(p instanceof NdefMessage)) continue;
            for (NdefRecord r : ((NdefMessage) p).getRecords()) {
                Uri uri = r.toUri();
                if (uri != null) return EnlaceRuta.idDe(uri.toString());
            }
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    private static Parcelable[] mensajes(Intent intent) {
        Parcelable[] m = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage.class)
                : intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES);
        return m == null ? new Parcelable[0] : m;
    }

    private static void cerrar(Ndef ndef) {
        try {
            ndef.close();
        } catch (IOException ignorada) {
            // ya cerrada
        }
    }
}
