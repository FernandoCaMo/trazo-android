package io.github.fernandocamo.trazo.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Respuesta de Open-Meteo /v1/forecast con las variables que pide MeteoApi. */
public final class PrevisionDto {

    public Horas hourly;
    public Dias daily;

    public static final class Horas {
        /** Hora local (timezone=Europe/Madrid) en formato ISO sin zona: «2026-12-15T09:00». */
        public List<String> time;
        @SerializedName("temperature_2m") public List<Double> temperatura;
        @SerializedName("precipitation_probability") public List<Integer> probPrecipitacion;
        @SerializedName("wind_speed_10m") public List<Double> viento;
    }

    public static final class Dias {
        public List<String> time;
        public List<String> sunrise;
        public List<String> sunset;
    }
}
