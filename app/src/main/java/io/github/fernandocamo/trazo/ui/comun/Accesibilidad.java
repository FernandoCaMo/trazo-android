package io.github.fernandocamo.trazo.ui.comun;

import android.content.Context;
import android.content.res.Resources;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat;

import java.util.ArrayList;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.domain.CalculosRuta;

/**
 * Textos para TalkBack (RNF-06). Las cifras que se ven en pantalla («0:12:05», «--:--», «—») no se entienden
 * leídas en voz alta: aquí se convierten en frases («12 minutos y 5 segundos», «sin datos»).
 */
public final class Accesibilidad {

    /** Escala de letra a partir de la cual los datos pasan a menos columnas (en Ajustes, «Tamaño de fuente» grande). */
    static final float LETRA_GRANDE = 1.3f;

    private Accesibilidad() { }

    /**
     * Con la letra del sistema muy grande, reparte los datos (que están en filas horizontales hermanas) en
     * {@code columnas} columnas, añadiendo filas si hace falta, para que valores y etiquetas no se corten.
     */
    public static void columnasSegunLetra(int columnas, View... datos) {
        if (datos.length == 0 || datos[0].getResources().getConfiguration().fontScale < LETRA_GRANDE) return;
        List<LinearLayout> filas = new ArrayList<>();
        for (View d : datos) {
            LinearLayout fila = (LinearLayout) d.getParent();
            if (!filas.contains(fila)) filas.add(fila);
        }
        ViewGroup padre = (ViewGroup) filas.get(0).getParent();
        for (View d : datos) ((ViewGroup) d.getParent()).removeView(d);
        int posicion = padre.indexOfChild(filas.get(filas.size() - 1));
        while (filas.size() < (datos.length + columnas - 1) / columnas) {
            LinearLayout nueva = new LinearLayout(padre.getContext());
            nueva.setOrientation(LinearLayout.HORIZONTAL);
            nueva.setBaselineAligned(false);
            padre.addView(nueva, ++posicion, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            filas.add(nueva);
        }
        for (int i = 0; i < datos.length; i++) filas.get(i / columnas).addView(datos[i]);
    }

    /** Un dato (valor + etiqueta) se lee como un único elemento: «Distancia: 3,42 km». */
    public static void dato(View contenedor, String etiqueta, String valorHablado) {
        contenedor.setContentDescription(
                contenedor.getContext().getString(R.string.a11y_dato, etiqueta, valorHablado));
    }

    /** TalkBack dice «Toca dos veces para <accion>» en vez del genérico «para activar». */
    public static void accionPulsar(View v, @StringRes int accion) {
        ViewCompat.replaceAccessibilityAction(v, AccessibilityActionCompat.ACTION_CLICK,
                v.getContext().getString(accion), null);
    }

    public static String sinDatos(Context c) {
        return c.getString(R.string.a11y_sin_datos);
    }

    /** «1 hora, 5 minutos y 3 segundos»; omite las horas si es menos de una. */
    public static String cronometro(Context c, long ms) {
        Resources r = c.getResources();
        long s = ms / 1000;
        int h = (int) (s / 3600), min = (int) ((s % 3600) / 60), seg = (int) (s % 60);
        String minutos = r.getQuantityString(R.plurals.a11y_minutos, min, min);
        String segundos = r.getQuantityString(R.plurals.a11y_segundos, seg, seg);
        if (h == 0) return c.getString(R.string.a11y_dos_partes, minutos, segundos);
        return c.getString(R.string.a11y_tres_partes, r.getQuantityString(R.plurals.a11y_horas, h, h), minutos, segundos);
    }

    /**
     * Duración de una nota de voz o un vídeo (fase 8): «4 segundos», «2 minutos», «1 minuto y 5 segundos».
     * A diferencia de {@link #cronometro}, no dice «0 minutos» en los clips cortos.
     */
    public static String duracionClip(Context c, long ms) {
        Resources r = c.getResources();
        long s = Math.max(0, ms) / 1000;
        int min = (int) (s / 60), seg = (int) (s % 60);
        String segundos = r.getQuantityString(R.plurals.a11y_segundos, seg, seg);
        if (min == 0) return segundos;
        String minutos = r.getQuantityString(R.plurals.a11y_minutos, min, min);
        return seg == 0 ? minutos : c.getString(R.string.a11y_dos_partes, minutos, segundos);
    }

    /** «2 horas y 30 minutos» para las duraciones de la ficha («2 h 30 min» en pantalla). */
    public static String duracionMin(Context c, int minutos) {
        Resources r = c.getResources();
        int h = minutos / 60, min = minutos % 60;
        String textoMin = r.getQuantityString(R.plurals.a11y_minutos, min, min);
        if (h == 0) return textoMin;
        String textoH = r.getQuantityString(R.plurals.a11y_horas, h, h);
        return min == 0 ? textoH : c.getString(R.string.a11y_dos_partes, textoH, textoMin);
    }

    /** «12 minutos y 30 segundos por kilómetro», o «sin datos» si aún no se ha andado lo suficiente. */
    public static String ritmo(Context c, double distanciaM, long duracionMs) {
        long segundosKm = CalculosRuta.ritmoSegundosPorKm(distanciaM, duracionMs);
        if (segundosKm < 0) return sinDatos(c);
        Resources r = c.getResources();
        int min = (int) (segundosKm / 60), seg = (int) (segundosKm % 60);
        return c.getString(R.string.a11y_ritmo, c.getString(R.string.a11y_dos_partes,
                r.getQuantityString(R.plurals.a11y_minutos, min, min),
                r.getQuantityString(R.plurals.a11y_segundos, seg, seg)));
    }
}
