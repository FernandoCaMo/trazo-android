package io.github.fernandocamo.trazo.servicio;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;

import androidx.annotation.Nullable;

import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import io.github.fernandocamo.trazo.permisos.GestorPermisos;

/**
 * Posición actual una sola vez (RS-01), para «mi posición» en el mapa y para el SOS. No deja
 * peticiones de ubicación abiertas: el proveedor se detiene solo al responder o al pasar 15 s.
 */
public final class UbicacionActual {

    public interface Respuesta {
        /** @param ubicacion la posición, o {@code null} si no se ha podido obtener */
        void alObtener(@Nullable Location ubicacion);
    }

    private static final long ESPERA_MAXIMA_MS = 15_000;
    /** Una posición de hace menos de 1 min vale (por ejemplo, la de la grabación en curso). */
    private static final long ANTIGUEDAD_MAXIMA_MS = 60_000;

    private UbicacionActual() { }

    /** Quien llama tiene que haber comprobado el permiso (preciso o aproximado). */
    @SuppressLint("MissingPermission")
    public static CancellationTokenSource obtener(Context c, Respuesta respuesta) {
        CancellationTokenSource cancelar = new CancellationTokenSource();
        if (!GestorPermisos.tieneUbicacion(c)) {
            respuesta.alObtener(null);
            return cancelar;
        }
        CurrentLocationRequest peticion = new CurrentLocationRequest.Builder()
                .setPriority(GestorPermisos.tieneUbicacionPrecisa(c)
                        ? Priority.PRIORITY_HIGH_ACCURACY : Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                .setDurationMillis(ESPERA_MAXIMA_MS)
                .setMaxUpdateAgeMillis(ANTIGUEDAD_MAXIMA_MS)
                .build();
        LocationServices.getFusedLocationProviderClient(c)
                .getCurrentLocation(peticion, cancelar.getToken())
                .addOnSuccessListener(respuesta::alObtener)
                .addOnFailureListener(e -> respuesta.alObtener(null));
        return cancelar;
    }
}
