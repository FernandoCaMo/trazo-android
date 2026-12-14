package io.github.fernandocamo.trazo.data.repo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

import io.github.fernandocamo.trazo.data.ejemplo.DatosEjemplo;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/**
 * Fuente única del catálogo para los ViewModels. Fase 1: datos de ejemplo en memoria.
 * Fase 2: CatalogoDao en un ExecutorService. Fase 3: «primero local» y después la red.
 */
public final class CatalogoRepositorio {

    private static volatile CatalogoRepositorio instancia;

    private final List<RutaCatalogo> rutas = DatosEjemplo.catalogo();
    private final MutableLiveData<List<RutaCatalogo>> catalogo = new MutableLiveData<>(rutas);

    private CatalogoRepositorio() { }

    public static CatalogoRepositorio getInstancia() {
        if (instancia == null) {
            synchronized (CatalogoRepositorio.class) {
                if (instancia == null) instancia = new CatalogoRepositorio();
            }
        }
        return instancia;
    }

    public LiveData<List<RutaCatalogo>> obtenerCatalogo() {
        return catalogo;
    }

    /** La ruta con ese id, o {@code null} dentro del LiveData si no existe. */
    public LiveData<RutaCatalogo> obtenerRuta(String idRemoto) {
        for (RutaCatalogo r : rutas) {
            if (r.getIdRemoto().equals(idRemoto)) return new MutableLiveData<>(r);
        }
        return new MutableLiveData<>(null);
    }
}
