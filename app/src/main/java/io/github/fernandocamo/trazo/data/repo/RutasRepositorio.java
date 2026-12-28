package io.github.fernandocamo.trazo.data.repo;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.fernandocamo.trazo.data.local.EjecutorBD;
import io.github.fernandocamo.trazo.data.local.MultimediaDao;
import io.github.fernandocamo.trazo.data.local.PuntoDao;
import io.github.fernandocamo.trazo.data.local.RutaDao;
import io.github.fernandocamo.trazo.data.local.TrazoDBHelper;
import io.github.fernandocamo.trazo.data.remote.ClienteHttp;
import io.github.fernandocamo.trazo.data.remote.ElevacionApi;
import io.github.fernandocamo.trazo.data.remote.ErrorRed;
import io.github.fernandocamo.trazo.data.remote.Mapeador;
import io.github.fernandocamo.trazo.data.remote.dto.ElevacionDto;
import io.github.fernandocamo.trazo.domain.CalculosRuta;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.Gpx;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.inalambrico.Conectividad;
import io.github.fernandocamo.trazo.multimedia.AlmacenMultimedia;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Rutas propias (RF-09, RF-10, RF-11): SQLite y archivos GPX elegidos por el usuario. */
public final class RutasRepositorio {

    /** Un GPX de más de 20 MB no es una ruta de senderismo: se rechaza antes de leerlo. */
    private static final long TAMANO_MAXIMO_GPX = 20L * 1024 * 1024;

    private static volatile RutasRepositorio instancia;

    private final RutaDao rutaDao;
    private final PuntoDao puntoDao;
    private final MultimediaDao multimediaDao;
    private final AlmacenMultimedia almacen;
    private final ContentResolver resolver;
    /** Carpeta de la caché para los GPX que se comparten con otras apps (FileProvider). */
    private final File carpetaCompartir;
    private final Conectividad conectividad;
    private final ElevacionApi elevacionApi;
    private final AtomicBoolean completandoElevaciones = new AtomicBoolean(false);

    private RutasRepositorio(Context app) {
        TrazoDBHelper helper = TrazoDBHelper.getInstancia(app);
        rutaDao = new RutaDao(helper);
        puntoDao = new PuntoDao(helper);
        multimediaDao = new MultimediaDao(helper);
        almacen = AlmacenMultimedia.getInstancia(app);
        resolver = app.getContentResolver();
        carpetaCompartir = new File(app.getCacheDir(), "compartir");
        conectividad = Conectividad.getInstancia(app);
        elevacionApi = ClienteHttp.elevacion();
    }

    public static RutasRepositorio getInstancia(Context context) {
        if (instancia == null) {
            synchronized (RutasRepositorio.class) {
                if (instancia == null) instancia = new RutasRepositorio(context.getApplicationContext());
            }
        }
        return instancia;
    }

    public void listar(Resultado<List<Ruta>> resultado) {
        enSegundoPlano("listar las rutas", resultado, rutaDao::listar);
    }

    public void renombrar(long id, String nombre, Resultado<Boolean> resultado) {
        enSegundoPlano("renombrar la ruta", resultado, () -> rutaDao.renombrar(id, nombre));
    }

    public void guardarNotas(long id, @Nullable String notas, Resultado<Boolean> resultado) {
        enSegundoPlano("guardar las notas", resultado, () -> rutaDao.actualizarNotas(id, notas));
    }

    public void obtener(long id, Resultado<Ruta> resultado) {
        enSegundoPlano("leer la ruta", resultado, () -> rutaDao.obtener(id));
    }

    /** El track de una ruta propia, para el mapa de su pantalla de fotos y notas. */
    public void puntos(long id, Resultado<List<Punto>> resultado) {
        enSegundoPlano("leer el track", resultado, () -> puntoDao.listarPorRuta(id));
    }

    /**
     * Nota de texto al final de las notas de la ruta: la alternativa a la nota de voz si se
     * deniega el micrófono (RPM-09).
     */
    public void anadirNota(long id, String texto, Resultado<Boolean> resultado) {
        enSegundoPlano("añadir la nota", resultado, () -> {
            Ruta r = rutaDao.obtener(id);
            if (r == null) return false;
            String previas = r.getNotas();
            return rutaDao.actualizarNotas(id, previas == null || previas.trim().isEmpty()
                    ? texto : previas + "\n" + texto);
        });
    }

    /** Borra la ruta y, con ella, sus fotos, notas de voz y vídeos (filas en cascada y archivos, RM-19). */
    public void borrar(long id, Resultado<Boolean> resultado) {
        enSegundoPlano("borrar la ruta", resultado, () -> borrarConArchivos(id));
    }

