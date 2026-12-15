package io.github.fernandocamo.trazo.ui.compartir;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.nfc.NdefMessage;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.databinding.FragmentEscribirEtiquetaBinding;
import io.github.fernandocamo.trazo.domain.EnlaceRuta;
import io.github.fernandocamo.trazo.inalambrico.NfcEtiquetas;
import io.github.fernandocamo.trazo.inalambrico.NfcEtiquetas.ResultadoEscritura;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/**
 * Escribir una etiqueta NFC para el panel de inicio de una ruta del catálogo (RF-16, RC-21, RC-22).
 * El modo lector se activa en onResume y se quita en onPause (como los sensores de pantalla): solo
 * escribe mientras esta pantalla está delante, y mientras tanto ninguna otra app recibe la
 * etiqueta. Se pueden escribir varias seguidas (un club que prepara varios paneles).
 */
public class EscribirEtiquetaFragment extends Fragment implements NfcAdapter.ReaderCallback {

    public static final String ARG_ID_REMOTO = "idRemoto";
    public static final String ARG_NOMBRE_RUTA = "nombreRuta";
    private static final int TECNOLOGIAS = NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B
            | NfcAdapter.FLAG_READER_NFC_F | NfcAdapter.FLAG_READER_NFC_V;

    private FragmentEscribirEtiquetaBinding binding;
    @Nullable private NfcAdapter nfc;
    private NdefMessage mensaje;
    /** Lo lee el hilo del modo lector. */
    private volatile boolean bloquear;
    private boolean lectorActivo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEscribirEtiquetaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        String id = requireArguments().getString(ARG_ID_REMOTO);
        String nombre = requireArguments().getString(ARG_NOMBRE_RUTA);
        nfc = NfcAdapter.getDefaultAdapter(requireContext());
        mensaje = NfcEtiquetas.mensaje(id);
        binding.textoRuta.setText(getString(R.string.nfc_ruta, nombre, EnlaceRuta.crear(id)));
        binding.botonAjustesNfc.setOnClickListener(v -> abrirAjustesNfc());
        binding.interruptorBloquear.setOnCheckedChangeListener((boton, marcado) -> {
            if (marcado && !bloquear) confirmarBloqueo();
            else bloquear = marcado;
        });
    }

    /** Bloquear no se puede deshacer: se confirma antes. */
    private void confirmarBloqueo() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.nfc_bloquear_titulo)
                .setMessage(R.string.nfc_bloquear_mensaje)
                .setNegativeButton(R.string.cancelar, (d, b) -> binding.interruptorBloquear.setChecked(false))
                .setPositiveButton(R.string.nfc_bloquear_si, (d, b) -> bloquear = true)
                .setOnCancelListener(d -> binding.interruptorBloquear.setChecked(false))
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        boolean hay = nfc != null;
        boolean activado = hay && nfc.isEnabled();
        binding.botonAjustesNfc.setVisibility(hay && !activado ? View.VISIBLE : View.GONE);
        binding.interruptorBloquear.setVisibility(activado ? View.VISIBLE : View.GONE);
        binding.progreso.setVisibility(activado ? View.VISIBLE : View.GONE);
        binding.textoEstado.setText(!hay ? R.string.nfc_sin_nfc : activado ? R.string.nfc_acerca : R.string.nfc_apagado);
        if (activado) {
            nfc.enableReaderMode(requireActivity(), this, TECNOLOGIAS, null);
            lectorActivo = true;
            Registro.info("NFC: modo lector activado");
        }
    }

    @Override
    public void onPause() {
        if (lectorActivo && nfc != null) {
            nfc.disableReaderMode(requireActivity());
            lectorActivo = false;
            Registro.info("NFC: modo lector desactivado");
        }
        super.onPause();
    }

    /** En el hilo del modo lector, no en el principal. */
    @Override
    public void onTagDiscovered(Tag etiqueta) {
        ResultadoEscritura r = NfcEtiquetas.escribir(etiqueta, mensaje, bloquear);
        Registro.info("NFC: escritura " + r);
        View raiz = getView();
        if (raiz != null) raiz.post(() -> mostrarResultado(r));
    }

    private void mostrarResultado(ResultadoEscritura r) {
        if (binding == null) return;
        boolean bien = r == ResultadoEscritura.ESCRITA || r == ResultadoEscritura.ESCRITA_SIN_BLOQUEAR;
        binding.tarjetaResultado.setVisibility(View.VISIBLE);
        binding.textoResultado.setText(textoResultado(r));
        Formatos.pintarEtiqueta(binding.textoResultado,
                bien ? com.google.android.material.R.attr.colorPrimaryContainer
                        : com.google.android.material.R.attr.colorErrorContainer,
                bien ? com.google.android.material.R.attr.colorOnPrimaryContainer
                        : com.google.android.material.R.attr.colorOnErrorContainer);
        binding.textoResultado.announceForAccessibility(binding.textoResultado.getText());
    }

    @StringRes
    private static int textoResultado(ResultadoEscritura r) {
        switch (r) {
            case ESCRITA: return R.string.nfc_escrita;
            case ESCRITA_SIN_BLOQUEAR: return R.string.nfc_escrita_sin_bloquear;
            case SOLO_LECTURA: return R.string.nfc_solo_lectura;
            case SIN_ESPACIO: return R.string.nfc_sin_espacio;
            case NO_COMPATIBLE: return R.string.nfc_no_compatible;
            default: return R.string.nfc_error;
        }
    }

    private void abrirAjustesNfc() {
        try {
            startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
