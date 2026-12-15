package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

/**
 * Suma, punto a punto, la distancia y el desnivel de la grabación en curso (RF-07). Java puro: se
 * prueba con JUnit. Lo usan el servicio de grabación para las cifras en vivo y para guardar los
 * totales, así que lo que se ve y lo que se guarda coinciden.
 */
public final class AcumuladorRuta {

    /** RS-04: los puntos con una precisión peor que esta se descartan. */
    public static final double PRECISION_MAXIMA_M = 30;
    /**
     * La altitud del GPS oscila varios metros aunque estés quieto. Solo se suma desnivel cuando la
     * altitud se aleja este margen de la última referencia (histéresis); si no, el ruido acumularía
     * decenas de metros falsos por hora.
     */
    public static final double UMBRAL_DESNIVEL_M = 5;
    /**
     * Velocidad vertical imposible a pie (m/s). Un excursionista rápido sube unos 0,3 m/s. Los
     * primeros fixes del GPS a veces traen una altitud absurda (p. ej. 5 m y luego 816 m): si el
     * cambio es más rápido que esto, se toma la nueva altitud como referencia sin sumar desnivel.
     */
    public static final double VELOCIDAD_VERTICAL_MAXIMA_M_S = 2;

    @Nullable private Punto ultimo;
    @Nullable private Double altitudReferencia;
    private long tiempoReferencia;
    private double distanciaM;
    private double subidaM;
    private double bajadaM;
    private int aceptados;

    /** @return {@code true} si el punto se acepta; {@code false} si se descarta por imprecisión */
    public boolean anadir(Punto p) {
        Double precision = p.getPrecisionM();
        if (precision != null && precision > PRECISION_MAXIMA_M) return false;
        if (ultimo != null) {
            distanciaM += CalculosRuta.distanciaM(ultimo.getLat(), ultimo.getLon(), p.getLat(), p.getLon());
        }
        Double alt = p.getAltitud();
        if (alt != null) {
            if (altitudReferencia == null) {
                fijarReferencia(alt, p.getTiempo());
            } else {
                double diferencia = alt - altitudReferencia;
                long segundos = (p.getTiempo() - tiempoReferencia) / 1000;
                if (segundos > 0 && Math.abs(diferencia) / segundos > VELOCIDAD_VERTICAL_MAXIMA_M_S) {
                    fijarReferencia(alt, p.getTiempo()); // salto imposible: no es desnivel real
                } else if (diferencia >= UMBRAL_DESNIVEL_M) {
                    subidaM += diferencia;
                    fijarReferencia(alt, p.getTiempo());
                } else if (diferencia <= -UMBRAL_DESNIVEL_M) {
                    bajadaM -= diferencia;
                    fijarReferencia(alt, p.getTiempo());
                }
            }
        }
        ultimo = p;
        aceptados++;
        return true;
    }

    private void fijarReferencia(double altitud, long tiempo) {
        altitudReferencia = altitud;
        tiempoReferencia = tiempo;
    }

    /**
     * Tras una pausa no se sabe por dónde ha ido el usuario: el primer punto al reanudar no suma
     * distancia en línea recta desde el último punto anterior a la pausa.
     */
    public void cortarTramo() {
        ultimo = null;
    }

    public double getDistanciaM() { return distanciaM; }
    public double getSubidaM() { return subidaM; }
    public double getBajadaM() { return bajadaM; }
    public int getAceptados() { return aceptados; }
    @Nullable public Punto getUltimo() { return ultimo; }
}
