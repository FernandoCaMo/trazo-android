package io.github.fernandocamo.trazo.ui.explorar;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentExplorarBinding;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.ui.ficha.FichaRutaFragment;

/** Pestaña Explorar: catálogo con búsqueda (RF-02) y filtros (RF-03). */
public class ExplorarFragment extends Fragment {

    private FragmentExplorarBinding binding;
    private ExplorarViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExplorarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ExplorarViewModel.class);

        AdaptadorRutasCatalogo adaptador = new AdaptadorRutasCatalogo(this::abrirFicha);
        binding.listaRutas.setAdapter(adaptador);

        binding.textoBusqueda.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int inicio, int cuenta, int despues) { }
            @Override public void onTextChanged(CharSequence s, int inicio, int antes, int cuenta) { }
            @Override public void afterTextChanged(Editable s) {
                viewModel.setTexto(s.toString());
            }
        });
        binding.textoBusqueda.setOnEditorActionListener((v, accion, evento) -> {
            if (accion != EditorInfo.IME_ACTION_SEARCH) return false;
            Avisos.ocultarTeclado(v);
            return true;
        });

        binding.botonFiltros.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(FiltrosBottomSheet.ETIQUETA) == null) {
                new FiltrosBottomSheet().show(getChildFragmentManager(), FiltrosBottomSheet.ETIQUETA);
            }
        });
        binding.botonVerTodas.setOnClickListener(v -> {
            if (viewModel.getEstado().getValue() == ExplorarViewModel.EstadoCatalogo.CON_RUTAS) {
                binding.textoBusqueda.setText(null);
                viewModel.verTodas();
            } else {
                viewModel.sincronizar(true); // «Reintentar»
            }
        });

        viewModel.getRutas().observe(getViewLifecycleOwner(), rutas -> {
            adaptador.submitList(rutas);
            boolean vacia = rutas.isEmpty();
            binding.grupoVacio.setVisibility(vacia ? View.VISIBLE : View.GONE);
            binding.listaRutas.setVisibility(vacia ? View.INVISIBLE : View.VISIBLE);
            binding.textoResultados.setText(getResources().getQuantityString(
                    R.plurals.explorar_num_resultados, rutas.size(), rutas.size()));
        });
        viewModel.getEstado().observe(getViewLifecycleOwner(), this::mostrarEstado);
        viewModel.getDescargando().observe(getViewLifecycleOwner(), bajando -> {
            boolean si = Boolean.TRUE.equals(bajando);
            // Si la descarga la ha pedido el usuario deslizando, ya se ve el círculo: no hace falta la barra.
            binding.barraDescarga.setVisibility(si && !binding.deslizarActualizar.isRefreshing() ? View.VISIBLE : View.GONE);
            if (!si) binding.deslizarActualizar.setRefreshing(false);
        });
        binding.deslizarActualizar.setOnRefreshListener(() -> viewModel.sincronizar(true));
        // En cada cambio de conectividad: con red se descarga el catálogo si hace falta (por
        // ejemplo, la primera vez); sin red el repositorio responde SIN_RED y la pantalla vacía lo explica.
        viewModel.getHayRed().observe(getViewLifecycleOwner(), hayRed -> {
            viewModel.sincronizar(false);
            if (Boolean.TRUE.equals(hayRed)) viewModel.precargarTrazadosFavoritas(); // solo actúa con Wi-Fi
        });
        viewModel.getAviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });
        viewModel.getFiltro().observe(getViewLifecycleOwner(), filtro -> {
            int activos = filtro.numFiltrosActivos();
            binding.botonFiltros.setText(activos == 0
                    ? getString(R.string.explorar_filtros)
                    : getString(R.string.explorar_filtros_activos, activos));
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.recargar();
    }

    /** Texto y botón de la pantalla vacía según el estado del catálogo. */
    private void mostrarEstado(ExplorarViewModel.EstadoCatalogo estado) {
        boolean conRutas = estado == ExplorarViewModel.EstadoCatalogo.CON_RUTAS;
        binding.botonFiltros.setEnabled(conRutas);
        binding.campoBusqueda.setEnabled(conRutas);
        switch (estado) {
            case DESCARGANDO:
                binding.textoVacio.setText(R.string.explorar_descargando);
                binding.botonVerTodas.setVisibility(View.GONE);
                break;
            case VACIO_SIN_RED:
                binding.textoVacio.setText(R.string.explorar_vacio_sin_red);
                binding.botonVerTodas.setVisibility(View.GONE); // se descargará solo al volver la red
                break;
            case VACIO_ERROR:
                binding.textoVacio.setText(viewModel.getMensajeError());
                binding.botonVerTodas.setText(R.string.reintentar);
                binding.botonVerTodas.setVisibility(View.VISIBLE);
                break;
            default:
                binding.textoVacio.setText(R.string.explorar_sin_resultados);
                binding.botonVerTodas.setText(R.string.explorar_ver_todas);
                binding.botonVerTodas.setVisibility(View.VISIBLE);
                break;
        }
    }

    private void abrirFicha(RutaCatalogo ruta) {
        Bundle args = new Bundle();
        args.putString(FichaRutaFragment.ARG_ID_REMOTO, ruta.getIdRemoto());
        args.putString(FichaRutaFragment.ARG_NOMBRE_RUTA, ruta.getNombre());
        NavHostFragment.findNavController(this).navigate(R.id.action_explorar_a_ficha, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // la vista del Fragment muere antes que el Fragment: evitamos fugas
    }
}
