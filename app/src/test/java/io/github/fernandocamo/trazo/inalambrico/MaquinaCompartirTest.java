package io.github.fernandocamo.trazo.inalambrico;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Estado;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Motivo;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Rol;

public class MaquinaCompartirTest {

    @Test
    public void estadoInicialSegunElBluetooth() {
        assertEquals(Estado.SIN_BLUETOOTH, new MaquinaCompartir(Rol.EMISOR, false, false).getEstado());
        assertEquals(Estado.APAGADO, new MaquinaCompartir(Rol.EMISOR, true, false).getEstado());
        assertEquals(Estado.LISTO, new MaquinaCompartir(Rol.EMISOR, true, true).getEstado());
    }

    @Test
    public void envioCompleto() {
        MaquinaCompartir m = new MaquinaCompartir(Rol.EMISOR, true, true);
        assertTrue(m.buscar());
        assertTrue(m.conectar()); // se elige un dispositivo sin esperar a que acabe la búsqueda
        assertFalse(m.finBusqueda()); // el fin de la búsqueda llega tarde: se ignora
        assertEquals(Estado.CONECTANDO, m.getEstado());
        assertTrue(m.conectado());
        assertTrue(m.completado());
        assertEquals(Estado.COMPLETADO, m.getEstado());
        assertTrue(m.reiniciar());
        assertEquals(Estado.LISTO, m.getEstado());
    }

    @Test
    public void recepcionCompleta() {
        MaquinaCompartir m = new MaquinaCompartir(Rol.RECEPTOR, true, true);
        assertFalse(m.buscar()); // el receptor no busca
        assertFalse(m.conectar());
        assertTrue(m.escuchar());
        assertTrue(m.conectado());
        assertEquals(Estado.TRANSFIRIENDO, m.getEstado());
        assertTrue(m.completado());
    }

    @Test
    public void elEmisorNoEscucha() {
        assertFalse(new MaquinaCompartir(Rol.EMISOR, true, true).escuchar());
    }

    @Test
    public void unFalloGuardaElMotivoYSePuedeReintentar() {
        MaquinaCompartir m = new MaquinaCompartir(Rol.EMISOR, true, true);
        m.conectar();
        assertTrue(m.fallo(Motivo.NO_CONECTA));
        assertEquals(Estado.ERROR, m.getEstado());
        assertEquals(Motivo.NO_CONECTA, m.getMotivo());
        assertFalse(m.fallo(Motivo.CONEXION_PERDIDA)); // ya no hay nada en marcha
        assertTrue(m.conectar()); // reintentar
        assertNull(m.getMotivo());
    }

    @Test
    public void cancelarVuelveAListoYNoAdmiteEventosTardios() {
        MaquinaCompartir m = new MaquinaCompartir(Rol.RECEPTOR, true, true);
        m.escuchar();
        assertTrue(m.cancelar());
        assertEquals(Estado.LISTO, m.getEstado());
        assertFalse(m.conectado()); // el socket cerrado al cancelar no debe pasar a TRANSFIRIENDO
        assertFalse(m.fallo(Motivo.CONEXION_PERDIDA));
        assertFalse(m.cancelar());
    }

    @Test
    public void apagarElBluetoothAMitadEsUnFallo() {
        MaquinaCompartir m = new MaquinaCompartir(Rol.EMISOR, true, true);
        m.conectar();
        m.conectado();
        assertTrue(m.apagado());
        assertEquals(Estado.APAGADO, m.getEstado());
        assertEquals(Motivo.BLUETOOTH_APAGADO, m.getMotivo()); // se cortó a mitad
        assertFalse(m.conectar());
        assertTrue(m.encendido());
        assertEquals(Estado.LISTO, m.getEstado());
        assertNull(m.getMotivo());
        // Apagado sin nada en marcha: no hay nada que explicar.
        assertTrue(m.apagado());
        assertNull(m.getMotivo());
    }

    @Test
    public void sinBluetoothNoHayTransiciones() {
        MaquinaCompartir m = new MaquinaCompartir(Rol.EMISOR, false, false);
        assertFalse(m.encendido());
        assertFalse(m.apagado());
        assertFalse(m.buscar());
        assertFalse(m.conectar());
        assertEquals(Estado.SIN_BLUETOOTH, m.getEstado());
    }

    @Test
    public void soloLosEstadosEnMarchaSonActivos() {
        assertTrue(Estado.BUSCANDO.activo());
        assertTrue(Estado.ESPERANDO.activo());
        assertTrue(Estado.CONECTANDO.activo());
        assertTrue(Estado.TRANSFIRIENDO.activo());
        assertFalse(Estado.LISTO.activo());
        assertFalse(Estado.COMPLETADO.activo());
        assertFalse(Estado.ERROR.activo());
    }
}
