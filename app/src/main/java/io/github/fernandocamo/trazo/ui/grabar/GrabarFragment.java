package io.github.fernandocamo.trazo.ui.grabar;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentGrabarBinding;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/** Pestaña Grabar (RF-06, RF-07). Tiene layout vertical y horizontal (layout-land). */
public class GrabarFragment extends Fragment {

    /** Argumento opcional declarado en nav_graph.xml: la ruta del catálogo que se sigue. */
    public static final String ARG_ID_RUTA_SEGUIDA = "idRutaSeguida";

    private FragmentGrabarBinding binding;
    private GrabarViewModel viewModel;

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
        Bundle args = getArguments();
        if (savedInstanceState == null && args != null && args.getString(ARG_ID_RUTA_SEGUIDA) != null) {
            viewModel.seguirRuta(args.getString(ARG_ID_RUTA_SEGUIDA));
        }

        binding.datoDistancia.etiqueta.setText(R.string.grabar_distancia);
        binding.datoTiempo.etiqueta.setText(R.string.grabar_tiempo);
        binding.datoRitmo.etiqueta.setText(R.string.grabar_ritmo);
        binding.datoDesnivel.etiqueta.setText(R.string.grabar_desnivel);
        binding.datoPasos.etiqueta.setText(R.string.grabar_pasos);
        binding.mapa.getRoot().setContentDescription(getString(R.string.desc_mapa_grabacion));
        binding.mapa.textoMapa.setText(R.string.desc_mapa_grabacion);

        binding.botonIniciar.setOnClickListener(v -> viewModel.iniciar());
        binding.botonPausar.setOnClickListener(v -> viewModel.pausarOReanudar());
        binding.botonFinalizar.setOnClickListener(v -> confirmarFinalizar());
        binding.botonDejarSeguir.setOnClickListener(v -> viewModel.dejarDeSeguir());

        viewModel.getEstado().observe(getViewLifecycleOwner(), this::mostrarEstado);
        viewModel.getEstadisticas().observe(getViewLifecycleOwner(), this::mostrarEstadisticas);
        viewModel.getRutaSeguida().observe(getViewLifecycleOwner(), ruta -> {
            binding.tarjetaSiguiendo.setVisibility(ruta == null ? View.GONE : View.VISIBLE);
            if (ruta != null) binding.textoSiguiendo.setText(getString(R.string.grabar_siguiendo, ruta.getNombre()));
        });
    }

    private void mostrarEstado(EstadoGrabacion estado) {
        boolean parada = estado == EstadoGrabacion.PARADA;
        binding.botonIniciar.setVisibility(parada ? View.VISIBLE : View.GONE);
        binding.grupoEnCurso.setVisibility(parada ? View.GONE : View.VISIBLE);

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
    }

    private void mostrarEstadisticas(EstadisticasGrabacion e) {
        Context c = requireContext();
        binding.datoDistancia.valor.setText(Formatos.distanciaGrabacion(c, e.getDistanciaM()));
        binding.datoTiempo.valor.setText(Formatos.cronometro(e.getDuracionMs()));
        binding.datoRitmo.valor.setText(Formatos.ritmo(c, e.getDistanciaM(), e.getDuracionMs()));
        binding.datoDesnivel.valor.setText(Formatos.desnivelPositivo(c, e.getDesnivelPosM()));
        binding.datoPasos.valor.setText(Formatos.pasos(c, e.getPasos()));
    }

    private void confirmarFinalizar() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.grabar_finalizar_titulo)
                .setMessage(R.string.grabar_finalizar_mensaje)
                .setNegativeButton(R.string.grabar_seguir_grabando, null)
                .setPositiveButton(R.string.grabar_finalizar, (dialogo, boton) -> {
                    viewModel.finalizar();
                    Avisos.mostrar(this, R.string.grabar_finalizada);
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
