package io.github.fernandocamo.trazo.ui.grabar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.AndroidViewModel;

import java.util.Objects;

import io.github.fernandocamo.trazo.data.ejemplo.DatosEjemplo;
import io.github.fernandocamo.trazo.data.repo.CatalogoRepositorio;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/**
 * Estado de la pantalla Grabar. Fase 1: la máquina de estados funciona, pero las cifras son de
 * ejemplo. En la fase 4 vendrán de GrabacionService.
 */
public class GrabarViewModel extends AndroidViewModel {

    private final MutableLiveData<EstadoGrabacion> estado = new MutableLiveData<>(EstadoGrabacion.PARADA);
    private final MutableLiveData<EstadisticasGrabacion> estadisticas =
            new MutableLiveData<>(EstadisticasGrabacion.CERO);
    private final MutableLiveData<String> idRutaSeguida = new MutableLiveData<>(null);
    private final LiveData<RutaCatalogo> rutaSeguida = Transformations.switchMap(idRutaSeguida,
            id -> id == null
                    ? new MutableLiveData<>(null)
                    : cargarRuta(id));

    public GrabarViewModel(@NonNull Application app) {
        super(app);
    }

    private LiveData<RutaCatalogo> cargarRuta(String id) {
        MutableLiveData<RutaCatalogo> resultado = new MutableLiveData<>();
        CatalogoRepositorio.getInstancia(getApplication()).obtenerRuta(id, new Resultado<>() {
            @Override
            public void exito(@Nullable RutaCatalogo r) {
                resultado.postValue(r);
            }

            @Override
            public void error() {
                resultado.postValue(null); // sin ruta que seguir: se graba igual
            }
        });
        return resultado;
    }

    public LiveData<EstadoGrabacion> getEstado() { return estado; }
    public LiveData<EstadisticasGrabacion> getEstadisticas() { return estadisticas; }
    public LiveData<RutaCatalogo> getRutaSeguida() { return rutaSeguida; }

    public void seguirRuta(String idRemoto) {
        if (!Objects.equals(idRemoto, idRutaSeguida.getValue())) idRutaSeguida.setValue(idRemoto);
    }

    public void dejarDeSeguir() {
        idRutaSeguida.setValue(null);
    }

    public void iniciar() {
        if (estado.getValue() != EstadoGrabacion.PARADA) return;
        estadisticas.setValue(DatosEjemplo.grabacion());
        estado.setValue(EstadoGrabacion.GRABANDO);
    }

    public void pausarOReanudar() {
        EstadoGrabacion actual = estado.getValue();
        if (actual == EstadoGrabacion.GRABANDO) estado.setValue(EstadoGrabacion.PAUSADA);
        else if (actual == EstadoGrabacion.PAUSADA) estado.setValue(EstadoGrabacion.GRABANDO);
    }

    public void finalizar() {
        estado.setValue(EstadoGrabacion.PARADA);
        estadisticas.setValue(EstadisticasGrabacion.CERO);
    }
}
