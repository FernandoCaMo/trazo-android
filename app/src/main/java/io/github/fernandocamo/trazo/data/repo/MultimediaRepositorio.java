package io.github.fernandocamo.trazo.data.repo;

import android.content.ContentResolver;
import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.fernandocamo.trazo.data.local.EjecutorBD;
import io.github.fernandocamo.trazo.data.local.MultimediaDao;
import io.github.fernandocamo.trazo.data.local.RutaDao;
import io.github.fernandocamo.trazo.data.local.TrazoDBHelper;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.TipoMedio;
import io.github.fernandocamo.trazo.multimedia.AlmacenMultimedia;
import io.github.fernandocamo.trazo.multimedia.ConversorVideo;
import io.github.fernandocamo.trazo.multimedia.FalloMedio;
import io.github.fernandocamo.trazo.multimedia.FalloMedio.AlTerminar;
import io.github.fernandocamo.trazo.multimedia.Filtro;
import io.github.fernandocamo.trazo.multimedia.GaleriaRecuerdos;
import io.github.fernandocamo.trazo.multimedia.GrabadoraNotas;
import io.github.fernandocamo.trazo.multimedia.Miniaturas;
import io.github.fernandocamo.trazo.multimedia.ProcesadorFotos;
import io.github.fernandocamo.trazo.multimedia.Recuerdo;

/**
 * Fotos, notas de voz y vídeos de las rutas propias (criterio b): captura → procesado en segundo
 * plano → archivo privado en {@code files/multimedia/} → fila en la tabla {@code multimedia}.
 * El procesado de imagen y vídeo va en su propio hilo para no retrasar las operaciones de la BD.
 */
public final class MultimediaRepositorio {

    private static volatile MultimediaRepositorio instancia;

    private final MultimediaDao dao;
    private final RutaDao rutaDao;
    private final ContentResolver resolver;
    private final AlmacenMultimedia almacen;
    private final ProcesadorFotos procesador;
    private final ConversorVideo conversor;
    private final Miniaturas miniaturas;
    private final GaleriaRecuerdos galeria;
    /** Decodificar, comprimir y leer vídeos: un hilo, así dos fotos seguidas no compiten por la memoria. */
    private final ExecutorService hiloMedia = Executors.newSingleThreadExecutor();

    private MultimediaRepositorio(Context app) {
        TrazoDBHelper helper = TrazoDBHelper.getInstancia(app);
        dao = new MultimediaDao(helper);
        rutaDao = new RutaDao(helper);
        resolver = app.getContentResolver();
        almacen = AlmacenMultimedia.getInstancia(app);
        procesador = new ProcesadorFotos(resolver, almacen);
        conversor = new ConversorVideo(app);
        miniaturas = Miniaturas.getInstancia(app);
        galeria = new GaleriaRecuerdos(app);
    }

    public static MultimediaRepositorio getInstancia(Context context) {
        if (instancia == null) {
            synchronized (MultimediaRepositorio.class) {
                if (instancia == null) instancia = new MultimediaRepositorio(context.getApplicationContext());
            }
        }
        return instancia;
    }

