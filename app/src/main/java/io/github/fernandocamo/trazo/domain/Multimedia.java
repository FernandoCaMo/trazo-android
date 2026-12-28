package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import java.util.Objects;

/** Una foto, nota de voz o vídeo de una ruta propia (tabla {@code multimedia}). Inmutable. */
public final class Multimedia {

    private final long id;
    private final long rutaId;
    private final TipoMedio tipo;
    /** URI del archivo privado de la app ({@code file://…/files/multimedia/…}). */
    private final String uri;
    private final String mime;
    @Nullable private final Double lat;
    @Nullable private final Double lon;
    @Nullable private final Long duracionMs;
    @Nullable private final Long bytes;
    @Nullable private final Integer ancho;
    @Nullable private final Integer alto;
    private final long fecha;

    public Multimedia(long id, long rutaId, TipoMedio tipo, String uri, String mime, @Nullable Double lat,
                      @Nullable Double lon, @Nullable Long duracionMs, @Nullable Long bytes,
                      @Nullable Integer ancho, @Nullable Integer alto, long fecha) {
        this.id = id;
        this.rutaId = rutaId;
        this.tipo = tipo;
        this.uri = uri;
        this.mime = mime;
        this.lat = lat;
        this.lon = lon;
        this.duracionMs = duracionMs;
        this.bytes = bytes;
        this.ancho = ancho;
        this.alto = alto;
        this.fecha = fecha;
    }

    public long getId() { return id; }
    public long getRutaId() { return rutaId; }
    public TipoMedio getTipo() { return tipo; }
    public String getUri() { return uri; }
    public String getMime() { return mime; }
    @Nullable public Double getLat() { return lat; }
    @Nullable public Double getLon() { return lon; }
    @Nullable public Long getDuracionMs() { return duracionMs; }
    @Nullable public Long getBytes() { return bytes; }
    @Nullable public Integer getAncho() { return ancho; }
    @Nullable public Integer getAlto() { return alto; }
    public long getFecha() { return fecha; }

    public boolean tienePosicion() {
        return lat != null && lon != null;
    }

    /** Copia con el id que le ha dado la BD. */
    public Multimedia conId(long nuevoId) {
        return new Multimedia(nuevoId, rutaId, tipo, uri, mime, lat, lon, duracionMs, bytes, ancho, alto, fecha);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Multimedia)) return false;
        Multimedia m = (Multimedia) o;
        return id == m.id && rutaId == m.rutaId && fecha == m.fecha && tipo == m.tipo
                && uri.equals(m.uri) && mime.equals(m.mime) && Objects.equals(lat, m.lat)
                && Objects.equals(lon, m.lon) && Objects.equals(duracionMs, m.duracionMs)
                && Objects.equals(bytes, m.bytes) && Objects.equals(ancho, m.ancho) && Objects.equals(alto, m.alto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, rutaId, tipo, uri, mime, lat, lon, duracionMs, bytes, ancho, alto, fecha);
    }
}
