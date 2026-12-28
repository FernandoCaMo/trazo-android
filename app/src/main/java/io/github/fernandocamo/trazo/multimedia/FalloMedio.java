package io.github.fernandocamo.trazo.multimedia;

import androidx.annotation.StringRes;

import io.github.fernandocamo.trazo.R;

/**
 * Por qué ha fallado una operación multimedia (RM-14, RM-15). El usuario ve un mensaje claro; el
 * detalle técnico va a Logcat con el TAG {@code TrazoMedia} (solo en debug).
 */
public enum FalloMedio {
    /** El tipo MIME no es el esperado o el móvil no sabe decodificarlo (RM-14). */
    FORMATO_NO_SOPORTADO(R.string.medio_formato_no_soportado),
    /** No cabe en el almacenamiento. */
    SIN_ESPACIO(R.string.medio_sin_espacio),
    /** Ni reduciendo la foto hay memoria para procesarla. */
    SIN_MEMORIA(R.string.medio_sin_memoria),
    /** El vídeo no se ha podido convertir a 720p (RM-12). */
    VIDEO_NO_CONVERTIDO(R.string.video_no_convertido),
    /** La ruta ya no existe (p. ej. se descartó una grabación de menos de 2 puntos). */
    RUTA_NO_EXISTE(R.string.medio_ruta_no_existe),
    /** Cualquier otro error de archivo o de base de datos. */
    OTRO(R.string.medio_error);

    @StringRes private final int mensaje;

    FalloMedio(@StringRes int mensaje) {
        this.mensaje = mensaje;
    }

    @StringRes
    public int getMensaje() { return mensaje; }

    /** Respuesta de una operación multimedia en segundo plano (como {@code Resultado}, con el motivo del fallo). */
    public interface AlTerminar<T> {
        void exito(T valor);

        void fallo(FalloMedio motivo);
    }

    /** Excepción con su motivo, para llevarlo desde dentro del procesado hasta el repositorio. */
    public static class Excepcion extends Exception {
        private final FalloMedio motivo;

        public Excepcion(FalloMedio motivo, String detalle) {
            super(detalle);
            this.motivo = motivo;
        }

        public Excepcion(FalloMedio motivo, String detalle, Throwable causa) {
            super(detalle, causa);
            this.motivo = motivo;
        }

        public FalloMedio getMotivo() { return motivo; }
    }

    /** El archivo no es del tipo esperado o el móvil no puede leerlo (RM-14, apartado 5.1 del diseño). */
    public static final class FormatoNoSoportadoException extends Excepcion {
        public FormatoNoSoportadoException(String detalle) {
            super(FORMATO_NO_SOPORTADO, detalle);
        }
    }
}
