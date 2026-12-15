package io.github.fernandocamo.trazo.inalambrico;

import androidx.annotation.Nullable;

/**
 * Máquina de estados de «compartir por Bluetooth» (RC-18). Java puro, sin Android: decide qué
 * transiciones son válidas y {@link BluetoothCompartir} solo hace lo que ella permite. Así un
 * evento que llega tarde (p. ej. el fin de la búsqueda cuando ya se está enviando) no puede dejar
 * la pantalla en un estado incoherente.
 *
 * <pre>
 *  EMISOR:   LISTO ─buscar→ BUSCANDO ─finBusqueda→ LISTO
 *            LISTO/BUSCANDO ─conectar→ CONECTANDO ─conectado→ TRANSFIRIENDO ─completado→ COMPLETADO
 *  RECEPTOR: LISTO ─escuchar→ ESPERANDO ─conectado→ TRANSFIRIENDO ─completado→ COMPLETADO
 *  Cualquier estado activo ─fallo→ ERROR · ─cancelar→ LISTO
 *  COMPLETADO/ERROR ─reiniciar→ LISTO
 *  Bluetooth apagado: APAGADO (─encendido→ LISTO). Sin Bluetooth: SIN_BLUETOOTH (final).
 * </pre>
 */
public final class MaquinaCompartir {

    public enum Rol { EMISOR, RECEPTOR }

    public enum Estado {
        SIN_BLUETOOTH, APAGADO, LISTO, BUSCANDO, ESPERANDO, CONECTANDO, TRANSFIRIENDO, COMPLETADO, ERROR;

        /** Hay una operación en marcha (se muestra el progreso y se puede cancelar). */
        public boolean activo() {
            return this == BUSCANDO || this == ESPERANDO || this == CONECTANDO || this == TRANSFIRIENDO;
        }
    }

    /** Por qué falló: cada motivo tiene su mensaje para el usuario. */
    public enum Motivo {
        /** El otro móvil no está esperando en «Recibir», está lejos o rechazó la vinculación. */
        NO_CONECTA,
        /** Se cortó a mitad. */
        CONEXION_PERDIDA,
        /** Llegó algo que no es una ruta de Trazo (o un GPX roto). */
        DATOS_NO_VALIDOS,
        /** El receptor no pudo guardar la ruta. */
        RECHAZADA,
        /** Nadie se conectó mientras se esperaba. */
        TIEMPO_AGOTADO,
        /** Se apagó el Bluetooth a mitad. */
        BLUETOOTH_APAGADO
    }

    private final Rol rol;
    private Estado estado;
    @Nullable private Motivo motivo;

    public MaquinaCompartir(Rol rol, boolean hayBluetooth, boolean encendido) {
        this.rol = rol;
        estado = !hayBluetooth ? Estado.SIN_BLUETOOTH : encendido ? Estado.LISTO : Estado.APAGADO;
    }

    public Rol getRol() { return rol; }
    public Estado getEstado() { return estado; }
    /** Motivo del último error (solo en {@link Estado#ERROR}). */
    /** Por qué falló (ERROR) o, en APAGADO, si se apagó a mitad de una conexión o búsqueda. */
    @Nullable public Motivo getMotivo() {
        return estado == Estado.ERROR || estado == Estado.APAGADO ? motivo : null;
    }

    public boolean encendido() {
        return pasar(estado == Estado.APAGADO, Estado.LISTO);
    }

    /** El Bluetooth se ha apagado: lo que estuviera en marcha falla. */
    public boolean apagado() {
        if (estado == Estado.SIN_BLUETOOTH || estado == Estado.APAGADO) return false;
        motivo = estado.activo() ? Motivo.BLUETOOTH_APAGADO : null;
        estado = Estado.APAGADO;
        return true;
    }

    public boolean buscar() {
        return pasar(rol == Rol.EMISOR && (estado == Estado.LISTO || estaTerminado()), Estado.BUSCANDO);
    }

    public boolean finBusqueda() {
        return pasar(estado == Estado.BUSCANDO, Estado.LISTO);
    }

    public boolean conectar() {
        return pasar(rol == Rol.EMISOR && (estado == Estado.LISTO || estado == Estado.BUSCANDO || estaTerminado()),
                Estado.CONECTANDO);
    }

    public boolean escuchar() {
        return pasar(rol == Rol.RECEPTOR && (estado == Estado.LISTO || estaTerminado()), Estado.ESPERANDO);
    }

    public boolean conectado() {
        return pasar(estado == Estado.CONECTANDO || estado == Estado.ESPERANDO, Estado.TRANSFIRIENDO);
    }

    /** COMPLETADO o ERROR: se puede empezar otra vez. */
    public boolean estaTerminado() {
        return estado == Estado.COMPLETADO || estado == Estado.ERROR;
    }

    public boolean completado() {
        return pasar(estado == Estado.TRANSFIRIENDO, Estado.COMPLETADO);
    }

    public boolean fallo(Motivo m) {
        if (!estado.activo()) return false;
        motivo = m;
        estado = Estado.ERROR;
        return true;
    }

    public boolean cancelar() {
        return pasar(estado.activo(), Estado.LISTO);
    }

    public boolean reiniciar() {
        return pasar(estaTerminado(), Estado.LISTO);
    }

    private boolean pasar(boolean permitido, Estado nuevo) {
        if (!permitido) return false;
        estado = nuevo;
        return true;
    }
}
