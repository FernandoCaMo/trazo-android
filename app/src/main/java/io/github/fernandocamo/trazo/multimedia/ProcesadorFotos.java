package io.github.fernandocamo.trazo.multimedia;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.OpenableColumns;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.domain.TipoMedio;
import io.github.fernandocamo.trazo.multimedia.FalloMedio.FormatoNoSoportadoException;

/**
 * Convierte una foto de la cámara o de la galería al formato de Trazo (RM-03, criterios c y e):
 * comprueba el tipo MIME, la decodifica ya reducida con {@code inSampleSize}, la endereza según
 * su EXIF, la deja con el lado mayor en 1.600 px como mucho y la guarda en WebP (Android 11+) o
 * JPEG con calidad 80. Siempre en segundo plano.
 */
// ExifInterface del sistema (API 24+, minSdk 26): lee la orientación y la posición desde un InputStream;
// la de AndroidX no está en las dependencias del proyecto (CLAUDE.md, apartado 8).
@SuppressLint("ExifInterface")
public final class ProcesadorFotos {

    /** Lado mayor de las fotos guardadas (RM-03). */
    public static final int LADO_MAXIMO = 1600;
    /** Si no hay memoria, se reintenta con el doble de muestreo como mucho estas veces. */
    private static final int REINTENTOS_MEMORIA = 3;

    private final ContentResolver resolver;
    private final AlmacenMultimedia almacen;

    public ProcesadorFotos(ContentResolver resolver, AlmacenMultimedia almacen) {
        this.resolver = resolver;
        this.almacen = almacen;
    }

    /** Lo que se ha guardado: archivo, formato, tamaño y, si la foto lo traía en su EXIF, dónde se hizo. */
    public static final class FotoGuardada {
        public final File archivo;
        public final String mime;
        public final int ancho;
        public final int alto;
        public final long bytes;
        @Nullable public final double[] latLon;

        FotoGuardada(File archivo, String mime, int ancho, int alto, @Nullable double[] latLon) {
            this.archivo = archivo;
            this.mime = mime;
            this.ancho = ancho;
            this.alto = alto;
            this.bytes = archivo.length();
            this.latLon = latLon;
        }
    }

    @WorkerThread
    public FotoGuardada procesar(Uri origen) throws FalloMedio.Excepcion {
        long inicio = SystemClock.elapsedRealtime();
        String mime = resolver.getType(origen);
        // RM-14: solo imágenes. Si el proveedor no dice el tipo, decide la decodificación.
        if (mime != null && !TipoMedio.FOTO.acepta(mime)) {
            throw new FormatoNoSoportadoException("No es una imagen: " + mime);
        }

        // 1. Solo las dimensiones: no se reserva memoria para los píxeles.
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        decodificar(origen, opciones);
        if (opciones.outWidth <= 0 || opciones.outHeight <= 0) {
            throw new FormatoNoSoportadoException("El móvil no puede decodificar " + mime);
        }
        int anchoOriginal = opciones.outWidth;
        int altoOriginal = opciones.outHeight;
        Exif exif = leerExif(origen);

        // 2. Decodificar ya reducida. Si aun así no hay memoria, con el doble de muestreo.
        opciones.inJustDecodeBounds = false;
        opciones.inSampleSize = CalculosImagen.calcularMuestreo(anchoOriginal, altoOriginal, LADO_MAXIMO);
        Bitmap foto = null;
        for (int intento = 0; foto == null; intento++) {
            try {
                foto = decodificar(origen, opciones);
                if (foto == null) throw new FormatoNoSoportadoException("Decodificación vacía: " + mime);
            } catch (OutOfMemoryError e) {
                if (intento >= REINTENTOS_MEMORIA) {
                    throw new FalloMedio.Excepcion(FalloMedio.SIN_MEMORIA, "Sin memoria al decodificar", e);
                }
                Registro.errorMedio("Sin memoria con inSampleSize=" + opciones.inSampleSize + "; se reintenta", e);
                opciones.inSampleSize *= 2;
            }
        }

        // 3. Enderezar y ajustar al tamaño final en una sola operación.
        Bitmap final_ = null;
        try {
            final_ = enderezarYReducir(foto, exif.grados);
            FormatoFoto formato = FormatoFoto.para(Build.VERSION.SDK_INT);
            File destino = almacen.nuevo("foto", formato.getExtension());
            guardar(final_, formato, destino);
            FotoGuardada guardada = new FotoGuardada(destino, formato.getMime(), final_.getWidth(),
                    final_.getHeight(), exif.latLon);
            Registro.medio(String.format(java.util.Locale.ROOT,
                    "Foto %s %dx%d (%d B) -> %s %dx%d (%d B), muestreo %d, giro %d°, %d ms",
                    mime, anchoOriginal, altoOriginal, tamano(origen), formato.getMime(), guardada.ancho,
                    guardada.alto, guardada.bytes, opciones.inSampleSize, exif.grados,
                    SystemClock.elapsedRealtime() - inicio));
            return guardada;
        } catch (OutOfMemoryError e) {
            throw new FalloMedio.Excepcion(FalloMedio.SIN_MEMORIA, "Sin memoria al reducir", e);
        } catch (IOException e) {
            throw new FalloMedio.Excepcion(sinEspacio(e) ? FalloMedio.SIN_ESPACIO : FalloMedio.OTRO,
                    "No se pudo guardar la foto", e);
        } finally {
            // RM-18: los Bitmap se liberan en cuanto se han guardado.
            if (final_ != null && final_ != foto) final_.recycle();
            foto.recycle();
        }
    }

