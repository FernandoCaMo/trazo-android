package io.github.fernandocamo.trazo.data.remote;

import io.github.fernandocamo.trazo.data.remote.dto.CatalogoDto;
import retrofit2.Call;
import retrofit2.http.GET;

/** Catálogo publicado en GitHub Pages (repositorio trazo-data). */
public interface CatalogoApi {

    String URL_BASE = "https://fernandocamo.github.io/trazo-data/";

    @GET("rutas.json")
    Call<CatalogoDto> descargarCatalogo();
}
