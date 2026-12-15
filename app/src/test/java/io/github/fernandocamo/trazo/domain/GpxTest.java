package io.github.fernandocamo.trazo.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class GpxTest {

    private static InputStream xml(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void leeTrackConAltitudYHora() throws Exception {
        Gpx.Leido leido = Gpx.leer(xml("<?xml version=\"1.0\"?>"
                + "<gpx version=\"1.1\" creator=\"x\" xmlns=\"http://www.topografix.com/GPX/1/1\">"
                + "<metadata><name>Vuelta al Torcal</name></metadata><trk><name>otro</name><trkseg>"
                + "<trkpt lat=\"36.9535\" lon=\"-4.5443\"><ele>1200.5</ele><time>2026-12-14T09:00:00Z</time></trkpt>"
                + "<trkpt lat=\"36.9540\" lon=\"-4.5450\"><ele>1210</ele><time>2026-12-14T09:01:00Z</time></trkpt>"
                + "</trkseg></trk></gpx>"));
        assertEquals("Vuelta al Torcal", leido.getNombre());
        assertEquals(2, leido.getPuntos().size());
        Punto p = leido.getPuntos().get(0);
        assertEquals(36.9535, p.getLat(), 1e-9);
        assertEquals(-4.5443, p.getLon(), 1e-9);
        assertEquals(1200.5, p.getAltitud(), 1e-9);
        assertEquals(60_000, leido.getPuntos().get(1).getTiempo() - p.getTiempo());
        assertTrue(leido.isConTiempos());
    }

    @Test
    public void sinTrackUsaLosPuntosDeRutaYAvisaDeQueNoHayHoras() throws Exception {
        Gpx.Leido leido = Gpx.leer(xml("<gpx><rte><rtept lat=\"37\" lon=\"-3\"/><rtept lat=\"37.1\" lon=\"-3.1\"/></rte></gpx>"));
        assertEquals(2, leido.getPuntos().size());
        assertNull(leido.getNombre());
        assertNull(leido.getPuntos().get(0).getAltitud());
        assertFalse(leido.isConTiempos());
    }

    @Test
    public void rechazaXmlQueNoEsGpx() {
        assertThrows(Gpx.GpxNoValidoException.class, () -> Gpx.leer(xml("<kml><trkpt lat=\"1\" lon=\"1\"/></kml>")));
    }

    @Test
    public void rechazaGpxSinPuntos() {
        assertThrows(Gpx.GpxNoValidoException.class, () -> Gpx.leer(xml("<gpx><trk><name>vacío</name></trk></gpx>")));
    }

    @Test
    public void rechazaArchivoQueNoEsXml() {
        assertThrows(Gpx.GpxNoValidoException.class, () -> Gpx.leer(xml("esto no es xml")));
    }

    @Test
    public void rechazaCoordenadasImposibles() {
        assertThrows(Gpx.GpxNoValidoException.class, () -> Gpx.leer(xml("<gpx><trk><trkseg><trkpt lat=\"95\" lon=\"0\"/></trkseg></trk></gpx>")));
    }

    @Test
    public void rechazaDtdParaEvitarEntidadesExternas() {
        assertThrows(Gpx.GpxNoValidoException.class, () -> Gpx.leer(xml("<?xml version=\"1.0\"?>"
                + "<!DOCTYPE gpx [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                + "<gpx><trk><name>&x;</name><trkseg><trkpt lat=\"1\" lon=\"1\"/></trkseg></trk></gpx>")));
    }

    @Test
    public void loQueSeEscribeSeVuelveALeerIgualYSeEscapaElTexto() throws Exception {
        List<Punto> puntos = Arrays.asList(
                new Punto(37.1336, -3.5372, 1100.0, 5.0, 1_797_238_800_000L),
                new Punto(37.1340, -3.5380, null, null, 1_797_238_830_000L));
        Ruta ruta = new Ruta(7, "Cahorros <con> \"Lucía\" & co", Origen.GRABADA, null, 1_797_238_800_000L,
                30_000, 80, 0, 0, 100, "Notas & más");
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Gpx.escribir(salida, ruta, puntos);

        Gpx.Leido leido = Gpx.leer(new ByteArrayInputStream(salida.toByteArray()));
        assertEquals("Cahorros <con> \"Lucía\" & co", leido.getNombre());
        assertEquals(2, leido.getPuntos().size());
        assertEquals(1100.0, leido.getPuntos().get(0).getAltitud(), 0.05);
        assertNull(leido.getPuntos().get(1).getAltitud());
        assertEquals(puntos.get(1).getTiempo(), leido.getPuntos().get(1).getTiempo());
        assertEquals(37.1340, leido.getPuntos().get(1).getLat(), 1e-7);
    }

    @Test
    public void nombreDeArchivoSeguro() {
        assertEquals("Los_Cahorros_de_Monachil.gpx", Gpx.nombreDeArchivo("Los Cahorros de Monachil"));
        assertEquals("Ruta_del_151226_1526.gpx", Gpx.nombreDeArchivo("Ruta del 15/12/26 15:26"));
        assertEquals("etcpasswd.gpx", Gpx.nombreDeArchivo("../../etc/passwd"));
        assertEquals("ruta.gpx", Gpx.nombreDeArchivo("..."));
        assertEquals("ruta.gpx", Gpx.nombreDeArchivo(null));
        assertEquals(64, Gpx.nombreDeArchivo("a".repeat(200)).length());
    }
}
