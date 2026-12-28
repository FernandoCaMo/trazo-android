package io.github.fernandocamo.trazo.ui.brujula;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.FragmentBrujulaBinding;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.Orientacion;
import io.github.fernandocamo.trazo.sensores.Brujula;
import io.github.fernandocamo.trazo.ui.comun.Animaciones;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/**
 * «Volver al inicio» (RF-14): una flecha que apunta al punto donde empezó la grabación, con la
 * distancia y el giro en texto. La brújula se registra en onResume y se libera en onPause (regla 6).
 * Sin brújula en el móvil, se da la dirección en texto (punto cardinal y rumbo).
 */
public class BrujulaFragment extends Fragment implements Brujula.Oyente {

    /** Por debajo de esta distancia ya se ha llegado (el GPS no da más precisión). */
    private static final double DISTANCIA_LLEGADA_M = 20;
    /** Giros menores que esto cuentan como «sigue recto». */
    private static final double GIRO_RECTO = 15;
    /** Giros mayores que esto: «date la vuelta». */
    private static final double GIRO_VUELTA = 150;

    private FragmentBrujulaBinding binding;
    private Animaciones.Giro giroFlecha;
    private BrujulaViewModel viewModel;
    private Brujula brujula;
    private boolean hayBrujula;
    @Nullable private BrujulaViewModel.Destino destino;
    @Nullable private Double azimutMagnetico;
    @Nullable private String giroMostrado;
    private String[] cardinales;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBrujulaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        giroFlecha = new Animaciones.Giro(binding.imagenFlecha);
        cardinales = getResources().getStringArray(R.array.puntos_cardinales);
        hayBrujula = Brujula.disponible(requireContext());
        brujula = new Brujula(requireContext(), this);
        viewModel = new ViewModelProvider(this).get(BrujulaViewModel.class);
        viewModel.getDestino().observe(getViewLifecycleOwner(), d -> {
            destino = d;
            mostrar();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (hayBrujula) hayBrujula = brujula.registrar(giroPantalla());
        mostrar();
    }

    @Override
    public void onPause() {
        brujula.liberar();
        super.onPause();
    }

    private int giroPantalla() {
        View v = getView();
        return v != null && v.getDisplay() != null ? v.getDisplay().getRotation() : Surface.ROTATION_0;
    }

    @Override
    public void alGirar(double azimut) {
        azimutMagnetico = azimut;
        mostrarFlecha();
    }

    @Override
    public void alCambiarCalibracion(boolean necesitaCalibrar) {
        if (binding != null) binding.tarjetaCalibracion.setVisibility(necesitaCalibrar ? View.VISIBLE : View.GONE);
    }

    private void mostrar() {
        BrujulaViewModel.Destino d = destino;
        if (binding == null || d == null) return;
        boolean sinGrabacion = d.estado == EstadoGrabacion.PARADA;
        boolean listo = !sinGrabacion && d.conPosicion;
        binding.textoDistancia.setVisibility(listo ? View.VISIBLE : View.GONE);
        binding.textoDireccion.setVisibility(listo ? View.VISIBLE : View.GONE);
        binding.textoGiro.setVisibility(listo && hayBrujula ? View.VISIBLE : View.GONE);
        binding.imagenFlecha.setVisibility(listo && hayBrujula ? View.VISIBLE : View.INVISIBLE);

        if (sinGrabacion) {
            binding.textoEstado.setText(R.string.brujula_sin_grabacion);
            binding.contenedorFlecha.setContentDescription(getString(R.string.brujula_sin_grabacion));
            return;
        }
        if (!d.conPosicion) {
            binding.textoEstado.setText(R.string.brujula_sin_posicion);
            binding.contenedorFlecha.setContentDescription(getString(R.string.brujula_sin_posicion));
            return;
        }
        String cardinal = cardinales[Orientacion.puntoCardinal(d.rumbo)];
        if (d.distanciaM < DISTANCIA_LLEGADA_M) {
            binding.textoDistancia.setText(R.string.brujula_llegada);
            binding.textoDireccion.setVisibility(View.GONE);
            binding.textoGiro.setVisibility(View.GONE);
        } else {
            binding.textoDistancia.setText(getString(R.string.brujula_distancia,
                    Formatos.distanciaCorta(requireContext(), d.distanciaM)));
            binding.textoDireccion.setText(getString(R.string.brujula_direccion, cardinal, (int) Math.round(d.rumbo)));
        }
        if (!hayBrujula) {
            binding.textoEstado.setText(getString(R.string.brujula_sin_sensor, cardinal));
        } else if (d.estado == EstadoGrabacion.PAUSADA) {
            binding.textoEstado.setText(R.string.brujula_posicion_pausada);
        } else {
            binding.textoEstado.setText(R.string.brujula_consejo);
        }
        giroMostrado = null; // para que se vuelva a escribir con el destino nuevo
        mostrarFlecha();
    }

    /** Gira la flecha y actualiza el texto del giro (solo si cambia, para no molestar a TalkBack). */
    private void mostrarFlecha() {
        BrujulaViewModel.Destino d = destino;
        if (binding == null || d == null || !d.conPosicion || azimutMagnetico == null) return;
        double azimutReal = azimutMagnetico + d.declinacion;
        double flecha = Orientacion.anguloFlecha(d.rumbo, azimutReal);
        giroFlecha.girarA((float) flecha); // RM-16: giro suave por el camino más corto

        double giro = Orientacion.giro(flecha);
        String texto;
        if (Math.abs(giro) < GIRO_RECTO) texto = getString(R.string.brujula_de_frente);
        else if (Math.abs(giro) > GIRO_VUELTA) texto = getString(R.string.brujula_media_vuelta);
        else if (giro > 0) texto = getString(R.string.brujula_derecha, redondear(giro));
        else texto = getString(R.string.brujula_izquierda, redondear(-giro));
        if (texto.equals(giroMostrado)) return;
        giroMostrado = texto;
        binding.textoGiro.setText(texto);
        String cardinal = cardinales[Orientacion.puntoCardinal(d.rumbo)];
        binding.contenedorFlecha.setContentDescription(getString(R.string.desc_brujula,
                Formatos.distanciaCorta(requireContext(), d.distanciaM), cardinal, texto));
    }

    /** De 10 en 10 grados: suficiente para orientarse y el texto no cambia a cada momento. */
    private static int redondear(double grados) {
        return (int) (Math.round(grados / 10.0) * 10);
    }

    @Override
    public void onDestroyView() {
        if (giroFlecha != null) giroFlecha.cancelar();
        super.onDestroyView();
        binding = null;
    }
}
