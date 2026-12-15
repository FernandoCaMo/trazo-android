package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

/**
 * Lectura y escritura de GPX 1.1 (RF-10, RF-11). Se usan SAX y un {@link Writer} de Java estándar,
 * que existen igual en Android y en la JVM: así se prueba con JUnit sin emulador.
 */
public final class Gpx {

    /** Un GPX leído: nombre (si lo trae) y puntos del track, o de la ruta si no hay track. */
    public static final class Leido {
        @Nullable private final String nombre;
        private final List<Punto> puntos;
        private final boolean conTiempos;

        Leido(@Nullable String nombre, List<Punto> puntos, boolean conTiempos) {
            this.nombre = nombre;
            this.puntos = Collections.unmodifiableList(puntos);
            this.conTiempos = conTiempos;
        }

        @Nullable public String getNombre() { return nombre; }
        public List<Punto> getPuntos() { return puntos; }
        /** {@code false} si algún punto no traía hora: entonces la duración no es fiable. */
        public boolean isConTiempos() { return conTiempos; }
    }

    /** El archivo no es un GPX válido o no tiene puntos. El mensaje es solo para el Log. */
    public static final class GpxNoValidoException extends Exception {
        public GpxNoValidoException(String mensaje, @Nullable Throwable causa) {
            super(mensaje, causa);
        }
    }

    private Gpx() { }

    /**
     * Nombre de archivo seguro para el GPX de una ruta: sin barras ni caracteres raros (el nombre lo
     * escribe el usuario o llega de otro móvil) y con la extensión .gpx.
     */
    public static String nombreDeArchivo(@Nullable String nombreRuta) {
        String limpio = nombreRuta == null ? "" : nombreRuta.replaceAll("[^\\p{L}\\p{N} ._-]", "").trim().replace(' ', '_');
        if (limpio.length() > 60) limpio = limpio.substring(0, 60);
        while (limpio.startsWith(".")) limpio = limpio.substring(1);
        return (limpio.isEmpty() ? "ruta" : limpio) + ".gpx";
    }

    public static Leido leer(InputStream entrada) throws IOException, GpxNoValidoException {
        Lector lector = new Lector();
        try {
            SAXParserFactory fabrica = SAXParserFactory.newInstance();
            fabrica.setNamespaceAware(true);
            // Un GPX no necesita DTD ni entidades externas: se desactivan (ataques XXE).
            intentarDesactivar(fabrica, "http://apache.org/xml/features/disallow-doctype-decl", true);
            intentarDesactivar(fabrica, "http://xml.org/sax/features/external-general-entities", false);
            intentarDesactivar(fabrica, "http://xml.org/sax/features/external-parameter-entities", false);
            SAXParser parser = fabrica.newSAXParser();
            parser.parse(entrada, lector);
        } catch (SAXException | ParserConfigurationException e) {
            throw new GpxNoValidoException("XML no válido", e);
        }
        List<Punto> puntos = lector.puntosTrack.isEmpty() ? lector.puntosRuta : lector.puntosTrack;
        if (!lector.esGpx) throw new GpxNoValidoException("La raíz no es <gpx>", null);
        if (puntos.isEmpty()) throw new GpxNoValidoException("El GPX no tiene puntos", null);
        return new Leido(lector.nombre, puntos, !lector.faltanTiempos);
    }

    private static void intentarDesactivar(SAXParserFactory fabrica, String caracteristica, boolean valor) {
        try {
            fabrica.setFeature(caracteristica, valor);
        } catch (Exception ignorada) {
            // Algunos parsers (el de Android) no conocen la característica: no pasa nada.
        }
    }

