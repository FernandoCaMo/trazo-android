package io.github.fernandocamo.trazo.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.List;

import io.github.fernandocamo.trazo.data.remote.dto.CatalogoDto;
import io.github.fernandocamo.trazo.data.remote.dto.ElevacionDto;
import io.github.fernandocamo.trazo.data.remote.dto.PrevisionDto;
import io.github.fernandocamo.trazo.domain.Dificultad;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/** JSON con la misma forma que rutas.json de trazo-data y que la respuesta real de Open-Meteo. */
public class MapeadorTest {

    private final Gson gson = new Gson();

    private static final String RUTA_BUENA = "{\"id\":\"cahorros-monachil\",\"nombre\":\"Los Cahorros de Monachil\","
            + "\"provincia\":\"Granada\",\"municipio\":\"Monachil\",\"dificultad\":\"MODERADA\",\"distancia_km\":7.5,"
            + "\"desnivel_m\":350,\"duracion_min\":180,\"circular\":true,\"lat_inicio\":37.1336,\"lon_inicio\":-3.5372,"
            + "\"gpx_url\":null,\"descripcion\":\"Desfiladero.\"}";

    private List<RutaCatalogo> rutas(String... json) {
        String doc = "{\"version\":1,\"actualizado\":\"2026-12-15\",\"rutas\":[" + String.join(",", json) + "]}";
        return Mapeador.aRutas(gson.fromJson(doc, CatalogoDto.class));
    }

    @Test
    public void conviertePorCompletoUnaRutaValida() {
        List<RutaCatalogo> rutas = rutas(RUTA_BUENA);
        assertEquals(1, rutas.size());
        RutaCatalogo r = rutas.get(0);
        assertEquals("cahorros-monachil", r.getIdRemoto());
        assertEquals("Los Cahorros de Monachil", r.getNombre());
        assertEquals("Monachil", r.getMunicipio());
        assertEquals(Dificultad.MODERADA, r.getDificultad());
        assertEquals(7.5, r.getDistanciaKm(), 1e-9);
        assertEquals(350, r.getDesnivelM());
        assertEquals(180, r.getDuracionMin());
        assertTrue(r.isCircular());
        assertEquals(37.1336, r.getLatInicio(), 1e-9);
        assertFalse(r.isFavorita());
    }

    @Test
    public void descartaLasRutasIncompletasOImposiblesYConservaLasDemas() {
        List<RutaCatalogo> rutas = rutas(
                RUTA_BUENA,
                RUTA_BUENA.replace("\"id\":\"cahorros-monachil\",", ""),                    // sin id
                RUTA_BUENA.replace("cahorros-monachil", "Id Con Espacios"),               // id no válido para la URI
                RUTA_BUENA.replace("\"MODERADA\"", "\"EXTREMA\""),                         // dificultad desconocida
                RUTA_BUENA.replace("\"lat_inicio\":37.1336", "\"lat_inicio\":137.1"),      // latitud imposible
                RUTA_BUENA.replace("\"distancia_km\":7.5", "\"distancia_km\":-1"),         // distancia negativa
                RUTA_BUENA.replace("\"nombre\":\"Los Cahorros de Monachil\"", "\"nombre\":\"  \""),
                "null");
        assertEquals(1, rutas.size());
    }

    @Test
    public void losCamposOpcionalesQueFaltanTomanValoresSeguros() {
        String minima = "{\"id\":\"minima\",\"nombre\":\"Mínima\",\"provincia\":\"Jaén\",\"dificultad\":\"facil\","
                + "\"lat_inicio\":38,\"lon_inicio\":-3}";
        RutaCatalogo r = rutas(minima).get(0);
        assertEquals(Dificultad.FACIL, r.getDificultad()); // admite minúsculas
        assertNull(r.getMunicipio());
        assertEquals(0, r.getDistanciaKm(), 0);
        assertFalse(r.isCircular());
        assertEquals("", r.getDescripcion());
    }

    @Test
    public void unDocumentoSinRutasDaUnaListaVacia() {
        assertTrue(Mapeador.aRutas(null).isEmpty());
        assertTrue(Mapeador.aRutas(gson.fromJson("{\"version\":1}", CatalogoDto.class)).isEmpty());
    }

    /** Respuesta con la forma real de Open-Meteo (2 días, hora local de Madrid). */
    private static final String PREVISION = "{\"timezone\":\"Europe/Madrid\","
            + "\"hourly\":{\"time\":[\"2026-12-15T22:00\",\"2026-12-15T23:00\",\"2026-12-16T00:00\",\"2026-12-16T01:00\","
            + "\"2026-12-16T02:00\",\"2026-12-16T03:00\",\"2026-12-16T04:00\",\"2026-12-16T05:00\",\"2026-12-16T06:00\","
            + "\"2026-12-16T07:00\"],"
            + "\"temperature_2m\":[6.4,5.9,null,5.1,4.8,4.4,4.0,3.9,3.7,3.6],"
            + "\"precipitation_probability\":[0,5,10,null,20,30,40,50,60,70],"
            + "\"wind_speed_10m\":[7.6,7.4,7.0,6.8,6.5,6.0,5.5,5.0,4.8,4.5]},"
            + "\"daily\":{\"time\":[\"2026-12-15\",\"2026-12-16\"],"
            + "\"sunrise\":[\"2026-12-15T08:20\",\"2026-12-16T08:21\"],"
            + "\"sunset\":[\"2026-12-15T17:58\",\"2026-12-16T17:58\"]}}";

    private Prevision prevision(LocalDateTime ahora) {
        return Mapeador.aPrevision(gson.fromJson(PREVISION, PrevisionDto.class), ahora, 1234L);
    }

