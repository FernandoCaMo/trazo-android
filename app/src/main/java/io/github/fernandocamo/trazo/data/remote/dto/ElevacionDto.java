package io.github.fernandocamo.trazo.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Respuesta de {@code /v1/elevation}: una altitud (m) por coordenada, en el mismo orden. */
public class ElevacionDto {
    @SerializedName("elevation") public List<Double> elevacion;
}
