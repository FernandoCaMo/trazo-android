package io.github.fernandocamo.trazo.data.repo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

import io.github.fernandocamo.trazo.data.ejemplo.DatosEjemplo;
import io.github.fernandocamo.trazo.domain.Ruta;

/** Rutas propias («Mis rutas»). Fase 1: datos de ejemplo. Fase 2: RutaDao y PuntoDao. */
public final class RutasRepositorio {

    private static volatile RutasRepositorio instancia;

    private final MutableLiveData<List<Ruta>> misRutas = new MutableLiveData<>(DatosEjemplo.misRutas());

    private RutasRepositorio() { }

    public static RutasRepositorio getInstancia() {
        if (instancia == null) {
            synchronized (RutasRepositorio.class) {
                if (instancia == null) instancia = new RutasRepositorio();
            }
        }
        return instancia;
    }

    public LiveData<List<Ruta>> obtenerMisRutas() {
        return misRutas;
    }
}
