package io.github.fernandocamo.trazo.ui.misrutas;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import io.github.fernandocamo.trazo.data.repo.RutasRepositorio;
import io.github.fernandocamo.trazo.domain.Ruta;

public class MisRutasViewModel extends ViewModel {

    private final LiveData<List<Ruta>> rutas = RutasRepositorio.getInstancia().obtenerMisRutas();

    public LiveData<List<Ruta>> getRutas() { return rutas; }
}
