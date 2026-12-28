package io.github.fernandocamo.trazo.multimedia;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

import io.github.fernandocamo.trazo.data.repo.Registro;

/**
 * Dónde viven los archivos multimedia (criterio b, docs/diseno-ud5.md apartado 3):
 * <ul>
 *   <li>{@code files/multimedia/}: los definitivos. Privados de la app: no salen en la galería y
 *       se borran al desinstalar o con «Borrar mis datos» (RM-19).</li>
 *   <li>{@code cache/captura/}: donde escriben la cámara y el vídeo del sistema a través de
 *       {@link FileProvider} antes de procesarlos. Se vacía después.</li>
 * </ul>
 * En la BD se guarda la URI {@code file://} del archivo definitivo.
 */
public final class AlmacenMultimedia {

    static final String CARPETA = "multimedia";
    static final String CARPETA_CAPTURA = "captura";

    @SuppressLint("StaticFieldLeak") // solo guarda el contexto de aplicación (ver getInstancia)
    private static volatile AlmacenMultimedia instancia;

    /** Contexto de aplicación (nunca una Activity): vive lo mismo que el proceso y no retiene pantallas. */
    private final Context app;
    private final File carpeta;
    private final File captura;

    private AlmacenMultimedia(Context app) {
        this.app = app;
        carpeta = new File(app.getFilesDir(), CARPETA);
        captura = new File(app.getCacheDir(), CARPETA_CAPTURA);
    }

    public static AlmacenMultimedia getInstancia(Context context) {
        if (instancia == null) {
            synchronized (AlmacenMultimedia.class) {
                if (instancia == null) instancia = new AlmacenMultimedia(context.getApplicationContext());
            }
        }
        return instancia;
    }

    /** Archivo nuevo, vacío, para un contenido definitivo. */
    public File nuevo(String prefijo, String extension) throws IOException {
        crear(carpeta);
        return new File(carpeta, prefijo + "_" + UUID.randomUUID() + extension);
    }

    /**
     * URI {@code content://} de un archivo temporal para que la cámara del sistema escriba en él
     * (TakePicture y CaptureVideo). Trazo no declara CAMERA (RPM-10): la foto la hace otra app.
     */
    public Uri nuevaCaptura(String extension) throws IOException {
        crear(captura);
        File archivo = new File(captura, "captura_" + UUID.randomUUID() + extension);
        return FileProvider.getUriForFile(app, app.getPackageName() + ".archivos", archivo);
    }

    /** ¿La URI es una captura temporal nuestra? (para borrarla después de procesarla). */
    public boolean esCaptura(Uri uri) {
        return (app.getPackageName() + ".archivos").equals(uri.getAuthority())
                && uri.getPath() != null && uri.getPath().startsWith("/" + CARPETA_CAPTURA + "/");
    }

    /** Borra una captura temporal a partir de su URI de FileProvider. */
    public void borrarCaptura(Uri uri) {
        if (!esCaptura(uri) || uri.getLastPathSegment() == null) return;
        borrarArchivo(new File(captura, uri.getLastPathSegment()));
    }

    /** El archivo de una URI {@code file://} guardada en la BD, o {@code null} si no es nuestra. */
    @Nullable
    public File archivo(@Nullable String uri) {
        if (uri == null) return null;
        Uri u = Uri.parse(uri);
        if (!"file".equals(u.getScheme()) || u.getPath() == null) return null;
        File f = new File(u.getPath());
        try {
            // Solo archivos de nuestra carpeta: una URI manipulada no puede borrar otra cosa.
            if (!f.getCanonicalPath().startsWith(carpeta.getCanonicalPath() + File.separator)) return null;
        } catch (IOException e) {
            return null;
        }
        return f;
    }

    public static String uriDe(File archivo) {
        return Uri.fromFile(archivo).toString();
    }

    /** RM-19: borra los archivos de unas URIs (las filas ya se han borrado). */
    public void borrar(List<String> uris) {
        for (String uri : uris) {
            File f = archivo(uri);
            if (f != null) borrarArchivo(f);
        }
    }

    /** «Borrar mis datos» (RM-19): todo lo multimedia, definitivo y temporal. */
    public void borrarTodo() {
        borrarCarpeta(carpeta);
        borrarCarpeta(captura);
        Registro.medio("Borrados todos los archivos multimedia");
    }

    /** Capturas que quedaron a medias (p. ej. si el sistema cerró la app con la cámara abierta). */
    public void limpiarCapturas() {
        borrarCarpeta(captura);
    }

    private static void crear(File dir) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("No se puede crear " + dir);
    }

    private static void borrarCarpeta(File dir) {
        File[] archivos = dir.listFiles();
        if (archivos != null) for (File f : archivos) borrarArchivo(f);
    }

    private static void borrarArchivo(File f) {
        if (f.exists() && !f.delete()) Registro.errorMedio("No se pudo borrar " + f);
    }
}