    public void borrarTodas(Resultado<Integer> resultado) {
        enSegundoPlano("borrar todas las rutas", resultado, () -> {
            int borradas = rutaDao.borrarTodas();
            almacen.borrarTodo();
            return borradas;
        });
    }

    /** En el hilo de la BD: las URIs se leen antes de que la cascada borre las filas. */
    private boolean borrarConArchivos(long id) {
        List<String> uris = multimediaDao.urisDeRuta(id);
        boolean borrada = rutaDao.borrar(id);
        if (borrada) almacen.borrar(uris);
        return borrada;
    }

    /**
     * Grabación que se guarda por lotes mientras dura (RP-03): si el sistema cierra la app a mitad
     * de ruta, lo grabado hasta el último lote ya está en la BD (RP-04). Todas las operaciones van
     * al mismo hilo de la BD y en orden, así que el id ya existe cuando llega el primer lote.
     */
    public static final class GrabacionAbierta {
        private volatile long id = Ruta.SIN_ID;
        private int siguienteOrden;

        /** Id de la ruta en la BD, o {@link Ruta#SIN_ID} si todavía no se ha creado (fotos y notas, fase 8). */
        public long getId() { return id; }
    }

    public GrabacionAbierta abrirGrabacion(String nombre, @Nullable String idRutaSeguida, long inicio) {
        GrabacionAbierta g = new GrabacionAbierta();
        EjecutorBD.ejecutar(() -> {
            try {
                g.id = rutaDao.insertar(new Ruta(Ruta.SIN_ID, nombre, Origen.GRABADA, idRutaSeguida, inicio,
                        0, 0, 0, 0, 0, null));
            } catch (RuntimeException e) {
                Registro.error("Error al crear la grabación", e);
            }
        });
        return g;
    }

    /** Guarda un lote de puntos (en una transacción) y los totales hasta ese momento. */
    public void guardarLote(GrabacionAbierta g, List<Punto> lote, EstadisticasGrabacion totales) {
        List<Punto> copia = new ArrayList<>(lote);
        EjecutorBD.ejecutar(() -> guardarEnHiloBD(g, copia, totales));
    }

    /**
     * Cierra la grabación. Si no tiene al menos 2 puntos no es una ruta: se borra y el resultado
     * es {@link Ruta#SIN_ID}.
     */
    public void cerrarGrabacion(GrabacionAbierta g, List<Punto> resto, EstadisticasGrabacion totales,
                                Resultado<Long> resultado) {
        List<Punto> copia = new ArrayList<>(resto);
        enSegundoPlano("cerrar la grabación", resultado, () -> {
            if (g.id == Ruta.SIN_ID) throw new IllegalStateException("La grabación no se llegó a crear");
            guardarEnHiloBD(g, copia, totales);
            if (puntoDao.contar(g.id) < 2) {
                borrarConArchivos(g.id); // si se hizo una foto o una nota, se va con la ruta descartada
                return Ruta.SIN_ID;
            }
            return g.id;
        });
    }

    private void guardarEnHiloBD(GrabacionAbierta g, List<Punto> lote, EstadisticasGrabacion t) {
        if (g.id == Ruta.SIN_ID) return;
        try {
            if (!lote.isEmpty()) {
                puntoDao.insertarLote(g.id, g.siguienteOrden, lote);
                g.siguienteOrden += lote.size();
            }
            rutaDao.actualizarTotales(g.id, t.getDuracionMs(), t.getDistanciaM(), t.getDesnivelPosM(),
                    t.getDesnivelNegM(), t.getPasos());
        } catch (RuntimeException e) {
            Registro.error("Error al guardar un lote de la grabación", e);
        }
    }

    /**
     * RC-08: completa con la API de elevación de Open-Meteo las rutas importadas cuyo GPX no traía
     * altitud, y recalcula su desnivel. Se hace por tramos de 100 puntos, uno detrás de otro (con
     * {@code enqueue}), para no saturar el servicio. Sin red no hace nada: se reintenta la próxima vez.
     *
     * @param alTerminar recibe cuántas rutas se han completado (0 si no había ninguna o falla)
     */
    public void completarElevaciones(Resultado<Integer> alTerminar) {
        if (!conectividad.hayRed() || !completandoElevaciones.compareAndSet(false, true)) {
            alTerminar.exito(0);
            return;
        }
        EjecutorBD.ejecutar(() -> {
            try {
                elevarSiguiente(new ArrayDeque<>(puntoDao.rutasImportadasSinAltitud()), 0, alTerminar);
            } catch (RuntimeException e) {
                Registro.error("Error al buscar rutas sin altitud", e);
                terminarElevaciones(0, alTerminar);
            }
        });
    }

