package io.github.fernandocamo.trazo.ui.explorar;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.HojaFiltrosBinding;
import io.github.fernandocamo.trazo.domain.Dificultad;
import io.github.fernandocamo.trazo.domain.FiltroCatalogo;

/** Hoja inferior con los filtros del catálogo (RF-03). Los cambios solo se aplican al pulsar «Aplicar». */
public class FiltrosBottomSheet extends BottomSheetDialogFragment {

    static final String ETIQUETA = "filtros";
    /** Valor máximo del deslizador: significa «sin límite». */
    private static final int DISTANCIA_MAXIMA_KM = 25;

    private HojaFiltrosBinding binding;
    private ExplorarViewModel viewModel;
    private String textoTodas;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = HojaFiltrosBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireParentFragment()).get(ExplorarViewModel.class);

        textoTodas = getString(R.string.filtros_todas_provincias);
        List<String> opciones = new ArrayList<>();
        opciones.add(textoTodas);
        opciones.addAll(Arrays.asList(getResources().getStringArray(R.array.provincias_andalucia)));
        binding.listaProvincias.setSimpleItems(opciones.toArray(new String[0]));

        binding.deslizadorDistancia.setValueTo(DISTANCIA_MAXIMA_KM);
        binding.deslizadorDistancia.setLabelFormatter(valor -> valor >= DISTANCIA_MAXIMA_KM
                ? getString(R.string.filtros_etiqueta_maximo, DISTANCIA_MAXIMA_KM)
                : String.valueOf((int) valor));
        binding.deslizadorDistancia.addOnChangeListener((deslizador, valor, delUsuario) -> mostrarRango());

        // Tras girar la pantalla, cada vista recupera su propio estado: solo se rellena la primera vez.
        if (savedInstanceState == null) mostrar(viewModel.copiarFiltro());
        mostrarRango();

        binding.botonLimpiar.setOnClickListener(v -> mostrar(new FiltroCatalogo()));
        binding.botonAplicar.setOnClickListener(v -> {
            viewModel.aplicarFiltros(leer());
            dismiss();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialogo = getDialog();
        if (dialogo instanceof BottomSheetDialog) {
            BottomSheetBehavior<?> comportamiento = ((BottomSheetDialog) dialogo).getBehavior();
            comportamiento.setSkipCollapsed(true);
            comportamiento.setState(BottomSheetBehavior.STATE_EXPANDED);
        }
    }

    private void mostrar(FiltroCatalogo f) {
        binding.listaProvincias.setText(f.getProvincia() == null ? textoTodas : f.getProvincia(), false);
        binding.chipFacil.setChecked(f.getDificultades().contains(Dificultad.FACIL));
        binding.chipModerada.setChecked(f.getDificultades().contains(Dificultad.MODERADA));
        binding.chipDificil.setChecked(f.getDificultades().contains(Dificultad.DIFICIL));
        float min = f.getDistanciaMinKm() == null ? 0 : f.getDistanciaMinKm().floatValue();
        float max = f.getDistanciaMaxKm() == null ? DISTANCIA_MAXIMA_KM : f.getDistanciaMaxKm().floatValue();
        binding.deslizadorDistancia.setValues(min, max);
        binding.interruptorCirculares.setChecked(f.isSoloCirculares());
        binding.interruptorFavoritas.setChecked(f.isSoloFavoritas());
    }

    private FiltroCatalogo leer() {
        FiltroCatalogo f = new FiltroCatalogo();
        String provincia = binding.listaProvincias.getText().toString();
        f.setProvincia(provincia.isEmpty() || provincia.equals(textoTodas) ? null : provincia);

        EnumSet<Dificultad> dificultades = EnumSet.noneOf(Dificultad.class);
        if (binding.chipFacil.isChecked()) dificultades.add(Dificultad.FACIL);
        if (binding.chipModerada.isChecked()) dificultades.add(Dificultad.MODERADA);
        if (binding.chipDificil.isChecked()) dificultades.add(Dificultad.DIFICIL);
        f.setDificultades(dificultades);

        List<Float> valores = binding.deslizadorDistancia.getValues();
        float min = valores.get(0);
        float max = valores.get(1);
        f.setDistancia(min <= 0 ? null : (double) min, max >= DISTANCIA_MAXIMA_KM ? null : (double) max);

        f.setSoloCirculares(binding.interruptorCirculares.isChecked());
        f.setSoloFavoritas(binding.interruptorFavoritas.isChecked());
        return f;
    }

    private void mostrarRango() {
        List<Float> valores = binding.deslizadorDistancia.getValues();
        int min = Math.round(valores.get(0));
        int max = Math.round(valores.get(1));
        String hasta = max >= DISTANCIA_MAXIMA_KM
                ? getString(R.string.filtros_distancia_sin_limite, DISTANCIA_MAXIMA_KM)
                : String.valueOf(max);
        binding.textoRangoDistancia.setText(getString(R.string.filtros_distancia_rango, min, hasta));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
