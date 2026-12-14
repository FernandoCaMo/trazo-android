package io.github.fernandocamo.trazo.ui.perfil;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.fernandocamo.trazo.domain.Perfil;

/** Perfil local. Fase 1: en memoria. Fase 2: SharedPreferences a través de un repositorio. */
public class PerfilViewModel extends ViewModel {

    private final MutableLiveData<Perfil> perfil = new MutableLiveData<>(Perfil.VACIO);

    public LiveData<Perfil> getPerfil() { return perfil; }

    public void guardar(Perfil nuevo) {
        perfil.setValue(nuevo);
    }

    public void borrarDatos() {
        perfil.setValue(Perfil.VACIO);
    }
}
