package io.github.fernandocamo.trazo.domain;

/**
 * Estimación de pasos con el acelerómetro, para móviles sin podómetro o sin el permiso de
 * actividad física (RS-08). Cada paso es un «golpe» de aceleración por encima de la gravedad:
 * <ol>
 *   <li>La gravedad se estima con una media lenta del módulo de la aceleración (τ = 1 s).</li>
 *   <li>La aceleración dinámica (módulo − gravedad) se suaviza (τ = 50 ms) para quitar ruido.</li>
 *   <li>Un paso es un cruce hacia arriba de {@value #UMBRAL_PASO} m/s²; para contar otro, la señal
 *       tiene que bajar antes de {@value #UMBRAL_REARME} m/s² (histéresis).</li>
 *   <li>Entre dos pasos tiene que haber al menos {@value #INTERVALO_MINIMO_MS} ms (más de 3 pasos
 *       por segundo no es caminar).</li>
 * </ol>
 * Es una estimación: por eso la pantalla dice «Pasos (estimados)».
 */
public final class DetectorPasos {

    public static final double UMBRAL_PASO = 1.2;
    public static final double UMBRAL_REARME = 0.2;
    public static final long INTERVALO_MINIMO_MS = 300;
    private static final double TAU_GRAVEDAD_S = 1.0;
    private static final double TAU_SUAVIZADO_S = 0.05;

    private double gravedad = Double.NaN;
    private double suavizada;
    private long ultimoTiempoNs = -1;
    private long ultimoPasoNs = Long.MIN_VALUE / 2;
    private boolean armado = true;
    private int pasos;

    /**
     * Añade una lectura del acelerómetro (m/s², tiempo del evento en ns).
     *
     * @return {@code true} si con ella se completa un paso
     */
    public boolean anadir(float x, float y, float z, long tiempoNs) {
        double modulo = Math.sqrt((double) x * x + (double) y * y + (double) z * z);
        if (Double.isNaN(gravedad)) {
            gravedad = modulo;
            ultimoTiempoNs = tiempoNs;
            return false;
        }
        double dt = Math.max(0, (tiempoNs - ultimoTiempoNs) / 1e9);
        ultimoTiempoNs = tiempoNs;
        gravedad += (modulo - gravedad) * (dt / (TAU_GRAVEDAD_S + dt));
        suavizada += ((modulo - gravedad) - suavizada) * (dt / (TAU_SUAVIZADO_S + dt));

        if (!armado) {
            if (suavizada < UMBRAL_REARME) armado = true;
            return false;
        }
        if (suavizada > UMBRAL_PASO && tiempoNs - ultimoPasoNs >= INTERVALO_MINIMO_MS * 1_000_000L) {
            armado = false;
            ultimoPasoNs = tiempoNs;
            pasos++;
            return true;
        }
        return false;
    }

    public int getPasos() {
        return pasos;
    }
}
