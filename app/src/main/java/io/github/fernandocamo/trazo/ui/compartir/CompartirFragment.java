package io.github.fernandocamo.trazo.ui.compartir;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.io.File;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.databinding.FragmentCompartirBinding;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.inalambrico.BluetoothCompartir;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Estado;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Motivo;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Rol;
import io.github.fernandocamo.trazo.permisos.GestorPermisos;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.ui.comun.Titulo;

/**
 * Enviar (desde Mis rutas → ⋮ → Enviar por Bluetooth) o recibir (Mis rutas → Recibir por
 * Bluetooth) una ruta entre dos móviles sin Internet (RF-15, RC-14 a RC-19). La pantalla solo
 * refleja el estado de {@link BluetoothCompartir} y lanza las acciones; los permisos se piden al
 * pulsar cada botón (RPM-02) y, si se deniegan, se ofrece compartir el GPX con otra app (RPM-04).
 */
public class CompartirFragment extends Fragment {

    public static final String ARG_ID_RUTA = "idRuta";
    public static final String ARG_RECIBIR = "recibir";
    /** Autoridad del FileProvider: el paquete más este sufijo (ver AndroidManifest.xml). */
    private static final String AUTORIDAD = ".archivos";

    private FragmentCompartirBinding binding;
    private CompartirViewModel viewModel;
    private GestorPermisos permisos;
    private AdaptadorDispositivos adaptador;
    private Rol rol;

