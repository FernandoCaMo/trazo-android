package io.github.fernandocamo.trazo.ui.perfil;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import io.github.fernandocamo.trazo.databinding.FragmentPerfilBinding;

/** Pestaña «Perfil». Fase 0: pantalla vacía con texto provisional. */
public class PerfilFragment extends Fragment {

    private FragmentPerfilBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPerfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // la vista del Fragment muere antes que el Fragment: evitamos fugas
    }
}
