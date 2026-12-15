package io.github.fernandocamo.trazo.data.remote;

import java.util.concurrent.TimeUnit;

import io.github.fernandocamo.trazo.BuildConfig;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Un único OkHttpClient para toda la app (comparte conexiones e hilos) y una instancia de cada
 * API. Solo HTTPS: el tráfico en claro está prohibido en network_security_config.
 */
public final class ClienteHttp {

    private static final OkHttpClient CLIENTE = crearCliente();
    private static final CatalogoApi CATALOGO = crear(CatalogoApi.URL_BASE, CatalogoApi.class);
    private static final MeteoApi METEO = crear(MeteoApi.URL_BASE, MeteoApi.class);
    private static final ElevacionApi ELEVACION = crear(ElevacionApi.URL_BASE, ElevacionApi.class);

    private ClienteHttp() { }

    public static CatalogoApi catalogo() { return CATALOGO; }

    public static MeteoApi meteo() { return METEO; }

    public static ElevacionApi elevacion() { return ELEVACION; }

    private static OkHttpClient crearCliente() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(cadena -> cadena.proceed(cadena.request().newBuilder()
                        .header("User-Agent", BuildConfig.APPLICATION_ID + "/" + BuildConfig.VERSION_NAME)
                        .build()));
        if (BuildConfig.DEBUG) {
            // Solo en debug y solo la línea de cada petición: nunca cuerpos ni cabeceras en el Log.
            HttpLoggingInterceptor registro = new HttpLoggingInterceptor();
            registro.setLevel(HttpLoggingInterceptor.Level.BASIC);
            builder.addInterceptor(registro);
        }
        return builder.build();
    }

    private static <T> T crear(String urlBase, Class<T> api) {
        return new Retrofit.Builder()
                .baseUrl(urlBase)
                .client(CLIENTE)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(api);
    }
}
