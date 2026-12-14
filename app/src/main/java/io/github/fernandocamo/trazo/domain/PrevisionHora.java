package io.github.fernandocamo.trazo.domain;

/** Una hora de la previsión de Open-Meteo. */
public final class PrevisionHora {

    private final String hora;
    private final double temperaturaC;
    private final int probPrecipitacion;
    private final double vientoKmh;

    public PrevisionHora(String hora, double temperaturaC, int probPrecipitacion, double vientoKmh) {
        this.hora = hora;
        this.temperaturaC = temperaturaC;
        this.probPrecipitacion = probPrecipitacion;
        this.vientoKmh = vientoKmh;
    }

    public String getHora() { return hora; }
    public double getTemperaturaC() { return temperaturaC; }
    public int getProbPrecipitacion() { return probPrecipitacion; }
    public double getVientoKmh() { return vientoKmh; }
}
