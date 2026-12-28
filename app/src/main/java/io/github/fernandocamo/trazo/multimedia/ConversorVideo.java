package io.github.fernandocamo.trazo.multimedia;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.annotation.WorkerThread;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.effect.Presentation;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.Transformer;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

import io.github.fernandocamo.trazo.data.repo.Registro;

/**
 * Reduce los vídeos de la cámara a 720p, H.264 y AAC con Media3 Transformer (RM-12, criterio c),
 * formatos que cualquier móvil desde Android 8 reproduce. Transformer trabaja en segundo plano y
 * avisa con su listener; se arranca desde el hilo principal (necesita un Looper).
 */
@OptIn(markerClass = UnstableApi.class)
public final class ConversorVideo {

    /** Lado menor del vídeo guardado: 720p en vertical y en horizontal. */
    public static final int LADO_MENOR = 720;

    /** Dimensiones, giro y duración de un vídeo, leídos con {@link MediaMetadataRetriever}. */
    public static final class Datos {
        public final int ancho;
        public final int alto;
        public final long duracionMs;
        @Nullable public final String mime;

        Datos(int ancho, int alto, long duracionMs, @Nullable String mime) {
            this.ancho = ancho;
            this.alto = alto;
            this.duracionMs = duracionMs;
            this.mime = mime;
        }

        public int ladoMenor() {
            return Math.min(ancho, alto);
        }
    }

    public interface AlConvertir {
        void alTerminar(File salida, Datos datos, long msConversion);

        void alFallar(FalloMedio motivo, @Nullable Throwable causa);
    }

    private final Context app;
    private final Handler hiloPrincipal = new Handler(Looper.getMainLooper());
    @Nullable private Transformer enCurso;

    public ConversorVideo(Context context) {
        this.app = context.getApplicationContext();
    }

    /**
     * Lee los datos de un vídeo (RM-14: si no tiene pista de vídeo, no es un vídeo). En segundo
     * plano: abre el archivo.
     */
    @WorkerThread
    public Datos leer(Uri uri) throws FalloMedio.Excepcion {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(app, uri);
            if (!"yes".equals(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO))) {
                throw new FalloMedio.FormatoNoSoportadoException("Sin pista de vídeo: " + uri);
            }
            int ancho = entero(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            int alto = entero(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            int giro = entero(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION));
            long duracion = entero(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            String mime = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE);
            boolean girado = giro == 90 || giro == 270;
            return new Datos(girado ? alto : ancho, girado ? ancho : alto, duracion, mime);
        } catch (IllegalArgumentException | SecurityException e) {
            // setDataSource lanza IllegalArgumentException si el archivo no es un vídeo que el móvil sepa leer.
            throw new FalloMedio.FormatoNoSoportadoException("No se puede leer el vídeo " + uri + ": " + e);
        } finally {
            try {
                r.release();
            } catch (IOException e) {
                Registro.errorMedio("MediaMetadataRetriever.release", e);
            }
        }
    }

    /**
     * Convierte {@code origen} en {@code salida}. Si ya mide 720p o menos no se escala (no se
     * agranda), pero se pasa igualmente a H.264 y AAC. Llamar desde el hilo principal.
     */
    public void convertir(Uri origen, Datos datos, File salida, AlConvertir alConvertir) {
        hiloPrincipal.post(() -> iniciar(origen, datos, salida, alConvertir));
    }

    private void iniciar(Uri origen, Datos datos, File salida, AlConvertir alConvertir) {
        long inicio = SystemClock.elapsedRealtime();
        List<androidx.media3.common.Effect> efectos = datos.ladoMenor() > LADO_MENOR
                ? Collections.singletonList(Presentation.createForShortSide(LADO_MENOR))
                : Collections.emptyList();
        Transformer conversor = new Transformer.Builder(app)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(new Transformer.Listener() {
                    @Override
                    public void onCompleted(Composition composicion, ExportResult resultado) {
                        enCurso = null;
                        long ms = SystemClock.elapsedRealtime() - inicio;
                        Registro.medio("Vídeo convertido: " + datos.ancho + "x" + datos.alto + " " + datos.mime
                                + " -> " + resultado.width + "x" + resultado.height + " codificado (el giro va en los metadatos) "
                                + resultado.videoMimeType
                                + "/" + resultado.audioMimeType + ", " + resultado.fileSizeBytes + " B, " + ms + " ms");
                        alConvertir.alTerminar(salida, datos, ms);
                    }

                    @Override
                    public void onError(Composition composicion, ExportResult resultado, ExportException e) {
                        enCurso = null;
                        Registro.errorMedio("Fallo al convertir el vídeo (" + e.getErrorCodeName() + ")", e);
                        alConvertir.alFallar(FalloMedio.VIDEO_NO_CONVERTIDO, e);
                    }
                })
                .build();
        EditedMediaItem item = new EditedMediaItem.Builder(MediaItem.fromUri(origen))
                .setEffects(new Effects(Collections.emptyList(), efectos))
                .build();
        enCurso = conversor;
        try {
            conversor.start(item, salida.getAbsolutePath());
            Registro.medio("Convirtiendo vídeo " + datos.ancho + "x" + datos.alto
                    + (efectos.isEmpty() ? " (sin escalar)" : " a " + LADO_MENOR + "p"));
        } catch (IllegalStateException e) {
            enCurso = null;
            Registro.errorMedio("Transformer no ha podido empezar", e);
            alConvertir.alFallar(FalloMedio.VIDEO_NO_CONVERTIDO, e);
        }
    }

    /** RM-18: cancela una conversión a medias (se llama al borrar todo). */
    public void cancelar() {
        hiloPrincipal.post(() -> {
            if (enCurso != null) enCurso.cancel();
            enCurso = null;
        });
    }

    private static int entero(@Nullable String valor) {
        if (valor == null) return 0;
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
