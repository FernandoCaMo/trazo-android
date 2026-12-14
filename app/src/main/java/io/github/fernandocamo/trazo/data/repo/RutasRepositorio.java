package io.github.fernandocamo.trazo.data.repo;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import io.github.fernandocamo.trazo.data.local.EjecutorBD;
import io.github.fernandocamo.trazo.data.local.PuntoDao;
import io.github.fernandocamo.trazo.data.local.RutaDao;
import io.github.fernandocamo.trazo.data.local.TrazoDBHelper;
import io.github.fernandocamo.trazo.domain.CalculosRuta;
import io.github.fernandocamo.trazo.domain.Gpx;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;

/** Rutas propias (RF-09, RF-10, RF-11): SQLite y archivos GPX elegidos por el usuario. */
public final class RutasRepositorio {

    /** Un GPX de más de 20 MB no es una ruta de senderismo: se rechaza antes de leerlo. */
    private static final long TAMANO_MAXIMO_GPX = 20L * 1024 * 1024;

    private static volatile RutasRepositorio instancia;

    private final RutaDao rutaDao;
    private final PuntoDao puntoDao;
    private final ContentResolver resolver;

    private RutasRepositorio(Context app) {
        TrazoDBHelper helper = TrazoDBHelper.getInstancia(app);
        rutaDao = new RutaDao(helper);
        puntoDao = new PuntoDao(helper);
        resolver = app.getContentResolver();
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

    public void borrar(long id, Resultado<Boolean> resultado) {
        enSegundoPlano("borrar la ruta", resultado, () -> rutaDao.borrar(id));
    }

    public void borrarTodas(Resultado<Integer> resultado) {
        enSegundoPlano("borrar todas las rutas", resultado, rutaDao::borrarTodas);
    }

    /** Guarda una grabación con su track (los puntos van en lotes de 10, RP-03). Devuelve el id. */
    public void guardarGrabacion(String nombre, @Nullable String idRutaSeguida, List<Punto> puntos, int pasos,
                                 Resultado<Long> resultado) {
        enSegundoPlano("guardar la grabación", resultado, () -> {
            double[] desnivel = CalculosRuta.desnivelM(puntos);
            long inicio = puntos.isEmpty() ? System.currentTimeMillis() : puntos.get(0).getTiempo();
            Ruta ruta = new Ruta(Ruta.SIN_ID, nombre, Origen.GRABADA, idRutaSeguida, inicio,
                    CalculosRuta.duracionMs(puntos), CalculosRuta.distanciaM(puntos), desnivel[0], desnivel[1],
                    pasos, null);
            return rutaDao.insertarConPuntos(ruta, puntos);
        });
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
                List<Punto> puntos = leido.getPuntos();
                String nombre = leido.getNombre() != null ? leido.getNombre() : nombreArchivo(uri, nombrePorDefecto);
                double[] desnivel = CalculosRuta.desnivelM(puntos);
                long inicio = leido.isConTiempos() ? puntos.get(0).getTiempo() : System.currentTimeMillis();
                Ruta ruta = new Ruta(Ruta.SIN_ID, nombre, Origen.IMPORTADA, null, inicio,
                        leido.isConTiempos() ? CalculosRuta.duracionMs(puntos) : 0,
                        CalculosRuta.distanciaM(puntos), desnivel[0], desnivel[1], 0, null);
                long id = rutaDao.insertarConPuntos(ruta, puntos);
                resultado.exito(rutaDao.obtener(id));
            } catch (IOException | Gpx.GpxNoValidoException | RuntimeException e) {
                Registro.error("Error al importar el GPX", e);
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