    private final ActivityResultLauncher<Intent> activarBluetooth = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() != Activity.RESULT_OK && binding != null) {
                    Avisos.mostrar(this, rol == Rol.EMISOR ? R.string.compartir_sin_activar_enviar
                            : R.string.compartir_sin_activar_recibir);
                }
            });

    private final ActivityResultLauncher<Intent> hacerVisible = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::alHacerseVisible);

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permisos = new GestorPermisos(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCompartirBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        rol = args.getBoolean(ARG_RECIBIR, false) ? Rol.RECEPTOR : Rol.EMISOR;
        if (rol == Rol.RECEPTOR) Titulo.poner(this, getString(R.string.compartir_titulo_recibir));

        viewModel = new ViewModelProvider(this).get(CompartirViewModel.class);
        viewModel.iniciar(rol, args.getLong(ARG_ID_RUTA, Ruta.SIN_ID));

        adaptador = new AdaptadorDispositivos(d -> pedirPermisos(false, () -> viewModel.enviar(d)));
        binding.listaDispositivos.setAdapter(adaptador);
        boolean emisor = rol == Rol.EMISOR;
        binding.grupoEmisor.setVisibility(emisor ? View.VISIBLE : View.GONE);
        binding.textoAyudaRecibir.setVisibility(emisor ? View.GONE : View.VISIBLE);

        binding.botonPrincipal.setOnClickListener(v -> accionPrincipal());
        binding.botonCancelar.setOnClickListener(v -> viewModel.bt().cancelar());
        binding.botonOtraApp.setOnClickListener(v -> viewModel.prepararArchivo());

        viewModel.getSituacion().observe(getViewLifecycleOwner(), this::mostrar);
        viewModel.getDispositivos().observe(getViewLifecycleOwner(), lista -> {
            adaptador.submitList(lista);
            binding.textoSinDispositivos.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getAviso().observe(getViewLifecycleOwner(), e -> {
            Integer texto = e.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });
        viewModel.getArchivo().observe(getViewLifecycleOwner(), e -> {
            File f = e.consumir();
            if (f != null) compartirConOtraApp(f);
        });

        // El emisor ve enseguida los móviles vinculados (sin buscar): solo necesita CONNECT.
        if (emisor && savedInstanceState == null
                && BluetoothCompartir.tienePermisos(requireContext(), Rol.EMISOR, false)) {
            viewModel.bt().actualizarVinculados();
        }
    }

    // ---------------------------------------------------------------- Acciones

    private void accionPrincipal() {
        BluetoothCompartir.Situacion s = viewModel.getSituacion().getValue();
        if (s == null) return;
        if (s.estado == Estado.APAGADO) {
            pedirPermisos(false, () -> lanzar(activarBluetooth, new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)));
        } else if (rol == Rol.EMISOR) {
            pedirPermisos(true, () -> {
                viewModel.bt().actualizarVinculados();
                viewModel.bt().reiniciar();
                viewModel.bt().buscar();
            });
        } else {
            pedirPermisos(false, () -> {
                viewModel.bt().reiniciar();
                // Visible para que lo encuentre un móvil no vinculado; Android pregunta al usuario.
                Intent visible = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                        .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, BluetoothCompartir.ESPERA_RECEPTOR_S);
                lanzar(hacerVisible, visible);
            });
        }
    }

    private void alHacerseVisible(ActivityResult r) {
        if (binding == null) return;
        // Devuelve la duración si acepta y RESULT_CANCELED si no; se espera igual (los vinculados sí conectan).
        if (r.getResultCode() == Activity.RESULT_CANCELED) Avisos.mostrar(this, R.string.compartir_sin_visibilidad);
        viewModel.escuchar();
    }

    /** Pide los permisos de esta acción (RPM-02) y, si se conceden, la hace. */
    private void pedirPermisos(boolean paraBuscar, Runnable accion) {
        String[] necesarios = BluetoothCompartir.permisosNecesarios(rol, paraBuscar);
        int explicacion = rol == Rol.RECEPTOR ? R.string.permiso_bluetooth_recibir
                : paraBuscar ? R.string.permiso_bluetooth_buscar : R.string.permiso_bluetooth_enviar;
        permisos.pedirVarios(necesarios, R.string.permiso_bluetooth_titulo, explicacion, r -> {
            if (binding == null) return;
            if (r == GestorPermisos.Respuesta.CONCEDIDO) {
                accion.run();
            } else if (r == GestorPermisos.Respuesta.DENEGADO_PERMANENTE) {
                permisos.ofrecerAjustes(R.string.permiso_bluetooth_titulo, rol == Rol.EMISOR
                        ? R.string.permiso_bluetooth_permanente_enviar : R.string.permiso_bluetooth_permanente_recibir);
            } else {
                Avisos.mostrar(this, rol == Rol.EMISOR ? R.string.permiso_bluetooth_denegado_enviar
                        : R.string.permiso_bluetooth_denegado_recibir);
            }
        });
    }

    private void lanzar(ActivityResultLauncher<Intent> lanzador, Intent intent) {
        try {
            lanzador.launch(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Registro.error("No se puede abrir el diálogo de Bluetooth", e);
            Avisos.mostrar(this, R.string.compartir_error_sistema);
        }
    }

    /** Alternativa sin Bluetooth: el GPX va por la app que elija el usuario (correo, mensajería…). */
    private void compartirConOtraApp(File f) {
        Context c = requireContext();
        Uri uri = FileProvider.getUriForFile(c, c.getPackageName() + AUTORIDAD, f);
        Intent enviar = new Intent(Intent.ACTION_SEND)
                .setType("application/gpx+xml")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(enviar, getString(R.string.compartir_elegir_app)));
        } catch (ActivityNotFoundException e) {
            Avisos.mostrar(this, R.string.compartir_sin_apps);
        }
    }

    // ---------------------------------------------------------------- Estado

    private void mostrar(BluetoothCompartir.Situacion s) {
        boolean emisor = rol == Rol.EMISOR;
        boolean activo = s.estado.activo();
        binding.progreso.setVisibility(activo ? View.VISIBLE : View.GONE);
        binding.botonCancelar.setVisibility(activo ? View.VISIBLE : View.GONE);
        binding.textoEstado.setText(textoEstado(s));

        boolean conBluetooth = s.estado != Estado.SIN_BLUETOOTH;
        binding.botonPrincipal.setVisibility(conBluetooth && !activo ? View.VISIBLE : View.GONE);
        if (s.estado == Estado.APAGADO) {
            binding.botonPrincipal.setText(R.string.compartir_activar);
        } else if (emisor) {
            binding.botonPrincipal.setText(R.string.compartir_buscar);
        } else {
            binding.botonPrincipal.setText(s.estado == Estado.LISTO
                    ? R.string.compartir_esperar : R.string.compartir_esperar_otra);
        }

        boolean lista = emisor && conBluetooth && s.estado != Estado.APAGADO;
        binding.grupoLista.setVisibility(lista ? View.VISIBLE : View.GONE);
        adaptador.setActivo(s.estado != Estado.CONECTANDO && s.estado != Estado.TRANSFIRIENDO);
        binding.textoSinDispositivos.setText(s.estado == Estado.BUSCANDO
                ? R.string.compartir_sin_dispositivos_buscando : R.string.compartir_sin_dispositivos);

        String propio = viewModel.bt().nombrePropio();
        binding.textoAyudaRecibir.setText(propio == null ? getString(R.string.compartir_ayuda_recibir_sin_nombre)
                : getString(R.string.compartir_ayuda_recibir, propio));
    }

    private String textoEstado(BluetoothCompartir.Situacion s) {
        boolean emisor = rol == Rol.EMISOR;
        String otro = s.detalle != null ? s.detalle : getString(R.string.compartir_otro_movil);
        switch (s.estado) {
            case SIN_BLUETOOTH:
                return getString(emisor ? R.string.compartir_sin_bluetooth_enviar : R.string.compartir_sin_bluetooth_recibir);
            case APAGADO:
                return getString(s.motivo == Motivo.BLUETOOTH_APAGADO
                        ? R.string.compartir_se_apago : R.string.compartir_apagado);
            case BUSCANDO:
                return getString(R.string.compartir_buscando);
            case ESPERANDO:
                int minutos = BluetoothCompartir.ESPERA_RECEPTOR_S / 60;
                return getResources().getQuantityString(R.plurals.compartir_esperando, minutos, minutos);
            case CONECTANDO:
                return getString(R.string.compartir_conectando, otro);
            case TRANSFIRIENDO:
                return getString(emisor ? R.string.compartir_enviando : R.string.compartir_recibiendo, otro);
            case COMPLETADO:
                return getString(emisor ? R.string.compartir_enviada : R.string.compartir_recibida, otro);
            case ERROR:
                return getString(textoError(s.motivo));
            default:
                return getString(emisor ? R.string.compartir_listo_enviar : R.string.compartir_listo_recibir);
        }
    }

    @StringRes
    private static int textoError(@Nullable Motivo m) {
        if (m == null) return R.string.compartir_error_conexion;
        switch (m) {
            case NO_CONECTA: return R.string.compartir_error_no_conecta;
            case DATOS_NO_VALIDOS: return R.string.compartir_error_datos;
            case RECHAZADA: return R.string.compartir_error_rechazada;
            case TIEMPO_AGOTADO: return R.string.compartir_error_tiempo;
            default: return R.string.compartir_error_conexion;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
