package io.github.fernandocamo.trazo.ui.explorar;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.List;

import io.github.fernandocamo.trazo.data.repo.CatalogoRepositorio;
import io.github.fernandocamo.trazo.domain.FiltroCatalogo;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/**
 * Estado de Explorar: catálogo, texto buscado y filtros. Lo comparten ExplorarFragment y
 * FiltrosBottomSheet (la hoja lo obtiene de su Fragment padre).
 */
public class ExplorarViewModel extends ViewModel {

    private final LiveData<List<RutaCatalogo>> catalogo;
    private final MutableLiveData<FiltroCatalogo> filtro = new MutableLiveData<>(new FiltroCatalogo());
    private final MediatorLiveData<List<RutaCatalogo>> rutas = new MediatorLiveData<>();

    public ExplorarViewModel() {
        catalogo = CatalogoRepositorio.getInstancia().obtenerCatalogo();
        rutas.addSource(catalogo, lista -> recalcular());
        rutas.addSource(filtro, f -> recalcular());
    }

    private void recalcular() {
        List<RutaCatalogo> lista = catalogo.getValue();
        FiltroCatalogo f = filtro.getValue();
        rutas.setValue(lista == null || f == null ? Collections.emptyList() : f.filtrar(lista));
    }

    public LiveData<List<RutaCatalogo>> getRutas() { return rutas; }

    public LiveData<FiltroCatalogo> getFiltro() { return filtro; }

    /** Copia del filtro actual, para que la hoja de filtros la edite sin tocar el estado. */
    public FiltroCatalogo copiarFiltro() {
        return new FiltroCatalogo(filtro.getValue());
    }

    public void setTexto(String texto) {
        FiltroCatalogo nuevo = copiarFiltro();
        nuevo.setTexto(texto);
        if (!nuevo.equals(filtro.getValue())) filtro.setValue(nuevo);
    }

    /** Aplica los filtros de la hoja; el texto buscado se conserva. */
    public void aplicarFiltros(FiltroCatalogo nuevos) {
        FiltroCatalogo nuevo = new FiltroCatalogo(nuevos);
        nuevo.setTexto(filtro.getValue().getTexto());
        filtro.setValue(nuevo);
    }

    public void verTodas() {
        filtro.setValue(new FiltroCatalogo());
    }
}
