package io.github.fernandocamo.trazo.ui.multimedia;

import android.app.Application;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.IOException;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.data.repo.MultimediaRepositorio;
import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.data.repo.Resultado;
import io.github.fernandocamo.trazo.data.repo.RutasRepositorio;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.multimedia.FalloMedio;
import io.github.fernandocamo.trazo.multimedia.Filtro;
import io.github.fernandocamo.trazo.multimedia.Recuerdo;
import io.github.fernandocamo.trazo.ui.comun.Evento;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/**
 * Crear recuerdo (CU-12). La foto se carga una vez reducida (lado menor ≥ 1.080 px). La vista
 * previa se pinta a 540 px en el hilo de multimedia, así cambiar de filtro es inmediato; la imagen
 * de 1.080 px solo se genera al compartir o guardar. Los Bitmap se liberan en {@link #onCleared()}.
 */
public class RecuerdoViewModel extends AndroidViewModel {

    private final MultimediaRepositorio multimedia;
    private final RutasRepositorio rutas;

    private final MutableLiveData<Bitmap> vistaPrevia = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ocupado = new MutableLiveData<>(true);
    private final MutableLiveData<Evento<Integer>> aviso = new MutableLiveData<>();
    private final MutableLiveData<Evento<Uri>> compartir = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> cerrar = new MutableLiveData<>();

    @Nullable private Bitmap base;
    @Nullable private String titulo;
    @Nullable private String resumen;
    private Filtro filtro = Filtro.ORIGINAL;
    private boolean cargado;

    public RecuerdoViewModel(@NonNull Application app) {
        super(app);
        multimedia = MultimediaRepositorio.getInstancia(app);
        rutas = RutasRepositorio.getInstancia(app);
    }

    public LiveData<Bitmap> getVistaPrevia() { return vistaPrevia; }
    public LiveData<Boolean> getOcupado() { return ocupado; }
    public LiveData<Evento<Integer>> getAviso() { return aviso; }
    public LiveData<Evento<Uri>> getCompartir() { return compartir; }
    /** La foto ya no existe o no se puede abrir: la pantalla se cierra tras avisar. */
    public LiveData<Evento<Boolean>> getCerrar() { return cerrar; }
    public Filtro getFiltro() { return filtro; }

    public void cargar(long idRuta, long idFoto) {
        if (cargado) return;
        cargado = true;
        rutas.obtener(idRuta, new Resultado<>() {
            @Override
            public void exito(@Nullable Ruta r) {
                if (r == null) {
                    fallar(R.string.medio_ruta_no_existe);
                    return;
                }
                titulo = r.getNombre();
                resumen = Formatos.resumenRecuerdo(getApplication(), r);
                multimedia.obtener(idFoto, new Resultado<>() {
                    @Override
                    public void exito(@Nullable Multimedia foto) {
                        if (foto == null) fallar(R.string.medio_error);
                        else cargarFoto(foto);
                    }

                    @Override
                    public void error() {
                        fallar(R.string.medio_error);
                    }
                });
            }

            @Override
            public void error() {
                fallar(R.string.medio_error);
            }
        });
    }

    private void cargarFoto(Multimedia foto) {
        multimedia.enSegundoPlano(() -> {
            try {
                base = Recuerdo.cargar(getApplication().getContentResolver(), Uri.parse(foto.getUri()), Recuerdo.LADO);
                pintar();
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                Registro.errorMedio("No se pudo cargar la foto del recuerdo", e);
                fallar(R.string.medio_formato_no_soportado);
            }
        });
    }

    private void fallar(int mensaje) {
        aviso.postValue(new Evento<>(mensaje));
        cerrar.postValue(new Evento<>(true));
    }

    public void elegirFiltro(Filtro f) {
        if (f == filtro) return;
        filtro = f;
        multimedia.enSegundoPlano(this::pintar);
    }

    /** En el hilo de multimedia. */
    private void pintar() {
        Bitmap b = base;
        if (b == null || b.isRecycled() || titulo == null || resumen == null) return;
        vistaPrevia.postValue(Recuerdo.dibujar(b, filtro, titulo, resumen, Recuerdo.LADO_VISTA_PREVIA));
        ocupado.postValue(false);
    }

    /** RM-07: compartir con otra app (FileProvider + ACTION_SEND) o guardar en la galería (MediaStore). */
    public void guardar(boolean enGaleria) {
        Bitmap b = base;
        if (b == null || titulo == null || resumen == null || Boolean.TRUE.equals(ocupado.getValue())) return;
        ocupado.setValue(true);
        multimedia.guardarRecuerdo(b, filtro, titulo, resumen, enGaleria, new FalloMedio.AlTerminar<>() {
            @Override
            public void exito(Uri uri) {
                ocupado.postValue(false);
                if (enGaleria) aviso.postValue(new Evento<>(R.string.recuerdo_guardado));
                else compartir.postValue(new Evento<>(uri));
            }

            @Override
            public void fallo(FalloMedio motivo) {
                ocupado.postValue(false);
                aviso.postValue(new Evento<>(motivo.getMensaje()));
            }
        });
    }

    /** RM-18: la foto cargada se libera al salir de la pantalla, cuando ya no la está pintando nadie. */
    @Override
    protected void onCleared() {
        Bitmap b = base;
        base = null;
        if (b != null) multimedia.enSegundoPlano(b::recycle);
        Registro.medio("Recuerdo: Bitmap liberado");
    }
}
