package io.github.fernandocamo.trazo.ui.perfil;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.PerfilRepositorio;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.domain.Perfil;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/** Perfil local (RF-19) guardado en SharedPreferences a través de PerfilRepositorio. */
public class PerfilViewModel extends AndroidViewModel {

    private final PerfilRepositorio repositorio;
    private final MutableLiveData<Evento<Perfil>> perfil = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();

    public PerfilViewModel(@NonNull Application app) {
        super(app);
        repositorio = PerfilRepositorio.getInstancia(app);
        repositorio.cargar(new Resultado<>() {
            @Override
            public void exito(@Nullable Perfil p) {
                perfil.postValue(new Evento<>(p == null ? Perfil.VACIO : p));
            }

            @Override
            public void error() {
                perfil.postValue(new Evento<>(Perfil.VACIO));
            }
        });
    }

    /**
     * Perfil con el que rellenar los campos: al abrir la pantalla y tras borrar los datos. Es un
     * evento: al girar no se vuelve a aplicar y los campos conservan lo que se estaba escribiendo.
     */
    public LiveData<Evento<Perfil>> getPerfil() { return perfil; }

    public LiveData<Evento<Integer>> getAviso() { return aviso; }

    public void guardar(Perfil nuevo) {
        repositorio.guardar(nuevo);
        aviso.setValue(new Evento<>(R.string.perfil_guardado));
    }

    public void borrarDatos() {
        repositorio.borrarTodo(new Resultado<>() {
            @Override
            public void exito(@Nullable Void nada) {
                perfil.postValue(new Evento<>(Perfil.VACIO));
                aviso.postValue(new Evento<>(R.string.perfil_datos_borrados));
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.error_guardar));
            }
        });
    }
}
