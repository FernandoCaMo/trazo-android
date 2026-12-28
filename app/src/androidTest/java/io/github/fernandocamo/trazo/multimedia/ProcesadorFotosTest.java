package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * A-01 y A-02 (criterios c y e): una foto grande se guarda reducida y convertida, enderezada según
 * su EXIF; un PNG se acepta; un archivo que no es imagen se rechaza con su motivo.
 */
@RunWith(AndroidJUnit4.class)
public class ProcesadorFotosTest {

    private final Context contexto = ApplicationProvider.getApplicationContext();
    private File carpeta;
    private ProcesadorFotos procesador;

    @Before
    public void preparar() {
        carpeta = new File(contexto.getCacheDir(), "test-fotos");
        assertTrue(carpeta.isDirectory() || carpeta.mkdirs());
        procesador = new ProcesadorFotos(contexto.getContentResolver(), AlmacenMultimedia.getInstancia(contexto));
    }

    @After
    public void limpiar() {
        File[] archivos = carpeta.listFiles();
        if (archivos != null) for (File f : archivos) f.delete();
    }

    /** Foto sintética con detalle (degradado y rayas) para que la compresión tenga trabajo. */
    private File foto(String nombre, int ancho, int alto, Bitmap.CompressFormat formato) throws IOException {
        Bitmap b = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        for (int x = 0; x < ancho; x += 8) {
            p.setColor(Color.rgb(x * 255 / ancho, (x * 7) % 256, 255 - x * 255 / ancho));
            c.drawRect(x, 0, x + 8, alto, p);
        }
        File f = new File(carpeta, nombre);
        try (OutputStream out = new FileOutputStream(f)) {
            b.compress(formato, 95, out);
        }
        b.recycle();
        return f;
    }

    @Test
    public void unaFotoDe12MpxSeGuardaConElLadoMayorEn1600YEnElFormatoDeLaVersion() throws Exception {
        File original = foto("grande.jpg", 4032, 3024, Bitmap.CompressFormat.JPEG);
        ProcesadorFotos.FotoGuardada g = procesador.procesar(Uri.fromFile(original));
        try {
            assertEquals(1600, g.ancho);
            assertEquals(1200, g.alto);
            FormatoFoto esperado = FormatoFoto.para(Build.VERSION.SDK_INT);
            assertEquals(esperado.getMime(), g.mime);
            assertTrue(g.archivo.getName().endsWith(esperado.getExtension()));
            assertTrue("Debe ocupar menos que el original", g.bytes < original.length());
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(g.archivo.getAbsolutePath(), o);
            assertEquals(1600, o.outWidth);
            assertEquals(esperado.getMime(), o.outMimeType);
        } finally {
            g.archivo.delete();
        }
    }

    @Test
    public void unaFotoGiradaEnElExifSeEndereza() throws Exception {
        File original = foto("girada.jpg", 2000, 1500, Bitmap.CompressFormat.JPEG);
        ExifInterface exif = new ExifInterface(original.getAbsolutePath());
        exif.setAttribute(ExifInterface.TAG_ORIENTATION, String.valueOf(ExifInterface.ORIENTATION_ROTATE_90));
        exif.saveAttributes();
        ProcesadorFotos.FotoGuardada g = procesador.procesar(Uri.fromFile(original));
        try {
            assertEquals(1200, g.ancho); // ahora es vertical
            assertEquals(1600, g.alto);
        } finally {
            g.archivo.delete();
        }
    }

    @Test
    public void unPngSeAceptaYSeConvierte() throws Exception {
        File original = foto("captura.png", 1000, 800, Bitmap.CompressFormat.PNG);
        ProcesadorFotos.FotoGuardada g = procesador.procesar(Uri.fromFile(original));
        try {
            assertEquals(1000, g.ancho); // más pequeña que 1600: no se agranda
            assertEquals(FormatoFoto.para(Build.VERSION.SDK_INT).getMime(), g.mime);
            assertNotNull(BitmapFactory.decodeFile(g.archivo.getAbsolutePath()));
        } finally {
            g.archivo.delete();
        }
    }

    @Test
    public void unArchivoQueNoEsImagenSeRechazaConSuMotivo() throws Exception {
        File falso = new File(carpeta, "no-soy-una-foto.jpg");
        try (OutputStream out = new FileOutputStream(falso)) {
            out.write("<gpx>esto es texto</gpx>".getBytes(StandardCharsets.UTF_8));
        }
        try {
            procesador.procesar(Uri.fromFile(falso));
            fail("Debería rechazarse");
        } catch (FalloMedio.Excepcion e) {
            assertEquals(FalloMedio.FORMATO_NO_SOPORTADO, e.getMotivo());
        }
    }
}
