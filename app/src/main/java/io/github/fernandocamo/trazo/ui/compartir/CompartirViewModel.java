package io.github.fernandocamo.trazo.ui.compartir;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.File;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.data.repo.RutasRepositorio;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.inalambrico.BluetoothCompartir;
import io.github.fernandocamo.trazo.inalambrico.MaquinaCompartir.Rol;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/**
 * Compartir una ruta por Bluetooth (RF-15). Guarda el {@link BluetoothCompartir} para que
 * la conexión siga al girar la pantalla, y lo cierra (sockets, receptor de difusiones, hilo) en
 * {@link #onCleared()}.
 */
public class CompartirViewModel extends AndroidViewModel {

    private final RutasRepositorio repositorio;
    @Nullable private BluetoothCompartir bluetooth;
    private long idRuta = Ruta.SIN_ID;
    /** GPX de la ruta que se envía (emisor). Se prepara al entrar. */
    @Nullable private byte[] gpx;
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private final MutableLiveData<Evento<File>> archivo = new MutableLiveData<>();

    public CompartirViewModel(@NonNull Application app) {
        super(app);
        repositorio = RutasRepositorio.getInstancia(app);
    }

    /** Solo la primera vez: tras girar la pantalla se sigue con lo que había. */
    public void iniciar(Rol rol, long idRuta) {
        if (bluetooth != null) return;
        this.idRuta = idRuta;
        bluetooth = new BluetoothCompartir(getApplication(), rol);
        if (rol == Rol.EMISOR) {
            repositorio.gpxDe(idRuta, new Resultado<>() {
                @Override
                public void exito(@Nullable byte[] datos) {
                    gpx = datos;
                }

                @Override
                public void error() {
                    aviso.postValue(new Evento<>(R.string.error_cargar));
                }
            });
        }
    }

    public BluetoothCompartir bt() {
        if (bluetooth == null) throw new IllegalStateException("Falta iniciar()");
        return bluetooth;
    }

    public LiveData<BluetoothCompartir.Situacion> getSituacion() { return bt().getSituacion(); }
    public LiveData<List<BluetoothCompartir.Dispositivo>> getDispositivos() { return bt().getDispositivos(); }
    public LiveData<Evento<Integer>> getAviso() { return aviso; }
    /** GPX listo para compartir con otra app (alternativa sin Bluetooth). */
    public LiveData<Evento<File>> getArchivo() { return archivo; }

    public void enviar(BluetoothCompartir.Dispositivo d) {
        if (gpx == null) {
            aviso.setValue(new Evento<>(R.string.error_cargar));
            return;
        }
        bt().enviar(d, gpx);
    }

    public void escuchar() {
        String porDefecto = getApplication().getString(R.string.compartir_nombre_recibida);
        bt().escuchar((datos, alGuardar) -> repositorio.guardarRecibida(datos, porDefecto, new Resultado<>() {
            @Override
            public void exito(@Nullable Ruta ruta) {
                alGuardar.alGuardar(ruta == null ? null : ruta.getNombre());
            }

            @Override
            public void error() {
                alGuardar.alGuardar(null);
            }
        }));
    }

    /** Prepara el GPX para compartirlo con otra app (RPM-04: alternativa si no hay Bluetooth). */
    public void prepararArchivo() {
        repositorio.archivoParaCompartir(idRuta, new Resultado<>() {
            @Override
            public void exito(@Nullable File f) {
                if (f != null) archivo.postValue(new Evento<>(f));
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.error_cargar));
            }
        });
    }

    @Override
    protected void onCleared() {
        if (bluetooth != null) bluetooth.cerrar();
    }
}
