package io.github.fernandocamo.trazo.ui.grabar;

import android.annotation.SuppressLint;
import android.app.Application;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.osmdroid.util.GeoPoint;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.CatalogoRepositorio;
import io.github.fernandocamo.trazo.data.repo.MultimediaRepositorio;
import io.github.fernandocamo.trazo.data.repo.PerfilRepositorio;
import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.data.repo.RutasRepositorio;
import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.EstadoGrabacion;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.Perfil;
import io.github.fernandocamo.trazo.domain.Punto;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.multimedia.AlmacenMultimedia;
import io.github.fernandocamo.trazo.multimedia.FalloMedio;
import io.github.fernandocamo.trazo.multimedia.GrabadoraNotas;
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
    /** Lo que se veía en el mapa al salir de la pantalla: la vista se destruye, el ViewModel no. */
    @Nullable private GeoPoint centroMapa;
    private double zoomMapa;

    // ---- Fase 8: foto y nota de voz durante la grabación (RM-01, RM-08)
    private final MultimediaRepositorio multimedia;
    /** Vive en el ViewModel: un giro de pantalla no corta la nota. Se para al salir de la pantalla (RM-18). */
    private final GrabadoraNotas grabadora = new GrabadoraNotas();
    private final MutableLiveData<Boolean> grabandoNota = new MutableLiveData<>(false);
    private final MutableLiveData<Long> tiempoNota = new MutableLiveData<>(0L);
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private final Handler reloj = new Handler(Looper.getMainLooper());
    private long rutaDeLaNota = Ruta.SIN_ID;
    @Nullable private volatile Uri capturaPendiente;
    private final MutableLiveData<Evento<Uri>> fotoLista = new MutableLiveData<>();
    private final Runnable tic = new Runnable() {
        @Override
        public void run() {
            if (!grabadora.grabando()) return;
            tiempoNota.setValue(grabadora.transcurridoMs());
            reloj.postDelayed(this, 1_000);
        }
    };

    public GrabarViewModel(@NonNull Application app) {
        super(app);
        multimedia = MultimediaRepositorio.getInstancia(app);
    }

    public LiveData<Boolean> getGrabandoNota() { return grabandoNota; }
    public LiveData<Long> getTiempoNota() { return tiempoNota; }
    public LiveData<Evento<Integer>> getAviso() { return aviso; }

    /** Ruta de la grabación en curso, o {@code SIN_ID} si todavía no se ha creado. */
    private long rutaEnCurso() {
        long id = grabacion.getIdRutaEnCurso();
        if (id == Ruta.SIN_ID) aviso.setValue(new Evento<>(R.string.grabar_multimedia_espera));
        return id;
    }

    /**
     * Prepara en segundo plano el archivo temporal para la cámara del sistema (crear la carpeta es
     * escribir en disco); cuando está listo, {@link #getFotoLista()} da la URI y se abre la cámara.
     */
    public void pedirFoto() {
        if (rutaEnCurso() == Ruta.SIN_ID) return;
        MultimediaRepositorio.getInstancia(getApplication()).prepararCaptura(".jpg",
                new FalloMedio.AlTerminar<Uri>() {
                    @Override
                    public void exito(Uri uri) {
                        capturaPendiente = uri;
                        fotoLista.postValue(new Evento<>(uri));
                    }

                    @Override
                    public void fallo(FalloMedio motivo) {
                        aviso.postValue(new Evento<>(motivo.getMensaje()));
                    }
                });
    }

    public LiveData<Evento<Uri>> getFotoLista() { return fotoLista; }

    @Nullable public Uri getCapturaPendiente() { return capturaPendiente; }

    public void restaurarCaptura(@Nullable Uri uri) {
        if (capturaPendiente == null) capturaPendiente = uri;
    }

    /** RM-01: la foto se guarda en la ruta que se graba, con el último punto como posición. */
    public void alHacerFoto(boolean ok) {
        Uri uri = capturaPendiente;
        capturaPendiente = null;
        if (uri == null) return;
        long id = grabacion.getIdRutaEnCurso();
        if (!ok || id == Ruta.SIN_ID) {
            AlmacenMultimedia.getInstancia(getApplication()).borrarCaptura(uri);
            aviso.setValue(new Evento<>(R.string.multimedia_foto_cancelada));
            return;
        }
        Punto p = grabacion.getUltimoPunto();
        multimedia.guardarFoto(id, uri, p == null ? null : p.getLat(), p == null ? null : p.getLon(),
                avisar(R.string.multimedia_foto_guardada));
    }

    /** RM-08: empieza la nota. Quien llama ya tiene el permiso RECORD_AUDIO. */
    @SuppressLint("MissingPermission")
    public void empezarNota() {
        if (grabadora.grabando()) return;
        long id = rutaEnCurso();
        if (id == Ruta.SIN_ID) return;
        try {
            grabadora.iniciar(getApplication(), multimedia.archivoNota(), this::pararNota);
        } catch (IOException | RuntimeException e) {
            Registro.errorMedio("No se pudo grabar la nota", e); // RM-15: mensaje, sin cerrar la app
            aviso.setValue(new Evento<>(R.string.nota_error));
            return;
        }
        rutaDeLaNota = id;
        grabandoNota.setValue(true);
        tiempoNota.setValue(0L);
        reloj.post(tic);
    }

    /** Para la nota (pulsando, a los 2 minutos o al salir de la pantalla) y la guarda con su posición. */
    public void pararNota() {
        if (!grabadora.grabando()) return;
        reloj.removeCallbacks(tic);
        GrabadoraNotas.NotaGrabada nota = grabadora.parar();
        grabandoNota.setValue(false);
        if (nota == null) {
            aviso.setValue(new Evento<>(R.string.nota_demasiado_corta));
            return;
        }
        Punto p = grabacion.getUltimoPunto();
        multimedia.guardarNota(rutaDeLaNota, nota, p == null ? null : p.getLat(), p == null ? null : p.getLon(),
                avisar(R.string.nota_guardada));
    }

    /** RPM-09 (permiso denegado): la nota se escribe y se añade a las notas de la ruta. */
    public void guardarNotaTexto(String texto) {
        long id = rutaEnCurso();
        if (id == Ruta.SIN_ID || texto.trim().isEmpty()) return;
        String hora = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(new java.util.Date());
        RutasRepositorio.getInstancia(getApplication()).anadirNota(id,
                getApplication().getString(R.string.nota_texto_con_hora, hora, texto.trim()), new Resultado<>() {
                    @Override
                    public void exito(@Nullable Boolean ok) {
                        aviso.postValue(new Evento<>(R.string.nota_texto_guardada));
                    }

                    @Override
                    public void error() {
                        aviso.postValue(new Evento<>(R.string.error_guardar));
                    }
                });
    }

    private FalloMedio.AlTerminar<Multimedia> avisar(int exito) {
        return new FalloMedio.AlTerminar<>() {
            @Override
            public void exito(Multimedia m) {
                aviso.postValue(new Evento<>(exito));
            }

            @Override
            public void fallo(FalloMedio motivo) {
                aviso.postValue(new Evento<>(motivo.getMensaje()));
            }
        };
    }

    @Override
    protected void onCleared() {
        pararNota(); // RM-18: la grabadora nunca queda abierta
        reloj.removeCallbacks(tic);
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

    /** @param centro {@code null} si el mapa todavía no enseñaba la grabación */
    public void guardarVistaMapa(@Nullable GeoPoint centro, double zoom) {
        centroMapa = centro;
        zoomMapa = zoom;
    }

    @Nullable public GeoPoint getCentroMapa() { return centroMapa; }
    public double getZoomMapa() { return zoomMapa; }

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
        pararNota(); // la nota se guarda antes de cerrar la ruta
        GrabacionService.enviar(getApplication(), GrabacionService.ACCION_FINALIZAR);
    }
}
