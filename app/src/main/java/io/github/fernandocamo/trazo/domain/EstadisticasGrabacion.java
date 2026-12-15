package io.github.fernandocamo.trazo.domain;

/** Estadísticas de la grabación en curso. */
public final class EstadisticasGrabacion {

    public static final EstadisticasGrabacion CERO = new EstadisticasGrabacion(0, 0, 0, 0, 0);

    private final double distanciaM;
    private final long duracionMs;
    private final double desnivelPosM;
    private final double desnivelNegM;
    private final int pasos;

    public EstadisticasGrabacion(double distanciaM, long duracionMs, double desnivelPosM, double desnivelNegM,
                                 int pasos) {
        this.distanciaM = distanciaM;
        this.duracionMs = duracionMs;
        this.desnivelPosM = desnivelPosM;
        this.desnivelNegM = desnivelNegM;
        this.pasos = pasos;
    }

    public double getDistanciaM() { return distanciaM; }
    public long getDuracionMs() { return duracionMs; }
    public double getDesnivelPosM() { return desnivelPosM; }
    public double getDesnivelNegM() { return desnivelNegM; }
    public int getPasos() { return pasos; }
}