    public static void escribir(OutputStream salida, Ruta ruta, List<Punto> puntos) throws IOException {
        Writer w = new OutputStreamWriter(salida, StandardCharsets.UTF_8);
        w.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        w.write("<gpx version=\"1.1\" creator=\"Trazo\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n");
        w.write("  <metadata>\n    <name>" + escapar(ruta.getNombre()) + "</name>\n");
        w.write("    <time>" + Instant.ofEpochMilli(ruta.getFechaInicio()) + "</time>\n  </metadata>\n");
        w.write("  <trk>\n    <name>" + escapar(ruta.getNombre()) + "</name>\n");
        if (ruta.getNotas() != null && !ruta.getNotas().isEmpty()) {
            w.write("    <desc>" + escapar(ruta.getNotas()) + "</desc>\n");
        }
        w.write("    <trkseg>\n");
        for (Punto p : puntos) {
            w.write(String.format(Locale.ROOT, "      <trkpt lat=\"%.7f\" lon=\"%.7f\">", p.getLat(), p.getLon()));
            if (p.getAltitud() != null) w.write(String.format(Locale.ROOT, "<ele>%.1f</ele>", p.getAltitud()));
            w.write("<time>" + Instant.ofEpochMilli(p.getTiempo()) + "</time></trkpt>\n");
        }
        w.write("    </trkseg>\n  </trk>\n</gpx>\n");
        w.flush();
    }

    static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    /** Recorre el XML: guarda trkpt (o rtept si no hay track), su ele y su time, y el primer name. */
    private static final class Lector extends DefaultHandler {
        final List<Punto> puntosTrack = new ArrayList<>();
        final List<Punto> puntosRuta = new ArrayList<>();
        String nombre;
        boolean esGpx;
        boolean faltanTiempos;

        private final StringBuilder texto = new StringBuilder();
        private boolean enPunto;
        private boolean puntoDeTrack;
        private double lat;
        private double lon;
        private Double altitud;
        private Long tiempo;
        private int profundidad;

        @Override
        public void startElement(String uri, String local, String qName, Attributes atributos) throws SAXException {
            String nombreEtiqueta = local.isEmpty() ? qName : local;
            if (profundidad == 0 && nombreEtiqueta.equals("gpx")) esGpx = true;
            profundidad++;
            texto.setLength(0);
            if (nombreEtiqueta.equals("trkpt") || nombreEtiqueta.equals("rtept")) {
                try {
                    lat = Double.parseDouble(atributos.getValue("lat"));
                    lon = Double.parseDouble(atributos.getValue("lon"));
                } catch (NullPointerException | NumberFormatException e) {
                    throw new SAXException("Punto sin lat/lon válidos", e);
                }
                if (lat < -90 || lat > 90 || lon < -180 || lon > 180) throw new SAXException("Coordenadas fuera de rango");
                enPunto = true;
                puntoDeTrack = nombreEtiqueta.equals("trkpt");
                altitud = null;
                tiempo = null;
            }
        }

        @Override
        public void characters(char[] ch, int inicio, int longitud) {
            texto.append(ch, inicio, longitud);
        }

        @Override
        public void endElement(String uri, String local, String qName) {
            String nombreEtiqueta = local.isEmpty() ? qName : local;
            profundidad--;
            String valor = texto.toString().trim();
            if (enPunto) {
                switch (nombreEtiqueta) {
                    case "ele":
                        try { altitud = Double.parseDouble(valor); } catch (NumberFormatException e) { altitud = null; }
                        break;
                    case "time":
                        try { tiempo = Instant.parse(valor).toEpochMilli(); } catch (DateTimeParseException e) { tiempo = null; }
                        break;
                    case "trkpt":
                    case "rtept":
                        // Sin hora: se numeran en orden (1 s entre puntos) para conservar el orden.
                        List<Punto> destino = puntoDeTrack ? puntosTrack : puntosRuta;
                        if (tiempo == null) faltanTiempos = true;
                        long t = tiempo != null ? tiempo : destino.size() * 1000L;
                        destino.add(new Punto(lat, lon, altitud, null, t));
                        enPunto = false;
                        break;
                    default:
                        break;
                }
            } else if (nombreEtiqueta.equals("name") && nombre == null && !valor.isEmpty()) {
                nombre = valor;
            }
            texto.setLength(0);
        }
    }
}
