package io.github.fernandocamo.trazo.ui.explorar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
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
import io.github.fernandocamo.trazo.inalambrico.Conectividad;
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
    /** Estado del catálogo para la pantalla vacía y la barra de progreso. */
    private final MutableLiveData<EstadoCatalogo> estado = new MutableLiveData<>(EstadoCatalogo.CON_RUTAS);
    private final MutableLiveData<Boolean> descargando = new MutableLiveData<>(false);
    // Se escriben desde el hilo de la BD y se leen en el principal.
    private volatile boolean catalogoVacio;
    private volatile CatalogoRepositorio.Sincronizacion ultimaSincronizacion;

    /** Qué mostrar cuando no hay rutas. */
    public enum EstadoCatalogo {
        /** Hay catálogo guardado (si la lista sale vacía es por los filtros). */
        CON_RUTAS,
        /** Primera descarga en marcha. */
        DESCARGANDO,
        /** Nada guardado y sin conexión. */
        VACIO_SIN_RED,
        /** Nada guardado y la descarga ha fallado. */
        VACIO_ERROR
    }
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();

    public ExplorarViewModel(@NonNull Application app) {
        super(app);
        repositorio = CatalogoRepositorio.getInstancia(app);
    }

    public LiveData<List<RutaCatalogo>> getRutas() { return rutas; }

    public LiveData<FiltroCatalogo> getFiltro() { return filtro; }

    public LiveData<Evento<Integer>> getAviso() { return aviso; }

    public LiveData<EstadoCatalogo> getEstado() { return estado; }

    public LiveData<Boolean> getDescargando() { return descargando; }

    /** Mensaje para la pantalla vacía según el tipo de error de la última descarga (RC-11). */
    @StringRes
    public int getMensajeError() {
        if (ultimaSincronizacion == CatalogoRepositorio.Sincronizacion.TIEMPO_AGOTADO) {
            return R.string.explorar_error_tiempo;
        }
        if (ultimaSincronizacion == CatalogoRepositorio.Sincronizacion.ERROR_SERVIDOR) {
            return R.string.explorar_error_servidor;
        }
        return R.string.explorar_vacio_error;
    }

    /** Hay red: si el catálogo guardado es antiguo (o no hay), se descarga. */
    public LiveData<Boolean> getHayRed() { return Conectividad.getInstancia(getApplication()); }

    /**
     * Descarga el catálogo de trazo-data si hace falta. Mientras, la lista sigue mostrando lo
     * guardado («primero local»); al terminar se vuelve a buscar.
     */
    /** RC-03: con Wi-Fi, guarda los trazados de las favoritas para usarlos sin cobertura. */
    public void precargarTrazadosFavoritas() {
        repositorio.precargarTrazadosFavoritas(Resultado.ignorar());
    }

    public void sincronizar(boolean forzar) {
        if (Boolean.TRUE.equals(descargando.getValue())) return;
        descargando.setValue(true);
        actualizarEstado();
        repositorio.sincronizar(forzar, new Resultado<>() {
            @Override
            public void exito(@Nullable CatalogoRepositorio.Sincronizacion s) {
                ultimaSincronizacion = s;
                descargando.postValue(false);
                if (s == CatalogoRepositorio.Sincronizacion.ACTUALIZADO) {
                    if (forzar) aviso.postValue(new Evento<>(R.string.explorar_actualizado));
                    buscar();
                } else {
                    if (forzar && s == CatalogoRepositorio.Sincronizacion.SIN_RED) {
                        aviso.postValue(new Evento<>(R.string.explorar_sin_red_actualizar));
                    }
                    if (s != null && s.esError() && !catalogoVacio && forzar) {
                        aviso.postValue(new Evento<>(R.string.explorar_error_descarga));
                    }
                    estado.postValue(calcularEstado(false));
                }
            }

            @Override
            public void error() {
                ultimaSincronizacion = CatalogoRepositorio.Sincronizacion.DATOS_NO_VALIDOS;
                descargando.postValue(false);
                estado.postValue(calcularEstado(false));
            }
        });
    }

    private void actualizarEstado() {
        estado.setValue(calcularEstado(Boolean.TRUE.equals(descargando.getValue())));
    }

    private EstadoCatalogo calcularEstado(boolean bajando) {
        if (!catalogoVacio) return EstadoCatalogo.CON_RUTAS;
        if (bajando) return EstadoCatalogo.DESCARGANDO;
        if (ultimaSincronizacion == CatalogoRepositorio.Sincronizacion.SIN_RED) return EstadoCatalogo.VACIO_SIN_RED;
        if (ultimaSincronizacion != null && ultimaSincronizacion.esError()) return EstadoCatalogo.VACIO_ERROR;
        return EstadoCatalogo.DESCARGANDO; // aún no se ha intentado
    }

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
            public void exito(@Nullable CatalogoRepositorio.Busqueda b) {
                catalogoVacio = b == null || b.totalCatalogo == 0;
                rutas.postValue(b == null ? Collections.<RutaCatalogo>emptyList() : b.rutas);
                estado.postValue(calcularEstado(Boolean.TRUE.equals(descargando.getValue())));
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.error_cargar));
            }
        });
    }
}
