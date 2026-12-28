package io.github.fernandocamo.trazo.ui.multimedia;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.MultimediaRepositorio;
import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.data.repo.RutasRepositorio;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.TipoMedio;
import io.github.fernandocamo.trazo.multimedia.AlmacenMultimedia;
import io.github.fernandocamo.trazo.multimedia.FalloMedio;
import io.github.fernandocamo.trazo.ui.comun.Evento;

/**
 * Fotos, notas de voz y vídeos de una ruta propia (CU-10, CU-11, CU-13). Los resultados llegan de
 * los hilos de la BD y de multimedia y pasan a la interfaz con {@code postValue}.
 */
public class RutaMultimediaViewModel extends AndroidViewModel {

    private final MultimediaRepositorio multimedia;
    private final RutasRepositorio rutas;
    private final AlmacenMultimedia almacen;

    private final MutableLiveData<Ruta> ruta = new MutableLiveData<>();
    private final MutableLiveData<List<Punto>> track = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<Multimedia>> contenido = new MutableLiveData<>(Collections.emptyList());
    /** Texto de lo que se está procesando («Convirtiendo el vídeo…»), o 0 si nada. */
    private final MutableLiveData<Integer> procesando = new MutableLiveData<>(0);
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private int tareas;
    private long idRuta = Ruta.SIN_ID;
    /** URI en la que la cámara está escribiendo (sobrevive al giro; también va en el estado guardado). */
    @Nullable private volatile Uri capturaPendiente;
    private final MutableLiveData<Evento<Uri>> fotoLista = new MutableLiveData<>();
    private final MutableLiveData<Evento<Uri>> videoLista = new MutableLiveData<>();

    public RutaMultimediaViewModel(@NonNull Application app) {
        super(app);
        multimedia = MultimediaRepositorio.getInstancia(app);
        rutas = RutasRepositorio.getInstancia(app);
        almacen = AlmacenMultimedia.getInstancia(app);
    }

    public LiveData<Ruta> getRuta() { return ruta; }
    public LiveData<List<Punto>> getTrack() { return track; }
    public LiveData<List<Multimedia>> getContenido() { return contenido; }
    public LiveData<Integer> getProcesando() { return procesando; }
    public LiveData<Evento<Integer>> getAviso() { return aviso; }

    public void cargar(long id) {
        if (idRuta == id) return;
        idRuta = id;
        rutas.puntos(id, new Resultado<>() {
            @Override
            public void exito(@Nullable List<Punto> puntos) {
                track.postValue(puntos == null ? Collections.emptyList() : puntos);
            }

            @Override
            public void error() { }
        });
        recargar();
    }

