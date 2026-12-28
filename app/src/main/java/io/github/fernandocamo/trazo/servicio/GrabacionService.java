package io.github.fernandocamo.trazo.servicio;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.local.PuntoDao;
import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.data.repo.RutasRepositorio;
import io.github.fernandocamo.trazo.domain.AcumuladorRuta;
import io.github.fernandocamo.trazo.domain.CalculosRuta;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.permisos.GestorPermisos;
import io.github.fernandocamo.trazo.domain.AltimetroBarometrico;
import io.github.fernandocamo.trazo.multimedia.Sonidos;
import io.github.fernandocamo.trazo.sensores.Barometro;
import io.github.fernandocamo.trazo.sensores.Podometro;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/**
 * Grabación de la ruta (RF-06, RS-03): servicio en primer plano de tipo {@code location}, así
 * sigue grabando con la pantalla apagada sin pedir ACCESS_BACKGROUND_LOCATION.
 * <ul>
 *   <li>Un punto cada 5 s o 5 m; se descartan los de precisión peor que 30 m (RS-04).</li>
 *   <li>Al pausar se llama a {@code removeLocationUpdates} (RS-05, regla 6).</li>
 *   <li>Los puntos se guardan de 10 en 10, con los totales, mientras se graba (RP-03, RP-04).</li>
 *   <li>Pasos con el {@link Podometro} (RF-13): se registra al grabar y se libera al pausar, al
 *       finalizar y en {@code onDestroy} (regla 6: sensores de la grabación).</li>
 *   <li>Desnivel con el {@link Barometro} si el móvil lo tiene (RF-22); si no, con la altitud del
 *       GPS. Mismo ciclo de vida que el podómetro.</li>
 * </ul>
 * Se controla con intents ({@link #iniciar}, {@link #enviar}); el estado se publica en
 * {@link GrabacionEnCurso}. Todo corre en el hilo principal salvo la BD (repositorio).
 */
public class GrabacionService extends Service {

    public static final String ACCION_INICIAR = "io.github.fernandocamo.trazo.grabacion.INICIAR";
    public static final String ACCION_PAUSAR = "io.github.fernandocamo.trazo.grabacion.PAUSAR";
    public static final String ACCION_REANUDAR = "io.github.fernandocamo.trazo.grabacion.REANUDAR";
    public static final String ACCION_FINALIZAR = "io.github.fernandocamo.trazo.grabacion.FINALIZAR";

    static final long INTERVALO_MS = 5_000;
    static final float DISTANCIA_MINIMA_M = 5;
    /** RF-08: aviso al alejarse más de 100 m; se quita al volver a menos de 80 m (sin parpadeos). */
    static final double DISTANCIA_FUERA_DE_RUTA_M = 100;
    static final double DISTANCIA_VUELTA_A_RUTA_M = 80;
    /** La notificación se actualiza como mucho cada 10 s: no hace falta más y gasta menos. */
    private static final long REFRESCO_NOTIFICACION_MS = 10_000;

    private final Handler hiloPrincipal = new Handler(Looper.getMainLooper());
    private final GrabacionEnCurso compartido = GrabacionEnCurso.get();
    private final List<Punto> lote = new ArrayList<>(PuntoDao.TAMANO_LOTE);
    private final List<Punto> track = new ArrayList<>();

    private FusedLocationProviderClient ubicacion;
    private RutasRepositorio repositorio;
    private Podometro podometro;
    private Barometro barometro;
    /** RM-11: avisos cortos al iniciar, al finalizar y al salirse de la ruta. */
    private Sonidos sonidos;
    private AltimetroBarometrico altimetro = new AltimetroBarometrico();
    /** ¿Se mide el desnivel con el barómetro en esta grabación? */
    private boolean conBarometro;
    private int pasos;
    @Nullable private RutasRepositorio.GrabacionAbierta grabacion;
    private AcumuladorRuta acumulador = new AcumuladorRuta();
    private EstadoGrabacion estado = EstadoGrabacion.PARADA;
    private long acumuladoMs;
    private long inicioTramo;
    private long ultimaNotificacion;
    private boolean fueraDeRuta;

    private final LocationCallback alRecibirUbicacion = new LocationCallback() {
        @Override
        public void onLocationResult(@NonNull LocationResult resultado) {
            for (Location l : resultado.getLocations()) anadir(l);
        }
    };

    /** Cada segundo: el cronómetro de la pantalla avanza aunque no lleguen puntos. */
    private final Runnable reloj = new Runnable() {
        @Override
        public void run() {
            publicar();
            hiloPrincipal.postDelayed(this, 1_000);
        }
    };

    /** Arranca la grabación. Quien llama ya ha comprobado el permiso de ubicación precisa. */
    public static void iniciar(Context c) {
        ContextCompat.startForegroundService(c, new Intent(c, GrabacionService.class).setAction(ACCION_INICIAR));
    }

