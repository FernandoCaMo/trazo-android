package io.github.fernandocamo.trazo.ui.brujula;

import android.hardware.GeomagneticField;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import io.github.fernandocamo.trazo.domain.CalculosRuta;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.Orientacion;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.servicio.GrabacionEnCurso;

/**
 * Hacia dónde queda el inicio de la grabación. No pide la ubicación por su cuenta: usa los puntos
 * que ya está grabando el servicio (regla 6: ubicación solo mientras se graba).
 */
public class BrujulaViewModel extends ViewModel {

    /** Situación respecto al inicio. */
    public static final class Destino {
        public final EstadoGrabacion estado;
        /** {@code false} si todavía no hay ningún punto grabado. */
        public final boolean conPosicion;
        public final double distanciaM;
        /** Rumbo al inicio respecto al norte geográfico. */
        public final double rumbo;
        /** Declinación magnética en el lugar: norte geográfico = norte magnético + declinación. */
        public final double declinacion;

        Destino(EstadoGrabacion estado, boolean conPosicion, double distanciaM, double rumbo, double declinacion) {
            this.estado = estado;
            this.conPosicion = conPosicion;
            this.distanciaM = distanciaM;
            this.rumbo = rumbo;
            this.declinacion = declinacion;
        }
    }

    private final GrabacionEnCurso grabacion = GrabacionEnCurso.get();
    private final MediatorLiveData<Destino> destino = new MediatorLiveData<>();
    @Nullable private Float declinacion;

    public BrujulaViewModel() {
        destino.addSource(grabacion.getTrack(), t -> calcular());
        destino.addSource(grabacion.getEstado(), e -> calcular());
    }

    public LiveData<Destino> getDestino() { return destino; }

    private void calcular() {
        EstadoGrabacion estado = grabacion.getEstado().getValue();
        if (estado == null) estado = EstadoGrabacion.PARADA;
        List<Punto> track = grabacion.getTrack().getValue();
        if (estado == EstadoGrabacion.PARADA || track == null || track.isEmpty()) {
            destino.setValue(new Destino(estado, false, 0, 0, 0));
            return;
        }
        Punto inicio = track.get(0);
        Punto actual = track.get(track.size() - 1);
        if (declinacion == null) { // cambia muy poco en unos km: basta con calcularla una vez
            double alt = actual.getAltitud() == null ? 0 : actual.getAltitud();
            declinacion = new GeomagneticField((float) actual.getLat(), (float) actual.getLon(), (float) alt,
                    actual.getTiempo()).getDeclination();
        }
        double distancia = CalculosRuta.distanciaM(actual.getLat(), actual.getLon(), inicio.getLat(), inicio.getLon());
        double rumbo = Orientacion.rumboGrados(actual.getLat(), actual.getLon(), inicio.getLat(), inicio.getLon());
        destino.setValue(new Destino(estado, true, distancia, rumbo, declinacion));
    }
}
