package io.github.fernandocamo.trazo.ui.explorar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.CatalogoRepositorio;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.domain.FiltroCatalogo;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/**
 * Estado de Explorar: texto buscado, filtros y resultado. Lo comparten ExplorarFragment y
 * FiltrosBottomSheet (la hoja lo obtiene de su Fragment padre). Cada cambio del filtro lanza
 * una consulta en el hilo de la BD; el resultado vuelve con {@code postValue}.
 */
public class ExplorarViewModel extends AndroidViewModel {

    private final CatalogoRepositorio repositorio;
    private final MutableLiveData<FiltroCatalogo> filtro = new MutableLiveData<>(new FiltroCatalogo());
    private final MutableLiveData<List<RutaCatalogo>> rutas = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();

    public ExplorarViewModel(@NonNull Application app) {
        super(app);
        repositorio = CatalogoRepositorio.getInstancia(app);
    }

    public LiveData<List<RutaCatalogo>> getRutas() { return rutas; }

    public LiveData<FiltroCatalogo> getFiltro() { return filtro; }

    public LiveData<Evento<Integer>> getAviso() { return aviso; }

    /** Consulta de nuevo: al mostrarse la pantalla (pudo cambiar un favorito en la ficha). */
    public void recargar() {
        buscar();
    }

    /** Copia del filtro actual, para que la hoja de filtros la edite sin tocar el estado. */
    public FiltroCatalogo copiarFiltro() {
        return new FiltroCatalogo(filtro.getValue());
    }

    public void setTexto(String texto) {
        FiltroCatalogo nuevo = copiarFiltro();
        nuevo.setTexto(texto);
        if (!nuevo.equals(filtro.getValue())) cambiarFiltro(nuevo);
    }

    /** Aplica los filtros de la hoja; el texto buscado se conserva. */
    public void aplicarFiltros(FiltroCatalogo nuevos) {
        FiltroCatalogo nuevo = new FiltroCatalogo(nuevos);
        nuevo.setTexto(copiarFiltro().getTexto());
        cambiarFiltro(nuevo);
    }

    public void verTodas() {
        cambiarFiltro(new FiltroCatalogo());
    }

    private void cambiarFiltro(FiltroCatalogo nuevo) {
        filtro.setValue(nuevo);
        buscar();
    }

    private void buscar() {
        repositorio.buscar(copiarFiltro(), new Resultado<>() {
            @Override
            public void exito(@Nullable List<RutaCatalogo> lista) {
                rutas.postValue(lista == null ? Collections.emptyList() : lista);
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.error_cargar));
            }
        });
    }
}
