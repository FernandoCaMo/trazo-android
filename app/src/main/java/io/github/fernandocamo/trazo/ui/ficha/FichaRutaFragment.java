package io.github.fernandocamo.trazo.ui.ficha;

import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import java.util.Date;
import java.util.Locale;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentFichaRutaBinding;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.ui.comun.Formatos;
import io.github.fernandocamo.trazo.ui.grabar.GrabarFragment;

/** Ficha de una ruta del catálogo (RF-04): mapa, datos, descripción y previsión. */
public class FichaRutaFragment extends Fragment {

    /** Nombres de los argumentos declarados en nav_graph.xml. */
    public static final String ARG_ID_REMOTO = "idRemoto";
    public static final String ARG_NOMBRE_RUTA = "nombreRuta";

    private FragmentFichaRutaBinding binding;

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

        AdaptadorPrevision adaptadorPrevision = new AdaptadorPrevision();
        binding.listaPrevision.setAdapter(adaptadorPrevision);

        viewModel.getRuta().observe(getViewLifecycleOwner(), carga -> mostrarRuta(carga.ruta));
        viewModel.getFavorita().observe(getViewLifecycleOwner(), this::mostrarFavorita);
        viewModel.getAviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });
        viewModel.getPrevision().observe(getViewLifecycleOwner(), carga -> mostrarPrevision(carga, adaptadorPrevision));

        binding.botonSeguir.setOnClickListener(v -> seguirRuta());
        binding.botonFavorita.setEnabled(false); // hasta saber si ya es favorita
        binding.botonFavorita.setOnClickListener(v -> viewModel.cambiarFavorita());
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

    private void mostrarFavorita(boolean favorita) {
        binding.botonFavorita.setEnabled(true);
        binding.botonFavorita.setText(favorita ? R.string.ficha_quitar_favorita : R.string.ficha_anadir_favorita);
        binding.botonFavorita.setIconResource(favorita ? R.drawable.ic_favorita : R.drawable.ic_favorita_no);
    }

    private void mostrarRuta(@Nullable RutaCatalogo r) {
        if (r == null) {
            binding.textoDescripcion.setText(R.string.ficha_no_encontrada);
            binding.botonSeguir.setEnabled(false);
            binding.botonFavorita.setEnabled(false);
            return;
        }
        String coordenadas = String.format(Locale.ROOT, getString(R.string.formato_coordenadas),
                r.getLatInicio(), r.getLonInicio());
        binding.mapa.textoMapa.setText(getString(R.string.ficha_inicio, coordenadas));
        binding.mapa.getRoot().setContentDescription(getString(R.string.desc_mapa, coordenadas));

        binding.textoUbicacion.setText(Formatos.ubicacion(requireContext(), r));
        Formatos.pintarEtiquetaDificultad(binding.etiquetaDificultad, r.getDificultad());
        binding.datoDistancia.valor.setText(Formatos.distanciaKm(requireContext(), r.getDistanciaKm()));
        binding.datoDesnivel.valor.setText(Formatos.metros(requireContext(), r.getDesnivelM()));
        binding.datoDuracion.valor.setText(Formatos.duracionMin(requireContext(), r.getDuracionMin()));
        binding.datoTipo.valor.setText(Formatos.tipo(requireContext(), r.isCircular()));
        binding.textoDescripcion.setText(r.getDescripcion());
    }

    /**
     * Explorar → Ficha → Grabar. Se navega como al pulsar la pestaña Grabar (guardando la pila
     * de Explorar), pero pasando la ruta que se quiere seguir.
     */
    private void seguirRuta() {
        NavController nav = NavHostFragment.findNavController(this);
        Bundle args = new Bundle();
        args.putString(GrabarFragment.ARG_ID_RUTA_SEGUIDA, requireArguments().getString(ARG_ID_REMOTO));
        NavOptions opciones = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(nav.getGraph().getStartDestinationId(), false, true)
                .build();
        nav.navigate(R.id.grabarFragment, args, opciones);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