    private void recargar() {
        rutas.obtener(idRuta, new Resultado<>() {
            @Override
            public void exito(@Nullable Ruta r) {
                if (r != null) ruta.postValue(r);
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.medio_error));
            }
        });
        multimedia.listar(idRuta, new Resultado<>() {
            @Override
            public void exito(@Nullable List<Multimedia> lista) {
                contenido.postValue(lista == null ? Collections.emptyList() : lista);
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.medio_error));
            }
        });
    }

    /**
     * Prepara en segundo plano el archivo temporal para la cámara del sistema; cuando está listo,
     * {@link #getFotoLista()} o {@link #getVideoLista()} dan la URI y el Fragment abre la cámara.
     */
    public void pedirCaptura(boolean esVideo) {
        multimedia.prepararCaptura(esVideo ? ".mp4" : ".jpg", new FalloMedio.AlTerminar<Uri>() {
            @Override
            public void exito(Uri uri) {
                capturaPendiente = uri;
                (esVideo ? videoLista : fotoLista).postValue(new Evento<>(uri));
            }

            @Override
            public void fallo(FalloMedio motivo) {
                aviso.postValue(new Evento<>(motivo.getMensaje()));
            }
        });
    }

    public LiveData<Evento<Uri>> getFotoLista() { return fotoLista; }
    public LiveData<Evento<Uri>> getVideoLista() { return videoLista; }

    @Nullable public Uri getCapturaPendiente() { return capturaPendiente; }

    public void restaurarCaptura(@Nullable Uri uri) {
        if (capturaPendiente == null) capturaPendiente = uri;
    }

    /** CU-10 4a: se canceló la cámara. No se guarda nada y se avisa. */
    public void capturaCancelada(@StringRes int mensaje) {
        if (capturaPendiente != null) almacen.borrarCaptura(capturaPendiente);
        capturaPendiente = null;
        aviso.setValue(new Evento<>(mensaje));
    }

    /** La foto de la cámara (la captura pendiente) o de la galería. */
    public void guardarFoto(Uri origen) {
        if (origen.equals(capturaPendiente)) capturaPendiente = null;
        empezar(R.string.multimedia_procesando_foto);
        multimedia.guardarFoto(idRuta, origen, null, null, alTerminar(R.string.multimedia_foto_guardada));
    }

    public void guardarVideo(Uri origen) {
        if (origen.equals(capturaPendiente)) capturaPendiente = null;
        empezar(R.string.multimedia_convirtiendo_video);
        multimedia.guardarVideo(idRuta, origen, alTerminar(R.string.multimedia_video_guardado));
    }

    private FalloMedio.AlTerminar<Multimedia> alTerminar(@StringRes int mensajeExito) {
        return new FalloMedio.AlTerminar<>() {
            @Override
            public void exito(Multimedia m) {
                terminar();
                aviso.postValue(new Evento<>(mensajeExito));
                recargar();
            }

            @Override
            public void fallo(FalloMedio motivo) {
                terminar();
                aviso.postValue(new Evento<>(motivo.getMensaje()));
            }
        };
    }

    private synchronized void empezar(@StringRes int texto) {
        tareas++;
        procesando.setValue(texto);
    }

    private synchronized void terminar() {
        tareas = Math.max(0, tareas - 1);
        if (tareas == 0) procesando.postValue(0);
    }

    public void borrar(Multimedia m) {
        multimedia.borrar(m, new Resultado<>() {
            @Override
            public void exito(@Nullable Boolean ok) {
                aviso.postValue(new Evento<>(R.string.multimedia_borrado));
                recargar();
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.medio_error));
            }
        });
    }

    /** RM-04: la foto pasa a ser la portada (o deja de serlo). */
    public void alternarPortada(Multimedia foto) {
        Ruta r = ruta.getValue();
        boolean yaLoEs = r != null && foto.getUri().equals(r.getFotoUri());
        multimedia.ponerPortada(idRuta, yaLoEs ? null : foto.getUri(), new Resultado<>() {
            @Override
            public void exito(@Nullable Boolean ok) {
                aviso.postValue(new Evento<>(yaLoEs ? R.string.multimedia_portada_quitada : R.string.multimedia_portada_puesta));
                recargar();
            }

            @Override
            public void error() {
                aviso.postValue(new Evento<>(R.string.medio_error));
            }
        });
    }

    /** Foto para el botón «Crear recuerdo»: la portada si la hay; si no, la última. */
    @Nullable
    public Multimedia fotoParaRecuerdo() {
        List<Multimedia> fotos = de(TipoMedio.FOTO);
        if (fotos.isEmpty()) return null;
        Ruta r = ruta.getValue();
        if (r != null && r.getFotoUri() != null) {
            for (Multimedia f : fotos) if (f.getUri().equals(r.getFotoUri())) return f;
        }
        return fotos.get(fotos.size() - 1);
    }

    public List<Multimedia> de(TipoMedio tipo) {
        List<Multimedia> lista = new ArrayList<>();
        List<Multimedia> todo = contenido.getValue();
        if (todo != null) for (Multimedia m : todo) if (m.getTipo() == tipo) lista.add(m);
        return lista;
    }
}
