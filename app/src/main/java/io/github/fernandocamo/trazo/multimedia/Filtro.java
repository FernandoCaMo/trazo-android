package io.github.fernandocamo.trazo.multimedia;

import androidx.annotation.StringRes;

import io.github.fernandocamo.trazo.R;

/**
 * Filtros del recuerdo (RM-06, criterio d). Cada uno es una matriz de color de 4 × 5 (la de
 * {@code android.graphics.ColorMatrix}): R' = a·R + b·G + c·B + d·A + e, y así cada canal.
 * Las matrices se calculan aquí sin clases de Android para probarlas en la JVM.
 */
public enum Filtro {
    ORIGINAL(R.string.recuerdo_filtro_original),
    BLANCO_Y_NEGRO(R.string.recuerdo_filtro_blanco_negro),
    CALIDO(R.string.recuerdo_filtro_calido);

    /** Pesos de luminancia de {@code ColorMatrix.setSaturation(0)} (BT.709). */
    static final float LUMA_R = 0.213f;
    static final float LUMA_G = 0.715f;
    static final float LUMA_B = 0.072f;
    /** Cálido: +10 % de rojo y −10 % de azul. */
    static final float CALIDO_ROJO = 1.1f;
    static final float CALIDO_AZUL = 0.9f;

    @StringRes private final int nombre;

    Filtro(@StringRes int nombre) {
        this.nombre = nombre;
    }

    @StringRes
    public int getNombre() { return nombre; }

    /** Matriz de 20 valores para {@code new ColorMatrix(float[])}. */
    public float[] matriz() {
        switch (this) {
            case BLANCO_Y_NEGRO:
                return new float[]{
                        LUMA_R, LUMA_G, LUMA_B, 0, 0,
                        LUMA_R, LUMA_G, LUMA_B, 0, 0,
                        LUMA_R, LUMA_G, LUMA_B, 0, 0,
                        0, 0, 0, 1, 0};
            case CALIDO:
                return new float[]{
                        CALIDO_ROJO, 0, 0, 0, 0,
                        0, 1, 0, 0, 0,
                        0, 0, CALIDO_AZUL, 0, 0,
                        0, 0, 0, 1, 0};
            default:
                return new float[]{
                        1, 0, 0, 0, 0,
                        0, 1, 0, 0, 0,
                        0, 0, 1, 0, 0,
                        0, 0, 0, 1, 0};
        }
    }

    /** Aplica la matriz a un color (r, g, b de 0 a 255), recortando a 0–255. Para los tests y la documentación. */
    public int[] aplicar(int r, int g, int b) {
        float[] m = matriz();
        int[] salida = new int[3];
        for (int fila = 0; fila < 3; fila++) {
            float v = m[fila * 5] * r + m[fila * 5 + 1] * g + m[fila * 5 + 2] * b + m[fila * 5 + 3] * 255 + m[fila * 5 + 4];
            salida[fila] = Math.max(0, Math.min(255, Math.round(v)));
        }
        return salida;
    }
}
