package io.github.fernandocamo.trazo.data.remote;

import io.github.fernandocamo.trazo.data.remote.dto.CatalogoDto;
import retrofit2.Call;
import okhttp3.ResponseBody;
import retrofit2.http.GET;
import retrofit2.http.Streaming;
import retrofit2.http.Url;

/** Catálogo publicado en GitHub Pages (repositorio trazo-data). */
public interface CatalogoApi {

    String URL_BASE = "https://fernandocamo.github.io/trazo-data/";

    @GET("rutas.json")
    Call<CatalogoDto> descargarCatalogo();

    /** GPX del trazado (URL absoluta de {@code gpx_url}, ya comprobada como HTTPS en el Mapeador). */
    @Streaming
    @GET
    Call<ResponseBody> descargarGpx(@Url String url);
}
