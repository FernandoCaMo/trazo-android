package io.github.fernandocamo.trazo.multimedia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.SystemClock;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A-05 y A-06 (criterios b, c, e y g): la nota se graba en AAC dentro de MPEG-4 (.m4a) y el
 * reproductor la prepara, avisa de su duración y del final, y se libera.
 */
@RunWith(AndroidJUnit4.class)
public class NotasDeVozTest {

    private final Context contexto = ApplicationProvider.getApplicationContext();

    @Before
    public void darPermisoDeMicrofono() {
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .grantRuntimePermission(contexto.getPackageName(), Manifest.permission.RECORD_AUDIO);
    }

    @Test
    public void grabaUnaNotaEnM4aYLaReproduceHastaElFinal() throws Exception {
        File archivo = new File(contexto.getCacheDir(), "nota-test.m4a");
        archivo.delete();
        GrabadoraNotas grabadora = new GrabadoraNotas();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                grabadora.iniciar(contexto, archivo, () -> { });
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        });
        SystemClock.sleep(1_500);
        AtomicReference<GrabadoraNotas.NotaGrabada> nota = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> nota.set(grabadora.parar()));
        assertNotNull("La nota debería tener sonido", nota.get());
        assertTrue(nota.get().duracionMs >= 1_400);

        // Contenedor MPEG-4: «ftyp» en los bytes 4 a 8; y la pista es AAC.
        byte[] cabecera = new byte[8];
        try (FileInputStream in = new FileInputStream(archivo)) {
            assertEquals(8, in.read(cabecera));
        }
        assertEquals("ftyp", new String(cabecera, 4, 4, StandardCharsets.US_ASCII));
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        r.setDataSource(archivo.getAbsolutePath());
        assertEquals("audio/mp4", r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE));
        long duracion = Long.parseLong(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
        r.release();
        assertTrue("Duración " + duracion, duracion > 1_000);

        CountDownLatch preparada = new CountDownLatch(1);
        CountDownLatch terminada = new CountDownLatch(1);
        AtomicInteger duracionPreparada = new AtomicInteger();
        AtomicReference<ReproductorNotas> reproductor = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            reproductor.set(new ReproductorNotas(contexto, new ReproductorNotas.Eventos() {
                @Override
                public void alPreparar(long id, int ms) {
                    duracionPreparada.set(ms);
                    preparada.countDown();
                }

                @Override
                public void alAvanzar(long id, int ms) { }

                @Override
                public void alCambiarEstado(long id, boolean sonando) { }

                @Override
                public void alTerminar(long id) {
                    terminada.countDown();
                }

                @Override
                public void alFallar(long id) {
                    throw new AssertionError("No debería fallar");
                }
            }));
            reproductor.get().alternar(1, Uri.fromFile(archivo));
        });
        assertTrue(preparada.await(5, TimeUnit.SECONDS));
        assertTrue(Math.abs(duracionPreparada.get() - duracion) < 200);
        assertTrue("Debería llegar al final", terminada.await(10, TimeUnit.SECONDS));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> reproductor.get().liberar());
        archivo.delete();
    }

    @Test
    public void unaNotaQueNoExisteAvisaDelFalloSinCerrarLaApp() throws Exception {
        CountDownLatch fallo = new CountDownLatch(1);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> new ReproductorNotas(contexto,
                new ReproductorNotas.Eventos() {
                    @Override
                    public void alPreparar(long id, int ms) { }

                    @Override
                    public void alAvanzar(long id, int ms) { }

                    @Override
                    public void alCambiarEstado(long id, boolean sonando) { }

                    @Override
                    public void alTerminar(long id) { }

                    @Override
                    public void alFallar(long id) {
                        fallo.countDown();
                    }
                }).alternar(7, Uri.fromFile(new File(contexto.getCacheDir(), "no-existe.m4a"))));
        assertTrue(fallo.await(5, TimeUnit.SECONDS));
    }
}