    /** Se ejecuta en el hilo de la BD. */
    private void elevarSiguiente(Deque<Long> pendientes, int hechas, Resultado<Integer> alTerminar) {
        Long id = pendientes.poll();
        if (id == null) {
            terminarElevaciones(hechas, alTerminar);
            return;
        }
        pedirTramo(id, puntoDao.listarPorRuta(id), 0, pendientes, hechas, alTerminar);
    }

    private void pedirTramo(long id, List<Punto> puntos, int desde, Deque<Long> pendientes, int hechas,
                            Resultado<Integer> alTerminar) {
        List<Punto> tramo = puntos.subList(desde, Math.min(desde + ElevacionApi.MAXIMO_COORDENADAS, puntos.size()));
        elevacionApi.obtener(Mapeador.listaCoordenadas(tramo, true), Mapeador.listaCoordenadas(tramo, false))
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(@NonNull Call<ElevacionDto> llamada, @NonNull Response<ElevacionDto> respuesta) {
                        List<Double> altitudes = respuesta.isSuccessful()
                                ? Mapeador.aAltitudes(respuesta.body(), tramo.size()) : null;
                        if (altitudes == null) {
                            Registro.aviso("Elevación no válida: HTTP " + respuesta.code());
                            terminarElevaciones(hechas, alTerminar);
                            return;
                        }
                        EjecutorBD.ejecutar(() -> {
                            try {
                                puntoDao.actualizarAltitudes(id, desde, altitudes);
                                int siguiente = desde + tramo.size();
                                if (siguiente < puntos.size()) {
                                    pedirTramo(id, puntos, siguiente, pendientes, hechas, alTerminar);
                                    return;
                                }
                                double[] desnivel = CalculosRuta.desnivelModeloTerrenoM(puntoDao.listarPorRuta(id));
                                rutaDao.actualizarDesnivel(id, desnivel[0], desnivel[1]);
                                elevarSiguiente(pendientes, hechas + 1, alTerminar);
                            } catch (RuntimeException e) {
                                Registro.error("Error al guardar las altitudes", e);
                                terminarElevaciones(hechas, alTerminar);
                            }
                        });
                    }

                    @Override
                    public void onFailure(@NonNull Call<ElevacionDto> llamada, @NonNull Throwable t) {
                        Registro.error("Error al pedir la elevación (" + ErrorRed.de(t) + ")", t);
                        terminarElevaciones(hechas, alTerminar);
                    }
                });
    }

    private void terminarElevaciones(int hechas, Resultado<Integer> alTerminar) {
        completandoElevaciones.set(false);
        alTerminar.exito(hechas);
    }

    /**
     * Importa un GPX (RF-11). El nombre sale del propio GPX; si no trae, del nombre del archivo.
     * Devuelve la ruta guardada, o error si el archivo no es un GPX válido.
     */
    public void importarGpx(Uri uri, String nombrePorDefecto, Resultado<Ruta> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                if (tamano(uri) > TAMANO_MAXIMO_GPX) throw new IOException("GPX demasiado grande");
                Gpx.Leido leido;
                try (InputStream entrada = resolver.openInputStream(uri)) {
                    if (entrada == null) throw new IOException("No se puede abrir " + uri);
                    leido = Gpx.leer(entrada);
                }
                String nombre = leido.getNombre() != null ? leido.getNombre() : nombreArchivo(uri, nombrePorDefecto);
                resultado.exito(guardarLeido(leido, nombre, Origen.IMPORTADA));
            } catch (IOException | Gpx.GpxNoValidoException | RuntimeException e) {
                Registro.error("Error al importar el GPX", e);
                resultado.error();
            }
        });
    }

    /** Guarda un GPX leído como ruta nueva, con sus cifras calculadas a partir de los puntos. */
    private Ruta guardarLeido(Gpx.Leido leido, String nombre, Origen origen) {
        List<Punto> puntos = leido.getPuntos();
        double[] desnivel = CalculosRuta.desnivelM(puntos);
        long inicio = leido.isConTiempos() ? puntos.get(0).getTiempo() : System.currentTimeMillis();
        Ruta ruta = new Ruta(Ruta.SIN_ID, nombre, origen, null, inicio,
                leido.isConTiempos() ? CalculosRuta.duracionMs(puntos) : 0,
                CalculosRuta.distanciaM(puntos), desnivel[0], desnivel[1], 0, null);
        long id = rutaDao.insertarConPuntos(ruta, puntos);
        return rutaDao.obtener(id);
    }

    /** El GPX de una ruta en memoria, para enviarlo por Bluetooth (RC-17). */
    public void gpxDe(long id, Resultado<byte[]> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                Ruta ruta = rutaDao.obtener(id);
                if (ruta == null) throw new IOException("La ruta " + id + " no existe");
                ByteArrayOutputStream salida = new ByteArrayOutputStream();
                Gpx.escribir(salida, ruta, puntoDao.listarPorRuta(id));
                resultado.exito(salida.toByteArray());
            } catch (IOException | RuntimeException e) {
                Registro.error("Error al preparar el GPX", e);
                resultado.error();
            }
        });
    }

    /**
     * Guarda una ruta recibida por Bluetooth (origen RECIBIDA). Error si no es un GPX válido.
     *
     * @param nombrePorDefecto nombre si el GPX no trae ninguno
     */
    public void guardarRecibida(byte[] gpx, String nombrePorDefecto, Resultado<Ruta> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                Gpx.Leido leido = Gpx.leer(new ByteArrayInputStream(gpx));
                String nombre = leido.getNombre() != null ? leido.getNombre() : nombrePorDefecto;
                resultado.exito(guardarLeido(leido, nombre, Origen.RECIBIDA));
            } catch (IOException | Gpx.GpxNoValidoException | RuntimeException e) {
                Registro.error("Error al guardar la ruta recibida", e);
                resultado.error();
            }
        });
    }

    /**
     * Escribe el GPX de la ruta en la caché para compartirlo con otra app mediante un Intent
     * (alternativa al Bluetooth, RPM-04). Solo se guarda el último: se borra lo anterior.
     */
    public void archivoParaCompartir(long id, Resultado<File> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                Ruta ruta = rutaDao.obtener(id);
                if (ruta == null) throw new IOException("La ruta " + id + " no existe");
                if (!carpetaCompartir.isDirectory() && !carpetaCompartir.mkdirs()) {
                    throw new IOException("No se puede crear " + carpetaCompartir);
                }
                File[] viejos = carpetaCompartir.listFiles();
                if (viejos != null) for (File f : viejos) if (!f.delete()) Registro.aviso("No se pudo borrar " + f);
                File archivo = new File(carpetaCompartir, Gpx.nombreDeArchivo(ruta.getNombre()));
                try (OutputStream salida = new FileOutputStream(archivo)) {
                    Gpx.escribir(salida, ruta, puntoDao.listarPorRuta(id));
                }
                resultado.exito(archivo);
            } catch (IOException | RuntimeException e) {
                Registro.error("Error al preparar el GPX para compartir", e);
                resultado.error();
            }
        });
    }

    /** Exporta la ruta y su track al archivo elegido por el usuario (RF-10). */
    public void exportarGpx(long id, Uri destino, Resultado<Void> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                Ruta ruta = rutaDao.obtener(id);
                if (ruta == null) throw new IOException("La ruta " + id + " no existe");
                List<Punto> puntos = puntoDao.listarPorRuta(id);
                try (OutputStream salida = resolver.openOutputStream(destino, "wt")) {
                    if (salida == null) throw new IOException("No se puede escribir en " + destino);
                    Gpx.escribir(salida, ruta, puntos);
                }
                resultado.exito(null);
            } catch (IOException | RuntimeException e) {
                Registro.error("Error al exportar el GPX", e);
                resultado.error();
            }
        });
    }

    private long tamano(Uri uri) {
        try (Cursor c = resolver.query(uri, new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) return c.getLong(0);
        } catch (RuntimeException e) {
            Registro.error("No se pudo leer el tamaño de " + uri, e);
        }
        return 0;
    }

    private String nombreArchivo(Uri uri, String porDefecto) {
        try (Cursor c = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) {
                String nombre = c.getString(0);
                int punto = nombre.lastIndexOf('.');
                if (punto > 0) nombre = nombre.substring(0, punto);
                if (!nombre.trim().isEmpty()) return nombre.trim();
            }
        } catch (RuntimeException e) {
            Registro.error("No se pudo leer el nombre de " + uri, e);
        }
        return porDefecto;
    }

    private interface Operacion<T> {
        T ejecutar();
    }

    private static <T> void enSegundoPlano(String descripcion, Resultado<T> resultado, Operacion<T> operacion) {
        EjecutorBD.ejecutar(() -> {
            try {
                resultado.exito(operacion.ejecutar());
            } catch (RuntimeException e) {
                Registro.error("Error al " + descripcion, e);
                resultado.error();
            }
        });
    }
}
