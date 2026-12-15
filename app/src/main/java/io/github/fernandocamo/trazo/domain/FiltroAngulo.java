package io.github.fernandocamo.trazo.domain;

/**
 * Filtro paso bajo para la brújula (RS-09). Filtrar el ángulo directamente falla al pasar por el
 * norte (de 359° a 1° la media daría 180°), así que se filtran su seno y su coseno.
 */
public final class FiltroAngulo {

    /** Peso de cada lectura nueva: más bajo, más estable pero más lento. */
    public static final double ALFA = 0.15;

    private final double alfa;
    private double seno;
    private double coseno;
    private boolean vacio = true;

    public FiltroAngulo() {
        this(ALFA);
    }

    public FiltroAngulo(double alfa) {
        this.alfa = alfa;
    }

    /** Añade un ángulo en grados y devuelve el filtrado, en [0, 360). */
    public double filtrar(double grados) {
        double rad = Math.toRadians(grados);
        if (vacio) {
            seno = Math.sin(rad);
            coseno = Math.cos(rad);
            vacio = false;
        } else {
            seno += alfa * (Math.sin(rad) - seno);
            coseno += alfa * (Math.cos(rad) - coseno);
        }
        return Orientacion.normalizar(Math.toDegrees(Math.atan2(seno, coseno)));
    }

    public void reiniciar() {
        vacio = true;
    }
}
