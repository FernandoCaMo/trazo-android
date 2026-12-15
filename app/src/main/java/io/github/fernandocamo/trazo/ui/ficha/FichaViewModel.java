package io.github.fernandocamo.trazo.ui.ficha;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.Objects;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.CatalogoRepositorio;
import io.github.fernandocamo.trazo.data.repo.MeteoRepositorio;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/** Ficha de una ruta del catálogo, su previsión y si es favorita. */
public class FichaViewModel extends AndroidViewModel {

    /** Resultado de la carga: {@code ruta} es {@code null} si el id no existe en el catálogo. */
    public static final class Carga {
        @Nullable public final RutaCatalogo ruta;

        Carga(@Nullable RutaCatalogo ruta) {
            this.ruta = ruta;
        }
    }

    private final CatalogoRepositorio repositorio;
    private String idRemoto;
    private final MutableLiveData<Carga> ruta = new MutableLiveData<>();
    private final MutableLiveData<Boolean> favorita = new MutableLiveData<>();
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private final LiveData<CargaPrevision> prevision = Transformations.switchMap(ruta,
            c -> c.ruta == null
                    ? new MutableLiveData<>(new CargaPrevision(false, null))
                    : cargarPrevision(c.ruta.getLatInicio(), c.ruta.getLonInicio()));

    /** Estado de la previsión: cargando, disponible o no disponible ({@code prevision == null}). */
    public static final class CargaPrevision {
        public final boolean cargando;
        @Nullable public final Prevision prevision;

        CargaPrevision(boolean cargando, @Nullable Prevision prevision) {
            this.cargando = cargando;
            this.prevision = prevision;
        }
    }

    public FichaViewModel(@NonNull Application app) {
        super(app);
        repositorio = CatalogoRepositorio.getInstancia(app);
    }

    public void cargar(String id) {
        if (Objects.equals(id, idRemoto)) return;
        idRemoto = id;
        repositorio.obtenerRuta(id, new Resultado<>() {
            @Override
            public void exito(@Nullable RutaCatalogo r) {
                ruta.postValue(new Carga(r));
                if (r != null) favorita.postValue(r.isFavorita());
            }

            @Override
            public void error() {
                ruta.postValue(new Carga(null));
                aviso.postValue(new Evento<>(R.string.error_cargar));
            }
        });
    }

    public LiveData<Carga> getRuta() { return ruta; }

    public LiveData<CargaPrevision> getPrevision() { return prevision; }

    private LiveData<CargaPrevision> cargarPrevision(double lat, double lon) {
        MutableLiveData<CargaPrevision> carga = new MutableLiveData<>(new CargaPrevision(true, null));
        MeteoRepositorio.getInstancia(getApplication()).obtenerPrevision(lat, lon, new Resultado<>() {
            @Override
            public void exito(@Nullable Prevision p) {
                carga.postValue(new CargaPrevision(false, p));
            }

            @Override
            public void error() {
                carga.postValue(new CargaPrevision(false, null));
            }
        });
        return carga;
    }

    public LiveData<Boolean> getFavorita() { return favorita; }

    public LiveData<Evento<Integer>> getAviso() { return aviso; }

    public void cambiarFavorita() {
        if (idRemoto == null || favorita.getValue() == null) return;
        boolean nueva = !favorita.getValue();
        repositorio.marcarFavorita(idRemoto, nueva, new Resultado<>() {
            @Override
            public void exito(@Nullable Boolean es) {
                boolean valor = Boolean.TRUE.equals(es);
                favorita.postValue(valor);
                aviso.postValue(new Evento<>(valor ? R.string.ficha_favorita_anadida : R.string.ficha_favorita_quitada));
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.error_guardar));
            }
        });
    }
}
