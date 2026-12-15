package io.github.fernandocamo.trazo.data.repo;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.fernandocamo.trazo.data.local.CatalogoDao;
import io.github.fernandocamo.trazo.data.local.EjecutorBD;
import io.github.fernandocamo.trazo.data.local.FavoritoDao;
import io.github.fernandocamo.trazo.data.local.TrazoDBHelper;
import io.github.fernandocamo.trazo.data.remote.CatalogoApi;
import io.github.fernandocamo.trazo.data.remote.ClienteHttp;
import io.github.fernandocamo.trazo.data.remote.ErrorRed;
import io.github.fernandocamo.trazo.data.remote.Mapeador;
import io.github.fernandocamo.trazo.data.remote.dto.CatalogoDto;
import io.github.fernandocamo.trazo.domain.FiltroCatalogo;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.inalambrico.Conectividad;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Catálogo y favoritos con estrategia «primero local» (RP-01, RP-02): la interfaz siempre lee de
 * SQLite, y la descarga de trazo-data solo actualiza la tabla cuando hay red y la copia tiene
 * más de {@link #VALIDEZ_MS}. Sin red se sigue consultando lo guardado.
 */
public final class CatalogoRepositorio {

    /** Cada cuánto se vuelve a descargar el catálogo (RC-13: 24 h; cambia poco). */
    public static final long VALIDEZ_MS = 24L * 60 * 60 * 1000;

    /** Resultado de una sincronización con trazo-data; los fallos van tipificados (RC-11). */
    public enum Sincronizacion {
        ACTUALIZADO, AL_DIA, SIN_RED, TIEMPO_AGOTADO, ERROR_SERVIDOR, DATOS_NO_VALIDOS;

        public boolean esError() {
            return this == TIEMPO_AGOTADO || this == ERROR_SERVIDOR || this == DATOS_NO_VALIDOS;
        }

        static Sincronizacion de(ErrorRed e) {
            switch (e) {
                case SIN_RED: return SIN_RED;
                case TIEMPO_AGOTADO: return TIEMPO_AGOTADO;
                case SERVIDOR: return ERROR_SERVIDOR;
                default: return DATOS_NO_VALIDOS;
            }
        }
    }

    /** Rutas que cumplen el filtro y cuántas hay guardadas en total (0 = aún no se ha descargado nada). */
    public static final class Busqueda {
        public final List<RutaCatalogo> rutas;
        public final long totalCatalogo;

        Busqueda(List<RutaCatalogo> rutas, long totalCatalogo) {
            this.rutas = rutas;
            this.totalCatalogo = totalCatalogo;
        }
    }

    private static volatile CatalogoRepositorio instancia;

    private final CatalogoDao catalogoDao;
    private final FavoritoDao favoritoDao;
    private final CatalogoApi api;
    private final Conectividad conectividad;
    /** Evita dos descargas a la vez (por ejemplo, al volver la red mientras se abre Explorar). */
    private final AtomicBoolean descargando = new AtomicBoolean(false);

    private CatalogoRepositorio(Context app) {
        TrazoDBHelper helper = TrazoDBHelper.getInstancia(app);
        catalogoDao = new CatalogoDao(helper);
        favoritoDao = new FavoritoDao(helper);
        api = ClienteHttp.catalogo();
        conectividad = Conectividad.getInstancia(app);
    }

    public static CatalogoRepositorio getInstancia(Context context) {
        if (instancia == null) {
            synchronized (CatalogoRepositorio.class) {
                if (instancia == null) instancia = new CatalogoRepositorio(context.getApplicationContext());
            }
        }
        return instancia;
    }

    public void buscar(FiltroCatalogo filtro, Resultado<Busqueda> resultado) {
        FiltroCatalogo copia = new FiltroCatalogo(filtro); // el hilo de la BD no comparte el objeto de la interfaz
        EjecutorBD.ejecutar(() -> {
            try {
                resultado.exito(new Busqueda(catalogoDao.buscar(copia), catalogoDao.contar()));
            } catch (RuntimeException e) {
                Registro.error("Error al buscar en el catálogo", e);
                resultado.error();
            }
        });
    }

    /**
     * Descarga el catálogo si hace falta (o siempre, con {@code forzar}). Responde
     * {@link Sincronizacion#ACTUALIZADO} solo cuando la tabla ha cambiado y conviene volver a buscar.
     */
    public void sincronizar(boolean forzar, Resultado<Sincronizacion> resultado) {
        if (!conectividad.hayRed()) {
            resultado.exito(Sincronizacion.SIN_RED);
            return;
        }
        if (!descargando.compareAndSet(false, true)) {
            resultado.exito(Sincronizacion.AL_DIA); // ya hay una descarga en marcha
            return;
        }
        EjecutorBD.ejecutar(() -> {
            long ahora = System.currentTimeMillis();
            boolean alDia;
            try {
                alDia = !forzar && ahora - catalogoDao.ultimaActualizacion() < VALIDEZ_MS;
            } catch (RuntimeException e) {
                alDia = false;
            }
            if (alDia) {
                descargando.set(false);
                resultado.exito(Sincronizacion.AL_DIA);
            } else {
                descargar(resultado);
            }
        });
    }

    /** {@code enqueue}: Retrofit hace la petición en su hilo y responde en el principal. */
    private void descargar(Resultado<Sincronizacion> resultado) {
        api.descargarCatalogo().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<CatalogoDto> llamada, @NonNull Response<CatalogoDto> respuesta) {
                if (!respuesta.isSuccessful()) {
                    Registro.aviso("Catálogo: HTTP " + respuesta.code());
                    terminar(resultado, Sincronizacion.ERROR_SERVIDOR);
                    return;
                }
                List<RutaCatalogo> rutas = Mapeador.aRutas(respuesta.body());
                if (rutas.isEmpty()) {
                    // Un catálogo vacío o roto no debe borrar el que ya está guardado.
                    Registro.aviso("Catálogo sin rutas válidas");
                    terminar(resultado, Sincronizacion.DATOS_NO_VALIDOS);
                    return;
                }
                EjecutorBD.ejecutar(() -> {
                    try {
                        catalogoDao.sincronizar(rutas, System.currentTimeMillis());
                        terminar(resultado, Sincronizacion.ACTUALIZADO);
                    } catch (RuntimeException e) {
                        Registro.error("Error al guardar el catálogo", e);
                        terminar(resultado, Sincronizacion.DATOS_NO_VALIDOS);
                    }
                });
            }

            @Override
            public void onFailure(@NonNull Call<CatalogoDto> llamada, @NonNull Throwable t) {
                ErrorRed tipo = ErrorRed.de(t);
                Registro.error("Error al descargar el catálogo (" + tipo + ")", t);
                terminar(resultado, Sincronizacion.de(tipo));
            }
        });
    }

    private void terminar(Resultado<Sincronizacion> resultado, Sincronizacion valor) {
        descargando.set(false);
        resultado.exito(valor);
    }

    public void obtenerRuta(String idRemoto, Resultado<RutaCatalogo> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                resultado.exito(catalogoDao.obtener(idRemoto));
            } catch (RuntimeException e) {
                Registro.error("Error al leer la ruta " + idRemoto, e);
                resultado.error();
            }
        });
    }

    /** Marca o desmarca la ruta como favorita y devuelve el estado final. */
    public void marcarFavorita(String idRemoto, boolean favorita, Resultado<Boolean> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                if (favorita) favoritoDao.agregar(idRemoto, System.currentTimeMillis());
                else favoritoDao.quitar(idRemoto);
                resultado.exito(favoritoDao.esFavorita(idRemoto));
            } catch (RuntimeException e) {
                Registro.error("Error al cambiar el favorito " + idRemoto, e);
                resultado.error();
            }
        });
    }
}
