package io.github.fernandocamo.trazo.ui.multimedia;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentRecuerdoBinding;
import io.github.fernandocamo.trazo.multimedia.Filtro;
import io.github.fernandocamo.trazo.permisos.GestorPermisos;
import io.github.fernandocamo.trazo.ui.comun.Avisos;

/** Crear y compartir un recuerdo (CU-12, RM-05 a RM-07). */
public class RecuerdoFragment extends Fragment {

    public static final String ARG_ID_RUTA = "idRuta";
    public static final String ARG_ID_FOTO = "idFoto";

    private FragmentRecuerdoBinding binding;
    private RecuerdoViewModel viewModel;
    private GestorPermisos permisos;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permisos = new GestorPermisos(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRecuerdoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(RecuerdoViewModel.class);
        viewModel.cargar(requireArguments().getLong(ARG_ID_RUTA), requireArguments().getLong(ARG_ID_FOTO));

        binding.grupoFiltros.check(idChip(viewModel.getFiltro()));
        binding.grupoFiltros.setOnCheckedStateChangeListener((grupo, marcados) -> {
            if (marcados.isEmpty()) return;
            int id = marcados.get(0);
            viewModel.elegirFiltro(id == R.id.filtro_blanco_negro ? Filtro.BLANCO_Y_NEGRO
                    : id == R.id.filtro_calido ? Filtro.CALIDO : Filtro.ORIGINAL);
        });
        binding.botonCompartir.setOnClickListener(v -> viewModel.guardar(false));
        binding.botonGuardar.setOnClickListener(v -> guardarEnGaleria());

        viewModel.getVistaPrevia().observe(getViewLifecycleOwner(), b -> {
            binding.vistaPrevia.setImageBitmap(b);
            binding.vistaPrevia.setContentDescription(getString(R.string.a11y_recuerdo,
                    getString(viewModel.getFiltro().getNombre())));
        });
        viewModel.getOcupado().observe(getViewLifecycleOwner(), ocupado -> {
            binding.cargando.setVisibility(ocupado ? View.VISIBLE : View.GONE);
            binding.botonCompartir.setEnabled(!ocupado);
            binding.botonGuardar.setEnabled(!ocupado);
        });
        viewModel.getAviso().observe(getViewLifecycleOwner(), e -> {
            Integer texto = e.consumir();
            if (texto != null) Avisos.mostrar(this, texto);
        });
        viewModel.getCompartir().observe(getViewLifecycleOwner(), e -> {
            Uri uri = e.consumir();
            if (uri != null) compartir(uri);
        });
        viewModel.getCerrar().observe(getViewLifecycleOwner(), e -> {
            if (e.consumir() != null) NavHostFragment.findNavController(this).navigateUp();
        });
    }

    private static int idChip(Filtro f) {
        switch (f) {
            case BLANCO_Y_NEGRO: return R.id.filtro_blanco_negro;
            case CALIDO: return R.id.filtro_calido;
            default: return R.id.filtro_original;
        }
    }

    /** RPM-11: en Android 8 y 9 hace falta permiso; si se deniega, se ofrece compartir. */
    private void guardarEnGaleria() {
        permisos.pedirGuardarEnGaleria(R.string.permiso_galeria_explicacion, r -> {
            if (binding == null) return;
            if (r == GestorPermisos.Respuesta.CONCEDIDO) viewModel.guardar(true);
            else Avisos.mostrar(this, R.string.permiso_galeria_denegado);
        });
    }

    private void compartir(Uri uri) {
        Intent enviar = new Intent(Intent.ACTION_SEND)
                .setType("image/jpeg")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        enviar.setClipData(ClipData.newRawUri(null, uri)); // la vista previa del selector también puede leerla
        try {
            startActivity(Intent.createChooser(enviar, getString(R.string.recuerdo_compartir_con)));
        } catch (ActivityNotFoundException e) {
            Avisos.mostrar(this, R.string.recuerdo_sin_app);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
