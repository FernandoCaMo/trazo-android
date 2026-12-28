package io.github.fernandocamo.trazo.ui.comun;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import io.github.fernandocamo.trazo.domain.Orientacion;

/**
 * Animaciones sincronizadas con lo que pasa en la app (RM-16, criterio f; docs/diseno-ud5.md 5.4).
 * RM-17: si el usuario tiene las animaciones desactivadas en el sistema
 * ({@link ValueAnimator#areAnimatorsEnabled()} es {@code false}), se pone el estado final sin animar.
 */
public final class Animaciones {

    /** El latido: escala 1 → 1,12 en 600 ms, ida y vuelta sin fin. */
    static final float ESCALA_LATIDO = 1.12f;
    static final long DURACION_LATIDO_MS = 600;
    static final long DURACION_AVISO_MS = 250;
    static final long DURACION_GIRO_MS = 180;

    private Animaciones() { }

    public static boolean activadas() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    /** Empieza a latir (al iniciar la grabación). Devuelve el animador para pararlo, o {@code null} si no anima. */
    @Nullable
    public static ObjectAnimator latir(View v) {
        if (!activadas()) return null;
        ObjectAnimator latido = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, ESCALA_LATIDO),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, ESCALA_LATIDO));
        latido.setDuration(DURACION_LATIDO_MS);
        latido.setRepeatCount(ValueAnimator.INFINITE);
        latido.setRepeatMode(ValueAnimator.REVERSE);
        latido.start();
        return latido;
    }

    /** Para el latido (al pausar o finalizar) y deja la vista en su tamaño. */
    public static void pararLatido(@Nullable ObjectAnimator latido, View v) {
        if (latido != null) latido.cancel();
        v.setScaleX(1f);
        v.setScaleY(1f);
    }

    /** El aviso entra deslizando desde arriba (al salirse de la ruta). */
    public static void entrarDesdeArriba(View aviso) {
        if (aviso.getVisibility() == View.VISIBLE && aviso.getTranslationY() == 0) return;
        aviso.animate().cancel();
        aviso.setVisibility(View.VISIBLE);
        if (!activadas()) {
            aviso.setTranslationY(0);
            aviso.setAlpha(1f);
            return;
        }
        aviso.post(() -> {
            aviso.setTranslationY(-aviso.getHeight());
            aviso.setAlpha(0f);
            aviso.animate().translationY(0).alpha(1f).setDuration(DURACION_AVISO_MS)
                    .setInterpolator(new DecelerateInterpolator()).withEndAction(null).start();
        });
    }

    /** Y sale hacia arriba (al volver a la ruta). */
    public static void salirHaciaArriba(View aviso) {
        if (aviso.getVisibility() != View.VISIBLE) return;
        aviso.animate().cancel();
        if (!activadas()) {
            aviso.setVisibility(View.GONE);
            return;
        }
        aviso.animate().translationY(-aviso.getHeight()).alpha(0f).setDuration(DURACION_AVISO_MS)
                .withEndAction(() -> {
                    aviso.setVisibility(View.GONE);
                    aviso.setTranslationY(0);
                    aviso.setAlpha(1f);
                }).start();
    }

    /**
     * Gira una vista hasta {@code grados} por el camino más corto con un {@link ValueAnimator}
     * (la flecha de la brújula con cada lectura del sensor). Si llega otra lectura a mitad, el
     * giro sigue desde donde iba.
     */
    public static final class Giro {
        private final View vista;
        @Nullable private ValueAnimator animador;

        public Giro(View vista) {
            this.vista = vista;
        }

        public void girarA(float grados) {
            float actual = vista.getRotation();
            float destino = actual + (float) Orientacion.giroMasCorto(actual, grados);
            if (animador != null) animador.cancel();
            if (!activadas()) {
                vista.setRotation(destino);
                return;
            }
            animador = ValueAnimator.ofFloat(actual, destino);
            animador.setDuration(DURACION_GIRO_MS);
            animador.setInterpolator(new DecelerateInterpolator());
            animador.addUpdateListener(a -> vista.setRotation((float) a.getAnimatedValue()));
            animador.start();
        }

        public void cancelar() {
            if (animador != null) animador.cancel();
            animador = null;
        }
    }

    /** Arranca o para un AnimatedVectorDrawable (el micrófono «grabando»); sin animaciones se queda quieto. */
    public static void vector(@Nullable Drawable d, boolean animar) {
        if (!(d instanceof Animatable)) return;
        Animatable a = (Animatable) d;
        if (animar && activadas()) a.start();
        else a.stop();
    }
}
