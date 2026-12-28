package io.github.fernandocamo.trazo.ui.grabar;

import android.animation.ObjectAnimator;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.Animatable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Polyline;

import java.util.Date;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.DialogoTextoBinding;
import io.github.fernandocamo.trazo.databinding.FragmentGrabarBinding;
import io.github.fernandocamo.trazo.domain.CalculosRuta;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.MensajeSos;
import io.github.fernandocamo.trazo.domain.Perfil;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.multimedia.GrabadoraNotas;
import io.github.fernandocamo.trazo.permisos.GestorPermisos;
import io.github.fernandocamo.trazo.sensores.Podometro;
import io.github.fernandocamo.trazo.ui.comun.MapaNocturno;
import io.github.fernandocamo.trazo.servicio.GrabacionEnCurso;
import io.github.fernandocamo.trazo.servicio.UbicacionActual;
import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;
import io.github.fernandocamo.trazo.ui.comun.Animaciones;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.ui.comun.BotonMiPosicion;
import io.github.fernandocamo.trazo.ui.comun.Formatos;
import io.github.fernandocamo.trazo.ui.comun.Mapas;

/**
 * Pestaña Grabar (RF-06, RF-07, RF-08, RF-20). Tiene layout vertical y horizontal (layout-land).
 * Pide los permisos al pulsar «Iniciar», en este orden: ubicación precisa, ubicación del móvil
 * activada y notificaciones (esta última opcional).
 */
public class GrabarFragment extends Fragment {

    /** Argumento opcional declarado en nav_graph.xml: la ruta del catálogo que se sigue. */
    public static final String ARG_ID_RUTA_SEGUIDA = "idRutaSeguida";

    private FragmentGrabarBinding binding;
    private GrabarViewModel viewModel;
    private GestorPermisos permisos;
    private BotonMiPosicion miPosicion;
    private MapaNocturno mapaNocturno;
    private Polyline lineaTrack;
    private Polyline lineaSeguida;
    /** El mapa ya enseña la grabación: no hay que volver a poner el zoom inicial. */
    private boolean mapaColocado;
    /** Se acaba de recuperar la vista anterior: el track que ya había no la mueve. */
    private boolean vistaRecuperada;
    @Nullable private CancellationTokenSource cancelarSos;
    @Nullable private EstadisticasGrabacion ultimasEstadisticas;
    /** RM-16: «Grabando» late mientras se graba. */
    @Nullable private ObjectAnimator latido;
    private static final String ESTADO_CAPTURA = "captura";

