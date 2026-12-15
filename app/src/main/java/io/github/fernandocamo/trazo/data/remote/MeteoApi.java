package io.github.fernandocamo.trazo.data.remote;

import io.github.fernandocamo.trazo.data.remote.dto.PrevisionDto;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/** Previsión de Open-Meteo (sin clave). */
public interface MeteoApi {

    String URL_BASE = "https://api.open-meteo.com/";

    /** Dos días: así siempre hay horas por delante aunque se consulte por la noche. */
    @GET("v1/forecast?hourly=temperature_2m,precipitation_probability,wind_speed_10m"
            + "&daily=sunrise,sunset&timezone=Europe%2FMadrid&forecast_days=2")
    Call<PrevisionDto> prevision(@Query("latitude") double lat, @Query("longitude") double lon);
}
