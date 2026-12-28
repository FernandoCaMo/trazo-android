package io.github.fernandocamo.trazo.multimedia;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.io.IOException;

import io.github.fernandocamo.trazo.data.repo.Registro;

/**
 * Reproductor de notas de voz con {@link MediaPlayer} (RM-09, RM-10, criterios e y g). Sigue su
 * máquina de estados con los tres listeners (preparado, fin y error), pide el foco de audio y
 * pausa la nota si otra app lo toma (una llamada) o si se desconectan los auriculares.
 * Una sola nota a la vez. La pantalla lo libera en {@code onStop} (RM-18).
 */
public final class ReproductorNotas {

    /** Cada cuánto se avisa del progreso para mover la barra. */
    static final long REFRESCO_MS = 200;

    /** Lo que la pantalla tiene que pintar. Siempre en el hilo principal. */
    public interface Eventos {
        void alPreparar(long idNota, int duracionMs);

        void alAvanzar(long idNota, int posicionMs);

        /** Reproduciendo ({@code true}) o en pausa. */
        void alCambiarEstado(long idNota, boolean reproduciendo);

        void alTerminar(long idNota);

        void alFallar(long idNota);
    }

    private final Context app;
    private final AudioManager audio;
    private final Eventos eventos;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private final AudioAttributes atributos = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build();
    private final AudioFocusRequest peticionFoco;

    @Nullable private MediaPlayer reproductor;
    private long idActual = -1;
    private boolean preparado;
    private boolean recibiendoRuido;

    /** RM-10: otra app toma el audio (llamada, otra música) → pausa. */
    private final AudioManager.OnAudioFocusChangeListener alCambiarFoco = cambio -> {
        if (cambio == AudioManager.AUDIOFOCUS_LOSS || cambio == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                || cambio == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            Registro.medio("Foco de audio perdido (" + cambio + "): pausa");
            pausar();
        }
    };

    /** RM-10: auriculares desconectados → pausa, para que la nota no suene de golpe por el altavoz. */
    private final BroadcastReceiver alHacerRuido = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())) {
                Registro.medio("Auriculares desconectados: pausa");
                pausar();
            }
        }
    };

    private final Runnable progreso = new Runnable() {
        @Override
        public void run() {
            MediaPlayer mp = reproductor;
            if (mp == null || !preparado) return;
            try {
                eventos.alAvanzar(idActual, mp.getCurrentPosition());
                if (mp.isPlaying()) hilo.postDelayed(this, REFRESCO_MS);
            } catch (IllegalStateException e) {
                Registro.errorMedio("Progreso en estado equivocado", e);
            }
        }
    };

    public ReproductorNotas(Context context, Eventos eventos) {
        this.app = context.getApplicationContext();
        this.audio = ContextCompat.getSystemService(app, AudioManager.class);
        this.eventos = eventos;
        peticionFoco = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(atributos)
                .setOnAudioFocusChangeListener(alCambiarFoco, hilo)
                .build();
    }

    public long getIdActual() { return idActual; }

    public boolean reproduciendo() {
        try {
            return reproductor != null && preparado && reproductor.isPlaying();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    /**
     * Pulsar el botón de una nota: si es la que suena, pausa o reanuda; si es otra, la prepara de
     * forma asíncrona (no bloquea la interfaz) y empieza al estar lista.
     */
    @MainThread
    public void alternar(long idNota, Uri uri) {
        if (idNota == idActual && reproductor != null) {
            if (reproduciendo()) pausar();
            else if (preparado) reanudar();
            return;
        }
        liberar();
        idActual = idNota;
        MediaPlayer mp = new MediaPlayer();
        reproductor = mp;
        mp.setAudioAttributes(atributos);
        mp.setOnPreparedListener(listo -> {                      // Prepared
            preparado = true;
            Registro.medio("MediaPlayer preparado: " + listo.getDuration() + " ms");
            eventos.alPreparar(idNota, listo.getDuration());
            reanudar();
        });
        mp.setOnCompletionListener(fin -> {                     // PlaybackCompleted
            Registro.medio("MediaPlayer: fin de la nota");
            hilo.removeCallbacks(progreso);
            soltarFoco();
            eventos.alTerminar(idNota);
        });
        mp.setOnErrorListener((err, que, extra) -> {            // Error
            Registro.errorMedio("MediaPlayer error " + que + "/" + extra);
            liberar();
            eventos.alFallar(idNota);
            return true; // gestionado: no se llama a OnCompletion
        });
        try {
            mp.setDataSource(app, uri);
            mp.prepareAsync();                                  // Preparing
        } catch (IOException | IllegalStateException | IllegalArgumentException | SecurityException e) {
            Registro.errorMedio("No se pudo abrir la nota " + uri, e);
            liberar();
            eventos.alFallar(idNota);
        }
    }

    /** Mover la barra: salta a esa posición. */
    @MainThread
    public void saltarA(long idNota, int posicionMs) {
        if (idNota != idActual || reproductor == null || !preparado) return;
        try {
            reproductor.seekTo(posicionMs);
            eventos.alAvanzar(idNota, posicionMs);
        } catch (IllegalStateException e) {
            Registro.errorMedio("seekTo en estado equivocado", e);
        }
    }

    @MainThread
    public void pausar() {
        if (!reproduciendo()) return;
        try {
            reproductor.pause();                                // Paused
        } catch (IllegalStateException e) {
            Registro.errorMedio("pause en estado equivocado", e);
        }
        hilo.removeCallbacks(progreso);
        dejarDeEscucharRuido();
        soltarFoco();
        eventos.alCambiarEstado(idActual, false);
    }

    private void reanudar() {
        if (reproductor == null || !preparado) return;
        if (audio != null && audio.requestAudioFocus(peticionFoco) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            Registro.medio("Foco de audio denegado: no se reproduce");
            eventos.alCambiarEstado(idActual, false);
            return;
        }
        try {
            reproductor.start();                                // Started
        } catch (IllegalStateException e) {
            Registro.errorMedio("start en estado equivocado", e);
            eventos.alFallar(idActual);
            liberar();
            return;
        }
        escucharRuido();
        hilo.post(progreso);
        eventos.alCambiarEstado(idActual, true);
    }

    /** RM-18: release() y se suelta el foco. Se puede llamar las veces que haga falta. */
    @MainThread
    public void liberar() {
        hilo.removeCallbacks(progreso);
        dejarDeEscucharRuido();
        soltarFoco();
        if (reproductor != null) {
            long id = idActual;
            reproductor.release();                              // End
            reproductor = null;
            Registro.medio("MediaPlayer liberado");
            if (preparado) eventos.alCambiarEstado(id, false);
        }
        preparado = false;
        idActual = -1;
    }

    private void soltarFoco() {
        if (audio != null) audio.abandonAudioFocusRequest(peticionFoco);
    }

    private void escucharRuido() {
        if (recibiendoRuido) return;
        ContextCompat.registerReceiver(app, alHacerRuido, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        recibiendoRuido = true;
    }

    private void dejarDeEscucharRuido() {
        if (!recibiendoRuido) return;
        app.unregisterReceiver(alHacerRuido);
        recibiendoRuido = false;
    }
}
