package io.github.fernandocamo.trazo.multimedia;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.text.TextPaint;
import android.text.TextUtils;

import androidx.annotation.WorkerThread;

import java.io.IOException;
import java.io.InputStream;

/**
 * Recuerdo de una ruta (RM-05, RM-06, criterio d): imagen cuadrada con la foto recortada y
 * escalada, el filtro elegido y una marca de agua con el nombre, los km, el desnivel y la fecha.
 * Todo con {@link Canvas}, {@link Paint} y {@link ColorMatrix} (docs/diseno-ud5.md, apartado 5.2).
 */
public final class Recuerdo {

    /** Lado de la imagen final que se comparte o se guarda. */
    public static final int LADO = 1080;
    /** Lado de la vista previa: cambiar de filtro es inmediato porque se pinta sobre una copia pequeña. */
    public static final int LADO_VISTA_PREVIA = 540;
    /** Proporciones de la marca de agua respecto al lado (220, 140, 70 y 48 px en 1.080). */
    static final float BANDA = 220f / LADO;
    static final float LINEA_TITULO = 140f / LADO;
    static final float LINEA_RESUMEN = 70f / LADO;
    static final float MARGEN = 48f / LADO;
    static final float LETRA = 0.05f;

    private Recuerdo() { }

    /**
     * Carga la foto reducida lo justo para que su lado menor no baje de {@code ladoMinimo}: al
     * recortar el cuadrado central no hay que agrandarla.
     */
    @WorkerThread
    public static Bitmap cargar(ContentResolver resolver, Uri foto, int ladoMinimo) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(foto)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("No es una imagen: " + foto);
        o.inSampleSize = CalculosImagen.muestreoParaLadoMenor(o.outWidth, o.outHeight, ladoMinimo);
        o.inJustDecodeBounds = false;
        Bitmap b;
        try (InputStream in = resolver.openInputStream(foto)) {
            b = BitmapFactory.decodeStream(in, null, o);
        }
        if (b == null) throw new IOException("No se pudo decodificar " + foto);
        return b;
    }

    /**
     * Pinta el recuerdo: 1. recorte del cuadrado central, 2. escalado a {@code lado} con filtrado,
     * 3. filtro de color, 4. banda semitransparente con el texto en blanco y sombra. No modifica
     * {@code foto}; el Bitmap devuelto es nuevo y quien lo recibe lo libera.
     */
    public static Bitmap dibujar(Bitmap foto, Filtro filtro, String titulo, String resumen, int lado) {
        int[] r = CalculosImagen.recorteCuadrado(foto.getWidth(), foto.getHeight());
        Bitmap lienzo = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(lienzo);

        // Recorte y escalado en un solo drawBitmap: rectángulo de origen → lienzo entero.
        Paint conFiltro = new Paint(Paint.FILTER_BITMAP_FLAG);
        conFiltro.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(filtro.matriz())));
        c.drawBitmap(foto, new Rect(r[0], r[1], r[0] + r[2], r[1] + r[2]), new Rect(0, 0, lado, lado), conFiltro);

        Paint banda = new Paint();
        banda.setColor(Color.argb(140, 0, 0, 0));
        c.drawRect(0, lado - lado * BANDA, lado, lado, banda);

        TextPaint texto = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        texto.setColor(Color.WHITE);
        texto.setTextSize(lado * LETRA);
        texto.setShadowLayer(lado / 270f, 0, lado / 540f, Color.BLACK);
        float margen = lado * MARGEN;
        float ancho = lado - 2 * margen;
        texto.setFakeBoldText(true);
        c.drawText(TextUtils.ellipsize(titulo, texto, ancho, TextUtils.TruncateAt.END).toString(),
                margen, lado - lado * LINEA_TITULO, texto);
        texto.setFakeBoldText(false);
        c.drawText(TextUtils.ellipsize(resumen, texto, ancho, TextUtils.TruncateAt.END).toString(),
                margen, lado - lado * LINEA_RESUMEN, texto);
        return lienzo;
    }
}
