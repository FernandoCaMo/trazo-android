package io.github.fernandocamo.trazo.permisos;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.common.api.ResolvableApiException;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.Priority;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Map;

import io.github.fernandocamo.trazo.R;

/**
 * Permisos peligrosos pedidos en contexto (RPM-02), justo cuando el usuario usa la función:
 * <ol>
 *   <li>Si ya está concedido, se sigue sin preguntar.</li>
 *   <li>Si {@code shouldShowRequestPermissionRationale}, primero se explica para qué (RPM-03).</li>
 *   <li>Si se deniega, quien llama ofrece una alternativa (RPM-04); nunca se cierra la app.</li>
 *   <li>Si se denegó para siempre (dos «No permitir» desde Android 11, o «No volver a preguntar»
 *       en versiones anteriores), el sistema ya no muestra el diálogo: se ofrece abrir Ajustes (RPM-05).</li>
 * </ol>
 * Se crea en el {@code onCreate} del Fragment (los lanzadores deben registrarse antes de STARTED).
 */
public final class GestorPermisos {

    public enum Respuesta {
        /** Concedido (para la ubicación: la precisa). */
        CONCEDIDO,
        /** Solo ubicación aproximada (RPM-06). */
        APROXIMADA,
        /** Denegado: se puede volver a pedir más adelante. */
        DENEGADO,
        /** Denegado para siempre: solo se puede conceder desde Ajustes. */
        DENEGADO_PERMANENTE
    }

    public interface AlResponder {
        void alResponder(Respuesta respuesta);
    }

    /**
     * Tras una negativa, {@code shouldShowRequestPermissionRationale == false} significa «denegado
     * para siempre»… o que el usuario cerró el primer diálogo sin elegir. Para distinguirlo se
     * recuerda si el permiso ya se había pedido alguna vez (solo esto: ningún dato personal).
     */
    private static final String PREFERENCIAS = "permisos";

