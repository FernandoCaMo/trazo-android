package io.github.fernandocamo.trazo.domain;

import java.util.Collections;
import java.util.List;

/** Previsión meteorológica del punto de inicio de una ruta: próximas horas, amanecer y atardecer. */
public final class Prevision {

    private final List<PrevisionHora> horas;
    private final String amanecer;
    private final String atardecer;

    public Prevision(List<PrevisionHora> horas, String amanecer, String atardecer) {
        this.horas = Collections.unmodifiableList(horas);
        this.amanecer = amanecer;
        this.atardecer = atardecer;
    }

    public List<PrevisionHora> getHoras() { return horas; }
    public String getAmanecer() { return amanecer; }
    public String getAtardecer() { return atardecer; }
}
