package io.github.fernandocamo.trazo.ui.misrutas;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import io.github.fernandocamo.trazo.databinding.FragmentMisRutasBinding;

/** Pestaña Mis rutas (RF-09). Fase 1: solo la lista; renombrar, notas y borrar llegan en la fase 2. */
public class MisRutasFragment extends Fragment {

    private FragmentMisRutasBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMisRutasBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MisRutasViewModel viewModel = new ViewModelProvider(this).get(MisRutasViewModel.class);
        AdaptadorMisRutas adaptador = new AdaptadorMisRutas();
        binding.listaMisRutas.setAdapter(adaptador);
        viewModel.getRutas().observe(getViewLifecycleOwner(), rutas -> {
            adaptador.submitList(rutas);
            binding.textoVacio.setVisibility(rutas.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // la vista del Fragment muere antes que el Fragment: evitamos fugas
    }
}