    private static final String[] UBICACION = {
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    private final Fragment fragment;
    private final ActivityResultLauncher<String[]> lanzadorUbicacion;
    /** Permisos sueltos (notificaciones, actividad física): uno cada vez. */
    private final ActivityResultLauncher<String> lanzadorSimple;
    private final ActivityResultLauncher<IntentSenderRequest> lanzadorAjustesUbicacion;
    /** Grupos de permisos que se piden juntos (Bluetooth). */
    private final ActivityResultLauncher<String[]> lanzadorVarios;
    @Nullable private AlResponder pendienteVarios;
    @Nullable private String[] permisosVarios;
    @Nullable private AlResponder pendienteUbicacion;
    @Nullable private AlResponder pendienteSimple;
    @Nullable private String permisoSimple;
    @Nullable private AlResponder pendienteAjustes;

    public GestorPermisos(Fragment fragment) {
        this.fragment = fragment;
        lanzadorUbicacion = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), this::alResponderUbicacion);
        lanzadorSimple = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), this::alResponderSimple);
        lanzadorVarios = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), r -> alResponderVarios());
        lanzadorAjustesUbicacion = fragment.registerForActivityResult(
                new ActivityResultContracts.StartIntentSenderForResult(), r -> {
                    AlResponder pendiente = pendienteAjustes;
                    pendienteAjustes = null;
                    if (pendiente != null) {
                        pendiente.alResponder(r.getResultCode() == Activity.RESULT_OK
                                ? Respuesta.CONCEDIDO : Respuesta.DENEGADO);
                    }
                });
    }

    public static boolean tieneUbicacionPrecisa(Context c) {
        return concedido(c, Manifest.permission.ACCESS_FINE_LOCATION);
    }

    public static boolean tieneUbicacion(Context c) {
        return tieneUbicacionPrecisa(c) || concedido(c, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private static boolean concedido(Context c, String permiso) {
        return ContextCompat.checkSelfPermission(c, permiso) == PackageManager.PERMISSION_GRANTED;
    }

    // ---------------------------------------------------------------- Ubicación

    /**
     * Pide la ubicación (precisa y aproximada a la vez: desde Android 12 el usuario elige).
     *
     * @param explicacion texto de RPM-03: para qué se usa en esta función
     */
    public void pedirUbicacion(@StringRes int explicacion, AlResponder alResponder) {
        Context c = fragment.requireContext();
        if (tieneUbicacionPrecisa(c)) {
            alResponder.alResponder(Respuesta.CONCEDIDO);
            return;
        }
        pendienteUbicacion = alResponder;
        if (debeExplicar(Manifest.permission.ACCESS_FINE_LOCATION)
                || debeExplicar(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            explicar(R.string.permiso_ubicacion_titulo, explicacion, () -> lanzadorUbicacion.launch(UBICACION),
                    () -> responderUbicacion(Respuesta.DENEGADO));
        } else {
            lanzadorUbicacion.launch(UBICACION);
        }
    }

    private void alResponderUbicacion(Map<String, Boolean> concedidos) {
        Respuesta r;
        if (Boolean.TRUE.equals(concedidos.get(Manifest.permission.ACCESS_FINE_LOCATION))) {
            r = Respuesta.CONCEDIDO;
        } else if (Boolean.TRUE.equals(concedidos.get(Manifest.permission.ACCESS_COARSE_LOCATION))
                || tieneUbicacion(fragment.requireContext())) {
            r = Respuesta.APROXIMADA;
        } else if (!debeExplicar(Manifest.permission.ACCESS_FINE_LOCATION)
                && yaPedido(Manifest.permission.ACCESS_FINE_LOCATION)) {
            // Denegado y el sistema ya no dejaría explicar: no volverá a mostrar el diálogo.
            r = Respuesta.DENEGADO_PERMANENTE;
        } else {
            r = Respuesta.DENEGADO;
        }
        marcarPedido(Manifest.permission.ACCESS_FINE_LOCATION);
        responderUbicacion(r);
    }

    private void responderUbicacion(Respuesta r) {
        AlResponder pendiente = pendienteUbicacion;
        pendienteUbicacion = null;
        if (pendiente != null) pendiente.alResponder(r);
    }

    // ---------------------------------------------------------------- Varios a la vez

    /**
     * Pide un grupo de permisos que solo tienen sentido juntos (p. ej. los de Bluetooth). Se
     * concede si se conceden todos. Con la lista vacía (versiones de Android donde no hacen falta)
     * se responde CONCEDIDO sin preguntar.
     */
    public void pedirVarios(String[] permisos, @StringRes int titulo, @StringRes int explicacion,
                            AlResponder alResponder) {
        if (todosConcedidos(permisos)) {
            alResponder.alResponder(Respuesta.CONCEDIDO);
            return;
        }
        pendienteVarios = alResponder;
        permisosVarios = permisos;
        boolean explicarAntes = false;
        for (String p : permisos) explicarAntes |= debeExplicar(p);
        if (explicarAntes) {
            explicar(titulo, explicacion, () -> lanzadorVarios.launch(permisos), this::alResponderVarios);
        } else {
            lanzadorVarios.launch(permisos);
        }
    }

    private void alResponderVarios() {
        AlResponder pendiente = pendienteVarios;
        String[] permisos = permisosVarios;
        pendienteVarios = null;
        permisosVarios = null;
        if (pendiente == null || permisos == null) return;
        Respuesta r;
        if (todosConcedidos(permisos)) {
            r = Respuesta.CONCEDIDO;
        } else {
            boolean permanente = true;
            for (String p : permisos) {
                if (!concedido(fragment.requireContext(), p) && (debeExplicar(p) || !yaPedido(p))) permanente = false;
            }
            r = permanente ? Respuesta.DENEGADO_PERMANENTE : Respuesta.DENEGADO;
        }
        for (String p : permisos) marcarPedido(p);
        pendiente.alResponder(r);
    }

    private boolean todosConcedidos(String[] permisos) {
        for (String p : permisos) if (!concedido(fragment.requireContext(), p)) return false;
        return true;
    }

    // ---------------------------------------------------------------- Notificaciones y actividad física

    /** POST_NOTIFICATIONS solo existe desde Android 13: antes se considera concedido. */
    @SuppressLint("InlinedApi") // pedirSimple comprueba la versión antes de usar el permiso
    public void pedirNotificaciones(@StringRes int explicacion, AlResponder alResponder) {
        pedirSimple(Manifest.permission.POST_NOTIFICATIONS, Build.VERSION_CODES.TIRAMISU,
                R.string.permiso_notificaciones_titulo, explicacion, alResponder);
    }

    /** ACTIVITY_RECOGNITION (podómetro) existe desde Android 10: antes se considera concedido. */
    @SuppressLint("InlinedApi") // pedirSimple comprueba la versión antes de usar el permiso
    public void pedirActividadFisica(@StringRes int explicacion, AlResponder alResponder) {
        pedirSimple(Manifest.permission.ACTIVITY_RECOGNITION, Build.VERSION_CODES.Q,
                R.string.permiso_actividad_titulo, explicacion, alResponder);
    }

    /** RPM-09: RECORD_AUDIO para la nota de voz, la primera vez que se pulsa «Nota de voz». */
    public void pedirMicrofono(@StringRes int explicacion, AlResponder alResponder) {
        pedirSimple(Manifest.permission.RECORD_AUDIO, Build.VERSION_CODES.BASE,
                R.string.permiso_microfono_titulo, explicacion, alResponder);
    }

    /**
     * RPM-11: WRITE_EXTERNAL_STORAGE solo hace falta en Android 8 y 9 para guardar en la galería
     * (está declarado con maxSdkVersion 28). Desde Android 10, MediaStore no necesita permiso.
     */
    public void pedirGuardarEnGaleria(@StringRes int explicacion, AlResponder alResponder) {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
            alResponder.alResponder(Respuesta.CONCEDIDO);
            return;
        }
        pedirSimple(Manifest.permission.WRITE_EXTERNAL_STORAGE, Build.VERSION_CODES.BASE,
                R.string.permiso_galeria_titulo, explicacion, alResponder);
    }

    public static boolean tieneMicrofono(Context c) {
        return concedido(c, Manifest.permission.RECORD_AUDIO);
    }

    private void pedirSimple(String permiso, int desdeSdk, @StringRes int titulo, @StringRes int explicacion,
                             AlResponder alResponder) {
        if (Build.VERSION.SDK_INT < desdeSdk || concedido(fragment.requireContext(), permiso)) {
            alResponder.alResponder(Respuesta.CONCEDIDO);
            return;
        }
        pendienteSimple = alResponder;
        permisoSimple = permiso;
        if (debeExplicar(permiso)) {
            explicar(titulo, explicacion, () -> lanzadorSimple.launch(permiso), () -> alResponderSimple(false));
        } else {
            lanzadorSimple.launch(permiso);
        }
    }

    private void alResponderSimple(boolean concedido) {
        AlResponder pendiente = pendienteSimple;
        String permiso = permisoSimple;
        pendienteSimple = null;
        permisoSimple = null;
        if (pendiente == null || permiso == null) return;
        Respuesta r;
        if (concedido) r = Respuesta.CONCEDIDO;
        else if (!debeExplicar(permiso) && yaPedido(permiso)) r = Respuesta.DENEGADO_PERMANENTE;
        else r = Respuesta.DENEGADO;
        marcarPedido(permiso);
        pendiente.alResponder(r);
    }

    // ---------------------------------------------------------------- Ubicación del sistema (RS-06)

    /**
     * Comprueba que la ubicación del móvil esté activada con precisión alta. Si no, Google Play
     * services muestra su diálogo para activarla sin salir de la app.
     */
    public void comprobarUbicacionActivada(AlResponder alResponder) {
        LocationSettingsRequest ajustes = new LocationSettingsRequest.Builder()
                .addLocationRequest(new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000).build())
                .build();
        LocationServices.getSettingsClient(fragment.requireActivity())
                .checkLocationSettings(ajustes)
                .addOnSuccessListener(r -> alResponder.alResponder(Respuesta.CONCEDIDO))
                .addOnFailureListener(e -> {
                    if (e instanceof ResolvableApiException && fragment.isAdded()) {
                        pendienteAjustes = alResponder;
                        lanzadorAjustesUbicacion.launch(new IntentSenderRequest.Builder(
                                ((ResolvableApiException) e).getResolution()).build());
                    } else {
                        alResponder.alResponder(Respuesta.DENEGADO);
                    }
                });
    }

    // ---------------------------------------------------------------- Diálogos

    /**
     * Se mira después de la respuesta: la primera vez todavía no está marcado. Por eso un primer
     * diálogo cerrado sin elegir cuenta como DENEGADO, y no como permanente.
     */
    private boolean yaPedido(String permiso) {
        return fragment.requireContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
                .getBoolean(permiso, false);
    }

    private void marcarPedido(String permiso) {
        fragment.requireContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
                .edit().putBoolean(permiso, true).apply();
    }

    private boolean debeExplicar(String permiso) {
        return fragment.shouldShowRequestPermissionRationale(permiso);
    }

    private void explicar(@StringRes int titulo, @StringRes int mensaje, Runnable continuar, Runnable cancelar) {
        new MaterialAlertDialogBuilder(fragment.requireContext())
                .setIcon(R.drawable.ic_info)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setNegativeButton(R.string.ahora_no, (d, b) -> cancelar.run())
                .setPositiveButton(R.string.continuar, (d, b) -> continuar.run())
                .setOnCancelListener(d -> cancelar.run())
                .show();
    }

    /** RPM-05: el permiso solo se puede conceder ya desde los ajustes de la app. */
    public void ofrecerAjustes(@StringRes int titulo, @StringRes int mensaje) {
        new MaterialAlertDialogBuilder(fragment.requireContext())
                .setTitle(titulo)
                .setMessage(mensaje)
                .setNegativeButton(R.string.ahora_no, null)
                .setPositiveButton(R.string.abrir_ajustes, (d, b) -> abrirAjustesApp())
                .show();
    }

    public void abrirAjustesApp() {
        Context c = fragment.requireContext();
        Intent ajustes = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", c.getPackageName(), null));
        try {
            fragment.startActivity(ajustes);
        } catch (ActivityNotFoundException e) {
            fragment.startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