    private Bitmap decodificar(Uri origen, BitmapFactory.Options opciones) throws FalloMedio.Excepcion {
        try (InputStream entrada = resolver.openInputStream(origen)) {
            if (entrada == null) throw new FalloMedio.Excepcion(FalloMedio.OTRO, "No se puede abrir " + origen);
            return BitmapFactory.decodeStream(entrada, null, opciones);
        } catch (IOException | SecurityException e) {
            throw new FalloMedio.Excepcion(FalloMedio.OTRO, "No se puede leer " + origen, e);
        }
    }

    private static Bitmap enderezarYReducir(Bitmap foto, int grados) {
        int[] tamano = CalculosImagen.tamanoMaximo(foto.getWidth(), foto.getHeight(), LADO_MAXIMO);
        if (grados == 0 && tamano[0] == foto.getWidth()) return foto;
        Matrix m = new Matrix();
        m.postScale((float) tamano[0] / foto.getWidth(), (float) tamano[1] / foto.getHeight());
        m.postRotate(grados);
        return Bitmap.createBitmap(foto, 0, 0, foto.getWidth(), foto.getHeight(), m, true);
    }

    @SuppressWarnings("deprecation") // JPEG y WEBP_LOSSY no lo están; WEBP solo se nombra en el else, que nunca se usa
    private static void guardar(Bitmap bitmap, FormatoFoto formato, File destino) throws IOException {
        Bitmap.CompressFormat compresion = formato == FormatoFoto.WEBP && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? Bitmap.CompressFormat.WEBP_LOSSY : Bitmap.CompressFormat.JPEG;
        boolean ok;
        try (OutputStream salida = new FileOutputStream(destino)) {
            ok = bitmap.compress(compresion, FormatoFoto.CALIDAD, salida);
        } catch (IOException e) {
            borrar(destino);
            throw e;
        }
        if (!ok) {
            borrar(destino);
            throw new IOException("Bitmap.compress ha devuelto false");
        }
    }

    /** Orientación y posición del EXIF. La mayoría de las fotos de la galería no traen la posición. */
    private static final class Exif {
        final int grados;
        @Nullable final double[] latLon;

        Exif(int grados, @Nullable double[] latLon) {
            this.grados = grados;
            this.latLon = latLon;
        }
    }

    private Exif leerExif(Uri origen) {
        try (InputStream entrada = resolver.openInputStream(origen)) {
            if (entrada == null) return new Exif(0, null);
            ExifInterface exif = new ExifInterface(entrada);
            int orientacion = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            float[] latLon = new float[2];
            boolean conPosicion = exif.getLatLong(latLon);
            return new Exif(CalculosImagen.gradosExif(orientacion),
                    conPosicion ? new double[]{latLon[0], latLon[1]} : null);
        } catch (IOException | RuntimeException e) {
            // Un EXIF dañado no impide guardar la foto: se guarda sin girar y sin posición.
            Registro.errorMedio("EXIF no legible en " + origen, e);
            return new Exif(0, null);
        }
    }

    private long tamano(Uri uri) {
        try (Cursor c = resolver.query(uri, new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) return c.getLong(0);
        } catch (RuntimeException e) {
            Registro.errorMedio("Tamaño no disponible de " + uri, e);
        }
        return -1;
    }

    public static boolean sinEspacio(IOException e) {
        String m = e.getMessage();
        return m != null && (m.contains("ENOSPC") || m.toLowerCase(java.util.Locale.ROOT).contains("no space"));
    }

    private static void borrar(File f) {
        if (f.exists() && !f.delete()) Registro.errorMedio("No se pudo borrar " + f);
    }
}
