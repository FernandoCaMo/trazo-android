package io.github.fernandocamo.trazo.data.remote;

import androidx.annotation.Nullable;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import io.github.fernandocamo.trazo.data.remote.dto.CatalogoDto;
import io.github.fernandocamo.trazo.data.remote.dto.ElevacionDto;
import io.github.fernandocamo.trazo.data.remote.dto.PrevisionDto;
import io.github.fernandocamo.trazo.data.remote.dto.RutaCatalogoDto;
import io.github.fernandocamo.trazo.domain.Dificultad;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.domain.PrevisionHora;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/**
 * Convierte las respuestas de red en objetos del dominio. Lo que llega de Internet no es de
 * fiar: se descartan las rutas incompletas o con valores imposibles. Java puro (tests JUnit).
 */
public final class Mapeador {

    /** Horas de previsión que se muestran a partir de la hora actual. */
    public static final int HORAS_PREVISION = 8;
    /** El id va en la URI trazo://ruta/{id} de las etiquetas NFC: solo minúsculas, cifras y guiones. */
    private static final Pattern ID_VALIDO = Pattern.compile("[a-z0-9-]{1,64}");
    private static final int LONGITUD_MAXIMA_URL = 512;

    private Mapeador() { }

    /** Rutas válidas del catálogo; las que no lo son se omiten. Lista vacía si no hay nada usable. */
    public static List<RutaCatalogo> aRutas(@Nullable CatalogoDto dto) {
        if (dto == null || dto.rutas == null) return Collections.emptyList();
        List<RutaCatalogo> rutas = new ArrayList<>();
        for (RutaCatalogoDto r : dto.rutas) {
            RutaCatalogo ruta = aRuta(r);
            if (ruta != null) rutas.add(ruta);
        }
        return rutas;
    }

    @Nullable
    static RutaCatalogo aRuta(@Nullable RutaCatalogoDto r) {
        if (r == null || r.id == null || !ID_VALIDO.matcher(r.id).matches()) return null;
        if (vacio(r.nombre) || vacio(r.provincia) || r.dificultad == null) return null;
        if (r.latInicio == null || r.lonInicio == null) return null;
        if (Math.abs(r.latInicio) > 90 || Math.abs(r.lonInicio) > 180) return null;
        Dificultad dificultad;
        try {
            dificultad = Dificultad.valueOf(r.dificultad.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
        double distancia = r.distanciaKm == null ? 0 : r.distanciaKm;
        int desnivel = r.desnivelM == null ? 0 : r.desnivelM;
        int duracion = r.duracionMin == null ? 0 : r.duracionMin;
        if (distancia < 0 || desnivel < 0 || duracion < 0 || Double.isNaN(distancia)) return null;
        return new RutaCatalogo(r.id, r.nombre.trim(), r.provincia.trim(),
                vacio(r.municipio) ? null : r.municipio.trim(), dificultad, distancia, desnivel, duracion,
                Boolean.TRUE.equals(r.circular), r.latInicio, r.lonInicio,
                r.descripcion == null ? "" : r.descripcion.trim(), false, urlGpx(r.gpxUrl),
                urlGpx(r.videoUrl), vacio(r.videoLicencia) || urlGpx(r.videoUrl) == null ? null : r.videoLicencia.trim());
    }

    /**
     * Solo se aceptan URL HTTPS (regla 8); si no lo es, la ruta se queda sin trazado (o sin vídeo),
     * pero vale. Se usa para el GPX y para el vídeo.
     */
    @Nullable
    static String urlGpx(@Nullable String url) {
        if (url == null) return null;
        String limpia = url.trim();
        if (limpia.length() > LONGITUD_MAXIMA_URL || !limpia.startsWith("https://") || limpia.contains(" ")) return null;
        return limpia;
    }

    /**
     * Previsión de las próximas {@link #HORAS_PREVISION} horas desde {@code ahora} (hora local de
     * Madrid, la misma zona que se pide a Open-Meteo), con el amanecer y el atardecer de hoy.
     *
     * @return {@code null} si la respuesta no trae ninguna hora utilizable
     */
    @Nullable
    public static Prevision aPrevision(@Nullable PrevisionDto dto, LocalDateTime ahora, long descargado) {
        if (dto == null || dto.hourly == null || dto.hourly.time == null) return null;
        PrevisionDto.Horas h = dto.hourly;
        LocalDateTime desde = ahora.truncatedTo(ChronoUnit.HOURS);
        List<PrevisionHora> horas = new ArrayList<>();
        for (int i = 0; i < h.time.size() && horas.size() < HORAS_PREVISION; i++) {
            LocalDateTime momento = fecha(h.time.get(i));
            Double temperatura = valor(h.temperatura, i);
            if (momento == null || momento.isBefore(desde) || temperatura == null) continue;
            Integer lluvia = valor(h.probPrecipitacion, i);
            Double viento = valor(h.viento, i);
            horas.add(new PrevisionHora(String.format(Locale.ROOT, "%02d:00", momento.getHour()), temperatura,
                    lluvia == null ? 0 : lluvia, viento == null ? 0 : viento));
        }
        if (horas.isEmpty()) return null;
        String amanecer = null;
        String atardecer = null;
        if (dto.daily != null && dto.daily.time != null) {
            int hoy = dto.daily.time.indexOf(ahora.toLocalDate().toString());
            if (hoy >= 0) {
                amanecer = hora(valor(dto.daily.sunrise, hoy));
                atardecer = hora(valor(dto.daily.sunset, hoy));
            }
        }
        return new Prevision(horas, amanecer, atardecer, descargado);
    }

    @Nullable
    private static <T> T valor(@Nullable List<T> lista, int i) {
        return lista == null || i >= lista.size() ? null : lista.get(i);
    }

    @Nullable
    private static LocalDateTime fecha(@Nullable String texto) {
        if (texto == null) return null;
        try {
            return LocalDateTime.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** «2026-12-15T08:12» → «08:12». */
    @Nullable
    private static String hora(@Nullable String fechaHora) {
        LocalDateTime f = fecha(fechaHora);
        return f == null ? null : String.format(Locale.ROOT, "%02d:%02d", f.getHour(), f.getMinute());
    }

    private static boolean vacio(@Nullable String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * Coordenadas separadas por comas para la API de elevación, con punto decimal
     * ({@link Locale#ROOT}) y 5 decimales (≈ 1 m).
     */
    public static String listaCoordenadas(List<Punto> puntos, boolean latitudes) {
        StringBuilder sb = new StringBuilder();
        for (Punto p : puntos) {
            if (sb.length() > 0) sb.append(',');
            sb.append(String.format(Locale.ROOT, "%.5f", latitudes ? p.getLat() : p.getLon()));
        }
        return sb.toString();
    }

    /**
     * Altitudes de la respuesta de Open-Meteo, solo si hay exactamente una por coordenada pedida y
     * todas son números válidos; si no, {@code null} (mejor sin altitud que con altitudes cambiadas).
     */
    @Nullable
    public static List<Double> aAltitudes(@Nullable ElevacionDto dto, int esperadas) {
        if (dto == null || dto.elevacion == null || dto.elevacion.size() != esperadas) return null;
        for (Double h : dto.elevacion) {
            if (h == null || h.isNaN() || h.isInfinite() || h < -500 || h > 9000) return null;
        }
        return new ArrayList<>(dto.elevacion);
    }
}
