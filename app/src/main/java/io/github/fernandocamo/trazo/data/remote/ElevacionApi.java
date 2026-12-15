package io.github.fernandocamo.trazo.data.remote;

import io.github.fernandocamo.trazo.data.remote.dto.ElevacionDto;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Elevación de Open-Meteo (RC-08), para las rutas importadas cuyo GPX no trae altitud. Sin clave.
 * Las coordenadas van separadas por comas, como mucho {@link #MAXIMO_COORDENADAS} por petición.
 */
public interface ElevacionApi {

    String URL_BASE = "https://api.open-meteo.com/";
    int MAXIMO_COORDENADAS = 100;

    @GET("v1/elevation")
    Call<ElevacionDto> obtener(@Query("latitude") String latitudes, @Query("longitude") String longitudes);
}
