package io.github.fernandocamo.trazo.ui.multimedia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.extractor.DefaultExtractorsFactory;
import androidx.media3.extractor.mkv.MatroskaExtractor;

import io.github.fernandocamo.trazo.BuildConfig;
import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.databinding.FragmentVideoBinding;
import io.github.fernandocamo.trazo.inalambrico.Conectividad;

/**
 * Vídeo de una ruta con Media3 ExoPlayer (CU-13, RM-13, criterios e y g): un archivo propio o el vídeo
 * de presentación del catálogo por HTTPS. Un {@link Player.Listener} muestra el indicador mientras
 * carga y explica los errores. El reproductor se crea en {@code onStart} y se libera en
 * {@code onStop} (RM-18); la posición se conserva al girar o al volver a la app.
 */
@OptIn(markerClass = UnstableApi.class)
public class VideoFragment extends Fragment {

    public static final String ARG_URI = "uri";
    public static final String ARG_TITULO = "titulo";
    public static final String ARG_LICENCIA = "licencia";
    public static final String ARG_REMOTO = "remoto";
    private static final String ESTADO_POSICION = "posicion";
    private static final String ESTADO_REPRODUCIENDO = "reproduciendo";

    private FragmentVideoBinding binding;
    @Nullable private ExoPlayer jugador;
    private long posicion;
    private boolean reproducir = true;

    private final Player.Listener eventos = new Player.Listener() {
        @Override
        public void onPlaybackStateChanged(int estado) {
            if (binding == null) return;
            Registro.medio("ExoPlayer estado " + nombre(estado));
            binding.cargando.setVisibility(estado == Player.STATE_BUFFERING ? View.VISIBLE : View.GONE);
            if (estado == Player.STATE_READY) {
                binding.grupoError.setVisibility(View.GONE);
                binding.reproductor.setUseController(true);
            }
            if (estado == Player.STATE_ENDED) mostrarAviso(R.string.video_terminado, R.string.video_ver_otra_vez);
        }

        @Override
        public void onPlayerError(@NonNull PlaybackException e) {
            Registro.errorMedio("ExoPlayer error " + e.getErrorCodeName(), e);
            if (binding == null) return;
            binding.cargando.setVisibility(View.GONE);
            mostrarAviso(esDeRed(e.errorCode) ? R.string.video_sin_conexion : R.string.video_no_reproducible,
                    R.string.reintentar);
        }
    };

    static boolean esDeRed(int codigo) {
        return codigo == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                || codigo == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                || codigo == PlaybackException.ERROR_CODE_TIMEOUT
                || codigo == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVideoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // Un solo vídeo: sin «anterior» ni «siguiente», que no harían nada.
        binding.reproductor.setShowPreviousButton(false);
        binding.reproductor.setShowNextButton(false);
        if (savedInstanceState != null) {
            posicion = savedInstanceState.getLong(ESTADO_POSICION);
            reproducir = savedInstanceState.getBoolean(ESTADO_REPRODUCIENDO, true);
        }
        String licencia = requireArguments().getString(ARG_LICENCIA);
        binding.textoLicencia.setVisibility(licencia == null ? View.GONE : View.VISIBLE);
        if (licencia != null) binding.textoLicencia.setText(getString(R.string.video_licencia, licencia));
        binding.botonReintentar.setOnClickListener(v -> reintentar());
    }

    @Override
    public void onStart() {
        super.onStart();
        cargar();
    }

    /** CU-13 1a: sin conexión, un vídeo del catálogo no se intenta cargar: se explica por qué. */
    private void cargar() {
        boolean remoto = requireArguments().getBoolean(ARG_REMOTO);
        if (remoto && !Conectividad.getInstancia(requireContext()).hayRed()) {
            mostrarAviso(R.string.video_sin_conexion, R.string.reintentar);
            return;
        }
        binding.grupoError.setVisibility(View.GONE);
        if (jugador != null) return;
        ExoPlayer j = new ExoPlayer.Builder(requireContext())
                .setMediaSourceFactory(new DefaultMediaSourceFactory(fuentes(), extractores()))
                .build();
        j.addListener(eventos);
        binding.reproductor.setPlayer(j);
        j.setMediaItem(MediaItem.fromUri(requireArguments().getString(ARG_URI, "")));
        j.seekTo(posicion);
        j.setPlayWhenReady(reproducir);
        j.prepare();
        jugador = j;
        Registro.medio("ExoPlayer creado (" + (remoto ? "streaming" : "archivo") + ")");
    }

    /** Archivos locales y HTTP; por HTTP la app se identifica en el User-Agent, como piden Wikimedia y OSM. */
    private DefaultDataSource.Factory fuentes() {
        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setUserAgent(BuildConfig.APPLICATION_ID + "/" + BuildConfig.VERSION_NAME);
        return new DefaultDataSource.Factory(requireContext(), http);
    }

    /**
     * WebM sin saltar al índice (Cues) del final: el vídeo del catálogo se descarga con una sola
     * petición seguida. Con el salto, ExoPlayer hacía tres peticiones en un segundo y Wikimedia
     * Commons respondía 429 (demasiadas peticiones). A cambio, en un WebM con el índice al final no
     * se puede saltar a mitad del vídeo (los de Trazo son cortos; «Ver otra vez» sí funciona).
     */
    private static DefaultExtractorsFactory extractores() {
        return new DefaultExtractorsFactory()
                .setMatroskaExtractorFlags(MatroskaExtractor.FLAG_DISABLE_SEEK_FOR_CUES);
    }

    private void reintentar() {
        if (jugador == null) {
            cargar();
            return;
        }
        binding.grupoError.setVisibility(View.GONE);
        binding.reproductor.setUseController(true);
        if (jugador.getPlaybackState() == Player.STATE_ENDED) jugador.seekTo(0);
        jugador.prepare();
        jugador.play();
    }

    private void mostrarAviso(@StringRes int texto, @StringRes int boton) {
        binding.textoError.setText(texto);
        binding.botonReintentar.setText(boton);
        binding.grupoError.setVisibility(View.VISIBLE);
        // Sin los controles del reproductor debajo: el aviso y su botón quedan solos y se pulsan bien.
        binding.reproductor.setUseController(false);
    }

    /** RM-18: release() y fuera. Se guarda la posición para seguir por el mismo sitio. */
    @Override
    public void onStop() {
        if (jugador != null) {
            posicion = jugador.getCurrentPosition();
            reproducir = jugador.getPlayWhenReady();
            jugador.removeListener(eventos);
            jugador.release();
            jugador = null;
            binding.reproductor.setPlayer(null);
            Registro.medio("ExoPlayer liberado");
        }
        super.onStop();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putLong(ESTADO_POSICION, jugador != null ? jugador.getCurrentPosition() : posicion);
        estado.putBoolean(ESTADO_REPRODUCIENDO, jugador != null ? jugador.getPlayWhenReady() : reproducir);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static String nombre(int estado) {
        switch (estado) {
            case Player.STATE_IDLE: return "IDLE";
            case Player.STATE_BUFFERING: return "BUFFERING";
            case Player.STATE_READY: return "READY";
            case Player.STATE_ENDED: return "ENDED";
            default: return String.valueOf(estado);
        }
    }
}
