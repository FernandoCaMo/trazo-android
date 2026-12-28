package io.github.fernandocamo.trazo.ui.misrutas;

import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.DialogoTextoBinding;
import io.github.fernandocamo.trazo.databinding.FragmentMisRutasBinding;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.ui.comun.Avisos;
import io.github.fernandocamo.trazo.ui.compartir.CompartirFragment;
import io.github.fernandocamo.trazo.ui.multimedia.RutaMultimediaFragment;

/**
 * Pestaña Mis rutas (RF-09): lista, renombrar, notas, borrar, exportar e importar GPX. Los
 * archivos se eligen con el selector del sistema (Storage Access Framework): no hace falta
 * ningún permiso de almacenamiento.
 */
public class MisRutasFragment extends Fragment {

    /** Tipos MIME que puede tener un GPX según la app que lo guardó. */
    private static final String[] TIPOS_GPX = {
            "application/gpx+xml", "application/xml", "text/xml", "application/octet-stream"};
    private static final String ESTADO_ID_EXPORTAR = "idExportar";

    private FragmentMisRutasBinding binding;
    private MisRutasViewModel viewModel;
    /** Ruta que se está exportando mientras el usuario elige dónde guardarla. */
    private long idExportar = Ruta.SIN_ID;

    private final ActivityResultLauncher<String[]> elegirGpx = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) viewModel.importar(uri);
            });

    private final ActivityResultLauncher<String> crearGpx = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/gpx+xml"), this::exportarA);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMisRutasBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) idExportar = savedInstanceState.getLong(ESTADO_ID_EXPORTAR, Ruta.SIN_ID);
        viewModel = new ViewModelProvider(this).get(MisRutasViewModel.class);
        AdaptadorMisRutas adaptador = new AdaptadorMisRutas(this::mostrarOpciones);
        binding.listaMisRutas.setAdapter(adaptador);
        viewModel.getRutas().observe(getViewLifecycleOwner(), rutas -> {
            adaptador.submitList(rutas);
            binding.textoVacio.setVisibility(rutas.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getAviso().observe(getViewLifecycleOwner(), evento -> {
            String texto = evento.consumir();
            if (texto != null) Avisos.mostrar(this, texto, binding.botonImportar);
        });
        binding.botonImportar.setOnClickListener(v -> elegirGpx.launch(TIPOS_GPX));
        // RF-15: recibir una ruta por Bluetooth, en la barra superior.
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_mis_rutas, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() != R.id.accion_recibir_bluetooth) return false;
                abrirCompartir(Ruta.SIN_ID, true);
                return true;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
        // El botón flotante se encoge al bajar por la lista para no tapar la última tarjeta.
        binding.listaMisRutas.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView lista, int dx, int dy) {
                if (dy > 0) binding.botonImportar.shrink();
                else if (dy < 0) binding.botonImportar.extend();
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.cargar();
        // RC-08: con red, completar la altitud de las rutas importadas sin ella (también al volver la red).
        viewModel.getHayRed().observe(getViewLifecycleOwner(), hayRed -> {
            if (Boolean.TRUE.equals(hayRed)) viewModel.completarElevaciones();
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putLong(ESTADO_ID_EXPORTAR, idExportar);
    }

    private void mostrarOpciones(Ruta ruta, View ancla) {
        PopupMenu menu = new PopupMenu(requireContext(), ancla);
        menu.inflate(R.menu.menu_mi_ruta);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.accion_multimedia) {
                abrirMultimedia(ruta);
            } else if (id == R.id.accion_renombrar) {
                pedirTexto(R.string.mis_rutas_renombrar_titulo, R.string.mis_rutas_nombre, ruta.getNombre(), false,
                        nombre -> viewModel.renombrar(ruta.getId(), nombre));
            } else if (id == R.id.accion_notas) {
                pedirTexto(R.string.mis_rutas_notas_titulo, R.string.mis_rutas_notas, ruta.getNotas(), true,
                        notas -> viewModel.guardarNotas(ruta.getId(), notas));
            } else if (id == R.id.accion_exportar) {
                idExportar = ruta.getId();
                crearGpx.launch(nombreArchivo(ruta.getNombre()));
            } else if (id == R.id.accion_enviar_bluetooth) {
                abrirCompartir(ruta.getId(), false);
            } else if (id == R.id.accion_borrar) {
                confirmarBorrado(ruta);
            } else {
                return false;
            }
            return true;
        });
        menu.show();
    }

    /** Fase 8: fotos, notas de voz y vídeos de la ruta (CU-10, CU-11, CU-13). */
    private void abrirMultimedia(Ruta ruta) {
        Bundle args = new Bundle();
        args.putLong(RutaMultimediaFragment.ARG_ID_RUTA, ruta.getId());
        args.putString(RutaMultimediaFragment.ARG_NOMBRE_RUTA, ruta.getNombre());
        NavHostFragment.findNavController(this).navigate(R.id.action_mis_rutas_a_multimedia, args);
    }

    private void abrirCompartir(long idRuta, boolean recibir) {
        Bundle args = new Bundle();
        args.putLong(CompartirFragment.ARG_ID_RUTA, idRuta);
        args.putBoolean(CompartirFragment.ARG_RECIBIR, recibir);
        NavHostFragment.findNavController(this).navigate(R.id.action_mis_rutas_a_compartir, args);
    }

    private void exportarA(@Nullable Uri destino) {
        if (destino != null && idExportar != Ruta.SIN_ID) viewModel.exportar(idExportar, destino);
        idExportar = Ruta.SIN_ID;
    }

    /** Diálogo con un campo de texto. Si no es multilínea, el texto no puede quedar vacío. */
    private void pedirTexto(@StringRes int titulo, @StringRes int pista, @Nullable String inicial, boolean multilinea,
                            Consumer<String> alGuardar) {
        DialogoTextoBinding d = DialogoTextoBinding.inflate(getLayoutInflater());
        d.campo.setHint(pista);
        if (multilinea) {
            d.texto.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            d.texto.setMinLines(3);
        }
        d.texto.setText(inicial);
        AlertDialog dialogo = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(titulo)
                .setView(d.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null) // el listener va después: así no se cierra si hay error
                .show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String texto = d.texto.getText() == null ? "" : d.texto.getText().toString().trim();
            if (!multilinea && texto.isEmpty()) {
                d.campo.setError(getString(R.string.mis_rutas_nombre_vacio));
                return;
            }
            alGuardar.accept(texto);
            dialogo.dismiss();
        });
    }

    private void confirmarBorrado(Ruta ruta) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.mis_rutas_borrar_titulo, ruta.getNombre()))
                .setMessage(R.string.mis_rutas_borrar_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.mis_rutas_borrar, (dialogo, boton) -> viewModel.borrar(ruta.getId()))
                .show();
    }

    /** Nombre de archivo sugerido: sin caracteres que algunos sistemas de archivos no admiten. */
    static String nombreArchivo(String nombreRuta) {
        String limpio = nombreRuta.replaceAll("[\\\\/:*?\"<>|]", "").trim();
        return (limpio.isEmpty() ? "ruta" : limpio) + ".gpx";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
