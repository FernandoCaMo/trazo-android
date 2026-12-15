package io.github.fernandocamo.trazo.data.repo;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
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
import io.github.fernandocamo.trazo.domain.Gpx;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.inalambrico.Conectividad;
import okhttp3.ResponseBody;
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
    /** Solo una precarga de trazados de favoritas a la vez. */
    private final AtomicBoolean precargando = new AtomicBoolean(false);

    private final File carpetaTrazados;

    private CatalogoRepositorio(Context app) {
        carpetaTrazados = new File(app.getFilesDir(), "trazados");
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

    /** Tamaño máximo de un GPX del catálogo: los de trazo-data pesan decenas de KB. */
    private static final long TAMANO_MAXIMO_GPX = 5L * 1024 * 1024;
    /** El trazado guardado se vuelve a descargar (si hay red) pasado este tiempo. */
    static final long VALIDEZ_TRAZADO_MS = 30L * 24 * 60 * 60 * 1000;

    /**
     * Trazado GPX de una ruta del catálogo (de OpenStreetMap, en trazo-data). La primera vez se
     * descarga y se guarda en el almacenamiento interno, para verlo y seguirlo después sin
     * cobertura (RNF-08). Responde con una lista vacía si la ruta no tiene trazado, y con
     * {@code error()} si no está guardado y no se puede descargar.
     */
    public void obtenerTrazado(RutaCatalogo ruta, Resultado<List<Punto>> resultado) {
        String url = ruta.getGpxUrl();
        if (url == null) {
            resultado.exito(Collections.emptyList());
            return;
        }
        File archivo = archivoTrazado(ruta);
        EjecutorBD.ejecutar(() -> {
            if (archivo.exists() && (!necesitaDescarga(archivo) || !conectividad.hayRed())) {
                List<Punto> puntos = leerTrazado(archivo);
                if (puntos != null) {
                    resultado.exito(puntos);
                    return;
                }
            }
            if (!conectividad.hayRed()) {
                resultado.error();
                return;
            }
            descargarTrazado(ruta, archivo, resultado);
        });
    }

    private File archivoTrazado(RutaCatalogo ruta) {
        // El id ya está validado como [a-z0-9-] en el Mapeador: es un nombre de archivo seguro.
        return new File(carpetaTrazados, ruta.getIdRemoto() + ".gpx");
    }

    private static boolean necesitaDescarga(File archivo) {
        return !archivo.exists() || System.currentTimeMillis() - archivo.lastModified() > VALIDEZ_TRAZADO_MS;
    }

    private void descargarTrazado(RutaCatalogo ruta, File archivo, Resultado<List<Punto>> resultado) {
        api.descargarGpx(ruta.getGpxUrl()).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> llamada, @NonNull Response<ResponseBody> respuesta) {
                // Callback en un hilo de OkHttp: escribir y leer el archivo aquí no bloquea la interfaz.
                try (ResponseBody cuerpo = respuesta.body()) {
                    if (!respuesta.isSuccessful() || cuerpo == null) {
                        Registro.aviso("GPX: HTTP " + respuesta.code());
                        resultado.error();
                        return;
                    }
                    guardarTrazado(cuerpo, archivo);
                    List<Punto> puntos = leerTrazado(archivo);
                    if (puntos == null) resultado.error();
                    else resultado.exito(puntos);
                } catch (IOException e) {
                    Registro.error("Error al guardar el GPX de " + ruta.getIdRemoto(), e);
                    resultado.error();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> llamada, @NonNull Throwable t) {
                Registro.error("Error al descargar el GPX (" + ErrorRed.de(t) + ")", t);
                // Sin red al final: mejor el trazado viejo que ninguno.
                List<Punto> viejo = archivo.exists() ? leerTrazado(archivo) : null;
                if (viejo != null) resultado.exito(viejo);
                else resultado.error();
            }
        });
    }

    /**
     * RC-03: descarga los trazados de las rutas favoritas que falten o estén caducados, para tenerlos
     * en el monte sin cobertura. Solo con Wi-Fi: es una descarga que el usuario no ha pedido en ese
     * momento. Las descargas van una detrás de otra (cada una con {@code enqueue}) y responde con
     * cuántas se han guardado.
     */
    public void precargarTrazadosFavoritas(Resultado<Integer> resultado) {
        if (!conectividad.hayWifi() || !precargando.compareAndSet(false, true)) {
            resultado.exito(0);
            return;
        }
        EjecutorBD.ejecutar(() -> {
            List<RutaCatalogo> pendientes = new ArrayList<>();
            try {
                FiltroCatalogo favoritas = new FiltroCatalogo();
                favoritas.setSoloFavoritas(true);
                for (RutaCatalogo r : catalogoDao.buscar(favoritas)) {
                    if (r.getGpxUrl() != null && necesitaDescarga(archivoTrazado(r))) pendientes.add(r);
                }
            } catch (RuntimeException e) {
                Registro.error("Error al leer las favoritas", e);
            }
            precargarSiguiente(pendientes, 0, 0, resultado);
        });
    }

    private void precargarSiguiente(List<RutaCatalogo> pendientes, int indice, int guardados,
                                    Resultado<Integer> resultado) {
        // Si se pierde la Wi-Fi a mitad (por ejemplo, al salir de casa), se para.
        if (indice >= pendientes.size() || !conectividad.hayWifi()) {
            precargando.set(false);
            if (guardados > 0) Registro.info("Trazados de favoritas guardados con Wi-Fi: " + guardados);
            resultado.exito(guardados);
            return;
        }
        RutaCatalogo ruta = pendientes.get(indice);
        descargarTrazado(ruta, archivoTrazado(ruta), new Resultado<>() {
            @Override
            public void exito(@Nullable List<Punto> puntos) {
                precargarSiguiente(pendientes, indice + 1, guardados + 1, resultado);
            }

            @Override
            public void error() {
                precargarSiguiente(pendientes, indice + 1, guardados, resultado);
            }
        });
    }

    /** Escribe en un temporal y lo renombra: nunca queda un GPX a medias con el nombre bueno. */
    private void guardarTrazado(ResponseBody cuerpo, File destino) throws IOException {
        if (!carpetaTrazados.isDirectory() && !carpetaTrazados.mkdirs()) throw new IOException("Sin carpeta");
        File temporal = new File(carpetaTrazados, destino.getName() + ".tmp");
        long total = 0;
        try (InputStream entrada = cuerpo.byteStream(); OutputStream salida = new FileOutputStream(temporal)) {
            byte[] bufer = new byte[8192];
            int leidos;
            while ((leidos = entrada.read(bufer)) != -1) {
                total += leidos;
                if (total > TAMANO_MAXIMO_GPX) throw new IOException("GPX demasiado grande");
                salida.write(bufer, 0, leidos);
            }
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            temporal.delete();
            throw e;
        }
        if (!temporal.renameTo(destino)) throw new IOException("No se puede renombrar el GPX");
    }

    @Nullable
    private static List<Punto> leerTrazado(File archivo) {
        try (InputStream entrada = new FileInputStream(archivo)) {
            return Gpx.leer(entrada).getPuntos();
        } catch (IOException | Gpx.GpxNoValidoException e) {
            Registro.error("GPX guardado no válido: " + archivo.getName(), e);
            //noinspection ResultOfMethodCallIgnored
            archivo.delete();
            return null;
        }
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
