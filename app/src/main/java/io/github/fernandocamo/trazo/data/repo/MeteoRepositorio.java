package io.github.fernandocamo.trazo.data.repo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import io.github.fernandocamo.trazo.data.ejemplo.DatosEjemplo;
import io.github.fernandocamo.trazo.domain.Prevision;

/** Previsión meteorológica. Fase 1: datos de ejemplo. Fase 3: Open-Meteo con caché de 60 min. */
public final class MeteoRepositorio {

    private static volatile MeteoRepositorio instancia;

    private MeteoRepositorio() { }

    public static MeteoRepositorio getInstancia() {
        if (instancia == null) {
            synchronized (MeteoRepositorio.class) {
                if (instancia == null) instancia = new MeteoRepositorio();
            }
        }
        return instancia;
    }

    public LiveData<Prevision> obtenerPrevision(double lat, double lon) {
        return new MutableLiveData<>(DatosEjemplo.prevision());
    }
}
