package io.github.fernandocamo.trazo.ui.comun;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Color;

import androidx.core.graphics.ColorUtils;

import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Polyline;

import io.github.fernandocamo.trazo.domain.ModoNocturno;
import io.github.fernandocamo.trazo.sensores.SensorLuz;

/**
 * Mapa nocturno (RF-21): con poca luz se oscurecen las teselas para no deslumbrar (el trazado y
 * los marcadores no cambian). Se invierte el brillo y se gira el tono 180°: lo claro pasa a oscuro
 * pero el agua sigue azulada y el bosque verdoso (con la inversión simple saldrían naranja y
 * morado). Además se apagan los colores y se aclaran las líneas de ruta, para que destaquen. Usa el sensor de luz, que se registra en
 * {@link #reanudar()} (onResume) y se libera en {@link #pausar()} (onPause). Sin sensor de luz,
 * el mapa sigue al tema de la app: oscuro con el tema oscuro.
 */
public final class MapaNocturno implements SensorLuz.Oyente {

    /** Inversión de brillo conservando el tono, colores apagados y un 10 % más oscuro. */
    private static final ColorMatrixColorFilter FILTRO_NOCHE = filtroNoche();

    /** Cuánto se aclaran las líneas de ruta de noche (mezcla con blanco). */
    private static final float ACLARADO_LINEAS = 0.45f;

    private final MapView mapa;
    private final Polyline[] lineas;
    private final int[] coloresDia;
    private final SensorLuz sensor;
    private final ModoNocturno modo;
    private final boolean temaOscuro;
    private Boolean aplicado;

    /** @param lineas líneas de ruta del mapa, que de noche se aclaran (ya con su color de día) */
    public MapaNocturno(Context contexto, MapView mapa, Polyline... lineas) {
        this.mapa = mapa;
        this.lineas = lineas;
        coloresDia = new int[lineas.length];
        for (int i = 0; i < lineas.length; i++) coloresDia[i] = lineas[i].getOutlinePaint().getColor();
        temaOscuro = (contexto.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        modo = new ModoNocturno(temaOscuro);
        sensor = new SensorLuz(contexto, this);
    }

    public void reanudar() {
        aplicar(sensor.registrar() ? modo.isNocturno() : temaOscuro);
    }

    public void pausar() {
        sensor.liberar();
    }

    @Override
    public void alCambiarLuz(float lux) {
        aplicar(modo.actualizar(lux));
    }

    private void aplicar(boolean nocturno) {
        if (aplicado != null && aplicado == nocturno) return;
        aplicado = nocturno;
        mapa.getOverlayManager().getTilesOverlay().setColorFilter(nocturno ? FILTRO_NOCHE : null);
        for (int i = 0; i < lineas.length; i++) {
            int dia = coloresDia[i];
            int color = nocturno ? ColorUtils.blendARGB(dia, Color.WHITE, ACLARADO_LINEAS) : dia;
            lineas[i].getOutlinePaint().setColor(Color.argb(Color.alpha(dia), Color.red(color), Color.green(color), Color.blue(color)));
        }
        mapa.invalidate();
    }

    private static ColorMatrixColorFilter filtroNoche() {
        ColorMatrix m = new ColorMatrix(new float[] {
                -1, 0, 0, 0, 255,
                0, -1, 0, 0, 255,
                0, 0, -1, 0, 255,
                0, 0, 0, 1, 0});
        // Giro de tono de 180° (matriz estándar de hue-rotate con cos = −1, sen = 0).
        m.postConcat(new ColorMatrix(new float[] {
                -0.574f, 1.430f, 0.144f, 0, 0,
                0.426f, 0.430f, 0.144f, 0, 0,
                0.426f, 1.430f, -0.856f, 0, 0,
                0, 0, 0, 1, 0}));
        ColorMatrix apagar = new ColorMatrix();
        apagar.setSaturation(0.35f);
        m.postConcat(apagar);
        ColorMatrix oscurecer = new ColorMatrix();
        oscurecer.setScale(0.9f, 0.9f, 0.9f, 1);
        m.postConcat(oscurecer);
        return new ColorMatrixColorFilter(m);
    }
}
