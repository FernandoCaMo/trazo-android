package io.github.fernandocamo.trazo.ui.multimedia;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentRutaMultimediaBinding;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.TipoMedio;
import io.github.fernandocamo.trazo.multimedia.Miniaturas;
import io.github.fernandocamo.trazo.multimedia.ReproductorNotas;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.ui.comun.Mapas;

/**
 * Fotos, notas de voz y vídeos de una ruta propia (CU-10, CU-11 paso 6, CU-13). Las fotos y los
 * vídeos los hace la app de cámara del sistema (Trazo no declara CAMERA, RPM-10) y las fotos de la
 * galería se eligen con el selector del sistema, que no necesita permisos.
 */
public class RutaMultimediaFragment extends Fragment {

    public static final String ARG_ID_RUTA = "idRuta";
    public static final String ARG_NOMBRE_RUTA = "nombreRuta";
    private static final String ESTADO_CAPTURA = "captura";
    /** Vídeo corto: la cámara para sola al minuto (si la app de cámara respeta el extra). */
    static final int DURACION_MAXIMA_VIDEO_S = 60;

    private FragmentRutaMultimediaBinding binding;
    private RutaMultimediaViewModel viewModel;
    private AdaptadorFotos adaptadorFotos;
    private AdaptadorNotas adaptadorNotas;
    private AdaptadorVideos adaptadorVideos;
    @Nullable private ReproductorNotas reproductor;
    private Polyline lineaTrack;
    private final List<Overlay> marcadores = new ArrayList<>();

