package io.github.fernandocamo.trazo.multimedia;

/**
 * Cuentas del procesado de imagen (criterios c y d) sin clases de Android, para probarlas en la
 * JVM: muestreo al decodificar, tamaño final y recorte cuadrado.
 */
public final class CalculosImagen {

    private CalculosImagen() { }

    /**
     * {@code inSampleSize} para {@code BitmapFactory}: la mayor potencia de 2 que deja el lado
     * mayor en {@code ladoMaximo} o más. Así la foto se decodifica ya reducida (una de 12 Mpx con
     * factor 4 ocupa 16 veces menos memoria) y después se ajusta al tamaño exacto.
     */
    public static int calcularMuestreo(int ancho, int alto, int ladoMaximo) {
        if (ancho <= 0 || alto <= 0 || ladoMaximo <= 0) return 1;
        int lado = Math.max(ancho, alto);
        int muestreo = 1;
        while (lado / (muestreo * 2) >= ladoMaximo) muestreo *= 2;
        return muestreo;
    }

    /**
     * Tamaño final con el lado mayor en {@code ladoMaximo} como mucho, sin deformar y sin
     * agrandar las fotos pequeñas. Devuelve {ancho, alto}.
     */
    public static int[] tamanoMaximo(int ancho, int alto, int ladoMaximo) {
        int lado = Math.max(ancho, alto);
        if (lado <= ladoMaximo) return new int[]{ancho, alto};
        double escala = (double) ladoMaximo / lado;
        return new int[]{Math.max(1, (int) Math.round(ancho * escala)), Math.max(1, (int) Math.round(alto * escala))};
    }

    /**
     * Recorte del cuadrado central (RM-05): {x, y, lado}. En una foto apaisada se quitan los
     * laterales; en una vertical, arriba y abajo.
     */
    public static int[] recorteCuadrado(int ancho, int alto) {
        int lado = Math.min(ancho, alto);
        return new int[]{(ancho - lado) / 2, (alto - lado) / 2, lado};
    }

    /**
     * Muestreo para que el lado menor quede en {@code ladoMinimo} o más (el recuerdo recorta un
     * cuadrado de ese lado, así que no puede quedarse corto).
     */
    public static int muestreoParaLadoMenor(int ancho, int alto, int ladoMinimo) {
        if (ancho <= 0 || alto <= 0 || ladoMinimo <= 0) return 1;
        int lado = Math.min(ancho, alto);
        int muestreo = 1;
        while (lado / (muestreo * 2) >= ladoMinimo) muestreo *= 2;
        return muestreo;
    }

    /** Grados que hay que girar una foto según su orientación EXIF (1, 3, 6 u 8; el resto, 0). */
    public static int gradosExif(int orientacion) {
        switch (orientacion) {
            case 3: return 180;
            case 6: return 90;
            case 8: return 270;
            default: return 0;
        }
    }
}
