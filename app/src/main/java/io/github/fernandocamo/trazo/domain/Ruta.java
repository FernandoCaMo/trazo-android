package io.github.fernandocamo.trazo.domain;

import java.util.Objects;

/** Ruta propia de «Mis rutas» (tabla {@code rutas}): grabada, importada o recibida. Inmutable. */
public final class Ruta {

    private final long id;
    private final String nombre;
    private final Origen origen;
    private final long fechaInicio;
    private final long duracionMs;
    private final double distanciaM;
    private final double desnivelPosM;
    private final int pasos;

    public Ruta(long id, String nombre, Origen origen, long fechaInicio, long duracionMs,
                double distanciaM, double desnivelPosM, int pasos) {
        this.id = id;
        this.nombre = nombre;
        this.origen = origen;
        this.fechaInicio = fechaInicio;
        this.duracionMs = duracionMs;
        this.distanciaM = distanciaM;
        this.desnivelPosM = desnivelPosM;
        this.pasos = pasos;
    }

    public long getId() { return id; }
    public String getNombre() { return nombre; }
    public Origen getOrigen() { return origen; }
    public long getFechaInicio() { return fechaInicio; }
    public long getDuracionMs() { return duracionMs; }
    public double getDistanciaM() { return distanciaM; }
    public double getDesnivelPosM() { return desnivelPosM; }
    public int getPasos() { return pasos; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ruta)) return false;
        Ruta r = (Ruta) o;
        return id == r.id && fechaInicio == r.fechaInicio && duracionMs == r.duracionMs
                && Double.compare(distanciaM, r.distanciaM) == 0
                && Double.compare(desnivelPosM, r.desnivelPosM) == 0 && pasos == r.pasos
                && Objects.equals(nombre, r.nombre) && origen == r.origen;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nombre, origen, fechaInicio, duracionMs, distanciaM, desnivelPosM, pasos);
    }
}
