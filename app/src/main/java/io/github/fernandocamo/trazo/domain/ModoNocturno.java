package io.github.fernandocamo.trazo.domain;

/**
 * Mapa nocturno con el sensor de luz (RF-21, RS-11). Con histéresis para que no parpadee al pasar
 * por una sombra: se oscurece por debajo de {@value #LUX_ENTRAR} lx (anochecer, interior oscuro)
 * y vuelve a claro por encima de {@value #LUX_SALIR} lx.
 */
public final class ModoNocturno {

    public static final float LUX_ENTRAR = 10;
    public static final float LUX_SALIR = 50;

    private boolean nocturno;

    public ModoNocturno(boolean inicial) {
        nocturno = inicial;
    }

    /** Añade una lectura de luz y devuelve si el mapa debe ir en modo nocturno. */
    public boolean actualizar(float lux) {
        if (!nocturno && lux < LUX_ENTRAR) nocturno = true;
        else if (nocturno && lux > LUX_SALIR) nocturno = false;
        return nocturno;
    }

    public boolean isNocturno() {
        return nocturno;
    }
}
