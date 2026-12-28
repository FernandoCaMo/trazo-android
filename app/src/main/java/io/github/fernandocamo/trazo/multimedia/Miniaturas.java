package io.github.fernandocamo.trazo.multimedia;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.fernandocamo.trazo.data.repo.Registro;

/**
 * Miniaturas de fotos y vídeos para las listas (RM-04, RM-18). Se decodifican reducidas en un
 * hilo aparte y se guardan en una caché en memoria limitada: así no se decodifica en el hilo
 * principal ni se carga una foto de 1.600 px para un hueco de 96 dp. Glide se descartó para que
 * el procesado quede a la vista (docs/diseno-ud5.md, apartado 2.1).
 */
public final class Miniaturas {

    /** 1/16 de la memoria del proceso como mucho (la recomendación de la documentación de Android). */
    private static final int MEMORIA_CACHE_KB = (int) (Runtime.getRuntime().maxMemory() / 1024 / 16);

    private static volatile Miniaturas instancia;

    private final AlmacenMultimedia almacen;
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> cache = new LruCache<>(MEMORIA_CACHE_KB) {
        @Override
        protected int sizeOf(String clave, Bitmap b) {
            return b.getByteCount() / 1024;
        }
    };

    private Miniaturas(Context app) {
        almacen = AlmacenMultimedia.getInstancia(app);
    }

    public static Miniaturas getInstancia(Context context) {
        if (instancia == null) {
            synchronized (Miniaturas.class) {
                if (instancia == null) instancia = new Miniaturas(context.getApplicationContext());
            }
        }
        return instancia;
    }

    /**
     * Pone en {@code vista} la miniatura de {@code uri} (una foto, o el primer fotograma si
     * {@code video}). Si la vista se recicla para otra URI antes de terminar, no se pisa.
     */
    public void cargar(ImageView vista, String uri, boolean video, int ladoPx) {
        String clave = uri + "#" + ladoPx;
        vista.setTag(clave);
        Bitmap enCache = cache.get(clave);
        if (enCache != null) {
            vista.setImageBitmap(enCache);
            return;
        }
        vista.setImageDrawable(null);
        hilo.execute(() -> {
            Bitmap b = video ? fotograma(uri, ladoPx) : foto(uri, ladoPx);
            if (b == null) return;
            cache.put(clave, b);
            principal.post(() -> {
                if (clave.equals(vista.getTag())) vista.setImageBitmap(b);
            });
        });
    }

    /** Al borrar un contenido o cambiar la portada. */
    public void olvidar(String uri) {
        for (String clave : cache.snapshot().keySet()) if (clave.startsWith(uri + "#")) cache.remove(clave);
    }

    public void vaciar() {
        cache.evictAll();
    }

    @Nullable
    private Bitmap foto(String uri, int lado) {
        File f = almacen.archivo(uri);
        if (f == null || !f.exists()) return null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            o.inSampleSize = CalculosImagen.muestreoParaLadoMenor(o.outWidth, o.outHeight, lado);
            o.inJustDecodeBounds = false;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        } catch (OutOfMemoryError e) {
            Registro.errorMedio("Sin memoria para la miniatura de " + uri, e);
            return null;
        }
    }

    @Nullable
    private Bitmap fotograma(String uri, int lado) {
        File f = almacen.archivo(uri);
        if (f == null || !f.exists()) return null;
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(f.getAbsolutePath());
            Bitmap b = r.getFrameAtTime(0);
            if (b == null) return null;
            int[] t = CalculosImagen.tamanoMaximo(b.getWidth(), b.getHeight(), lado * 2);
            Bitmap pequena = Bitmap.createScaledBitmap(b, t[0], t[1], true);
            if (pequena != b) b.recycle();
            return pequena;
        } catch (RuntimeException | OutOfMemoryError e) {
            Registro.errorMedio("Sin fotograma de " + uri, e);
            return null;
        } finally {
            try {
                r.release();
            } catch (IOException e) {
                Registro.errorMedio("MediaMetadataRetriever.release", e);
            }
        }
    }
}
