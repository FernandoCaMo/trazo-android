package io.github.fernandocamo.trazo.multimedia;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresPermission;

import java.io.File;
import java.io.IOException;

import io.github.fernandocamo.trazo.data.repo.Registro;

/**
 * Nota de voz con {@link MediaRecorder} (RM-08, criterio b): micrófono → AAC en MPEG-4 (.m4a),
 * 44,1 kHz, mono, 64 kbps, hasta 2 minutos. Ya sale comprimida: no hace falta convertirla.
 * La crea y la libera la pantalla de grabación (RM-18): al salir de ella se para y se guarda.
 */
public final class GrabadoraNotas {

    public static final int DURACION_MAXIMA_MS = 120_000;
    static final int MUESTREO_HZ = 44_100;
    static final int BITS_POR_SEGUNDO = 64_000;

    /** La grabación ha llegado a los 2 minutos y se ha parado sola. */
    public interface AlLlegarAlMaximo {
        void alLlegarAlMaximo();
    }

    @Nullable private MediaRecorder grabadora;
    @Nullable private File archivo;
    private long inicio;

    public boolean grabando() {
        return grabadora != null;
    }

    /** Milisegundos desde que empezó, para el contador de la pantalla. */
    public long transcurridoMs() {
        return grabadora == null ? 0 : SystemClock.elapsedRealtime() - inicio;
    }

    /**
     * Empieza a grabar en {@code destino}. Si falla, libera la grabadora, borra el archivo y lanza
     * la excepción: quien llama muestra el mensaje (RM-15).
     */
    @MainThread
    @RequiresPermission(android.Manifest.permission.RECORD_AUDIO)
    public void iniciar(Context context, File destino, AlLlegarAlMaximo alMaximo) throws IOException {
        if (grabadora != null) return;
        MediaRecorder r = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new MediaRecorder(context) : nuevaAntigua();
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC);
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            r.setAudioChannels(1);
            r.setAudioSamplingRate(MUESTREO_HZ);
            r.setAudioEncodingBitRate(BITS_POR_SEGUNDO);
            r.setMaxDuration(DURACION_MAXIMA_MS);
            r.setOutputFile(destino.getAbsolutePath());
            r.setOnInfoListener((mr, que, extra) -> {
                if (que == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                    Registro.medio("Nota de voz: llegó a los 2 minutos");
                    alMaximo.alLlegarAlMaximo();
                }
            });
            r.setOnErrorListener((mr, que, extra) -> Registro.errorMedio("MediaRecorder error " + que + "/" + extra));
            r.prepare();
            r.start();
        } catch (IOException | RuntimeException e) {
            // IllegalStateException (estado equivocado) o RuntimeException si el micrófono está ocupado.
            r.release();
            if (destino.exists() && !destino.delete()) Registro.errorMedio("No se pudo borrar " + destino);
            throw e instanceof IOException ? (IOException) e : new IOException("No se pudo grabar la nota", e);
        }
        grabadora = r;
        archivo = destino;
        inicio = SystemClock.elapsedRealtime();
        Registro.medio("Nota de voz: grabando en " + destino.getName());
    }

    @SuppressWarnings("deprecation") // el constructor sin Context es el único antes de Android 12
    private static MediaRecorder nuevaAntigua() {
        return new MediaRecorder();
    }

    /**
     * Para y libera la grabadora. Devuelve el archivo y su duración, o {@code null} si la nota no
     * llegó a tener sonido (stop() falla si se para enseguida): entonces se borra.
     */
    @Nullable
    @MainThread
    public NotaGrabada parar() {
        MediaRecorder r = grabadora;
        File f = archivo;
        if (r == null || f == null) return null;
        long duracion = Math.min(transcurridoMs(), DURACION_MAXIMA_MS);
        grabadora = null;
        archivo = null;
        boolean ok;
        try {
            r.stop();
            ok = true;
        } catch (RuntimeException e) {
            Registro.errorMedio("La nota no tiene sonido (parada demasiado pronto)", e);
            ok = false;
        } finally {
            r.release();
        }
        if (!ok || f.length() == 0) {
            if (f.exists() && !f.delete()) Registro.errorMedio("No se pudo borrar " + f);
            return null;
        }
        Registro.medio("Nota de voz: " + duracion + " ms, " + f.length() + " B");
        return new NotaGrabada(f, duracion);
    }

    /** RM-18: si la pantalla se cierra a mitad, se guarda lo grabado (mejor que perderlo). */
    @Nullable
    public NotaGrabada liberar() {
        return parar();
    }

    public static final class NotaGrabada {
        public final File archivo;
        public final long duracionMs;

        NotaGrabada(File archivo, long duracionMs) {
            this.archivo = archivo;
            this.duracionMs = duracionMs;
        }
    }
}
