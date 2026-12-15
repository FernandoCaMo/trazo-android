package io.github.fernandocamo.trazo.inalambrico;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Estado;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Motivo;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Rol;

/**
 * Enviar o recibir una ruta por Bluetooth clásico (RFCOMM), sin Internet (RF-15, RC-14 a RC-19).
 * <ul>
 *   <li>El receptor abre un servicio RFCOMM con el UUID de Trazo y espera ({@link #escuchar}).</li>
 *   <li>El emisor elige un dispositivo (vinculado o encontrado al buscar) y se conecta a ese
 *       servicio ({@link #enviar}). Si no están vinculados, Android pide vincularlos en los dos
 *       móviles (conexión segura).</li>
 *   <li>Se envía el GPX con {@link ProtocoloRuta} y el receptor confirma si lo guardó.</li>
 * </ul>
 * Las operaciones que bloquean (conectar, aceptar, leer) van en un hilo propio; los cambios de
 * estado se hacen siempre en el hilo principal a través de {@link MaquinaCompartir}, y se publican
 * con LiveData. Cancelar cierra los sockets, lo que desbloquea el hilo.
 * Vive en un ViewModel (sobrevive al girar la pantalla) y se cierra en {@code onCleared}.
 */
public final class BluetoothCompartir {

    /** UUID del servicio RFCOMM de Trazo (generado para la app: solo hablan entre sí dos Trazo). */
    public static final UUID SERVICIO = UUID.fromString("cb74706f-81d2-4006-b322-eefba4e2a699");
    private static final String NOMBRE_SERVICIO = "Trazo";
    /** Lo que el receptor espera a que alguien se conecte (lo mismo que dura la visibilidad). */
    public static final int ESPERA_RECEPTOR_S = 120;
    /** Si el receptor no confirma en este tiempo, se corta. */
    private static final long ESPERA_CONFIRMACION_MS = 30_000;

    /** Guarda la ruta recibida y responde si se pudo (lo implementa el repositorio). */
    public interface Guardado {
        void guardar(byte[] gpx, AlGuardar alGuardar);
    }

    public interface AlGuardar {
        void alGuardar(@Nullable String nombreRuta);
    }

    /** Un dispositivo de la lista del emisor. */
    public static final class Dispositivo {
        public final String direccion;
        @Nullable public final String nombre;
        public final boolean vinculado;