    @Test
    public void empiezaEnLaHoraActualYCruzaLaMedianoche() {
        Prevision p = prevision(LocalDateTime.of(2026, 12, 15, 23, 40));
        assertEquals("23:00", p.getHoras().get(0).getHora());
        assertEquals(5.9, p.getHoras().get(0).getTemperaturaC(), 1e-9);
        // Las 00:00 no tienen temperatura: se saltan.
        assertEquals("01:00", p.getHoras().get(1).getHora());
        assertEquals(0, p.getHoras().get(1).getProbPrecipitacion()); // probabilidad nula → 0
        assertEquals(1234L, p.getDescargado());
        assertEquals("08:20", p.getAmanecer());
        assertEquals("17:58", p.getAtardecer());
    }

    @Test
    public void muestraComoMuchoOchoHoras() {
        Prevision p = prevision(LocalDateTime.of(2026, 12, 15, 22, 0));
        assertEquals(Mapeador.HORAS_PREVISION, p.getHoras().size());
        assertEquals("22:00", p.getHoras().get(0).getHora());
    }

    @Test
    public void elAmanecerEsElDelDiaDeHoy() {
        Prevision p = prevision(LocalDateTime.of(2026, 12, 16, 2, 10));
        assertEquals("08:21", p.getAmanecer());
        assertEquals("02:00", p.getHoras().get(0).getHora());
    }

    @Test
    public void sinHorasFuturasNoHayPrevision() {
        assertNull(prevision(LocalDateTime.of(2026, 12, 17, 9, 0)));
        assertNull(Mapeador.aPrevision(gson.fromJson("{}", PrevisionDto.class), LocalDateTime.now(), 0));
        assertNull(Mapeador.aPrevision(null, LocalDateTime.now(), 0));
    }

    @Test
    public void elGpxSoloSeAceptaPorHttps() {
        String conGpx = RUTA_BUENA.replace("\"gpx_url\":null",
                "\"gpx_url\":\"https://fernandocamo.github.io/trazo-data/gpx/cahorros-monachil.gpx\"");
        assertEquals("https://fernandocamo.github.io/trazo-data/gpx/cahorros-monachil.gpx",
                rutas(conGpx).get(0).getGpxUrl());
        assertNull(rutas(RUTA_BUENA).get(0).getGpxUrl());
        // Por HTTP la ruta vale, pero sin trazado (regla 8: solo HTTPS).
        String conHttp = RUTA_BUENA.replace("\"gpx_url\":null", "\"gpx_url\":\"http://ejemplo.org/r.gpx\"");
        assertEquals(1, rutas(conHttp).size());
        assertNull(rutas(conHttp).get(0).getGpxUrl());
    }

    @Test
    public void lasCoordenadasParaLaElevacionLlevanPuntoDecimal() {
        java.util.Locale anterior = java.util.Locale.getDefault();
        java.util.Locale.setDefault(new java.util.Locale("es", "ES"));
        try {
            List<io.github.fernandocamo.trazo.domain.Punto> puntos = java.util.Arrays.asList(
                    new io.github.fernandocamo.trazo.domain.Punto(37.123456, -3.5, null, null, 0),
                    new io.github.fernandocamo.trazo.domain.Punto(37.2, -3.654321, null, null, 0));
            assertEquals("37.12346,37.20000", Mapeador.listaCoordenadas(puntos, true));
            assertEquals("-3.50000,-3.65432", Mapeador.listaCoordenadas(puntos, false));
        } finally {
            java.util.Locale.setDefault(anterior);
        }
    }

    @Test
    public void lasAltitudesSoloValenSiHayUnaPorCoordenadaYSonRazonables() {
        ElevacionDto dto = gson.fromJson("{\"elevation\":[1050.0,1062.5]}", ElevacionDto.class);
        assertEquals(java.util.Arrays.asList(1050.0, 1062.5), Mapeador.aAltitudes(dto, 2));
        assertNull(Mapeador.aAltitudes(dto, 3)); // faltan
        assertNull(Mapeador.aAltitudes(gson.fromJson("{\"elevation\":[1050.0,null]}", ElevacionDto.class), 2));
        assertNull(Mapeador.aAltitudes(gson.fromJson("{\"elevation\":[99999.0]}", ElevacionDto.class), 1));
        assertNull(Mapeador.aAltitudes(gson.fromJson("{\"error\":true}", ElevacionDto.class), 1));
        assertNull(Mapeador.aAltitudes(null, 1));
    }

    /** Fase 8 (RM-13): el vídeo de presentación es opcional y solo se acepta por HTTPS, con su licencia. */
    @Test
    public void elVideoDePresentacionSoloSeAceptaPorHttps() {
        String conVideo = RUTA_BUENA.replace("\"gpx_url\":null", "\"gpx_url\":null,"
                + "\"video_url\":\"https://fernandocamo.github.io/trazo-data/video/cahorros.mp4\","
                + "\"video_licencia\":\" CC BY 4.0 \"");
        RutaCatalogo r = rutas(conVideo).get(0);
        assertEquals("https://fernandocamo.github.io/trazo-data/video/cahorros.mp4", r.getVideoUrl());
        assertEquals("CC BY 4.0", r.getVideoLicencia());

        RutaCatalogo enClaro = rutas(conVideo.replace("https://", "http://")).get(0);
        assertNull(enClaro.getVideoUrl());
        assertNull(enClaro.getVideoLicencia()); // sin vídeo no se muestra una licencia suelta

        RutaCatalogo sinVideo = rutas(RUTA_BUENA).get(0);
        assertNull(sinVideo.getVideoUrl());
    }
}
