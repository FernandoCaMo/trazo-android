package io.github.fernandocamo.trazo.sensores;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Surface;

import androidx.annotation.Nullable;

import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.domain.FiltroAngulo;
import io.github.fernandocamo.trazo.domain.Orientacion;

/**
 * Brújula para «Volver al inicio» (RF-14, RS-09, RS-10). Usa el vector de rotación
 * (TYPE_ROTATION_VECTOR, que el sistema fusiona con giroscopio y magnetómetro); si no lo hay,
 * acelerómetro + magnetómetro. El azimut se filtra ({@link FiltroAngulo}) y se corrige según el
 * giro de la pantalla. El magnetómetro se escucha también para saber si hay que calibrar (RS-10).
 * Se registra en onResume y se libera en onPause (regla 6).
 */
public final class Brujula implements SensorEventListener {

    public interface Oyente {
        /** Hacia dónde apunta la parte de arriba de la pantalla, en grados desde el norte magnético. */
        void alGirar(double azimutMagnetico);

        /** El magnetómetro informa de precisión baja o nula: hay que calibrar (mover en ocho). */
        void alCambiarCalibracion(boolean necesitaCalibrar);
    }

    private final SensorManager sensores;
    private final Oyente oyente;
    private final FiltroAngulo filtro = new FiltroAngulo();
    private final float[] rotacion = new float[9];
    private final float[] remapeada = new float[9];
    private final float[] orientacion = new float[3];
    @Nullable private float[] gravedad;
    @Nullable private float[] campo;
    private int giroPantalla = Surface.ROTATION_0;
    private boolean conVector;
    private boolean registrada;

    public Brujula(Context contexto, Oyente oyente) {
        this.sensores = contexto.getSystemService(SensorManager.class);
        this.oyente = oyente;
    }

    public static boolean disponible(Context c) {
        SensorManager s = c.getSystemService(SensorManager.class);
        return s != null && (s.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null
                || (s.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
                && s.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null));
    }

    /** @param giroPantalla {@code Display.getRotation()}: el azimut es el de la parte de arriba de la pantalla */
    public boolean registrar(int giroPantalla) {
        this.giroPantalla = giroPantalla;
        if (registrada) return true;
        filtro.reiniciar();
        Sensor vector = sensores.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        Sensor magnetometro = sensores.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        conVector = vector != null;
        if (conVector) {
            registrada = sensores.registerListener(this, vector, SensorManager.SENSOR_DELAY_UI);
        } else {
            Sensor acelerometro = sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            registrada = acelerometro != null && sensores.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_UI);
        }
        if (registrada && magnetometro != null) {
            sensores.registerListener(this, magnetometro, SensorManager.SENSOR_DELAY_UI);
        }
        Registro.info("Sensor brújula (" + (conVector ? "vector de rotación" : "acelerómetro + magnetómetro")
                + "): " + (registrada ? "registrada" : "no disponible"));
        return registrada;
    }

    public void liberar() {
        if (!registrada) return;
        sensores.unregisterListener(this);
        registrada = false;
        Registro.info("Sensor brújula: liberada");
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        switch (e.sensor.getType()) {
            case Sensor.TYPE_ROTATION_VECTOR:
                SensorManager.getRotationMatrixFromVector(rotacion, e.values);
                publicar();
                break;
            case Sensor.TYPE_ACCELEROMETER:
                gravedad = e.values.clone();
                if (campo != null && SensorManager.getRotationMatrix(rotacion, null, gravedad, campo)) publicar();
                break;
            case Sensor.TYPE_MAGNETIC_FIELD:
                campo = e.values.clone();
                break;
            default:
                break;
        }
    }

    private void publicar() {
        int ejeX;
        int ejeY;
        switch (giroPantalla) { // la «parte de arriba» cambia al girar la pantalla
            case Surface.ROTATION_90:
                ejeX = SensorManager.AXIS_Y;
                ejeY = SensorManager.AXIS_MINUS_X;
                break;
            case Surface.ROTATION_180:
                ejeX = SensorManager.AXIS_MINUS_X;
                ejeY = SensorManager.AXIS_MINUS_Y;
                break;
            case Surface.ROTATION_270:
                ejeX = SensorManager.AXIS_MINUS_Y;
                ejeY = SensorManager.AXIS_X;
                break;
            default:
                ejeX = SensorManager.AXIS_X;
                ejeY = SensorManager.AXIS_Y;
                break;
        }
        SensorManager.remapCoordinateSystem(rotacion, ejeX, ejeY, remapeada);
        SensorManager.getOrientation(remapeada, orientacion);
        double azimut = Orientacion.normalizar(Math.toDegrees(orientacion[0]));
        oyente.alGirar(filtro.filtrar(azimut));
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int precision) {
        if (sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            oyente.alCambiarCalibracion(precision == SensorManager.SENSOR_STATUS_UNRELIABLE
                    || precision == SensorManager.SENSOR_STATUS_ACCURACY_LOW);
        }
    }
}
