package io.github.fernandocamo.trazo.ui.comun;

import android.content.Context;
import android.location.Location;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.CancellationTokenSource;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.MarcadorMapaBinding;
import io.github.fernandocamo.trazo.permisos.GestorPermisos;
import io.github.fernandocamo.trazo.servicio.UbicacionActual;

/**
 * Botón «Mi posición» del mapa (RS-01). Pide la ubicación al pulsarlo (RPM-02) y la consulta una
 * sola vez. Aquí vale la aproximada (RPM-06). Si se deniega, el mapa sigue funcionando sin la
 * posición (RPM-04).
 */
public final class BotonMiPosicion {

    private final Fragment fragment;
    private final GestorPermisos permisos;
    private final MapView mapa;
    @Nullable private Marker marcador;
    @Nullable private CancellationTokenSource cancelar;

    public BotonMiPosicion(Fragment fragment, GestorPermisos permisos, MarcadorMapaBinding vista) {
        this.fragment = fragment;
        this.permisos = permisos;
        this.mapa = vista.mapaOsm;
        vista.botonMiPosicion.setVisibility(View.VISIBLE);
        vista.botonMiPosicion.setOnClickListener(v -> pulsar());
    }

    private void pulsar() {
        Context c = fragment.requireContext();
        if (GestorPermisos.tieneUbicacion(c)) {
            localizar(!GestorPermisos.tieneUbicacionPrecisa(c));
            return;
        }
        permisos.pedirUbicacion(R.string.permiso_ubicacion_mapa, r -> {
            if (!fragment.isAdded()) return;
            if (r == GestorPermisos.Respuesta.CONCEDIDO) localizar(false);
            else if (r == GestorPermisos.Respuesta.APROXIMADA) localizar(true);
            else Avisos.mostrar(fragment, R.string.mapa_posicion_denegada);
        });
    }

    private void localizar(boolean aproximada) {
        Avisos.mostrar(fragment, R.string.mapa_buscando_posicion);
        liberar();
        cancelar = UbicacionActual.obtener(fragment.requireContext(), ubicacion -> mostrar(ubicacion, aproximada));
    }

    private void mostrar(@Nullable Location ubicacion, boolean aproximada) {
        if (!fragment.isAdded() || fragment.getView() == null) return;
        if (ubicacion == null) {
            Avisos.mostrar(fragment, R.string.mapa_posicion_no_disponible);
            return;
        }
        GeoPoint punto = new GeoPoint(ubicacion.getLatitude(), ubicacion.getLongitude());
        if (marcador == null) {
            marcador = new Marker(mapa);
            marcador.setTitle(fragment.getString(R.string.mapa_estas_aqui));
            marcador.setIcon(AppCompatResources.getDrawable(fragment.requireContext(), R.drawable.marcador_posicion));
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            mapa.getOverlays().add(marcador);
        }
        marcador.setPosition(punto);
        mapa.getController().animateTo(punto, Mapas.ZOOM_POSICION, null);
        mapa.invalidate();
        if (aproximada) Avisos.mostrar(fragment, R.string.mapa_posicion_aproximada);
    }

    /** En {@code onDestroyView}: si la consulta sigue en marcha, se cancela. */
    public void liberar() {
        if (cancelar != null) cancelar.cancel();
        cancelar = null;
    }
}
