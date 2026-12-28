package io.github.fernandocamo.trazo.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/** Una ruta de rutas.json. Tipos envoltorio: un campo ausente llega como null y se valida al mapear. */
public final class RutaCatalogoDto {
    public String id;
    public String nombre;
    public String provincia;
    public String municipio;
    public String dificultad;
    @SerializedName("distancia_km") public Double distanciaKm;
    @SerializedName("desnivel_m") public Integer desnivelM;
    @SerializedName("duracion_min") public Integer duracionMin;
    public Boolean circular;
    @SerializedName("lat_inicio") public Double latInicio;
    @SerializedName("lon_inicio") public Double lonInicio;
    @SerializedName("gpx_url") public String gpxUrl;
    public String descripcion;
    /** Opcionales (fase 8, RM-13): vídeo de presentación por HTTPS y su licencia. */
    @SerializedName("video_url") public String videoUrl;
    @SerializedName("video_licencia") public String videoLicencia;
}
