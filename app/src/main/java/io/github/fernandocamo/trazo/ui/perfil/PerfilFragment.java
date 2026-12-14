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

import java.text.DecimalFormat;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentPerfilBinding;
import io.github.fernandocamo.trazo.domain.Perfil;
import io.github.fernandocamo.trazo.ui.comun.Avisos;

/** Pestaña Perfil (RF-19): alias, peso, contacto de emergencia y «Borrar mis datos». */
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
        viewModel.getPerfil().observe(getViewLifecycleOwner(), evento -> {
            Perfil p = evento.consumir();
            if (p != null) mostrar(p);
        });
        viewModel.getAviso().observe(getViewLifecycleOwner(), evento -> {
            Integer texto = evento.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });

        binding.campoPeso.setHelperText(getString(R.string.perfil_peso_ayuda));
        binding.botonGuardar.setOnClickListener(v -> guardar());
        binding.botonBorrarDatos.setOnClickListener(v -> confirmarBorrado());
    }

    private void mostrar(Perfil p) {
        binding.textoAlias.setText(p.getAlias());
        binding.textoPeso.setText(p.getPesoKg() == null ? "" : new DecimalFormat("0.#").format(p.getPesoKg()));
        binding.textoContacto.setText(p.getContactoNombre());
        binding.textoTelefono.setText(p.getContactoTelefono());
        binding.campoPeso.setError(null);
        binding.campoTelefono.setError(null);
    }

    private void guardar() {
        String alias = texto(binding.textoAlias.getText());
        String contacto = texto(binding.textoContacto.getText());
        String telefono = texto(binding.textoTelefono.getText());

        Double peso;
        try {
            peso = Perfil.interpretarPeso(texto(binding.textoPeso.getText()));
        } catch (NumberFormatException e) {
            peso = Double.NaN;
        }
        boolean pesoCorrecto = peso == null || Perfil.pesoValido(peso);
        binding.campoPeso.setError(pesoCorrecto ? null : getString(R.string.perfil_peso_no_valido,
                (int) Perfil.PESO_MINIMO_KG, (int) Perfil.PESO_MAXIMO_KG));

        String errorTelefono = null;
        if (!contacto.isEmpty() && telefono.isEmpty()) {
            errorTelefono = getString(R.string.perfil_telefono_obligatorio);
        } else if (!telefono.isEmpty() && !Patterns.PHONE.matcher(telefono).matches()) {
            errorTelefono = getString(R.string.perfil_telefono_no_valido);
        }
        binding.campoTelefono.setError(errorTelefono);

        if (!pesoCorrecto) {
            binding.textoPeso.requestFocus();
            return;
        }
        if (errorTelefono != null) {
            binding.textoTelefono.requestFocus();
            return;
        }
        viewModel.guardar(new Perfil(alias, peso, contacto, telefono));
        Avisos.ocultarTeclado(binding.getRoot());
    }

    private void confirmarBorrado() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.perfil_borrar_titulo)
                .setMessage(R.string.perfil_borrar_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.perfil_borrar_confirmar, (dialogo, boton) -> viewModel.borrarDatos())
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
