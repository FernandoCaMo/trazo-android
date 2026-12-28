package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.net.Uri;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.Arrays;

/** A-13 (RM-19): los archivos se borran por su URI, y solo los de la carpeta de Trazo. */
@RunWith(AndroidJUnit4.class)
public class AlmacenMultimediaTest {

    private final Context contexto = ApplicationProvider.getApplicationContext();
    private final AlmacenMultimedia almacen = AlmacenMultimedia.getInstancia(contexto);

    @Test
    public void borraLosArchivosDeUnasUris() throws Exception {
        File a = almacen.nuevo("foto", ".webp");
        File b = almacen.nuevo("nota", ".m4a");
        assertTrue(a.createNewFile());
        assertTrue(b.createNewFile());
        almacen.borrar(Arrays.asList(AlmacenMultimedia.uriDe(a), AlmacenMultimedia.uriDe(b)));
        assertFalse(a.exists());
        assertFalse(b.exists());
    }

    @Test
    public void unaUriDeFueraDeLaCarpetaNoSeToca() throws Exception {
        File fuera = new File(contexto.getFilesDir(), "no-es-multimedia.txt");
        assertTrue(fuera.exists() || fuera.createNewFile());
        String uri = AlmacenMultimedia.uriDe(fuera);
        assertNull(almacen.archivo(uri));
        assertNull(almacen.archivo(Uri.fromFile(new File(contexto.getFilesDir(), "multimedia/../no-es-multimedia.txt")).toString()));
        almacen.borrar(Arrays.asList(uri));
        assertTrue(fuera.exists());
        fuera.delete();
    }

    @Test
    public void lasCapturasTemporalesSonUrisDeFileProvider() throws Exception {
        Uri captura = almacen.nuevaCaptura(".jpg");
        assertEquals("content", captura.getScheme());
        assertEquals(contexto.getPackageName() + ".archivos", captura.getAuthority());
        assertTrue(almacen.esCaptura(captura));
        assertEquals("image/jpeg", contexto.getContentResolver().getType(captura));
    }

    @Test
    public void borrarTodoVaciaLaCarpeta() throws Exception {
        File a = almacen.nuevo("video", ".mp4");
        assertTrue(a.createNewFile());
        almacen.borrarTodo();
        assertFalse(a.exists());
    }
}
