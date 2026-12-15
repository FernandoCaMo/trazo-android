package io.github.fernandocamo.trazo.servicio;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.sensores.Podometro;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/**
 * Estado de la grabación compartido entre {@link GrabacionService} y la pantalla Grabar (Singleton
 * con LiveData). El servicio lo escribe y el ViewModel lo observa: si se gira la pantalla o se
 * vuelve a la app, se ve la grabación tal como va.
 */
public final class GrabacionEnCurso {

    /** Resultado al finalizar: id de la ruta guardada, {@code SIN_ID} si no había puntos o -1 si falla. */
    public static final long ERROR_AL_GUARDAR = -1;

    private static final GrabacionEnCurso INSTANCIA = new GrabacionEnCurso();

    final MutableLiveData<EstadoGrabacion> estado = new MutableLiveData<>(EstadoGrabacion.PARADA);
    final MutableLiveData<EstadisticasGrabacion> estadisticas = new MutableLiveData<>(EstadisticasGrabacion.CERO);
    final MutableLiveData<List<Punto>> track = new MutableLiveData<>(Collections.emptyList());
    final MutableLiveData<Boolean> fueraDeRuta = new MutableLiveData<>(false);
    final MutableLiveData<Evento<Long>> terminada = new MutableLiveData<>();
    /** De dónde salen los pasos: podómetro, estimados con el acelerómetro o ninguno («—»). */
    final MutableLiveData<Podometro.Fuente> fuentePasos = new MutableLiveData<>(Podometro.Fuente.NINGUNA);

    /** Ruta que se sigue (RF-08): la fija la pantalla antes de iniciar y la lee el servicio. */
    private volatile List<Punto> trazadoSeguido = Collections.emptyList();
    @Nullable private volatile String idRutaSeguida;

    private GrabacionEnCurso() { }

    public static GrabacionEnCurso get() { return INSTANCIA; }

    public LiveData<EstadoGrabacion> getEstado() { return estado; }
    public LiveData<EstadisticasGrabacion> getEstadisticas() { return estadisticas; }
    public LiveData<List<Punto>> getTrack() { return track; }
    public LiveData<Boolean> getFueraDeRuta() { return fueraDeRuta; }
    public LiveData<Evento<Long>> getTerminada() { return terminada; }
    public LiveData<Podometro.Fuente> getFuentePasos() { return fuentePasos; }

    public boolean enCurso() {
        return estado.getValue() != EstadoGrabacion.PARADA;
    }

    /** Solo se puede cambiar la ruta seguida mientras no se graba. */
    public void setRutaSeguida(@Nullable String idRemoto, List<Punto> trazado) {
        if (enCurso()) return;
        idRutaSeguida = idRemoto;
        trazadoSeguido = Collections.unmodifiableList(trazado);
    }

    @Nullable String getIdRutaSeguida() { return idRutaSeguida; }
    List<Punto> getTrazadoSeguido() { return trazadoSeguido; }
}
