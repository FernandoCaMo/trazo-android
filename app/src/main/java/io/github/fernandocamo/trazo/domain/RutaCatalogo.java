package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import java.util.Objects;

/** Ruta destacada del catálogo (tabla {@code catalogo}). Inmutable. */
public final class RutaCatalogo {

    private final String idRemoto;
    private final String nombre;
    private final String provincia;
    private final String municipio;
    private final Dificultad dificultad;
    private final double distanciaKm;
    private final int desnivelM;
    private final int duracionMin;
    private final boolean circular;
    private final double latInicio;
    private final double lonInicio;
    private final String descripcion;
    /** Si el usuario la ha marcado como favorita (tabla {@code favoritos}). */
    private final boolean favorita;
    /** GPX del trazado en trazo-data (de OpenStreetMap), o {@code null} si la ruta no lo tiene. */
    @Nullable private final String gpxUrl;
    /** Vídeo de presentación por HTTPS (RM-13) y su licencia, o {@code null} si no tiene. */
    @Nullable private final String videoUrl;
    @Nullable private final String videoLicencia;

    public RutaCatalogo(String idRemoto, String nombre, String provincia, String municipio,
                        Dificultad dificultad, double distanciaKm, int desnivelM, int duracionMin,
                        boolean circular, double latInicio, double lonInicio, String descripcion) {
        this(idRemoto, nombre, provincia, municipio, dificultad, distanciaKm, desnivelM, duracionMin, circular,
                latInicio, lonInicio, descripcion, false);
    }

    public RutaCatalogo(String idRemoto, String nombre, String provincia, String municipio,
                        Dificultad dificultad, double distanciaKm, int desnivelM, int duracionMin,
                        boolean circular, double latInicio, double lonInicio, String descripcion,
                        boolean favorita) {
        this(idRemoto, nombre, provincia, municipio, dificultad, distanciaKm, desnivelM, duracionMin, circular,
                latInicio, lonInicio, descripcion, favorita, null);
    }

    public RutaCatalogo(String idRemoto, String nombre, String provincia, String municipio,
                        Dificultad dificultad, double distanciaKm, int desnivelM, int duracionMin,
                        boolean circular, double latInicio, double lonInicio, String descripcion,
                        boolean favorita, @Nullable String gpxUrl) {
        this(idRemoto, nombre, provincia, municipio, dificultad, distanciaKm, desnivelM, duracionMin, circular,
                latInicio, lonInicio, descripcion, favorita, gpxUrl, null, null);
    }

    public RutaCatalogo(String idRemoto, String nombre, String provincia, String municipio,
                        Dificultad dificultad, double distanciaKm, int desnivelM, int duracionMin,
                        boolean circular, double latInicio, double lonInicio, String descripcion,
                        boolean favorita, @Nullable String gpxUrl, @Nullable String videoUrl,
                        @Nullable String videoLicencia) {
        this.videoUrl = videoUrl;
        this.videoLicencia = videoLicencia;
        this.gpxUrl = gpxUrl;
        this.idRemoto = idRemoto;
        this.nombre = nombre;
        this.provincia = provincia;
        this.municipio = municipio;
        this.dificultad = dificultad;
        this.distanciaKm = distanciaKm;
        this.desnivelM = desnivelM;
        this.duracionMin = duracionMin;
        this.circular = circular;
        this.latInicio = latInicio;
        this.lonInicio = lonInicio;
        this.descripcion = descripcion;
        this.favorita = favorita;
    }

    public String getIdRemoto() { return idRemoto; }
    public String getNombre() { return nombre; }
    public String getProvincia() { return provincia; }
    public String getMunicipio() { return municipio; }
    public Dificultad getDificultad() { return dificultad; }
    public double getDistanciaKm() { return distanciaKm; }
    public int getDesnivelM() { return desnivelM; }
    public int getDuracionMin() { return duracionMin; }
    public boolean isCircular() { return circular; }
    public double getLatInicio() { return latInicio; }
    public double getLonInicio() { return lonInicio; }
    public String getDescripcion() { return descripcion; }
    public boolean isFavorita() { return favorita; }
    @Nullable public String getGpxUrl() { return gpxUrl; }
    @Nullable public String getVideoUrl() { return videoUrl; }
    @Nullable public String getVideoLicencia() { return videoLicencia; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RutaCatalogo)) return false;
        RutaCatalogo r = (RutaCatalogo) o;
        return Double.compare(distanciaKm, r.distanciaKm) == 0 && desnivelM == r.desnivelM
                && duracionMin == r.duracionMin && circular == r.circular
                && Double.compare(latInicio, r.latInicio) == 0 && Double.compare(lonInicio, r.lonInicio) == 0
                && Objects.equals(idRemoto, r.idRemoto) && Objects.equals(nombre, r.nombre)
                && Objects.equals(provincia, r.provincia) && Objects.equals(municipio, r.municipio)
                && dificultad == r.dificultad && Objects.equals(descripcion, r.descripcion)
                && favorita == r.favorita && Objects.equals(gpxUrl, r.gpxUrl)
                && Objects.equals(videoUrl, r.videoUrl) && Objects.equals(videoLicencia, r.videoLicencia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idRemoto, nombre, provincia, municipio, dificultad, distanciaKm, desnivelM,
                duracionMin, circular, latInicio, lonInicio, descripcion, favorita, gpxUrl, videoUrl, videoLicencia);
    }
}
