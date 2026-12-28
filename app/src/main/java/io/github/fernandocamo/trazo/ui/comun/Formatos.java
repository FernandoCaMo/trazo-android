package io.github.fernandocamo.trazo.ui.comun;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.AttrRes;

import com.google.android.material.color.MaterialColors;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.domain.CalculosRuta;
import io.github.fernandocamo.trazo.domain.Dificultad;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/** Convierte datos del dominio en textos de la interfaz, siempre a partir de strings.xml. */
public final class Formatos {

    private Formatos() { }

    public static String distanciaKm(Context c, double km) {
        return c.getString(R.string.formato_km, km);
    }

    /** Distancia de la grabación con dos decimales: se ve avanzar cada 10 m. */
    public static String distanciaGrabacion(Context c, double metros) {
        return c.getString(R.string.formato_km_grabacion, metros / 1000.0);
    }

    /** Distancia a un punto: en metros hasta 1 km y en km a partir de ahí. */
    public static String distanciaCorta(Context c, double metros) {
        return metros < 1000 ? metros(c, (int) (Math.round(metros / 10.0) * 10)) : distanciaKm(c, metros / 1000.0);
    }

    public static String metros(Context c, int metros) {
        return c.getString(R.string.formato_metros, metros);
    }

    public static String desnivelPositivo(Context c, double metros) {
        return c.getString(R.string.formato_desnivel_positivo, (int) Math.round(metros));
    }

    public static String duracionMin(Context c, int minutos) {
        if (minutos < 60) return c.getString(R.string.formato_minutos, minutos);
        return c.getString(R.string.formato_horas_minutos, minutos / 60, minutos % 60);
    }

    public static String duracionMs(Context c, long ms) {
        return duracionMin(c, (int) Math.round(ms / 60_000.0));
    }

    /** Marca de agua del recuerdo (RM-05): «7,5 km · +350 m · 14/12/2026». */
    public static String resumenRecuerdo(Context c, Ruta r) {
        return c.getString(R.string.recuerdo_resumen, distanciaKm(c, r.getDistanciaM() / 1000.0),
                desnivelPositivo(c, r.getDesnivelPosM()), fecha(r.getFechaInicio()));
    }

    /** Tiempo de una nota de voz o un vídeo, m:ss (RM-09). */
    public static String minutosSegundos(long ms) {
        long s = Math.max(0, ms) / 1000;
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    /** Cronómetro h:mm:ss. Las cifras no dependen del idioma. */
    public static String cronometro(long ms) {
        long s = ms / 1000;
        return String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    public static String ritmo(Context c, double distanciaM, long duracionMs) {
        long segundosKm = CalculosRuta.ritmoSegundosPorKm(distanciaM, duracionMs);
        if (segundosKm < 0) return c.getString(R.string.ritmo_sin_dato);
        return c.getString(R.string.formato_ritmo, (int) (segundosKm / 60), (int) (segundosKm % 60));
    }

    public static String pasos(Context c, int pasos) {
        return c.getString(R.string.formato_pasos, pasos);
    }

    public static String ubicacion(Context c, RutaCatalogo r) {
        return c.getString(R.string.formato_ubicacion, r.getMunicipio(), r.getProvincia());
    }

    public static String tipo(Context c, boolean circular) {
        return c.getString(circular ? R.string.tipo_circular : R.string.tipo_lineal);
    }

    public static String fecha(long ms) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(ms));
    }

    public static String dificultad(Context c, Dificultad d) {
        switch (d) {
            case FACIL: return c.getString(R.string.dificultad_facil);
            case MODERADA: return c.getString(R.string.dificultad_moderada);
            default: return c.getString(R.string.dificultad_dificil);
        }
    }

    public static String origen(Context c, Origen o) {
        switch (o) {
            case GRABADA: return c.getString(R.string.origen_grabada);
            case IMPORTADA: return c.getString(R.string.origen_importada);
            case RECIBIDA: return c.getString(R.string.origen_recibida);
            default: return c.getString(R.string.origen_catalogo);
        }
    }

    /** Etiqueta de dificultad con colores del tema (contraste correcto en claro y oscuro). */
    public static void pintarEtiquetaDificultad(TextView etiqueta, Dificultad d) {
        @AttrRes int fondo;
        @AttrRes int texto;
        switch (d) {
            case FACIL:
                fondo = com.google.android.material.R.attr.colorPrimaryContainer;
                texto = com.google.android.material.R.attr.colorOnPrimaryContainer;
                break;
            case MODERADA:
                fondo = com.google.android.material.R.attr.colorTertiaryContainer;
                texto = com.google.android.material.R.attr.colorOnTertiaryContainer;
                break;
            default:
                fondo = com.google.android.material.R.attr.colorErrorContainer;
                texto = com.google.android.material.R.attr.colorOnErrorContainer;
        }
        pintarEtiqueta(etiqueta, fondo, texto);
        etiqueta.setText(dificultad(etiqueta.getContext(), d));
    }

    public static void pintarEtiqueta(TextView etiqueta, @AttrRes int fondo, @AttrRes int texto) {
        etiqueta.setBackgroundTintList(ColorStateList.valueOf(MaterialColors.getColor(etiqueta, fondo)));
        etiqueta.setTextColor(MaterialColors.getColor(etiqueta, texto));
    }
}
