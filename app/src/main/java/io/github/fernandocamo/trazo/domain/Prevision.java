package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;

/** Previsión meteorológica del punto de inicio de una ruta: próximas horas, amanecer y atardecer. */
public final class Prevision {

    private final List<PrevisionHora> horas;
    @Nullable private final String amanecer;
    @Nullable private final String atardecer;
    /** Cuándo se descargó de Open-Meteo (ms desde 1970): se muestra junto a la previsión. */
    private final long descargado;

    public Prevision(List<PrevisionHora> horas, @Nullable String amanecer, @Nullable String atardecer,
                     long descargado) {
        this.horas = Collections.unmodifiableList(horas);
        this.amanecer = amanecer;
        this.atardecer = atardecer;
        this.descargado = descargado;
    }

    public List<PrevisionHora> getHoras() { return horas; }
    @Nullable public String getAmanecer() { return amanecer; }
    @Nullable public String getAtardecer() { return atardecer; }
    public long getDescargado() { return descargado; }
}
