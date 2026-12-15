package io.github.fernandocamo.trazo.sensores;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import io.github.fernandocamo.trazo.data.repo.Registro;

/** Barómetro (RS-12): presión en hPa para medir el desnivel ({@code AltimetroBarometrico}). */
public final class Barometro implements SensorEventListener {

    public interface Oyente {
        void alMedirPresion(float hPa);
    }

    /** Agrupar lecturas: para el desnivel basta con unas cuantas por segundo, aunque lleguen juntas. */
    private static final int LATENCIA_MAXIMA_US = 5_000_000;

    private final SensorManager sensores;
    private final Oyente oyente;
    private boolean registrado;

    public Barometro(Context contexto, Oyente oyente) {
        this.sensores = contexto.getSystemService(SensorManager.class);
        this.oyente = oyente;
    }

    public static boolean disponible(Context c) {
        SensorManager s = c.getSystemService(SensorManager.class);
        return s != null && s.getDefaultSensor(Sensor.TYPE_PRESSURE) != null;
    }

    public boolean registrar() {
        if (registrado) return true;
        Sensor presion = sensores.getDefaultSensor(Sensor.TYPE_PRESSURE);
        registrado = presion != null
                && sensores.registerListener(this, presion, SensorManager.SENSOR_DELAY_NORMAL, LATENCIA_MAXIMA_US);
        Registro.info("Sensor barómetro: " + (registrado ? "registrado" : "no disponible"));
        return registrado;
    }

    public void liberar() {
        if (!registrado) return;
        sensores.unregisterListener(this);
        registrado = false;
        Registro.info("Sensor barómetro: liberado");
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        oyente.alMedirPresion(e.values[0]);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int precision) { }
}
