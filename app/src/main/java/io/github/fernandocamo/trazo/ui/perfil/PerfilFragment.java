package io.github.fernandocamo.trazo.ui.perfil;

import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentPerfilBinding;
import io.github.fernandocamo.trazo.domain.Perfil;
import io.github.fernandocamo.trazo.ui.comun.Avisos;

/** Pestaña Perfil (RF-19): nombre, contacto de emergencia y «Borrar mis datos». */
public class PerfilFragment extends Fragment {

    private FragmentPerfilBinding binding;
    private PerfilViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPerfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(PerfilViewModel.class);
        // Tras girar, los campos recuperan lo que se estaba escribiendo: solo se rellenan la primera vez.
        if (savedInstanceState == null) mostrar(viewModel.getPerfil().getValue());

        binding.botonGuardar.setOnClickListener(v -> guardar());
        binding.botonBorrarDatos.setOnClickListener(v -> confirmarBorrado());
    }

    private void mostrar(Perfil p) {
        binding.textoNombre.setText(p.getNombre());
        binding.textoContacto.setText(p.getContactoNombre());
        binding.textoTelefono.setText(p.getContactoTelefono());
    }

    private void guardar() {
        String nombre = texto(binding.textoNombre.getText());
        String contacto = texto(binding.textoContacto.getText());
        String telefono = texto(binding.textoTelefono.getText());

        if (!contacto.isEmpty() && telefono.isEmpty()) {
            binding.campoTelefono.setError(getString(R.string.perfil_telefono_obligatorio));
            return;
        }
        if (!telefono.isEmpty() && !Patterns.PHONE.matcher(telefono).matches()) {
            binding.campoTelefono.setError(getString(R.string.perfil_telefono_no_valido));
            return;
        }
        binding.campoTelefono.setError(null);
        viewModel.guardar(new Perfil(nombre, contacto, telefono));
        Avisos.ocultarTeclado(binding.getRoot());
        Avisos.mostrar(this, R.string.perfil_guardado);
    }

    private void confirmarBorrado() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.perfil_borrar_titulo)
                .setMessage(R.string.perfil_borrar_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.perfil_borrar_confirmar, (dialogo, boton) -> {
                    viewModel.borrarDatos();
                    mostrar(Perfil.VACIO);
                    binding.campoTelefono.setError(null);
                    Avisos.mostrar(this, R.string.perfil_datos_borrados);
                })
                .show();
    }

    private static String texto(@Nullable CharSequence s) {
        return s == null ? "" : s.toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