        Dispositivo(String direccion, @Nullable String nombre, boolean vinculado) {
            this.direccion = direccion;
            this.nombre = nombre;
            this.vinculado = vinculado;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Dispositivo)) return false;
            Dispositivo d = (Dispositivo) o;
            return direccion.equals(d.direccion) && vinculado == d.vinculado
                    && (nombre == null ? d.nombre == null : nombre.equals(d.nombre));
        }

        @Override
        public int hashCode() {
            return direccion.hashCode();
        }
    }

    /** Lo que muestra la pantalla. */
    public static final class Situacion {
        public final Estado estado;
        @Nullable public final Motivo motivo;
        /** Nombre del otro móvil (al conectar) o de la ruta recibida (al completar). */
        @Nullable public final String detalle;

        Situacion(Estado estado, @Nullable Motivo motivo, @Nullable String detalle) {
            this.estado = estado;
            this.motivo = motivo;
            this.detalle = detalle;
        }
    }

    private final Context contexto;
    @Nullable private final BluetoothAdapter adaptador;
    private final MaquinaCompartir maquina;
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();
    private final MutableLiveData<Situacion> situacion = new MutableLiveData<>();
    private final MutableLiveData<List<Dispositivo>> dispositivos = new MutableLiveData<>(Collections.emptyList());
    private final Map<String, Dispositivo> encontrados = new LinkedHashMap<>();
    /** Cada operación tiene su turno: lo que llega de una operación cancelada se descarta. */
    private int turno;
    @Nullable private volatile Closeable socketAbierto;
    @Nullable private String detalle;
    private boolean receptorRegistrado;

    private final BroadcastReceiver receptorSistema = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent intent) {
            String accion = intent.getAction();
            if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(accion)) {
                int e = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
                if (e == BluetoothAdapter.STATE_ON && maquina.encendido()) {
                    actualizarVinculados();
                    publicar();
                } else if (e == BluetoothAdapter.STATE_TURNING_OFF || e == BluetoothAdapter.STATE_OFF) {
                    if (maquina.apagado()) {
                        detenerTodo();
                        publicar();
                    }
                }
            } else if (BluetoothDevice.ACTION_FOUND.equals(accion)) {
                BluetoothDevice d = extraDispositivo(intent);
                if (d != null) anadir(d, false);
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(accion)) {
                if (maquina.finBusqueda()) publicar();
            }
        }
    };

    public BluetoothCompartir(Context contexto, Rol rol) {
        this.contexto = contexto.getApplicationContext();
        BluetoothManager gestor = this.contexto.getSystemService(BluetoothManager.class);
        adaptador = gestor == null ? null : gestor.getAdapter();
        maquina = new MaquinaCompartir(rol, adaptador != null, adaptador != null && adaptador.isEnabled());
        IntentFilter filtro = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        filtro.addAction(BluetoothDevice.ACTION_FOUND);
        filtro.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        if (adaptador != null) {
            // FOUND y DISCOVERY_FINISHED las envía el módulo de Bluetooth (com.android.bluetooth, otro
            // UID), no system_server: con RECEIVER_NOT_EXPORTED no llegan (comprobado en Android 16).
            // Son difusiones protegidas, que solo puede enviar el sistema, así que exportarlo es seguro.
            ContextCompat.registerReceiver(this.contexto, receptorSistema, filtro, ContextCompat.RECEIVER_EXPORTED);
            receptorRegistrado = true;
        }
        publicar();
    }

    public LiveData<Situacion> getSituacion() { return situacion; }
    public LiveData<List<Dispositivo>> getDispositivos() { return dispositivos; }
    public Rol getRol() { return maquina.getRol(); }

    /** ¿Tiene el móvil Bluetooth? */
    public static boolean disponible(Context c) {
        return c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH);
    }

    /**
     * Permisos peligrosos que hacen falta (RPM-07: solo los de esta función):
     * <ul>
     *   <li>Android 12+: CONNECT siempre; SCAN para buscar (emisor); ADVERTISE para hacerse visible (receptor).</li>
     *   <li>Android 11 o anterior: BLUETOOTH y BLUETOOTH_ADMIN son normales, pero buscar dispositivos
     *       exige ACCESS_FINE_LOCATION.</li>
     * </ul>
     */
    public static String[] permisosNecesarios(Rol rol, boolean paraBuscar) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (rol == Rol.RECEPTOR) {
                return new String[] {Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE};
            }
            return paraBuscar
                    ? new String[] {Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}
                    : new String[] {Manifest.permission.BLUETOOTH_CONNECT};
        }
        return rol == Rol.EMISOR && paraBuscar
                ? new String[] {Manifest.permission.ACCESS_FINE_LOCATION} : new String[0];
    }

    public static boolean tienePermisos(Context c, Rol rol, boolean paraBuscar) {
        for (String p : permisosNecesarios(rol, paraBuscar)) {
            if (ContextCompat.checkSelfPermission(c, p) != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }

    /** Nombre de este móvil tal como lo verá el otro (para que el receptor sepa cuál elegir). */
    @SuppressLint("MissingPermission") // comprobado con tienePermisos
    @Nullable
    public String nombrePropio() {
        if (adaptador == null || !tienePermisos(contexto, Rol.RECEPTOR, false) && !tienePermisos(contexto, Rol.EMISOR, false)) {
            return null;
        }
        try {
            return adaptador.getName();
        } catch (SecurityException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- Emisor

    /** Lista los dispositivos vinculados (necesita CONNECT en Android 12+). */
    @SuppressLint("MissingPermission")
    public void actualizarVinculados() {
        if (adaptador == null || !adaptador.isEnabled() || !tienePermisos(contexto, Rol.EMISOR, false)) return;
        try {
            Set<BluetoothDevice> vinculados = adaptador.getBondedDevices();
            for (BluetoothDevice d : vinculados) anadir(d, true);
        } catch (SecurityException e) {
            Registro.error("Sin permiso para ver los vinculados", e);
        }
    }

    @SuppressLint("MissingPermission")
    private void anadir(BluetoothDevice d, boolean vinculado) {
        String nombre;
        boolean yaVinculado = vinculado;
        try {
            nombre = d.getName();
            yaVinculado = vinculado || d.getBondState() == BluetoothDevice.BOND_BONDED;
        } catch (SecurityException e) {
            nombre = null;
        }
        encontrados.put(d.getAddress(), new Dispositivo(d.getAddress(), nombre, yaVinculado));
        List<Dispositivo> lista = new ArrayList<>(encontrados.values());
        // Primero los vinculados, después los encontrados; dentro, por orden de llegada.
        Collections.sort(lista, (a, b) -> Boolean.compare(b.vinculado, a.vinculado));
        dispositivos.setValue(lista);
    }

    /** Busca dispositivos cercanos (unos 12 s). Necesita SCAN (o la ubicación en Android ≤ 11). */
    @SuppressLint("MissingPermission")
    public void buscar() {
        if (adaptador == null || !maquina.buscar()) return;
        try {
            if (adaptador.isDiscovering()) adaptador.cancelDiscovery();
            if (!adaptador.startDiscovery()) maquina.finBusqueda();
        } catch (SecurityException e) {
            Registro.error("Sin permiso para buscar", e);
            maquina.finBusqueda();
        }
        Registro.info("Bluetooth: búsqueda iniciada");
        publicar();
    }

    /** Se conecta al dispositivo elegido y le envía la ruta. */
    @SuppressLint("MissingPermission")
    public void enviar(Dispositivo elegido, byte[] gpx) {
        if (adaptador == null || !maquina.conectar()) return;
        detalle = elegido.nombre != null ? elegido.nombre : elegido.direccion;
        pararBusqueda();
        publicar();
        int miTurno = ++turno;
        BluetoothDevice dispositivo = adaptador.getRemoteDevice(elegido.direccion);
        hilo.execute(() -> {
            boolean conectado = false;
            try (BluetoothSocket socket = dispositivo.createRfcommSocketToServiceRecord(SERVICIO)) {
                socketAbierto = socket;
                socket.connect(); // bloquea; si no están vinculados, Android pide vincular
                conectado = true;
                enPrincipal(miTurno, () -> {
                    if (maquina.conectado()) publicar();
                });
                ProtocoloRuta.enviar(socket.getOutputStream(), gpx);
                Runnable vigilante = () -> cerrar(socket); // sin confirmación, se corta
                principal.postDelayed(vigilante, ESPERA_CONFIRMACION_MS);
                boolean guardada = ProtocoloRuta.leerConfirmacion(socket.getInputStream());
                principal.removeCallbacks(vigilante);
                Registro.info("Bluetooth: ruta enviada, confirmada = " + guardada);
                enPrincipal(miTurno, () -> {
                    if (guardada ? maquina.completado() : maquina.fallo(Motivo.RECHAZADA)) publicar();
                });
            } catch (IOException | SecurityException e) {
                Registro.error("Bluetooth: fallo al enviar", e);
                Motivo m = conectado ? Motivo.CONEXION_PERDIDA : Motivo.NO_CONECTA;
                enPrincipal(miTurno, () -> {
                    if (maquina.fallo(m)) publicar();
                });
            } finally {
                socketAbierto = null;
            }
        });
    }

    // ---------------------------------------------------------------- Receptor

    /** Abre el servicio RFCOMM y espera una ruta. Necesita CONNECT en Android 12+. */
    @SuppressLint("MissingPermission")
    public void escuchar(Guardado guardado) {
        if (adaptador == null || !maquina.escuchar()) return;
        detalle = null;
        publicar();
        int miTurno = ++turno;
        hilo.execute(() -> {
            BluetoothSocket socket = null;
            boolean conectado = false;
            try {
                try (BluetoothServerSocket servidor =
                             adaptador.listenUsingRfcommWithServiceRecord(NOMBRE_SERVICIO, SERVICIO)) {
                    socketAbierto = servidor;
                    Registro.info("Bluetooth: esperando una ruta");
                    socket = servidor.accept(ESPERA_RECEPTOR_S * 1000); // solo una conexión
                }
                socketAbierto = socket;
                conectado = true;
                String otro = nombreDe(socket.getRemoteDevice());
                enPrincipal(miTurno, () -> {
                    detalle = otro;
                    if (maquina.conectado()) publicar();
                });
                byte[] gpx = ProtocoloRuta.recibir(socket.getInputStream());
                BluetoothSocket abierto = socket;
                guardado.guardar(gpx, nombreRuta -> {
                    try {
                        hilo.execute(() -> responder(miTurno, abierto, nombreRuta));
                    } catch (RejectedExecutionException e) { // la pantalla ya se cerró
                        cerrar(abierto);
                    }
                });
                socket = null; // lo cierra responder
            } catch (ProtocoloRuta.FormatoNoValidoException e) {
                Registro.error("Bluetooth: datos no válidos", e);
                confirmarSinCerrar(socket, false);
                enPrincipal(miTurno, () -> {
                    if (maquina.fallo(Motivo.DATOS_NO_VALIDOS)) publicar();
                });
            } catch (IOException | SecurityException e) {
                Registro.error("Bluetooth: fallo al recibir", e);
                Motivo m = conectado ? Motivo.CONEXION_PERDIDA : Motivo.TIEMPO_AGOTADO;
                enPrincipal(miTurno, () -> {
                    if (maquina.fallo(m)) publicar();
                });
            } finally {
                if (socket != null) cerrar(socket);
                if (socket != null || !conectado) socketAbierto = null;
            }
        });
    }

    /** En el hilo de Bluetooth: confirma al emisor y termina. */
    private void responder(int miTurno, BluetoothSocket socket, @Nullable String nombreRuta) {
        confirmarSinCerrar(socket, nombreRuta != null);
        Runnable vigilante = () -> cerrar(socket);
        principal.postDelayed(vigilante, ESPERA_CONFIRMACION_MS);
        try {
            // Se da tiempo a que salga la confirmación: el emisor cierra al leerla.
            socket.getInputStream().read();
        } catch (IOException ignorada) {
            // el emisor ya ha cerrado: es lo esperado
        }
        principal.removeCallbacks(vigilante);
        cerrar(socket);
        socketAbierto = null;
        enPrincipal(miTurno, () -> {
            boolean cambio;
            if (nombreRuta != null) {
                detalle = nombreRuta;
                cambio = maquina.completado();
            } else {
                cambio = maquina.fallo(Motivo.DATOS_NO_VALIDOS);
            }
            if (cambio) publicar();
        });
    }

    private static void confirmarSinCerrar(@Nullable BluetoothSocket socket, boolean guardada) {
        if (socket == null) return;
        try {
            ProtocoloRuta.confirmar(socket.getOutputStream(), guardada);
        } catch (IOException e) {
            Registro.error("Bluetooth: no se pudo confirmar", e);
        }
    }

    // ---------------------------------------------------------------- Comunes

    /** Cancela lo que esté en marcha (búsqueda, espera, conexión o envío). */
    public void cancelar() {
        if (!maquina.cancelar()) return;
        detenerTodo();
        Registro.info("Bluetooth: cancelado");
        publicar();
    }

    /** Tras completar o fallar, para volver a empezar. */
    public void reiniciar() {
        if (maquina.reiniciar()) publicar();
    }

    /** Libera todo: lo llama el ViewModel en onCleared. */
    public void cerrar() {
        maquina.cancelar();
        detenerTodo();
        if (receptorRegistrado) {
            contexto.unregisterReceiver(receptorSistema);
            receptorRegistrado = false;
        }
        hilo.shutdownNow();
        Registro.info("Bluetooth: liberado");
    }

    private void detenerTodo() {
        turno++;
        pararBusqueda();
        Closeable abierto = socketAbierto;
        if (abierto != null) cerrar(abierto); // desbloquea connect/accept/read en el hilo
        socketAbierto = null;
    }

    @SuppressLint("MissingPermission")
    private void pararBusqueda() {
        if (adaptador == null) return;
        try {
            if (adaptador.isDiscovering()) adaptador.cancelDiscovery();
        } catch (SecurityException ignorada) {
            // sin permiso de búsqueda no puede haber una búsqueda en marcha
        }
    }

    private void enPrincipal(int miTurno, Runnable accion) {
        principal.post(() -> {
            if (miTurno == turno) accion.run();
        });
    }

    private void publicar() {
        Estado e = maquina.getEstado();
        situacion.setValue(new Situacion(e, maquina.getMotivo(),
                e == Estado.TRANSFIRIENDO || e == Estado.CONECTANDO || e == Estado.COMPLETADO ? detalle : null));
    }

    @SuppressLint("MissingPermission")
    @Nullable
    private static String nombreDe(BluetoothDevice d) {
        try {
            String n = d.getName();
            return n != null ? n : d.getAddress();
        } catch (SecurityException e) {
            return d.getAddress();
        }
    }

    @Nullable
    @SuppressWarnings("deprecation")
    private static BluetoothDevice extraDispositivo(@NonNull Intent intent) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class)
                : intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
    }

    private static void cerrar(Closeable c) {
        try {
            c.close();
        } catch (IOException ignorada) {
            // ya estaba cerrado
        }
    }
}
