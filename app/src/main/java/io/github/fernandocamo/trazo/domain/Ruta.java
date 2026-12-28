package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import java.util.Objects;

/** Ruta propia de «Mis rutas» (tabla {@code rutas}): grabada, importada o recibida. Inmutable. */
public final class Ruta {

    /** Id de una ruta que todavía no se ha guardado. */
    public static final long SIN_ID = 0;

    private final long id;
    private final String nombre;
    private final Origen origen;
    @Nullable private final String idRemoto;
    private final long fechaInicio;
    private final long duracionMs;
    private final double distanciaM;
    private final double desnivelPosM;
    private final double desnivelNegM;
    private final int pasos;
    @Nullable private final String notas;
    /** Foto de portada (RM-04): URI de un archivo de la tabla {@code multimedia}, o {@code null}. */
    @Nullable private final String fotoUri;

    public Ruta(long id, String nombre, Origen origen, @Nullable String idRemoto, long fechaInicio,
                long duracionMs, double distanciaM, double desnivelPosM, double desnivelNegM, int pasos,
                @Nullable String notas) {
        this(id, nombre, origen, idRemoto, fechaInicio, duracionMs, distanciaM, desnivelPosM, desnivelNegM, pasos,
                notas, null);
    }

    public Ruta(long id, String nombre, Origen origen, @Nullable String idRemoto, long fechaInicio,
                long duracionMs, double distanciaM, double desnivelPosM, double desnivelNegM, int pasos,
                @Nullable String notas, @Nullable String fotoUri) {
        this.id = id;
        this.nombre = nombre;
        this.origen = origen;
        this.idRemoto = idRemoto;
        this.fechaInicio = fechaInicio;
        this.duracionMs = duracionMs;
        this.distanciaM = distanciaM;
        this.desnivelPosM = desnivelPosM;
        this.desnivelNegM = desnivelNegM;
        this.pasos = pasos;
        this.notas = notas;
        this.fotoUri = fotoUri;
    }

    public long getId() { return id; }
    public String getNombre() { return nombre; }
    public Origen getOrigen() { return origen; }
    @Nullable public String getIdRemoto() { return idRemoto; }
    public long getFechaInicio() { return fechaInicio; }
    public long getDuracionMs() { return duracionMs; }
    public double getDistanciaM() { return distanciaM; }
    public double getDesnivelPosM() { return desnivelPosM; }
    public double getDesnivelNegM() { return desnivelNegM; }
    public int getPasos() { return pasos; }
    @Nullable public String getNotas() { return notas; }
    @Nullable public String getFotoUri() { return fotoUri; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ruta)) return false;
        Ruta r = (Ruta) o;
        return id == r.id && fechaInicio == r.fechaInicio && duracionMs == r.duracionMs
                && Double.compare(distanciaM, r.distanciaM) == 0
                && Double.compare(desnivelPosM, r.desnivelPosM) == 0
                && Double.compare(desnivelNegM, r.desnivelNegM) == 0 && pasos == r.pasos
                && Objects.equals(nombre, r.nombre) && origen == r.origen
                && Objects.equals(idRemoto, r.idRemoto) && Objects.equals(notas, r.notas)
                && Objects.equals(fotoUri, r.fotoUri);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nombre, origen, idRemoto, fechaInicio, duracionMs, distanciaM, desnivelPosM,
                desnivelNegM, pasos, notas, fotoUri);
    }
}
