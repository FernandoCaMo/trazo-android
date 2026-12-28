package io.github.fernandocamo.trazo.multimedia;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.RawRes;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.Registro;

/**
 * Avisos cortos con {@link SoundPool} (RM-11, criterio g): al iniciar y al finalizar la grabación
 * y al salirse de la ruta. Se cargan una vez en el servicio de grabación y se liberan en su
 * {@code onDestroy}. La carga es asíncrona: si se pide un sonido antes de que esté listo, suena
 * en cuanto termine de cargar.
 */
public final class Sonidos {

    public enum Aviso {
        INICIO(R.raw.aviso_inicio),
        FIN(R.raw.aviso_fin),
        DESVIO(R.raw.aviso_desvio);

        @RawRes final int recurso;

        Aviso(@RawRes int recurso) {
            this.recurso = recurso;
        }
    }

    /** Lo que dura el sonido más largo: se espera antes de liberar para no cortarlo. */
    static final long ESPERA_AL_LIBERAR_MS = 800;

    private final SoundPool sonidos;
    private final Map<Aviso, Integer> ids = new EnumMap<>(Aviso.class);
    private final Set<Integer> cargados = new HashSet<>();
    private final Set<Aviso> pendientes = EnumSet.noneOf(Aviso.class);
    private boolean liberado;

    public Sonidos(Context context) {
        sonidos = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        sonidos.setOnLoadCompleteListener((pool, id, estado) -> {
            if (estado != 0) {
                Registro.errorMedio("SoundPool no pudo cargar el sonido " + id);
                return;
            }
            cargados.add(id);
            for (Aviso a : EnumSet.copyOf(pendientes)) {
                Integer suyo = ids.get(a);
                if (suyo != null && suyo == id) {
                    pendientes.remove(a);
                    tocar(a);
                }
            }
        });
        for (Aviso a : Aviso.values()) ids.put(a, sonidos.load(context, a.recurso, 1));
        Registro.medio("SoundPool: cargando " + ids.size() + " sonidos");
    }

    public void tocar(Aviso aviso) {
        if (liberado) return;
        Integer id = ids.get(aviso);
        if (id == null) return;
        if (!cargados.contains(id)) {
            pendientes.add(aviso);
            return;
        }
        sonidos.play(id, 1f, 1f, 1, 0, 1f);
        Registro.medio("SoundPool: " + aviso);
    }

    /** RM-18: libera el SoundPool cuando ha acabado de sonar el último aviso. */
    public void liberar() {
        if (liberado) return;
        liberado = true;
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            sonidos.release();
            Registro.medio("SoundPool liberado");
        }, ESPERA_AL_LIBERAR_MS);
    }
}
