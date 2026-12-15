package io.github.fernandocamo.trazo.ui.grabar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import io.github.fernandocamo.trazo.data.repo.CatalogoRepositorio;
import io.github.fernandocamo.trazo.data.repo.PerfilRepositorio;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.Perfil;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.sensores.Podometro;
import io.github.fernandocamo.trazo.servicio.GrabacionEnCurso;
import io.github.fernandocamo.trazo.servicio.GrabacionService;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/**
 * Pantalla Grabar. La grabación vive en {@link GrabacionService}; este ViewModel la controla con
 * intents y la observa en {@link GrabacionEnCurso}, así que sobrevive a giros y a salir de la app.
 */
public class GrabarViewModel extends AndroidViewModel {

    private final GrabacionEnCurso grabacion = GrabacionEnCurso.get();
    private final MutableLiveData<RutaCatalogo> rutaSeguida = new MutableLiveData<>(null);
    private final MutableLiveData<List<Punto>> trazadoSeguido = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Perfil> perfil = new MutableLiveData<>(Perfil.VACIO);
    @Nullable private String idRutaSeguida;

    public GrabarViewModel(@NonNull Application app) {
        super(app);
    }

    public LiveData<EstadoGrabacion> getEstado() { return grabacion.getEstado(); }
    public LiveData<EstadisticasGrabacion> getEstadisticas() { return grabacion.getEstadisticas(); }
    public LiveData<List<Punto>> getTrack() { return grabacion.getTrack(); }
    public LiveData<Boolean> getFueraDeRuta() { return grabacion.getFueraDeRuta(); }
    public LiveData<Podometro.Fuente> getFuentePasos() { return grabacion.getFuentePasos(); }
    public LiveData<Evento<Long>> getTerminada() { return grabacion.getTerminada(); }
    public LiveData<RutaCatalogo> getRutaSeguida() { return rutaSeguida; }
    public LiveData<List<Punto>> getTrazadoSeguido() { return trazadoSeguido; }
    public LiveData<Perfil> getPerfil() { return perfil; }

    /** El peso (calorías) y el contacto (SOS) pueden cambiar en Perfil: se releen al volver. */
    public void recargarPerfil() {
        PerfilRepositorio.getInstancia(getApplication()).cargar(new Resultado<>() {
            @Override
            public void exito(@Nullable Perfil p) {
                perfil.postValue(p == null ? Perfil.VACIO : p);
            }

            @Override
            public void error() {
                // Se queda el perfil que hubiera: sin peso, las calorías muestran «—».
            }
        });
    }

    /** Ruta del catálogo que se quiere seguir (RF-08): se carga con su trazado, si lo tiene. */
    public void seguirRuta(String idRemoto) {
        if (grabacion.enCurso() || Objects.equals(idRemoto, idRutaSeguida)) return;
        idRutaSeguida = idRemoto;
        CatalogoRepositorio repo = CatalogoRepositorio.getInstancia(getApplication());
        repo.obtenerRuta(idRemoto, new Resultado<>() {
            @Override
            public void exito(@Nullable RutaCatalogo r) {
                if (!Objects.equals(idRemoto, idRutaSeguida)) return;
                rutaSeguida.postValue(r);
                if (r != null) cargarTrazado(repo, r);
            }

            @Override
            public void error() {
                rutaSeguida.postValue(null); // sin ruta que seguir: se graba igual
            }
        });
    }

    private void cargarTrazado(CatalogoRepositorio repo, RutaCatalogo r) {
        repo.obtenerTrazado(r, new Resultado<>() {
            @Override
            public void exito(@Nullable List<Punto> puntos) {
                if (Objects.equals(r.getIdRemoto(), idRutaSeguida)) {
                    trazadoSeguido.postValue(puntos == null ? Collections.emptyList() : puntos);
                }
            }

            @Override
            public void error() {
                // Sin trazado (sin red y sin descargar): se sigue «de nombre», sin aviso de desvío.
            }
        });
    }

    public void dejarDeSeguir() {
        if (grabacion.enCurso()) return;
        idRutaSeguida = null;
        rutaSeguida.setValue(null);
        trazadoSeguido.setValue(Collections.emptyList());
    }

    /** Quien llama ya ha comprobado los permisos y que la ubicación del móvil esté activada. */
    public void iniciar() {
        if (grabacion.enCurso()) return;
        List<Punto> trazado = trazadoSeguido.getValue();
        grabacion.setRutaSeguida(idRutaSeguida, trazado == null ? Collections.emptyList() : trazado);
        GrabacionService.iniciar(getApplication());
    }

    public void pausarOReanudar() {
        EstadoGrabacion actual = grabacion.getEstado().getValue();
        if (actual == EstadoGrabacion.GRABANDO) {
            GrabacionService.enviar(getApplication(), GrabacionService.ACCION_PAUSAR);
        } else if (actual == EstadoGrabacion.PAUSADA) {
            GrabacionService.enviar(getApplication(), GrabacionService.ACCION_REANUDAR);
        }
    }

    public void finalizar() {
        GrabacionService.enviar(getApplication(), GrabacionService.ACCION_FINALIZAR);
    }
}