    /** Pausar, reanudar o finalizar una grabación en curso. */
    public static void enviar(Context c, String accion) {
        c.startService(new Intent(c, GrabacionService.class).setAction(accion));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        ubicacion = LocationServices.getFusedLocationProviderClient(this);
        repositorio = RutasRepositorio.getInstancia(this);
        podometro = new Podometro(this, nuevos -> {
            if (estado != EstadoGrabacion.GRABANDO) return;
            pasos += nuevos;
            publicar();
        });
        barometro = new Barometro(this, hPa -> {
            if (estado == EstadoGrabacion.GRABANDO) altimetro.anadir(hPa); // se publica con el reloj
        });
        sonidos = new Sonidos(this);
        Notificaciones.crearCanales(this);
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {
        String accion = intent == null ? null : intent.getAction();
        if (ACCION_INICIAR.equals(accion)) iniciarGrabacion();
        else if (ACCION_PAUSAR.equals(accion)) pausar();
        else if (ACCION_REANUDAR.equals(accion)) reanudar();
        else if (ACCION_FINALIZAR.equals(accion)) finalizar();
        if (estado == EstadoGrabacion.PARADA && grabacion == null) stopSelf(startId);
        // Si el sistema mata el proceso no se reinicia solo: lo grabado ya está guardado (RP-04).
        return START_NOT_STICKY;
    }

    private void iniciarGrabacion() {
        if (estado != EstadoGrabacion.PARADA) return;
        if (!GestorPermisos.tieneUbicacionPrecisa(this)) return; // sin permiso no se puede iniciar un FGS de ubicación
        acumulador = new AcumuladorRuta();
        altimetro = new AltimetroBarometrico();
        // La fuente del desnivel se elige al iniciar: no se mezclan las dos en una misma ruta.
        conBarometro = Barometro.disponible(this);
        track.clear();
        lote.clear();
        acumuladoMs = 0;
        pasos = 0;
        inicioTramo = SystemClock.elapsedRealtime();
        fueraDeRuta = false;
        estado = EstadoGrabacion.GRABANDO;
        if (!entrarEnPrimerPlano()) {
            estado = EstadoGrabacion.PARADA;
            return;
        }
        long ahora = System.currentTimeMillis();
        String nombre = getString(R.string.grabacion_nombre_por_defecto,
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(ahora)));
        grabacion = repositorio.abrirGrabacion(nombre, compartido.getIdRutaSeguida(), ahora);
        compartido.grabacion = grabacion;
        sonidos.tocar(Sonidos.Aviso.INICIO);
        compartido.track.setValue(new ArrayList<>(track));
        compartido.fueraDeRuta.setValue(false);
        pedirUbicaciones();
        registrarSensores();
        hiloPrincipal.post(reloj);
    }

    private boolean entrarEnPrimerPlano() {
        try {
            int tipo = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION : 0;
            ServiceCompat.startForeground(this, Notificaciones.ID_GRABACION, notificacion(), tipo);
            return true;
        } catch (RuntimeException e) { // p. ej. ForegroundServiceStartNotAllowedException o SecurityException
            Registro.error("No se puede iniciar el servicio en primer plano", e);
            stopSelf();
            return false;
        }
    }

    private void pausar() {
        if (estado != EstadoGrabacion.GRABANDO) return;
        acumuladoMs += SystemClock.elapsedRealtime() - inicioTramo;
        estado = EstadoGrabacion.PAUSADA;
        quitarUbicaciones();
        liberarSensores();
        acumulador.cortarTramo();
        altimetro.cortarTramo();
        publicar();
        actualizarNotificacion(true);
    }

    private void reanudar() {
        if (estado != EstadoGrabacion.PAUSADA) return;
        inicioTramo = SystemClock.elapsedRealtime();
        estado = EstadoGrabacion.GRABANDO;
        pedirUbicaciones();
        registrarSensores();
        publicar();
        actualizarNotificacion(true);
    }

    private void finalizar() {
        if (estado == EstadoGrabacion.PARADA || grabacion == null) return;
        EstadisticasGrabacion totales = totales();
        estado = EstadoGrabacion.PARADA;
        sonidos.tocar(Sonidos.Aviso.FIN);
        quitarUbicaciones();
        liberarSensores();
        hiloPrincipal.removeCallbacks(reloj);
        repositorio.cerrarGrabacion(grabacion, lote, totales, new Resultado<>() {
            @Override
            public void exito(@Nullable Long id) {
                compartido.terminada.postValue(new Evento<>(id));
            }

            @Override
            public void error() {
                compartido.terminada.postValue(new Evento<>(GrabacionEnCurso.ERROR_AL_GUARDAR));
            }
        });
        grabacion = null;
        lote.clear();
        reiniciarEstadoCompartido();
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @SuppressLint("MissingPermission") // comprobado justo antes
    private void pedirUbicaciones() {
        if (!GestorPermisos.tieneUbicacionPrecisa(this)) return;
        LocationRequest peticion = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_MS)
                .setMinUpdateIntervalMillis(INTERVALO_MS)
                .setMinUpdateDistanceMeters(DISTANCIA_MINIMA_M)
                .build();
        ubicacion.requestLocationUpdates(peticion, alRecibirUbicacion, Looper.getMainLooper());
        Registro.aviso("Ubicación: requestLocationUpdates");
    }

