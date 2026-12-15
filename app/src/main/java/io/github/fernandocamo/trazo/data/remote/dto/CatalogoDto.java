package io.github.fernandocamo.trazo.data.remote.dto;

import java.util.List;

/** rutas.json de trazo-data (formato v1). Gson rellena los campos; pueden venir a null. */
public final class CatalogoDto {
    public Integer version;
    public String actualizado;
    public List<RutaCatalogoDto> rutas;
}