    /** CU-10: la cámara del sistema escribe la foto en nuestra URI de FileProvider. */
    private final ActivityResultLauncher<Uri> camara = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), ok -> {
                Uri captura = viewModel.getCapturaPendiente();
                if (Boolean.TRUE.equals(ok) && captura != null) viewModel.guardarFoto(captura);
                else viewModel.capturaCancelada(R.string.multimedia_foto_cancelada);
            });

    /** CU-10 2a: selector de fotos del sistema (sin permisos de almacenamiento). */
    private final ActivityResultLauncher<PickVisualMediaRequest> galeria = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) viewModel.guardarFoto(uri);
            });

    /** RM-12: vídeo corto con la cámara del sistema; después se reduce a 720p. */
    private final ActivityResultLauncher<Uri> video = registerForActivityResult(new VideoCorto(), ok -> {
        Uri captura = viewModel.getCapturaPendiente();
        if (Boolean.TRUE.equals(ok) && captura != null) viewModel.guardarVideo(captura);
        else viewModel.capturaCancelada(R.string.multimedia_video_cancelado);
    });

    /** CaptureVideo con duración máxima y calidad alta (la reducción la hace Transformer). */
    static final class VideoCorto extends ActivityResultContracts.CaptureVideo {
        @NonNull
        @Override
        public Intent createIntent(@NonNull Context context, @NonNull Uri input) {
            return super.createIntent(context, input)
                    .putExtra(MediaStore.EXTRA_DURATION_LIMIT, DURACION_MAXIMA_VIDEO_S)
                    .putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 1);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRutaMultimediaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(RutaMultimediaViewModel.class);
        if (savedInstanceState != null) viewModel.restaurarCaptura(savedInstanceState.getParcelable(ESTADO_CAPTURA));
        viewModel.cargar(requireArguments().getLong(ARG_ID_RUTA));

        prepararMapa();
        adaptadorFotos = new AdaptadorFotos(requireContext(), this::opcionesFoto);
        adaptadorNotas = new AdaptadorNotas(new AdaptadorNotas.AlPulsar() {
            @Override
            public void reproducir(Multimedia nota) {
                if (reproductor != null) reproductor.alternar(nota.getId(), Uri.parse(nota.getUri()));
            }

            @Override
            public void saltar(Multimedia nota, int posicionMs) {
                if (reproductor != null) reproductor.saltarA(nota.getId(), posicionMs);
            }

            @Override
            public void borrar(Multimedia nota) {
                confirmarBorrado(nota, R.string.multimedia_borrar_nota);
            }
        });
        adaptadorVideos = new AdaptadorVideos(requireContext(), new AdaptadorVideos.AlPulsar() {
            @Override
            public void ver(Multimedia v) {
                abrirVideo(v);
            }

            @Override
            public void borrar(Multimedia v) {
                confirmarBorrado(v, R.string.multimedia_borrar_video);
            }
        });
        binding.listaFotos.setAdapter(adaptadorFotos);
        binding.listaNotas.setAdapter(adaptadorNotas);
        // Al empezar o parar una nota se repinta su fila; sin la animación de cambio no parpadea
        // (el fundido cruzado por defecto se notaba en cada pulsación).
        RecyclerView.ItemAnimator animador = binding.listaNotas.getItemAnimator();
        if (animador instanceof SimpleItemAnimator) ((SimpleItemAnimator) animador).setSupportsChangeAnimations(false);
        binding.listaVideos.setAdapter(adaptadorVideos);

        binding.botonFoto.setOnClickListener(v -> viewModel.pedirCaptura(false));
        binding.botonGaleria.setOnClickListener(v -> galeria.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        binding.botonVideo.setOnClickListener(v -> viewModel.pedirCaptura(true));
        binding.botonRecuerdo.setOnClickListener(v -> {
            Multimedia foto = viewModel.fotoParaRecuerdo();
            if (foto == null) Avisos.mostrar(this, R.string.multimedia_recuerdo_sin_fotos);
            else abrirRecuerdo(foto);
        });

        viewModel.getRuta().observe(getViewLifecycleOwner(), this::mostrarRuta);
        viewModel.getTrack().observe(getViewLifecycleOwner(), track -> mostrarMapa());
        viewModel.getContenido().observe(getViewLifecycleOwner(), this::mostrarContenido);
        viewModel.getProcesando().observe(getViewLifecycleOwner(), texto -> {
            binding.grupoProcesando.setVisibility(texto == 0 ? View.GONE : View.VISIBLE);
            if (texto != 0) binding.textoProcesando.setText(texto);
        });
        // La cámara se abre cuando el archivo temporal está listo (se prepara fuera del hilo principal).
        viewModel.getFotoLista().observe(getViewLifecycleOwner(), e -> {
            Uri uri = e.consumir();
            if (uri != null) hacerFoto(uri);
        });
        viewModel.getVideoLista().observe(getViewLifecycleOwner(), e -> {
            Uri uri = e.consumir();
            if (uri != null) grabarVideo(uri);
        });
        viewModel.getAviso().observe(getViewLifecycleOwner(), e -> {
            Integer texto = e.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });
    }

    // ---------------------------------------------------------------- Captura (criterio b)

    private void hacerFoto(Uri destino) {
        try {
            camara.launch(destino);
        } catch (ActivityNotFoundException e) {
            viewModel.capturaCancelada(R.string.multimedia_sin_camara);
        }
    }

    private void grabarVideo(Uri destino) {
        try {
            video.launch(destino);
        } catch (ActivityNotFoundException e) {
            viewModel.capturaCancelada(R.string.multimedia_sin_camara);
        }
    }

    // ---------------------------------------------------------------- Mostrar

    private void mostrarRuta(Ruta r) {
        adaptadorFotos.setPortada(r.getFotoUri());
        binding.imagenPortada.setVisibility(r.getFotoUri() == null ? View.GONE : View.VISIBLE);
        if (r.getFotoUri() != null) {
            Miniaturas.getInstancia(requireContext()).cargar(binding.imagenPortada, r.getFotoUri(), false,
                    getResources().getDisplayMetrics().widthPixels / 2);
        }
    }

    private void mostrarContenido(List<Multimedia> todo) {
        List<Multimedia> fotos = viewModel.de(TipoMedio.FOTO);
        List<Multimedia> notas = viewModel.de(TipoMedio.AUDIO);
        List<Multimedia> videos = viewModel.de(TipoMedio.VIDEO);
        adaptadorFotos.submitList(fotos);
        adaptadorNotas.submitList(notas);
        adaptadorVideos.submitList(videos);
        binding.textoSinFotos.setVisibility(fotos.isEmpty() ? View.VISIBLE : View.GONE);
        binding.textoSinNotas.setVisibility(notas.isEmpty() ? View.VISIBLE : View.GONE);
        binding.textoSinVideos.setVisibility(videos.isEmpty() ? View.VISIBLE : View.GONE);
        mostrarMapa();
    }

    private void prepararMapa() {
        MapView mapa = binding.mapa.mapaOsm;
        Mapas.preparar(mapa, true);
        lineaTrack = Mapas.linea(MaterialColors.getColor(mapa, androidx.appcompat.R.attr.colorPrimary),
                Mapas.dp(requireContext(), 5));
        mapa.getOverlays().add(lineaTrack);
        binding.mapa.botonMiPosicion.setVisibility(View.GONE);
    }

    /** El track y un marcador donde se hizo cada foto o nota de voz (CU-10, paso 6). */
    private void mostrarMapa() {
        MapView mapa = binding.mapa.mapaOsm;
        List<Punto> track = viewModel.getTrack().getValue();
        List<GeoPoint> puntos = Mapas.aGeoPoints(track == null ? new ArrayList<>() : track);
        lineaTrack.setPoints(puntos);
        mapa.getOverlays().removeAll(marcadores);
        marcadores.clear();
        int conPosicion = 0;
        List<Multimedia> todo = viewModel.getContenido().getValue();
        if (todo != null) {
            for (Multimedia m : todo) {
                if (!m.tienePosicion()) continue;
                conPosicion++;
                Marker marcador = new Marker(mapa);
                marcador.setPosition(new GeoPoint(m.getLat(), m.getLon()));
                marcador.setIcon(icono(m.getTipo() == TipoMedio.AUDIO ? R.drawable.ic_microfono : R.drawable.ic_camara));
                marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
                marcador.setTitle(getString(m.getTipo() == TipoMedio.AUDIO ? R.string.multimedia_marcador_nota
                        : R.string.multimedia_marcador_foto));
                marcadores.add(marcador);
            }
        }
        mapa.getOverlays().addAll(marcadores);
        binding.mapa.getRoot().setContentDescription(getResources().getQuantityString(
                R.plurals.a11y_mapa_multimedia, conPosicion, conPosicion));
        binding.mapa.textoMapa.setVisibility(puntos.isEmpty() ? View.VISIBLE : View.GONE);
        binding.mapa.textoMapa.setText(R.string.multimedia_sin_track);
        Mapas.encuadrar(mapa, puntos, null);
        mapa.invalidate();
    }

    private Drawable icono(int recurso) {
        Drawable d = DrawableCompat.wrap(AppCompatResources.getDrawable(requireContext(), recurso).mutate());
        DrawableCompat.setTint(d, MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorTertiary));
        return d;
    }

    // ---------------------------------------------------------------- Acciones

    private void opcionesFoto(Multimedia foto, View ancla) {
        PopupMenu menu = new PopupMenu(requireContext(), ancla);
        menu.inflate(R.menu.menu_foto);
        Ruta r = viewModel.getRuta().getValue();
        boolean esPortada = r != null && foto.getUri().equals(r.getFotoUri());
        menu.getMenu().findItem(R.id.accion_portada).setTitle(esPortada
                ? R.string.multimedia_quitar_portada : R.string.multimedia_usar_portada);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.accion_recuerdo) abrirRecuerdo(foto);
            else if (id == R.id.accion_portada) viewModel.alternarPortada(foto);
            else if (id == R.id.accion_borrar_foto) confirmarBorrado(foto, R.string.multimedia_borrar_foto);
            else return false;
            return true;
        });
        menu.show();
    }

    private void confirmarBorrado(Multimedia m, int titulo) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(titulo)
                .setMessage(R.string.multimedia_borrar_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.mis_rutas_borrar, (d, b) -> {
                    if (reproductor != null && reproductor.getIdActual() == m.getId()) reproductor.liberar();
                    viewModel.borrar(m);
                })
                .show();
    }

    private void abrirRecuerdo(Multimedia foto) {
        Bundle args = new Bundle();
        args.putLong(RecuerdoFragment.ARG_ID_RUTA, requireArguments().getLong(ARG_ID_RUTA));
        args.putLong(RecuerdoFragment.ARG_ID_FOTO, foto.getId());
        NavHostFragment.findNavController(this).navigate(R.id.action_multimedia_a_recuerdo, args);
    }

    private void abrirVideo(Multimedia v) {
        Bundle args = new Bundle();
        args.putString(VideoFragment.ARG_URI, v.getUri());
        args.putString(VideoFragment.ARG_TITULO, requireArguments().getString(ARG_NOMBRE_RUTA, ""));
        args.putBoolean(VideoFragment.ARG_REMOTO, false);
        NavHostFragment.findNavController(this).navigate(R.id.action_multimedia_a_video, args);
    }

    // ---------------------------------------------------------------- Ciclo de vida (RM-18)

    @Override
    public void onStart() {
        super.onStart();
        reproductor = new ReproductorNotas(requireContext(), new ReproductorNotas.Eventos() {
            @Override
            public void alPreparar(long id, int duracionMs) {
                adaptadorNotas.alPreparar(id, duracionMs);
            }

            @Override
            public void alAvanzar(long id, int posicionMs) {
                adaptadorNotas.alAvanzar(id, posicionMs);
            }

            @Override
            public void alCambiarEstado(long id, boolean reproduciendo) {
                adaptadorNotas.alCambiarEstado(id, reproduciendo);
            }

            @Override
            public void alTerminar(long id) {
                adaptadorNotas.alTerminar(id);
            }

            @Override
            public void alFallar(long id) {
                adaptadorNotas.alLiberar();
                Avisos.mostrar(RutaMultimediaFragment.this, R.string.nota_no_reproducible);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.mapa.mapaOsm.onResume();
    }

    @Override
    public void onPause() {
        binding.mapa.mapaOsm.onPause();
        super.onPause();
    }

    /** RM-18: el reproductor se libera al salir de la pantalla (también al girar el móvil). */
    @Override
    public void onStop() {
        if (reproductor != null) reproductor.liberar();
        reproductor = null;
        adaptadorNotas.alLiberar();
        super.onStop();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        if (viewModel != null && viewModel.getCapturaPendiente() != null) {
            estado.putParcelable(ESTADO_CAPTURA, viewModel.getCapturaPendiente());
        }
    }

    @Override
    public void onDestroyView() {
        // LeakCanary: el RecyclerView se registra como observador de su adaptador; si el Fragment
        // conserva el adaptador al pasar a la pila (p. ej. al abrir «Crear recuerdo»), retenía toda
        // la vista destruida. Se sueltan las listas y la línea del mapa con la vista.
        binding.listaFotos.setAdapter(null);
        binding.listaNotas.setAdapter(null);
        binding.listaVideos.setAdapter(null);
        adaptadorFotos = null;
        adaptadorNotas = null;
        adaptadorVideos = null;
        lineaTrack = null;
        binding.mapa.mapaOsm.onDetach();
        super.onDestroyView();
        binding = null;
    }
}