    private void quitarUbicaciones() {
        ubicacion.removeLocationUpdates(alRecibirUbicacion);
        Registro.aviso("Ubicación: removeLocationUpdates");
    }

    private void anadir(Location l) {
        if (estado != EstadoGrabacion.GRABANDO) return;
        Punto p = new Punto(l.getLatitude(), l.getLongitude(),
                l.hasAltitude() ? l.getAltitude() : null,
                l.hasAccuracy() ? (double) l.getAccuracy() : null,
                l.getTime());
        if (!acumulador.anadir(p)) return; // precisión peor que 30 m (RS-04)
        track.add(p);
        lote.add(p);
        if (lote.size() >= PuntoDao.TAMANO_LOTE && grabacion != null) {
            repositorio.guardarLote(grabacion, lote, totales());
            lote.clear();
        }
        comprobarDesvio(p);
        compartido.track.setValue(new ArrayList<>(track));
        publicar();
    }

    /** RF-08: si se sigue una ruta con trazado, avisa al alejarse más de 100 m. */
    private void comprobarDesvio(Punto p) {
        List<Punto> trazado = compartido.getTrazadoSeguido();
        if (trazado.isEmpty()) return;
        double distancia = CalculosRuta.distanciaATrazadoM(p.getLat(), p.getLon(), trazado);
        if (!fueraDeRuta && distancia > DISTANCIA_FUERA_DE_RUTA_M) {
            fueraDeRuta = true;
            compartido.fueraDeRuta.setValue(true);
            sonidos.tocar(Sonidos.Aviso.DESVIO);
            Notificaciones.avisarFueraDeRuta(this, (int) Math.round(distancia));
        } else if (fueraDeRuta && distancia < DISTANCIA_VUELTA_A_RUTA_M) {
            fueraDeRuta = false;
            compartido.fueraDeRuta.setValue(false);
            Notificaciones.quitarAvisoFueraDeRuta(this);
        }
    }

    private long duracionMs() {
        return acumuladoMs + (estado == EstadoGrabacion.GRABANDO ? SystemClock.elapsedRealtime() - inicioTramo : 0);
    }

    /** Sensores de la grabación (regla 6): se registran al iniciar o reanudar. */
    private void registrarSensores() {
        compartido.fuentePasos.setValue(podometro.registrar());
        if (conBarometro && !barometro.registrar()) conBarometro = false;
    }

    /** Se liberan al pausar, al finalizar y en onDestroy. */
    private void liberarSensores() {
        podometro.liberar();
        barometro.liberar();
    }

    private EstadisticasGrabacion totales() {
        double subida = conBarometro ? altimetro.getSubidaM() : acumulador.getSubidaM();
        double bajada = conBarometro ? altimetro.getBajadaM() : acumulador.getBajadaM();
        return new EstadisticasGrabacion(acumulador.getDistanciaM(), duracionMs(), subida, bajada, pasos);
    }

    private void publicar() {
        compartido.estado.setValue(estado);
        compartido.estadisticas.setValue(totales());
        actualizarNotificacion(false);
    }

    private Notification notificacion() {
        return Notificaciones.grabacion(this, estado, totales());
    }

    @SuppressLint("MissingPermission") // sin permiso de notificaciones, notify() no muestra nada y no falla
    private void actualizarNotificacion(boolean ya) {
        long ahora = SystemClock.elapsedRealtime();
        if (estado == EstadoGrabacion.PARADA || (!ya && ahora - ultimaNotificacion < REFRESCO_NOTIFICACION_MS)) return;
        ultimaNotificacion = ahora;
        if (Notificaciones.puedeNotificar(this)) {
            NotificationManagerCompat.from(this).notify(Notificaciones.ID_GRABACION, notificacion());
        }
    }

    private void reiniciarEstadoCompartido() {
        compartido.grabacion = null;
        compartido.estado.setValue(EstadoGrabacion.PARADA);
        compartido.estadisticas.setValue(EstadisticasGrabacion.CERO);
        compartido.track.setValue(new ArrayList<>());
        compartido.fueraDeRuta.setValue(false);
        Notificaciones.quitarAvisoFueraDeRuta(this);
    }

    /**
     * Si el servicio se destruye sin finalizar (el usuario fuerza la detención o revoca el permiso),
     * se guarda lo que quedaba pendiente: la ruta aparece en Mis rutas hasta el último punto.
     */
    @Override
    public void onDestroy() {
        quitarUbicaciones();
        liberarSensores();
        sonidos.liberar(); // espera a que acabe el sonido de fin antes de liberar el SoundPool (RM-18)
        hiloPrincipal.removeCallbacks(reloj);
        if (grabacion != null) {
            repositorio.guardarLote(grabacion, lote, totales());
            grabacion = null;
            estado = EstadoGrabacion.PARADA;
            reiniciarEstadoCompartido();
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // se controla con intents y se observa con GrabacionEnCurso
    }
}