    /** RM-01: la cámara del sistema escribe la foto en nuestra URI (Trazo no declara CAMERA, RPM-10). */
    private final ActivityResultLauncher<Uri> camara = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), ok -> viewModel.alHacerFoto(Boolean.TRUE.equals(ok)));

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permisos = new GestorPermisos(this); // los lanzadores se registran antes de STARTED
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentGrabarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(GrabarViewModel.class);
        if (savedInstanceState != null) viewModel.restaurarCaptura(savedInstanceState.getParcelable(ESTADO_CAPTURA));
        Bundle args = getArguments();
        if (savedInstanceState == null && args != null && args.getString(ARG_ID_RUTA_SEGUIDA) != null) {
            viewModel.seguirRuta(args.getString(ARG_ID_RUTA_SEGUIDA));
        }

        binding.datoDistancia.etiqueta.setText(R.string.grabar_distancia);
        binding.datoTiempo.etiqueta.setText(R.string.grabar_tiempo);
        binding.datoCalorias.etiqueta.setText(R.string.grabar_calorias);
        binding.datoRitmo.etiqueta.setText(R.string.grabar_ritmo);
        binding.datoDesnivel.etiqueta.setText(R.string.grabar_desnivel);
        binding.datoPasos.etiqueta.setText(R.string.grabar_pasos);
        Accesibilidad.columnasSegunLetra(2, binding.datoDistancia.getRoot(), binding.datoTiempo.getRoot(),
                binding.datoCalorias.getRoot(), binding.datoRitmo.getRoot(), binding.datoDesnivel.getRoot(),
                binding.datoPasos.getRoot());
        prepararMapa();

        binding.botonIniciar.setOnClickListener(v -> pedirPermisosEIniciar());
        binding.botonPausar.setOnClickListener(v -> viewModel.pausarOReanudar());
        binding.botonFinalizar.setOnClickListener(v -> confirmarFinalizar());
        binding.botonDejarSeguir.setOnClickListener(v -> viewModel.dejarDeSeguir());
        binding.botonPermiso.setOnClickListener(v -> pedirPermisosEIniciar());
        binding.botonSos.setOnClickListener(v -> confirmarSos());
        binding.botonVolverInicio.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_grabar_a_brujula));
        viewModel.getFuentePasos().observe(getViewLifecycleOwner(), f -> mostrarEstadisticas());
        binding.botonFotoRuta.setOnClickListener(v -> viewModel.pedirFoto());
        viewModel.getFotoLista().observe(getViewLifecycleOwner(), e -> {
            Uri uri = e.consumir();
            if (uri != null) hacerFoto(uri);
        });
        binding.botonNotaVoz.setOnClickListener(v -> alternarNota());
        viewModel.getGrabandoNota().observe(getViewLifecycleOwner(), this::mostrarNota);
        viewModel.getTiempoNota().observe(getViewLifecycleOwner(), ms -> mostrarNota(viewModel.getGrabandoNota().getValue()));
        viewModel.getAviso().observe(getViewLifecycleOwner(), e -> {
            Integer texto = e.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });

        viewModel.getEstado().observe(getViewLifecycleOwner(), this::mostrarEstado);
        viewModel.getEstadisticas().observe(getViewLifecycleOwner(), e -> {
            ultimasEstadisticas = e;
            mostrarEstadisticas();
        });
        viewModel.getPerfil().observe(getViewLifecycleOwner(), p -> mostrarEstadisticas());
        viewModel.getTrack().observe(getViewLifecycleOwner(), this::mostrarTrack);
        // RM-16: el aviso de desvío entra deslizando y sale al volver a la ruta.
        viewModel.getFueraDeRuta().observe(getViewLifecycleOwner(), fuera -> {
            if (Boolean.TRUE.equals(fuera)) Animaciones.entrarDesdeArriba(binding.textoFueraDeRuta);
            else Animaciones.salirHaciaArriba(binding.textoFueraDeRuta);
        });
        viewModel.getRutaSeguida().observe(getViewLifecycleOwner(), ruta -> {
            binding.tarjetaSiguiendo.setVisibility(ruta == null ? View.GONE : View.VISIBLE);
            if (ruta != null) binding.textoSiguiendo.setText(getString(R.string.grabar_siguiendo, ruta.getNombre()));
        });
        viewModel.getTrazadoSeguido().observe(getViewLifecycleOwner(), this::mostrarTrazadoSeguido);
        viewModel.getTerminada().observe(getViewLifecycleOwner(), evento -> {
            Long id = evento.consumir();
            if (id == null) return;
            if (id == GrabacionEnCurso.ERROR_AL_GUARDAR) Avisos.mostrar(this, R.string.error_guardar);
            else if (id == Ruta.SIN_ID) Avisos.mostrar(this, R.string.grabar_descartada);
            else Avisos.mostrar(this, R.string.grabar_guardada);
        });
    }

    // ---------------------------------------------------------------- Mapa

    private void prepararMapa() {
        MapView mapa = binding.mapa.mapaOsm;
        Mapas.preparar(mapa, false);
        binding.mapa.getRoot().setContentDescription(getString(R.string.desc_mapa_grabacion));
        Context c = requireContext();
        lineaSeguida = Mapas.linea(MaterialColors.getColor(mapa, com.google.android.material.R.attr.colorTertiary),
                Mapas.dp(c, 6));
        lineaSeguida.getOutlinePaint().setAlpha(170);
        lineaTrack = Mapas.linea(MaterialColors.getColor(mapa, androidx.appcompat.R.attr.colorPrimary),
                Mapas.dp(c, 5));
        mapa.getOverlays().add(lineaSeguida);
        mapa.getOverlays().add(lineaTrack);
        miPosicion = new BotonMiPosicion(this, permisos, binding.mapa);
        mapaNocturno = new MapaNocturno(c, mapa, lineaTrack, lineaSeguida);
        recuperarVistaMapa(mapa);
    }

    /** Al volver de otra pantalla (p. ej. «Volver al inicio») o girar, el mapa sigue donde estaba. */
    private void recuperarVistaMapa(MapView mapa) {
        GeoPoint centro = viewModel.getCentroMapa();
        vistaRecuperada = centro != null && hayTrack();
        mapaColocado = vistaRecuperada;
        if (!vistaRecuperada) return;
        mapa.getController().setZoom(viewModel.getZoomMapa());
        mapa.getController().setCenter(centro);
    }

    private void guardarVistaMapa() {
        MapView mapa = binding.mapa.mapaOsm;
        GeoPoint centro = mapaColocado && hayTrack()
                ? new GeoPoint(mapa.getMapCenter().getLatitude(), mapa.getMapCenter().getLongitude()) : null;
        viewModel.guardarVistaMapa(centro, mapa.getZoomLevelDouble());
    }

    private boolean hayTrack() {
        List<Punto> track = viewModel.getTrack().getValue();
        return track != null && !track.isEmpty();
    }

    private void mostrarTrack(List<Punto> track) {
        List<GeoPoint> puntos = Mapas.aGeoPoints(track);
        lineaTrack.setPoints(puntos);
        actualizarTextoMapa();
        actualizarVolverInicio();
        if (!puntos.isEmpty() && !vistaRecuperada) {
            if (puntos.size() == 1 || !mapaColocado) {
                binding.mapa.mapaOsm.getController().setZoom(Mapas.ZOOM_POSICION);
            }
            binding.mapa.mapaOsm.getController().animateTo(puntos.get(puntos.size() - 1));
            mapaColocado = true;
        }
        vistaRecuperada = false; // los puntos nuevos sí centran el mapa
        binding.mapa.mapaOsm.invalidate();
    }

    /** «Buscando señal GPS…» mientras se graba y todavía no ha llegado ningún punto válido. */
    private void actualizarTextoMapa() {
        List<Punto> track = viewModel.getTrack().getValue();
        boolean grabando = viewModel.getEstado().getValue() == EstadoGrabacion.GRABANDO;
        binding.mapa.textoMapa.setText(R.string.grabar_buscando_gps);
        binding.mapa.textoMapa.setVisibility(grabando && (track == null || track.isEmpty()) ? View.VISIBLE : View.GONE);
    }

    private void mostrarTrazadoSeguido(List<Punto> trazado) {
        List<GeoPoint> puntos = Mapas.aGeoPoints(trazado);
        lineaSeguida.setPoints(puntos);
        List<Punto> track = viewModel.getTrack().getValue();
        if (track == null || track.isEmpty()) Mapas.encuadrar(binding.mapa.mapaOsm, puntos, null);
        binding.mapa.mapaOsm.invalidate();
    }

    // ---------------------------------------------------------------- Estado y cifras

    private void mostrarEstado(EstadoGrabacion estado) {
        boolean parada = estado == EstadoGrabacion.PARADA;
        binding.botonIniciar.setVisibility(parada ? View.VISIBLE : View.GONE);
        binding.grupoEnCurso.setVisibility(parada ? View.GONE : View.VISIBLE);
        binding.botonDejarSeguir.setVisibility(parada ? View.VISIBLE : View.GONE);

        int texto;
        int fondo;
        int colorTexto;
        switch (estado) {
            case GRABANDO:
                texto = R.string.grabar_estado_grabando;
                fondo = com.google.android.material.R.attr.colorErrorContainer;
                colorTexto = com.google.android.material.R.attr.colorOnErrorContainer;
                binding.botonPausar.setText(R.string.grabar_pausar);
                binding.botonPausar.setIconResource(R.drawable.ic_pausar);
                break;
            case PAUSADA:
                texto = R.string.grabar_estado_pausada;
                fondo = com.google.android.material.R.attr.colorTertiaryContainer;
                colorTexto = com.google.android.material.R.attr.colorOnTertiaryContainer;
                binding.botonPausar.setText(R.string.grabar_reanudar);
                binding.botonPausar.setIconResource(R.drawable.ic_iniciar);
                break;
            default:
                texto = R.string.grabar_estado_parada;
                fondo = com.google.android.material.R.attr.colorSurfaceContainerHighest;
                colorTexto = com.google.android.material.R.attr.colorOnSurfaceVariant;
        }
        binding.textoEstado.setText(texto);
        Formatos.pintarEtiqueta(binding.textoEstado, fondo, colorTexto);
        binding.grupoMultimedia.setVisibility(parada ? View.GONE : View.VISIBLE);
        // RM-16: late mientras se graba; se para al pausar o finalizar.
        if (estado == EstadoGrabacion.GRABANDO) {
            if (latido == null) latido = Animaciones.latir(binding.textoEstado);
        } else {
            Animaciones.pararLatido(latido, binding.textoEstado);
            latido = null;
        }
        actualizarTarjetaPermiso();
        actualizarTextoMapa();
        actualizarVolverInicio();
        mostrarEstadisticas();
    }

    private void actualizarVolverInicio() {
        List<Punto> track = viewModel.getTrack().getValue();
        boolean enCurso = viewModel.getEstado().getValue() != EstadoGrabacion.PARADA;
        binding.botonVolverInicio.setVisibility(enCurso && track != null && !track.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void mostrarEstadisticas() {
        EstadisticasGrabacion e = ultimasEstadisticas;
        if (e == null || binding == null) return;
        Context c = requireContext();
        binding.datoDistancia.valor.setText(Formatos.distanciaGrabacion(c, e.getDistanciaM()));
        binding.datoTiempo.valor.setText(Formatos.cronometro(e.getDuracionMs()));
        binding.datoRitmo.valor.setText(Formatos.ritmo(c, e.getDistanciaM(), e.getDuracionMs()));
        binding.datoDesnivel.valor.setText(Formatos.desnivelPositivo(c, e.getDesnivelPosM()));
        // RS-08: con el acelerómetro los pasos son estimados; sin ningún sensor, «—».
        Podometro.Fuente fuente = viewModel.getFuentePasos().getValue();
        boolean parada = viewModel.getEstado().getValue() == EstadoGrabacion.PARADA;
        if (parada) fuente = Podometro.fuenteDisponible(c);
        binding.datoPasos.etiqueta.setText(fuente == Podometro.Fuente.ACELEROMETRO
                ? R.string.grabar_pasos_estimados : R.string.grabar_pasos);
        binding.datoPasos.valor.setText(fuente == Podometro.Fuente.NINGUNA
                ? getString(R.string.sin_dato) : Formatos.pasos(c, e.getPasos()));
        Perfil p = viewModel.getPerfil().getValue();
        long kcal = p == null || p.getPesoKg() == null ? -1
                : CalculosRuta.caloriasKcal(p.getPesoKg(), e.getDistanciaM(), e.getDesnivelPosM());
        binding.datoCalorias.valor.setText(kcal < 0 ? getString(R.string.sin_dato) : getString(R.string.formato_kcal, kcal));
        describirEstadisticas(c, e, fuente, kcal);
    }

    /** RNF-06: TalkBack lee cada cifra como una frase («Tiempo: 12 minutos y 5 segundos»), no «0:12:05» ni «—». */
    private void describirEstadisticas(Context c, EstadisticasGrabacion e, Podometro.Fuente fuente, long kcal) {
        Resources r = getResources();
        int subida = (int) Math.round(e.getDesnivelPosM());
        Accesibilidad.dato(binding.datoDistancia.getRoot(), getString(R.string.grabar_distancia),
                Formatos.distanciaGrabacion(c, e.getDistanciaM()));
        Accesibilidad.dato(binding.datoTiempo.getRoot(), getString(R.string.grabar_tiempo),
                Accesibilidad.cronometro(c, e.getDuracionMs()));
        Accesibilidad.dato(binding.datoRitmo.getRoot(), getString(R.string.a11y_ritmo_etiqueta),
                Accesibilidad.ritmo(c, e.getDistanciaM(), e.getDuracionMs()));
        Accesibilidad.dato(binding.datoDesnivel.getRoot(), getString(R.string.a11y_desnivel_etiqueta),
                r.getQuantityString(R.plurals.a11y_metros_subida, subida, subida));
        Accesibilidad.dato(binding.datoPasos.getRoot(), binding.datoPasos.etiqueta.getText().toString(),
                fuente == Podometro.Fuente.NINGUNA ? Accesibilidad.sinDatos(c) : Formatos.pasos(c, e.getPasos()));
        Accesibilidad.dato(binding.datoCalorias.getRoot(), getString(R.string.grabar_calorias),
                kcal < 0 ? Accesibilidad.sinDatos(c) : r.getQuantityString(R.plurals.a11y_kcal, (int) kcal, (int) kcal));
    }

    // ---------------------------------------------------------------- Permisos e inicio

    /** RPM-08: al volver a la pantalla se revisa el permiso (pudo cambiarse en Ajustes). */
    private void actualizarTarjetaPermiso() {
        if (binding == null) return;
        boolean sinGps = !requireContext().getPackageManager().hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS);
        boolean parada = viewModel.getEstado().getValue() == EstadoGrabacion.PARADA;
        boolean falta = !GestorPermisos.tieneUbicacionPrecisa(requireContext());
        binding.tarjetaPermiso.setVisibility(parada && (sinGps || falta) ? View.VISIBLE : View.GONE);
        binding.textoPermiso.setText(sinGps ? R.string.grabar_sin_gps : R.string.grabar_tarjeta_permiso);
        binding.botonPermiso.setVisibility(sinGps ? View.GONE : View.VISIBLE);
        binding.botonIniciar.setEnabled(!sinGps);
    }

    private void pedirPermisosEIniciar() {
        permisos.pedirUbicacion(R.string.permiso_ubicacion_grabar, r -> {
            if (binding == null) return;
            actualizarTarjetaPermiso();
            switch (r) {
                case CONCEDIDO:
                    permisos.comprobarUbicacionActivada(activada -> {
                        if (binding == null) return;
                        if (activada == GestorPermisos.Respuesta.CONCEDIDO) pedirNotificacionesEIniciar();
                        else Avisos.mostrar(this, R.string.ubicacion_sistema_desactivada);
                    });
                    break;
                case APROXIMADA:
                    // RPM-06: con la aproximada no se graba; se explica y se ofrece la precisa.
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle(R.string.permiso_ubicacion_aproximada_titulo)
                            .setMessage(R.string.permiso_ubicacion_aproximada)
                            .setNegativeButton(R.string.ahora_no, null)
                            .setPositiveButton(R.string.permitir_precisa, (d, b) -> pedirPermisosEIniciar())
                            .show();
                    break;
                case DENEGADO_PERMANENTE:
                    permisos.ofrecerAjustes(R.string.permiso_ubicacion_permanente_titulo,
                            R.string.permiso_ubicacion_permanente);
                    break;
                default:
                    Avisos.mostrar(this, R.string.permiso_ubicacion_denegado_grabar);
            }
        });
    }

    private void pedirNotificacionesEIniciar() {
        permisos.pedirNotificaciones(R.string.permiso_notificaciones_grabar, notificaciones -> {
            if (binding == null) return;
            if (Podometro.tieneContador(requireContext())) {
                permisos.pedirActividadFisica(R.string.permiso_actividad_grabar,
                        actividad -> iniciar(notificaciones, actividad));
            } else {
                // Sin podómetro no hace falta el permiso: los pasos se estiman con el acelerómetro.
                iniciar(notificaciones, GestorPermisos.Respuesta.CONCEDIDO);
            }
        });
    }

    /** Se graba con o sin notificaciones y con o sin podómetro; se avisa de lo más importante. */
    private void iniciar(GestorPermisos.Respuesta notificaciones, GestorPermisos.Respuesta actividad) {
        if (binding == null) return;
        viewModel.iniciar();
        Perfil p = viewModel.getPerfil().getValue();
        if (notificaciones != GestorPermisos.Respuesta.CONCEDIDO) {
            Avisos.mostrar(this, R.string.permiso_notificaciones_denegado);
        } else if (actividad != GestorPermisos.Respuesta.CONCEDIDO) {
            Avisos.mostrar(this, R.string.permiso_actividad_denegado);
        } else if (p == null || p.getPesoKg() == null) {
            Avisos.mostrar(this, R.string.grabar_sin_peso);
        }
    }

    private void confirmarFinalizar() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.grabar_finalizar_titulo)
                .setMessage(R.string.grabar_finalizar_mensaje)
                .setNegativeButton(R.string.grabar_seguir_grabando, null)
                .setPositiveButton(R.string.grabar_finalizar, (dialogo, boton) -> viewModel.finalizar())
                .show();
    }

    // ---------------------------------------------------------------- Foto y nota de voz (fase 8)

    private void hacerFoto(Uri destino) {
        try {
            camara.launch(destino);
        } catch (ActivityNotFoundException e) {
            viewModel.alHacerFoto(false);
            Avisos.mostrar(this, R.string.multimedia_sin_camara);
        }
    }

    /** RPM-09: el micrófono se pide la primera vez que se pulsa; si se deniega, nota de texto. */
    private void alternarNota() {
        if (Boolean.TRUE.equals(viewModel.getGrabandoNota().getValue())) {
            viewModel.pararNota();
            return;
        }
        permisos.pedirMicrofono(R.string.permiso_microfono_explicacion, r -> {
            if (binding == null) return;
            if (r == GestorPermisos.Respuesta.CONCEDIDO) viewModel.empezarNota();
            else ofrecerNotaTexto(r == GestorPermisos.Respuesta.DENEGADO_PERMANENTE);
        });
    }

    private void ofrecerNotaTexto(boolean permanente) {
        DialogoTextoBinding d = DialogoTextoBinding.inflate(getLayoutInflater());
        d.campo.setHint(R.string.nota_texto_pista);
        d.texto.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        d.texto.setMinLines(2);
        MaterialAlertDialogBuilder dialogo = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.nota_texto_titulo)
                .setMessage(R.string.permiso_microfono_denegado)
                .setView(d.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, (x, b) -> viewModel.guardarNotaTexto(
                        d.texto.getText() == null ? "" : d.texto.getText().toString()));
        if (permanente) dialogo.setNeutralButton(R.string.abrir_ajustes, (x, b) -> permisos.abrirAjustesApp());
        dialogo.show();
    }

    private void mostrarNota(@Nullable Boolean grabando) {
        if (binding == null) return;
        boolean si = Boolean.TRUE.equals(grabando);
        if (si) {
            long ms = viewModel.getTiempoNota().getValue() == null ? 0 : viewModel.getTiempoNota().getValue();
            String tiempo = Formatos.minutosSegundos(ms) + " / " + Formatos.minutosSegundos(GrabadoraNotas.DURACION_MAXIMA_MS);
            binding.botonNotaVoz.setText(getString(R.string.grabar_parar_nota, tiempo));
            binding.botonNotaVoz.setContentDescription(getString(R.string.a11y_parar_nota,
                    Accesibilidad.duracionClip(requireContext(), ms)));
            if (!(binding.botonNotaVoz.getIcon() instanceof Animatable)) {
                // RM-16: el micrófono pasa a «grabando» con ondas (AnimatedVectorDrawable).
                binding.botonNotaVoz.setIcon(AppCompatResources.getDrawable(requireContext(), R.drawable.avd_microfono_grabando));
                Animaciones.vector(binding.botonNotaVoz.getIcon(), true);
            }
        } else {
            binding.botonNotaVoz.setText(R.string.grabar_nota_voz);
            binding.botonNotaVoz.setContentDescription(null);
            Animaciones.vector(binding.botonNotaVoz.getIcon(), false);
            binding.botonNotaVoz.setIconResource(R.drawable.ic_microfono);
        }
    }

    // ---------------------------------------------------------------- SOS (RF-20)

    private void confirmarSos() {
        Perfil p = viewModel.getPerfil().getValue();
        boolean hayContacto = p != null && !p.getContactoTelefono().trim().isEmpty();
        String contacto = hayContacto
                ? (p.getContactoNombre().trim().isEmpty() ? p.getContactoTelefono() : p.getContactoNombre()) : "";
        new MaterialAlertDialogBuilder(requireContext())
                .setIcon(R.drawable.ic_sos)
                .setTitle(R.string.sos_titulo)
                .setMessage(hayContacto ? getString(R.string.sos_dialogo_contacto, contacto)
                        : getString(R.string.sos_dialogo_sin_contacto))
                .setPositiveButton(R.string.sos_enviar, (d, b) -> obtenerUbicacionSos())
                .setNegativeButton(R.string.sos_llamar_112, (d, b) -> llamar112())
                .setNeutralButton(android.R.string.cancel, null)
                .show();
    }

    /**
     * Si se está grabando, el último punto es reciente y preciso. Si no, se consulta la posición
     * una vez. Sin permiso se envía igual, sin coordenadas: en una emergencia nada debe bloquear.
     */
    private void obtenerUbicacionSos() {
        List<Punto> track = viewModel.getTrack().getValue();
        if (track != null && !track.isEmpty()) {
            Punto u = track.get(track.size() - 1);
            enviarSos(u.getLat(), u.getLon(), u.getPrecisionM() == null ? 0 : u.getPrecisionM().floatValue(), u.getTiempo());
            return;
        }
        if (GestorPermisos.tieneUbicacion(requireContext())) {
            localizarSos();
            return;
        }
        permisos.pedirUbicacion(R.string.permiso_ubicacion_sos, r -> {
            if (binding == null) return;
            if (r == GestorPermisos.Respuesta.CONCEDIDO || r == GestorPermisos.Respuesta.APROXIMADA) {
                localizarSos();
            } else {
                Avisos.mostrar(this, R.string.sos_sin_ubicacion);
                enviarSosSinUbicacion();
            }
        });
    }

    private void localizarSos() {
        Avisos.mostrar(this, R.string.sos_obteniendo);
        if (cancelarSos != null) cancelarSos.cancel();
        cancelarSos = UbicacionActual.obtener(requireContext(), (Location l) -> {
            if (binding == null) return;
            if (l == null) {
                Avisos.mostrar(this, R.string.sos_sin_ubicacion);
                enviarSosSinUbicacion();
            } else {
                enviarSos(l.getLatitude(), l.getLongitude(), l.hasAccuracy() ? l.getAccuracy() : 0, l.getTime());
            }
        });
    }

    private void enviarSos(double lat, double lon, float precision, long tiempo) {
        String hora = DateFormat.getTimeFormat(requireContext()).format(new Date(tiempo));
        abrirMensaje(getString(R.string.sos_texto, MensajeSos.coordenadas(lat, lon),
                MensajeSos.precisionM(precision), hora, MensajeSos.enlaceMapa(lat, lon)));
    }

    private void enviarSosSinUbicacion() {
        abrirMensaje(getString(R.string.sos_texto_sin_ubicacion));
    }

    /**
     * Sin permiso SEND_SMS: se abre la app de mensajes con el texto escrito y el usuario lo envía.
     * Sin contacto en Perfil, el usuario elige app y destinatario.
     */
    private void abrirMensaje(String texto) {
        Perfil p = viewModel.getPerfil().getValue();
        String telefono = p == null ? "" : p.getContactoTelefono().trim();
        Intent intent;
        if (!telefono.isEmpty()) {
            intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(telefono)))
                    .putExtra("sms_body", texto);
        } else {
            intent = Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, texto), getString(R.string.sos_elegir_app));
        }
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Avisos.mostrar(this, R.string.sos_sin_app);
        }
    }

    /** ACTION_DIAL abre el marcador con el 112 escrito: no necesita permiso CALL_PHONE. */
    private void llamar112() {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")));
        } catch (ActivityNotFoundException e) {
            Avisos.mostrar(this, R.string.sos_sin_app);
        }
    }

    // ---------------------------------------------------------------- Ciclo de vida

    @Override
    public void onResume() {
        super.onResume();
        binding.mapa.mapaOsm.onResume();
        mapaNocturno.reanudar();
        actualizarTarjetaPermiso();
        viewModel.recargarPerfil();
    }

    /** RM-18: al salir de la pantalla la nota se para y se guarda (en segundo plano el micrófono se silencia). */
    @Override
    public void onStop() {
        if (!requireActivity().isChangingConfigurations()) viewModel.pararNota();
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
    public void onPause() {
        guardarVistaMapa();
        mapaNocturno.pausar();
        binding.mapa.mapaOsm.onPause();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        if (cancelarSos != null) cancelarSos.cancel();
        Animaciones.pararLatido(latido, binding.textoEstado);
        latido = null;
        miPosicion.liberar();
        binding.mapa.mapaOsm.onDetach();
        super.onDestroyView();
        binding = null;
    }
}
