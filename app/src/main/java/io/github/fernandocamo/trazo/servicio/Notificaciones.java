package io.github.fernandocamo.trazo.servicio;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import io.github.fernandocamo.trazo.MainActivity;
import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/** Canales y notificaciones de la grabación (RS-03) y del aviso «fuera de la ruta» (RF-08). */
public final class Notificaciones {

    public static final String CANAL_GRABACION = "grabacion";
    public static final String CANAL_AVISOS = "avisos";
    public static final int ID_GRABACION = 1;
    public static final int ID_FUERA_DE_RUTA = 2;

    private Notificaciones() { }

    /**
     * Canales (obligatorios desde Android 8, nuestro minSdk). Crear un canal que ya existe no hace
     * nada: se puede llamar cada vez que arranca el servicio.
     */
    public static void crearCanales(Context c) {
        NotificationManager gestor = c.getSystemService(NotificationManager.class);
        NotificationChannel grabacion = new NotificationChannel(CANAL_GRABACION,
                c.getString(R.string.canal_grabacion), NotificationManager.IMPORTANCE_LOW);
        grabacion.setDescription(c.getString(R.string.canal_grabacion_descripcion));
        grabacion.setShowBadge(false);
        NotificationChannel avisos = new NotificationChannel(CANAL_AVISOS,
                c.getString(R.string.canal_avisos), NotificationManager.IMPORTANCE_HIGH);
        avisos.setDescription(c.getString(R.string.canal_avisos_descripcion));
        gestor.createNotificationChannel(grabacion);
        gestor.createNotificationChannel(avisos);
    }

    /** Notificación fija del servicio: estado, distancia y tiempo, y el botón de pausar o reanudar. */
    public static Notification grabacion(Context c, EstadoGrabacion estado, EstadisticasGrabacion e) {
        boolean pausada = estado == EstadoGrabacion.PAUSADA;
        String texto = c.getString(R.string.notificacion_grabacion_texto,
                Formatos.distanciaGrabacion(c, e.getDistanciaM()), Formatos.cronometro(e.getDuracionMs()));
        NotificationCompat.Action accion = new NotificationCompat.Action(
                pausada ? R.drawable.ic_iniciar : R.drawable.ic_pausar,
                c.getString(pausada ? R.string.grabar_reanudar : R.string.grabar_pausar),
                accionServicio(c, pausada ? GrabacionService.ACCION_REANUDAR : GrabacionService.ACCION_PAUSAR));
        return new NotificationCompat.Builder(c, CANAL_GRABACION)
                .setSmallIcon(R.drawable.ic_grabar)
                .setContentTitle(c.getString(pausada ? R.string.grabar_estado_pausada : R.string.grabar_estado_grabando))
                .setContentText(texto)
                .setContentIntent(abrirGrabar(c))
                .addAction(accion)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .build();
    }

    /** Aviso con sonido si el usuario se aleja más de 100 m de la ruta que sigue (RF-08). */
    public static void avisarFueraDeRuta(Context c, int metros) {
        if (!puedeNotificar(c)) return; // sin permiso: lo verá en la pantalla Grabar
        Notification aviso = new NotificationCompat.Builder(c, CANAL_AVISOS)
                .setSmallIcon(R.drawable.ic_grabar)
                .setContentTitle(c.getString(R.string.aviso_fuera_de_ruta_titulo))
                .setContentText(c.getString(R.string.aviso_fuera_de_ruta, metros))
                .setContentIntent(abrirGrabar(c))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
                .build();
        //noinspection MissingPermission comprobado en puedeNotificar
        NotificationManagerCompat.from(c).notify(ID_FUERA_DE_RUTA, aviso);
    }

    public static void quitarAvisoFueraDeRuta(Context c) {
        NotificationManagerCompat.from(c).cancel(ID_FUERA_DE_RUTA);
    }

    public static boolean puedeNotificar(Context c) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static PendingIntent abrirGrabar(Context c) {
        Intent abrir = new Intent(c, MainActivity.class)
                .putExtra(MainActivity.EXTRA_ABRIR_GRABAR, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, 0, abrir, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent accionServicio(Context c, String accion) {
        Intent intent = new Intent(c, GrabacionService.class).setAction(accion);
        return PendingIntent.getService(c, accion.hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
