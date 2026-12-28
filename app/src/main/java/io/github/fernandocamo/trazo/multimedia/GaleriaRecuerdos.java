package io.github.fernandocamo.trazo.multimedia;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.annotation.RequiresApi;
import androidx.annotation.WorkerThread;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Locale;

import io.github.fernandocamo.trazo.data.repo.Registro;

/**
 * Dónde se deja un recuerdo (RM-07): en la caché para compartirlo con {@link FileProvider}, o en
 * la galería del móvil con {@link MediaStore} (en Pictures/Trazo). Es lo único de Trazo que sale
 * de su carpeta privada, y solo cuando el usuario pulsa «Guardar en la galería».
 */
public final class GaleriaRecuerdos {

    /** JPEG: lo abre cualquier app con la que se comparta. Calidad 90: es la imagen final. */
    static final int CALIDAD = 90;
    static final String MIME = "image/jpeg";
    static final String CARPETA = "Trazo";

    private final Context app;

    public GaleriaRecuerdos(Context context) {
        this.app = context.getApplicationContext();
    }

    /** URI {@code content://} del recuerdo en la caché, lista para ACTION_SEND. Se borra el anterior. */
    @WorkerThread
    public Uri paraCompartir(Bitmap recuerdo, String nombre) throws IOException {
        File carpeta = new File(app.getCacheDir(), "compartir");
        if (!carpeta.isDirectory() && !carpeta.mkdirs()) throw new IOException("No se puede crear " + carpeta);
        File[] viejos = carpeta.listFiles((dir, n) -> n.startsWith("recuerdo_"));
        if (viejos != null) for (File f : viejos) if (!f.delete()) Registro.errorMedio("No se pudo borrar " + f);
        File archivo = new File(carpeta, nombreArchivo(nombre));
        try (OutputStream salida = new FileOutputStream(archivo)) {
            if (!recuerdo.compress(Bitmap.CompressFormat.JPEG, CALIDAD, salida)) throw new IOException("compress");
        }
        Registro.medio("Recuerdo para compartir: " + archivo.length() + " B");
        return FileProvider.getUriForFile(app, app.getPackageName() + ".archivos", archivo);
    }

    /**
     * Guarda en la galería. Desde Android 10, MediaStore con IS_PENDING y sin permisos; en
     * Android 8 y 9, en Pictures/Trazo con WRITE_EXTERNAL_STORAGE (lo pide la pantalla, RPM-11).
     */
    @WorkerThread
    public Uri enGaleria(Bitmap recuerdo, String nombre) throws IOException {
        Uri uri = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? conMediaStore(recuerdo, nombre) : enCarpetaPublica(recuerdo, nombre);
        Registro.medio("Recuerdo guardado en la galería: " + uri);
        return uri;
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private Uri conMediaStore(Bitmap recuerdo, String nombre) throws IOException {
        ContentResolver resolver = app.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, nombreArchivo(nombre));
        v.put(MediaStore.Images.Media.MIME_TYPE, MIME);
        v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + CARPETA);
        v.put(MediaStore.Images.Media.IS_PENDING, 1); // nadie lo ve hasta que esté escrito entero
        Uri uri = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
        if (uri == null) throw new IOException("MediaStore no ha creado la imagen");
        try (OutputStream salida = resolver.openOutputStream(uri)) {
            if (salida == null || !recuerdo.compress(Bitmap.CompressFormat.JPEG, CALIDAD, salida)) {
                throw new IOException("No se pudo escribir en " + uri);
            }
        } catch (IOException | RuntimeException e) {
            resolver.delete(uri, null, null);
            throw e instanceof IOException ? (IOException) e : new IOException(e);
        }
        v.clear();
        v.put(MediaStore.Images.Media.IS_PENDING, 0);
        resolver.update(uri, v, null, null);
        return uri;
    }

    @SuppressWarnings("deprecation") // getExternalStoragePublicDirectory es la forma de hacerlo en Android 8 y 9
    private Uri enCarpetaPublica(Bitmap recuerdo, String nombre) throws IOException {
        File carpeta = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), CARPETA);
        if (!carpeta.isDirectory() && !carpeta.mkdirs()) throw new IOException("No se puede crear " + carpeta);
        File archivo = new File(carpeta, nombreArchivo(nombre));
        try (OutputStream salida = new FileOutputStream(archivo)) {
            if (!recuerdo.compress(Bitmap.CompressFormat.JPEG, CALIDAD, salida)) throw new IOException("compress");
        }
        // Que aparezca en la app de Fotos sin esperar al escaneo del sistema.
        MediaScannerConnection.scanFile(app, new String[]{archivo.getAbsolutePath()}, new String[]{MIME}, null);
        return Uri.fromFile(archivo);
    }

    /** «recuerdo_Los_Cahorros_1735391234.jpg»: sin caracteres que algunos sistemas de archivos no admiten. */
    static String nombreArchivo(String nombreRuta) {
        String limpio = nombreRuta.replaceAll("[^\\p{L}\\p{N}]+", "_").replaceAll("^_|_$", "");
        if (limpio.length() > 40) limpio = limpio.substring(0, 40);
        return String.format(Locale.ROOT, "recuerdo_%s_%d.jpg", limpio.isEmpty() ? "ruta" : limpio,
                System.currentTimeMillis() / 1000);
    }
}
