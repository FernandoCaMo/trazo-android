package io.github.fernandocamo.trazo.sensores;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import io.github.fernandocamo.trazo.data.repo.Registro;

/** Sensor de luz ambiente (RS-11) para el mapa nocturno. Se registra en onResume y se libera en onPause. */
public final class SensorLuz implements SensorEventListener {

    public interface Oyente {
        void alCambiarLuz(float lux);
    }

    private final SensorManager sensores;
    private final Oyente oyente;
    private boolean registrado;

    public SensorLuz(Context contexto, Oyente oyente) {
        this.sensores = contexto.getSystemService(SensorManager.class);
        this.oyente = oyente;
    }

    public static boolean disponible(Context c) {
        SensorManager s = c.getSystemService(SensorManager.class);
        return s != null && s.getDefaultSensor(Sensor.TYPE_LIGHT) != null;
    }

    public boolean registrar() {
        if (registrado) return true;
        Sensor luz = sensores.getDefaultSensor(Sensor.TYPE_LIGHT);
        registrado = luz != null && sensores.registerListener(this, luz, SensorManager.SENSOR_DELAY_NORMAL);
        Registro.info("Sensor de luz: " + (registrado ? "registrado" : "no disponible"));
        return registrado;
    }

    public void liberar() {
        if (!registrado) return;
        sensores.unregisterListener(this);
        registrado = false;
        Registro.info("Sensor de luz: liberado");
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        oyente.alCambiarLuz(e.values[0]);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int precision) { }
}
