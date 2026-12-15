package io.github.fernandocamo.trazo.sensores;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.domain.ContadorPasos;
import io.github.fernandocamo.trazo.domain.DetectorPasos;

/**
 * Pasos de la grabación (RF-13, RS-07, RS-08). Vive en {@code GrabacionService} (regla 6: es el
 * único sensor que no va con onResume/onPause, porque cuenta con la pantalla apagada). Se
 * registra al iniciar o reanudar y se libera al pausar, al finalizar y en {@code onDestroy}.
 * <ul>
 *   <li>{@link Fuente#CONTADOR}: el podómetro del sistema (TYPE_STEP_COUNTER). Desde Android 10
 *       necesita ACTIVITY_RECOGNITION. Gasta muy poco: lo cuenta un chip aparte.</li>
 *   <li>{@link Fuente#ACELEROMETRO}: sin podómetro o sin permiso, pasos estimados con el
 *       acelerómetro ({@link DetectorPasos}); los eventos se agrupan cada 2 s para gastar menos.</li>
 *   <li>{@link Fuente#NINGUNA}: ni lo uno ni lo otro; la pantalla muestra «—».</li>
 * </ul>
 */
public final class Podometro implements SensorEventListener {

    public enum Fuente { CONTADOR, ACELEROMETRO, NINGUNA }

    public interface AlContar {
        void alContar(int pasosNuevos);
    }

    /** Agrupar eventos (si el chip lo admite): el procesador duerme entre lotes. */
    private static final int LATENCIA_MAXIMA_US = 2_000_000;

    private final SensorManager sensores;
    private final Context contexto;
    private final AlContar alContar;
    private final ContadorPasos contador = new ContadorPasos();
    private final DetectorPasos detector = new DetectorPasos();
    private Fuente fuente = Fuente.NINGUNA;
    private boolean registrado;

    public Podometro(Context contexto, AlContar alContar) {
        this.contexto = contexto.getApplicationContext();
        this.sensores = contexto.getSystemService(SensorManager.class);
        this.alContar = alContar;
    }

    /** ¿Tiene el móvil podómetro? (para decidir si pedir el permiso de actividad física) */
    public static boolean tieneContador(Context c) {
        SensorManager s = c.getSystemService(SensorManager.class);
        return s != null && s.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null;
    }

    public static boolean tienePermiso(Context c) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** La fuente que se usaría ahora mismo. */
    public static Fuente fuenteDisponible(Context c) {
        SensorManager s = c.getSystemService(SensorManager.class);
        if (s == null) return Fuente.NINGUNA;
        if (s.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null && tienePermiso(c)) return Fuente.CONTADOR;
        if (s.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null) return Fuente.ACELEROMETRO;
        return Fuente.NINGUNA;
    }

    /** Empieza (o sigue tras una pausa) a contar. Devuelve la fuente usada. */
    public Fuente registrar() {
        if (registrado) return fuente;
        fuente = fuenteDisponible(contexto);
        @Nullable Sensor sensor = null;
        if (fuente == Fuente.CONTADOR) {
            sensor = sensores.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            contador.cortarTramo(); // la primera lectura es la base
        } else if (fuente == Fuente.ACELEROMETRO) {
            sensor = sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
        if (sensor != null) {
            int periodo = fuente == Fuente.CONTADOR ? SensorManager.SENSOR_DELAY_NORMAL : SensorManager.SENSOR_DELAY_GAME;
            registrado = sensores.registerListener(this, sensor, periodo, LATENCIA_MAXIMA_US);
            if (!registrado) fuente = Fuente.NINGUNA;
        }
        Registro.info("Sensor podómetro (" + fuente + "): " + (registrado ? "registrado" : "no disponible"));
        return fuente;
    }

    public void liberar() {
        if (!registrado) return;
        sensores.unregisterListener(this);
        registrado = false;
        Registro.info("Sensor podómetro (" + fuente + "): liberado");
    }

    public Fuente getFuente() {
        return fuente;
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            int nuevos = contador.anadirLectura(e.values[0]);
            if (nuevos > 0) alContar.alContar(nuevos);
        } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            if (detector.anadir(e.values[0], e.values[1], e.values[2], e.timestamp)) alContar.alContar(1);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int precision) { }
}
