package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import java.util.Objects;

/** Un punto del track de una ruta (tabla {@code puntos}). Inmutable. */
public final class Punto {

    private final double lat;
    private final double lon;
    @Nullable private final Double altitud;
    @Nullable private final Double precisionM;
    /** Milisegundos desde 1970 (UTC). */
    private final long tiempo;

    public Punto(double lat, double lon, @Nullable Double altitud, @Nullable Double precisionM, long tiempo) {
        this.lat = lat;
        this.lon = lon;
        this.altitud = altitud;
        this.precisionM = precisionM;
        this.tiempo = tiempo;
    }

    public double getLat() { return lat; }
    public double getLon() { return lon; }
    @Nullable public Double getAltitud() { return altitud; }
    @Nullable public Double getPrecisionM() { return precisionM; }
    public long getTiempo() { return tiempo; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Punto)) return false;
        Punto p = (Punto) o;
        return Double.compare(lat, p.lat) == 0 && Double.compare(lon, p.lon) == 0 && tiempo == p.tiempo
                && Objects.equals(altitud, p.altitud) && Objects.equals(precisionM, p.precisionM);
    }

    @Override
    public int hashCode() {
        return Objects.hash(lat, lon, altitud, precisionM, tiempo);
    }

    @Override
    public String toString() {
        return "Punto{" + lat + ", " + lon + ", alt=" + altitud + ", t=" + tiempo + "}";
    }
}
