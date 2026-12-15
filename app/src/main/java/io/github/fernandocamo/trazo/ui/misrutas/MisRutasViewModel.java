package io.github.fernandocamo.trazo.ui.misrutas;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.data.repo.RutasRepositorio;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.inalambrico.Conectividad;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/** Mis rutas (RF-09, RF-10, RF-11): lista y operaciones. Todo pasa por RutasRepositorio. */
public class MisRutasViewModel extends AndroidViewModel {

    private final RutasRepositorio repositorio;
    private final MutableLiveData<List<Ruta>> rutas = new MutableLiveData<>();
    private final MutableLiveData<Evento<String>> aviso = new MutableLiveData<>();

    public MisRutasViewModel(@NonNull Application app) {
        super(app);
        repositorio = RutasRepositorio.getInstancia(app);
    }

    public LiveData<List<Ruta>> getRutas() { return rutas; }

    public LiveData<Evento<String>> getAviso() { return aviso; }

    public void cargar() {
        repositorio.listar(new Resultado<>() {
            @Override
            public void exito(@Nullable List<Ruta> lista) {
                rutas.postValue(lista == null ? Collections.emptyList() : lista);
            }

            @Override
            public void error() {
                avisar(R.string.error_cargar);
            }
        });
    }

    public void renombrar(long id, String nombre) {
        repositorio.renombrar(id, nombre, trasCambio(R.string.mis_rutas_renombrada, R.string.error_guardar));
    }

    public void guardarNotas(long id, String notas) {
        repositorio.guardarNotas(id, notas, trasCambio(R.string.mis_rutas_notas_guardadas, R.string.error_guardar));
    }

    public void borrar(long id) {
        repositorio.borrar(id, trasCambio(R.string.mis_rutas_borrada, R.string.error_guardar));
    }

    public void importar(Uri uri) {
        repositorio.importarGpx(uri, getApplication().getString(R.string.mis_rutas_nombre_importada),
                new Resultado<>() {
                    @Override
                    public void exito(@Nullable Ruta ruta) {
                        cargar();
                        completarElevaciones();
                        if (ruta != null) {
                            aviso.postValue(new Evento<>(
                                    getApplication().getString(R.string.mis_rutas_importada, ruta.getNombre())));
                        }
                    }

                    @Override
                    public void error() {
                        avisar(R.string.mis_rutas_gpx_no_valido);
                    }
                });
    }

    public void exportar(long id, Uri destino) {
        repositorio.exportarGpx(id, destino, new Resultado<>() {
            @Override
            public void exito(@Nullable Void nada) {
                avisar(R.string.mis_rutas_exportada);
            }

            @Override
            public void error() {
                avisar(R.string.mis_rutas_error_exportar);
            }
        });
    }

    /** Tras modificar la BD: recarga la lista y avisa del resultado. */
    private <T> Resultado<T> trasCambio(@StringRes int textoExito, @StringRes int textoError) {
        return new Resultado<>() {
            @Override
            public void exito(@Nullable T valor) {
                cargar();
                avisar(textoExito);
            }

            @Override
            public void error() {
                avisar(textoError);
            }
        };
    }

    /** Hay red: completa la altitud de las rutas importadas que no la traían (RC-08). */
    public LiveData<Boolean> getHayRed() { return Conectividad.getInstancia(getApplication()); }

    public void completarElevaciones() {
        repositorio.completarElevaciones(new Resultado<>() {
            @Override
            public void exito(@Nullable Integer hechas) {
                if (hechas == null || hechas == 0) return;
                cargar();
                aviso.postValue(new Evento<>(getApplication().getResources()
                        .getQuantityString(R.plurals.misrutas_elevacion_completada, hechas, hechas)));
            }

            @Override
            public void error() {
                // Se reintenta la próxima vez que haya red.
            }
        });
    }

    private void avisar(@StringRes int texto) {
        aviso.postValue(new Evento<>(getApplication().getString(texto)));
    }
}
