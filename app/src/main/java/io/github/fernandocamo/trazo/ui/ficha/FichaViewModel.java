package io.github.fernandocamo.trazo.ui.ficha;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.Objects;

import io.github.fernandocamo.trazo.data.repo.CatalogoRepositorio;
import io.github.fernandocamo.trazo.data.repo.MeteoRepositorio;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/** Ficha de una ruta del catálogo y la previsión de su punto de inicio. */
public class FichaViewModel extends ViewModel {

    private final MutableLiveData<String> idRemoto = new MutableLiveData<>();
    private final LiveData<RutaCatalogo> ruta = Transformations.switchMap(idRemoto,
            id -> CatalogoRepositorio.getInstancia().obtenerRuta(id));
    private final LiveData<Prevision> prevision = Transformations.switchMap(ruta,
            r -> r == null
                    ? new MutableLiveData<>()
                    : MeteoRepositorio.getInstancia().obtenerPrevision(r.getLatInicio(), r.getLonInicio()));

    public void cargar(String id) {
        if (!Objects.equals(id, idRemoto.getValue())) idRemoto.setValue(id);
    }

    public LiveData<RutaCatalogo> getRuta() { return ruta; }

    public LiveData<Prevision> getPrevision() { return prevision; }
}
