package io.github.fernandocamo.trazo.data.ejemplo;

import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;

/**
 * Datos de ejemplo que quedan de la fase 1: las cifras que muestra Grabar mientras «graba».
 * Desaparecen en la fase 4, cuando las dé GrabacionService. El catálogo viene de trazo-data
 * (fase 3) y la previsión de Open-Meteo.
 */
public final class DatosEjemplo {

    private DatosEjemplo() { }

    public static EstadisticasGrabacion grabacion() {
        return new EstadisticasGrabacion(3_420, 58 * 60_000L + 12_000, 245, 0, 4_812);
    }
}
