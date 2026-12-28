package io.github.fernandocamo.trazo.ui.ficha;

import android.content.Context;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentFichaRutaBinding;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.permisos.GestorPermisos;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.inalambrico.NfcEtiquetas;
import io.github.fernandocamo.trazo.ui.comun.BotonMiPosicion;
import io.github.fernandocamo.trazo.ui.comun.Titulo;
import io.github.fernandocamo.trazo.ui.compartir.EscribirEtiquetaFragment;
import io.github.fernandocamo.trazo.ui.comun.MapaNocturno;
import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;
import io.github.fernandocamo.trazo.ui.multimedia.VideoFragment;
import io.github.fernandocamo.trazo.ui.comun.Formatos;
import io.github.fernandocamo.trazo.ui.comun.Mapas;
import io.github.fernandocamo.trazo.ui.grabar.GrabarFragment;

/** Ficha de una ruta del catálogo (RF-04): mapa, datos, descripción y previsión. */
public class FichaRutaFragment extends Fragment {

    /** Nombres de los argumentos declarados en nav_graph.xml. */
    public static final String ARG_ID_REMOTO = "idRemoto";
    public static final String ARG_NOMBRE_RUTA = "nombreRuta";

    private FragmentFichaRutaBinding binding;
    private GestorPermisos permisos;
    private BotonMiPosicion miPosicion;
    private MapaNocturno mapaNocturno;
    private Polyline lineaTrazado;
    @Nullable private Marker marcadorInicio;
    @Nullable private RutaCatalogo rutaMostrada;
    /** Último valor del NetworkCallback (Conectividad), para el botón del vídeo. */
    private boolean hayRed;
    private List<GeoPoint> puntosTrazado = Collections.emptyList();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permisos = new GestorPermisos(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFichaRutaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FichaViewModel viewModel = new ViewModelProvider(this).get(FichaViewModel.class);
        viewModel.cargar(requireArguments().getString(ARG_ID_REMOTO));

        binding.datoDistancia.etiqueta.setText(R.string.ficha_distancia);
        binding.datoDesnivel.etiqueta.setText(R.string.ficha_desnivel);
        binding.datoDuracion.etiqueta.setText(R.string.ficha_duracion);
        binding.datoTipo.etiqueta.setText(R.string.ficha_tipo);
        Accesibilidad.columnasSegunLetra(2, binding.datoDistancia.getRoot(), binding.datoDesnivel.getRoot(),
                binding.datoDuracion.getRoot(), binding.datoTipo.getRoot());

        Mapas.preparar(binding.mapa.mapaOsm, true);
        lineaTrazado = Mapas.linea(MaterialColors.getColor(binding.mapa.mapaOsm, androidx.appcompat.R.attr.colorPrimary),
                Mapas.dp(requireContext(), 5));
        binding.mapa.mapaOsm.getOverlays().add(lineaTrazado);
        miPosicion = new BotonMiPosicion(this, permisos, binding.mapa);
        mapaNocturno = new MapaNocturno(requireContext(), binding.mapa.mapaOsm, lineaTrazado);

        AdaptadorPrevision adaptadorPrevision = new AdaptadorPrevision();
        binding.listaPrevision.setAdapter(adaptadorPrevision);

        viewModel.getRuta().observe(getViewLifecycleOwner(), carga -> mostrarRuta(carga.ruta));
        viewModel.getFavorita().observe(getViewLifecycleOwner(), this::mostrarFavorita);
        viewModel.getAviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });
        viewModel.getPrevision().observe(getViewLifecycleOwner(), carga -> mostrarPrevision(carga, adaptadorPrevision));
        viewModel.getTrazado().observe(getViewLifecycleOwner(), this::mostrarTrazado);

        binding.botonSeguir.setOnClickListener(v -> seguirRuta());
        binding.botonVideo.setOnClickListener(v -> verVideo());
        viewModel.getHayRed().observe(getViewLifecycleOwner(), red -> {
            hayRed = Boolean.TRUE.equals(red);
            mostrarBotonVideo();
        });
        binding.botonFavorita.setEnabled(false); // hasta saber si ya es favorita
        binding.botonFavorita.setOnClickListener(v -> viewModel.cambiarFavorita());

        // RF-16, RC-21: escribir la etiqueta NFC del panel (solo en móviles con NFC).
        if (NfcEtiquetas.disponible(requireContext())) {
            requireActivity().addMenuProvider(new MenuProvider() {
                @Override
                public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                    inflater.inflate(R.menu.menu_ficha, menu);
                }

                @Override
                public boolean onMenuItemSelected(@NonNull MenuItem item) {
                    if (item.getItemId() != R.id.accion_escribir_nfc || rutaMostrada == null) return false;
                    Bundle args = new Bundle();
                    args.putString(EscribirEtiquetaFragment.ARG_ID_REMOTO, rutaMostrada.getIdRemoto());
                    args.putString(EscribirEtiquetaFragment.ARG_NOMBRE_RUTA, rutaMostrada.getNombre());
                    NavHostFragment.findNavController(FichaRutaFragment.this)
                            .navigate(R.id.action_ficha_a_escribir_nfc, args);
                    return true;
                }
            }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
        }
    }

    private void mostrarPrevision(FichaViewModel.CargaPrevision carga, AdaptadorPrevision adaptador) {
        Prevision p = carga.prevision;
        boolean hay = p != null;
        binding.listaPrevision.setVisibility(hay ? View.VISIBLE : View.GONE);
        binding.textoFuentePrevision.setVisibility(hay ? View.VISIBLE : View.GONE);
        binding.textoEstadoPrevision.setVisibility(hay ? View.GONE : View.VISIBLE);
        binding.textoEstadoPrevision.setText(carga.cargando
                ? R.string.ficha_prevision_cargando : R.string.ficha_prevision_no_disponible);
        if (!hay) {
            adaptador.submitList(null);
            binding.textoSol.setVisibility(View.GONE);
            return;
        }
        adaptador.submitList(p.getHoras());
        boolean conSol = p.getAmanecer() != null && p.getAtardecer() != null;
        binding.textoSol.setVisibility(conSol ? View.VISIBLE : View.GONE);
        if (conSol) binding.textoSol.setText(getString(R.string.ficha_sol, p.getAmanecer(), p.getAtardecer()));
        String hora = DateFormat.getTimeFormat(requireContext()).format(new Date(p.getDescargado()));
        binding.textoFuentePrevision.setText(getString(R.string.ficha_prevision_fuente, hora));
    }

    /** Trazado de OSM sobre el mapa; si no hay, solo el inicio (y se dice por qué). */
    private void mostrarTrazado(FichaViewModel.CargaTrazado carga) {
        puntosTrazado = carga.puntos == null ? Collections.emptyList() : Mapas.aGeoPoints(carga.puntos);
        lineaTrazado.setPoints(puntosTrazado);
        boolean conTrazado = !puntosTrazado.isEmpty();
        binding.textoLicencias.setText(conTrazado ? R.string.ficha_licencias_con_trazado : R.string.ficha_licencias);
        boolean sinGpx = rutaMostrada != null && rutaMostrada.getGpxUrl() == null;
        if (!carga.cargando && (carga.puntos == null || sinGpx)) {
            binding.mapa.textoMapa.setText(carga.puntos == null
                    ? R.string.mapa_trazado_no_disponible : R.string.mapa_sin_trazado);
            binding.mapa.textoMapa.setVisibility(View.VISIBLE);
        } else {
            binding.mapa.textoMapa.setVisibility(View.GONE);
        }
        GeoPoint inicio = rutaMostrada == null ? null
                : new GeoPoint(rutaMostrada.getLatInicio(), rutaMostrada.getLonInicio());
        Mapas.encuadrar(binding.mapa.mapaOsm, puntosTrazado, inicio);
        binding.mapa.mapaOsm.invalidate();
    }

    private void mostrarFavorita(boolean favorita) {
        binding.botonFavorita.setEnabled(true);
        binding.botonFavorita.setText(favorita ? R.string.ficha_quitar_favorita : R.string.ficha_anadir_favorita);
        binding.botonFavorita.setIconResource(favorita ? R.drawable.ic_favorita : R.drawable.ic_favorita_no);
    }

    private void mostrarRuta(@Nullable RutaCatalogo r) {
        if (r == null) {
            // Enlace o etiqueta de una ruta que no está en el catálogo: solo el aviso, sin datos vacíos
            // que TalkBack leería sueltos («Distancia», «Previsión no disponible»…).
            for (int i = 0; i < binding.contenido.getChildCount(); i++) {
                View hijo = binding.contenido.getChildAt(i);
                if (hijo != binding.textoDescripcion) hijo.setVisibility(View.GONE);
            }
            binding.textoDescripcion.setText(R.string.ficha_no_encontrada);
            Titulo.poner(this, getString(R.string.ficha_no_encontrada_titulo));
            return;
        }
        String coordenadas = String.format(Locale.ROOT, getString(R.string.formato_coordenadas),
                r.getLatInicio(), r.getLonInicio());
        binding.mapa.getRoot().setContentDescription(getString(R.string.desc_mapa, coordenadas));
        rutaMostrada = r;
        // Abierta desde una etiqueta NFC o un enlace, la ficha llega sin nombre: se pone al cargar.
        if (requireArguments().getString(ARG_NOMBRE_RUTA, "").isEmpty()) Titulo.poner(this, r.getNombre());
        GeoPoint inicio = new GeoPoint(r.getLatInicio(), r.getLonInicio());
        if (marcadorInicio == null) {
            marcadorInicio = new Marker(binding.mapa.mapaOsm);
            marcadorInicio.setIcon(AppCompatResources.getDrawable(requireContext(), R.drawable.marcador_inicio));
            marcadorInicio.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            binding.mapa.mapaOsm.getOverlays().add(marcadorInicio);
        }
        marcadorInicio.setPosition(inicio);
        marcadorInicio.setTitle(getString(R.string.mapa_inicio));
        marcadorInicio.setSnippet(getString(R.string.ficha_inicio, coordenadas));
        Mapas.encuadrar(binding.mapa.mapaOsm, puntosTrazado, inicio);

        binding.textoUbicacion.setText(Formatos.ubicacion(requireContext(), r));
        Formatos.pintarEtiquetaDificultad(binding.etiquetaDificultad, r.getDificultad());
        binding.datoDistancia.valor.setText(Formatos.distanciaKm(requireContext(), r.getDistanciaKm()));
        binding.datoDesnivel.valor.setText(Formatos.metros(requireContext(), r.getDesnivelM()));
        binding.datoDuracion.valor.setText(Formatos.duracionMin(requireContext(), r.getDuracionMin()));
        binding.datoTipo.valor.setText(Formatos.tipo(requireContext(), r.isCircular()));
        binding.textoDescripcion.setText(r.getDescripcion());
        // RNF-06: «Distancia: 5,5 km» como un solo elemento y la duración en palabras («2 horas y 30 minutos»).
        Context c = requireContext();
        Accesibilidad.dato(binding.datoDistancia.getRoot(), getString(R.string.ficha_distancia),
                Formatos.distanciaKm(c, r.getDistanciaKm()));
        Accesibilidad.dato(binding.datoDesnivel.getRoot(), getString(R.string.ficha_desnivel),
                Formatos.metros(c, r.getDesnivelM()));
        Accesibilidad.dato(binding.datoDuracion.getRoot(), getString(R.string.ficha_duracion),
                Accesibilidad.duracionMin(c, r.getDuracionMin()));
        Accesibilidad.dato(binding.datoTipo.getRoot(), getString(R.string.ficha_tipo),
                Formatos.tipo(c, r.isCircular()));
        Accesibilidad.dato(binding.etiquetaDificultad, getString(R.string.filtros_dificultad),
                binding.etiquetaDificultad.getText().toString());
        mostrarBotonVideo();
    }

    /** CU-13 1a: sin conexión el botón se desactiva y se explica que el vídeo necesita Internet. */
    private void mostrarBotonVideo() {
        RutaCatalogo r = rutaMostrada;
        boolean conVideo = r != null && r.getVideoUrl() != null;
        // El valor que trae el NetworkCallback, no una consulta puntual: justo al perder la red
        // getActiveNetwork() aún puede devolver la red que se está yendo.
        boolean red = hayRed;
        binding.botonVideo.setVisibility(conVideo ? View.VISIBLE : View.GONE);
        binding.botonVideo.setEnabled(red);
        binding.textoVideoSinRed.setVisibility(conVideo && !red ? View.VISIBLE : View.GONE);
    }

    private void verVideo() {
        RutaCatalogo r = rutaMostrada;
        if (r == null || r.getVideoUrl() == null) return;
        Bundle args = new Bundle();
        args.putString(VideoFragment.ARG_URI, r.getVideoUrl());
        args.putString(VideoFragment.ARG_TITULO, r.getNombre());
        args.putString(VideoFragment.ARG_LICENCIA, r.getVideoLicencia());
        args.putBoolean(VideoFragment.ARG_REMOTO, true);
        NavHostFragment.findNavController(this).navigate(R.id.action_ficha_a_video, args);
    }

    /**
     * Explorar → Ficha → Grabar. Se navega como al pulsar la pestaña Grabar (guardando la pila
     * de Explorar), pero pasando la ruta que se quiere seguir.
     */
    private void seguirRuta() {
        if (rutaMostrada != null && rutaMostrada.getGpxUrl() == null) {
            // Sin trazado no hay nada que seguir ni desvío que avisar: se explica y se ofrece grabar.
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.ficha_sin_trazado_titulo)
                    .setMessage(R.string.ficha_sin_trazado_mensaje)
                    .setPositiveButton(R.string.ficha_grabar_sin_seguir, (d, b) -> irAGrabar(null))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return;
        }
        irAGrabar(requireArguments().getString(ARG_ID_REMOTO));
    }

    private void irAGrabar(@Nullable String idRutaSeguida) {
        NavController nav = NavHostFragment.findNavController(this);
        Bundle args = new Bundle();
        if (idRutaSeguida != null) args.putString(GrabarFragment.ARG_ID_RUTA_SEGUIDA, idRutaSeguida);
        NavOptions opciones = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(nav.getGraph().getStartDestinationId(), false, true)
                .build();
        nav.navigate(R.id.grabarFragment, args, opciones);
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.mapa.mapaOsm.onResume();
        mapaNocturno.reanudar();
    }

    @Override
    public void onPause() {
        mapaNocturno.pausar();
        binding.mapa.mapaOsm.onPause();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        miPosicion.liberar();
        binding.mapa.mapaOsm.onDetach();
        marcadorInicio = null;
        super.onDestroyView();
        binding = null;
    }
}