    public void listar(long rutaId, Resultado<List<Multimedia>> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                resultado.exito(dao.listarPorRuta(rutaId));
            } catch (RuntimeException e) {
                Registro.errorMedio("Error al listar el contenido de la ruta " + rutaId, e);
                resultado.error();
            }
        });
    }

    public void obtener(long id, Resultado<Multimedia> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                resultado.exito(dao.obtener(id));
            } catch (RuntimeException e) {
                Registro.errorMedio("Error al leer el contenido " + id, e);
                resultado.error();
            }
        });
    }

    /**
     * RM-01, RM-02, RM-03: procesa la foto y la registra. La posición es la de la grabación en
     * curso; si no la hay, la del EXIF de la foto (si la trae). La captura temporal se borra.
     */
    public void guardarFoto(long rutaId, Uri origen, @Nullable Double lat, @Nullable Double lon,
                            AlTerminar<Multimedia> alTerminar) {
        hiloMedia.execute(() -> {
            ProcesadorFotos.FotoGuardada foto;
            try {
                foto = procesador.procesar(origen);
            } catch (FalloMedio.Excepcion e) {
                Registro.errorMedio("Foto no guardada (" + e.getMotivo() + ")", e);
                almacen.borrarCaptura(origen);
                alTerminar.fallo(e.getMotivo());
                return;
            } catch (RuntimeException e) {
                Registro.errorMedio("Foto no guardada", e);
                almacen.borrarCaptura(origen);
                alTerminar.fallo(FalloMedio.OTRO);
                return;
            }
            almacen.borrarCaptura(origen);
            Double fLat = lat;
            Double fLon = lon;
            if ((fLat == null || fLon == null) && foto.latLon != null) {
                fLat = foto.latLon[0];
                fLon = foto.latLon[1];
            }
            registrar(new Multimedia(0, rutaId, TipoMedio.FOTO, AlmacenMultimedia.uriDe(foto.archivo), foto.mime,
                    fLat, fLon, null, foto.bytes, foto.ancho, foto.alto, System.currentTimeMillis()),
                    foto.archivo, alTerminar);
        });
    }

    /** Archivo donde grabar una nota de voz nueva (.m4a). */
    /**
     * Archivo temporal para la cámara del sistema, preparado en {@code hiloMedia}: crear la carpeta
     * y resolver la ruta del FileProvider leen y escriben en disco, y StrictMode lo marcaba al
     * hacerlo en el hilo principal al pulsar «Hacer foto». El aviso de fallo llega en segundo plano.
     */
    public void prepararCaptura(String extension, AlTerminar<Uri> alTerminar) {
        hiloMedia.execute(() -> {
            try {
                alTerminar.exito(almacen.nuevaCaptura(extension));
            } catch (IOException | IllegalArgumentException e) {
                Registro.errorMedio("No se puede preparar la captura", e);
                alTerminar.fallo(FalloMedio.SIN_ESPACIO);
            }
        });
    }

    public File archivoNota() throws IOException {
        return almacen.nuevo("nota", ".m4a");
    }

    /** RM-08: registra la nota con su posición. */
    public void guardarNota(long rutaId, GrabadoraNotas.NotaGrabada nota, @Nullable Double lat, @Nullable Double lon,
                            AlTerminar<Multimedia> alTerminar) {
        registrar(new Multimedia(0, rutaId, TipoMedio.AUDIO, AlmacenMultimedia.uriDe(nota.archivo),
                TipoMedio.MIME_NOTA, lat, lon, nota.duracionMs, nota.archivo.length(), null, null,
                System.currentTimeMillis()), nota.archivo, alTerminar);
    }

    /**
     * RM-12: comprueba que es un vídeo (RM-14), lo pasa a 720p, H.264 y AAC con Transformer y lo
     * registra. Avisa en el hilo principal (Transformer) o en el de la BD.
     */
    public void guardarVideo(long rutaId, Uri origen, AlTerminar<Multimedia> alTerminar) {
        hiloMedia.execute(() -> {
            ConversorVideo.Datos datos;
            File salida;
            try {
                String mime = resolver.getType(origen);
                if (mime != null && !TipoMedio.VIDEO.acepta(mime)) {
                    throw new FalloMedio.FormatoNoSoportadoException("No es un vídeo: " + mime);
                }
                datos = conversor.leer(origen);
                salida = almacen.nuevo("video", ".mp4");
            } catch (FalloMedio.Excepcion e) {
                Registro.errorMedio("Vídeo rechazado (" + e.getMotivo() + ")", e);
                almacen.borrarCaptura(origen);
                alTerminar.fallo(e.getMotivo());
                return;
            } catch (IOException | RuntimeException e) {
                Registro.errorMedio("Vídeo no guardado", e);
                almacen.borrarCaptura(origen);
                alTerminar.fallo(FalloMedio.OTRO);
                return;
            }
            conversor.convertir(origen, datos, salida, new ConversorVideo.AlConvertir() {
                @Override
                public void alTerminar(File convertido, ConversorVideo.Datos original, long ms) {
                    hiloMedia.execute(() -> {
                        almacen.borrarCaptura(origen);
                        ConversorVideo.Datos d;
                        try {
                            d = conversor.leer(Uri.fromFile(convertido));
                        } catch (FalloMedio.Excepcion e) {
                            Registro.errorMedio("El vídeo convertido no se puede leer", e);
                            borrarArchivo(convertido);
                            alTerminar.fallo(FalloMedio.VIDEO_NO_CONVERTIDO);
                            return;
                        }
                        registrar(new Multimedia(0, rutaId, TipoMedio.VIDEO, AlmacenMultimedia.uriDe(convertido),
                                TipoMedio.MIME_VIDEO, null, null, d.duracionMs, convertido.length(), d.ancho, d.alto,
                                System.currentTimeMillis()), convertido, alTerminar);
                    });
                }

                @Override
                public void alFallar(FalloMedio motivo, @Nullable Throwable causa) {
                    borrarArchivo(salida);
                    almacen.borrarCaptura(origen);
                    alTerminar.fallo(motivo);
                }
            });
        });
    }

    /** Inserta la fila. Si la ruta ya no existe (clave foránea), se borra el archivo: no queda huérfano. */
    private void registrar(Multimedia m, File archivo, AlTerminar<Multimedia> alTerminar) {
        EjecutorBD.ejecutar(() -> {
            try {
                long id = dao.insertar(m);
                Registro.medio("Registrado " + m.getTipo() + " " + archivo.getName() + " en la ruta " + m.getRutaId());
                alTerminar.exito(m.conId(id));
            } catch (SQLiteConstraintException e) {
                Registro.errorMedio("La ruta " + m.getRutaId() + " ya no existe", e);
                borrarArchivo(archivo);
                alTerminar.fallo(FalloMedio.RUTA_NO_EXISTE);
            } catch (RuntimeException e) {
                Registro.errorMedio("No se pudo registrar " + archivo.getName(), e);
                borrarArchivo(archivo);
                alTerminar.fallo(FalloMedio.OTRO);
            }
        });
    }

    /** Borra un contenido: su fila (y la portada si lo era) y su archivo (RM-19). */
    public void borrar(Multimedia m, Resultado<Boolean> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                boolean borrado = dao.borrar(m);
                almacen.borrar(Collections.singletonList(m.getUri()));
                miniaturas.olvidar(m.getUri());
                resultado.exito(borrado);
            } catch (RuntimeException e) {
                Registro.errorMedio("Error al borrar " + m.getUri(), e);
                resultado.error();
            }
        });
    }

    /** RM-04: portada de la ruta ({@code null} para quitarla). */
    public void ponerPortada(long rutaId, @Nullable String uri, Resultado<Boolean> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                resultado.exito(rutaDao.actualizarFoto(rutaId, uri));
            } catch (RuntimeException e) {
                Registro.errorMedio("Error al cambiar la portada", e);
                resultado.error();
            }
        });
    }

    /**
     * RM-05 a RM-07: pinta el recuerdo final (1.080 × 1.080) a partir de la foto ya cargada y lo
     * deja en la caché para compartir o en la galería. El Bitmap final se libera al guardarlo.
     */
    public void guardarRecuerdo(Bitmap base, Filtro filtro, String titulo, String resumen, boolean enGaleria,
                                AlTerminar<Uri> alTerminar) {
        hiloMedia.execute(() -> {
            Bitmap recuerdo = null;
            try {
                recuerdo = Recuerdo.dibujar(base, filtro, titulo, resumen, Recuerdo.LADO);
                Uri uri = enGaleria ? galeria.enGaleria(recuerdo, titulo) : galeria.paraCompartir(recuerdo, titulo);
                alTerminar.exito(uri);
            } catch (OutOfMemoryError e) {
                Registro.errorMedio("Sin memoria para el recuerdo", e);
                alTerminar.fallo(FalloMedio.SIN_MEMORIA);
            } catch (IOException | RuntimeException e) {
                Registro.errorMedio("No se pudo guardar el recuerdo", e);
                alTerminar.fallo(e instanceof IOException && ProcesadorFotos.sinEspacio((IOException) e)
                        ? FalloMedio.SIN_ESPACIO : FalloMedio.OTRO);
            } finally {
                if (recuerdo != null) recuerdo.recycle(); // RM-18
            }
        });
    }

    /** Hilo de multimedia, para que el ViewModel del recuerdo pinte la vista previa en segundo plano. */
    public void enSegundoPlano(Runnable tarea) {
        hiloMedia.execute(tarea);
    }

    /** «Borrar mis datos»: cancela una conversión a medias y vacía la caché de miniaturas. */
    void alBorrarTodo() {
        conversor.cancelar();
        miniaturas.vaciar();
    }

    private static void borrarArchivo(File f) {
        if (f.exists() && !f.delete()) Registro.errorMedio("No se pudo borrar " + f);
    }
}
