package io.github.fernandocamo.trazo.inalambrico;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

/**
 * ¿Hay Internet? (RC: aviso de conectividad). LiveData que solo escucha a la red mientras alguien
 * la observa: registra el {@link ConnectivityManager.NetworkCallback} en {@code onActive} y lo
 * libera en {@code onInactive}. Cuenta como conexión una red con Internet validada (una Wi-Fi
 * con portal cautivo sin iniciar sesión no lo es).
 */
public final class Conectividad extends LiveData<Boolean> {

    private static volatile Conectividad instancia;

    private final ConnectivityManager gestor;
    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onCapabilitiesChanged(@NonNull Network red, @NonNull NetworkCapabilities capacidades) {
            postValue(tieneInternet(capacidades));
        }

        @Override
        public void onLost(@NonNull Network red) {
            postValue(false);
        }

        @Override
        public void onUnavailable() {
            postValue(false);
        }
    };

    private Conectividad(Context app) {
        gestor = app.getSystemService(ConnectivityManager.class);
    }

    public static Conectividad getInstancia(Context context) {
        if (instancia == null) {
            synchronized (Conectividad.class) {
                if (instancia == null) instancia = new Conectividad(context.getApplicationContext());
            }
        }
        return instancia;
    }

    /** Consulta puntual, para decidir si merece la pena lanzar una petición. */
    public boolean hayRed() {
        Network red = gestor.getActiveNetwork();
        return red != null && tieneInternet(gestor.getNetworkCapabilities(red));
    }

    /**
     * RC-03: ¿la red activa es Wi-Fi (con Internet)? Las descargas que el usuario no ha pedido en
     * ese momento (trazados de las favoritas) solo se hacen así, para no gastar sus datos móviles.
     */
    public boolean hayWifi() {
        Network red = gestor.getActiveNetwork();
        NetworkCapabilities c = red == null ? null : gestor.getNetworkCapabilities(red);
        return tieneInternet(c) && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
    }

    @Override
    protected void onActive() {
        setValue(hayRed());
        gestor.registerDefaultNetworkCallback(callback);
    }

    @Override
    protected void onInactive() {
        gestor.unregisterNetworkCallback(callback);
    }

    private static boolean tieneInternet(NetworkCapabilities c) {
        return c != null && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
}
