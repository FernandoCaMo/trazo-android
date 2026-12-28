package io.github.fernandocamo.trazo.ui.multimedia;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemNotaVozBinding;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/**
 * Notas de voz (RM-09). Solo una suena a la vez: el adaptador guarda cuál, si está sonando y por
 * dónde va, y solo repinta esa fila al avanzar (con un «payload», sin rehacer la lista entera).
 */
public class AdaptadorNotas extends ListAdapter<Multimedia, AdaptadorNotas.FilaNota> {

    private static final Object PROGRESO = new Object();

    public interface AlPulsar {
        void reproducir(Multimedia nota);

        void saltar(Multimedia nota, int posicionMs);

        void borrar(Multimedia nota);
    }

    private final AlPulsar alPulsar;
    private long idSonando = -1;
    private boolean reproduciendo;
    private int posicionMs;
    private int duracionMs;

    public AdaptadorNotas(AlPulsar alPulsar) {
        super(AdaptadorFotos.DIFERENCIAS);
        this.alPulsar = alPulsar;
    }

    public void alPreparar(long id, int duracion) {
        idSonando = id;
        duracionMs = duracion;
        posicionMs = 0;
        repintar(id, null);
    }

    public void alAvanzar(long id, int posicion) {
        if (id != idSonando) return;
        posicionMs = posicion;
        repintar(id, PROGRESO);
    }

    public void alCambiarEstado(long id, boolean sonando) {
        if (id != idSonando) return;
        reproduciendo = sonando;
        repintar(id, null);
    }

    public void alTerminar(long id) {
        if (id != idSonando) return;
        reproduciendo = false;
        posicionMs = 0;
        repintar(id, null);
    }

    /** Reproductor liberado (al salir de la pantalla o si falla): ninguna fila suena. */
    public void alLiberar() {
        long antes = idSonando;
        idSonando = -1;
        reproduciendo = false;
        posicionMs = 0;
        repintar(antes, null);
    }

    private void repintar(long id, Object payload) {
        List<Multimedia> lista = getCurrentList();
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).getId() == id) notifyItemChanged(i, payload);
        }
    }

    @NonNull
    @Override
    public FilaNota onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new FilaNota(ItemNotaVozBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull FilaNota f, int posicion, @NonNull List<Object> payloads) {
        if (payloads.contains(PROGRESO) && payloads.size() == 1) {
            pintarProgreso(f, getItem(posicion));
        } else {
            super.onBindViewHolder(f, posicion, payloads);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull FilaNota f, int posicion) {
        Multimedia nota = getItem(posicion);
        Context c = f.b.getRoot().getContext();
        int numero = posicion + 1;
        String hora = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(nota.getFecha()));
        f.b.textoNota.setText(c.getString(nota.tienePosicion() ? R.string.multimedia_nota_con_posicion
                : R.string.multimedia_nota, numero, hora));
        boolean esta = nota.getId() == idSonando;
        boolean sonando = esta && reproduciendo;
        f.b.botonReproducir.setIconResource(sonando ? R.drawable.ic_pausar : R.drawable.ic_iniciar);
        f.b.botonReproducir.setContentDescription(c.getString(sonando ? R.string.a11y_pausar_nota
                : R.string.a11y_reproducir_nota, numero));
        f.b.botonReproducir.setOnClickListener(v -> alPulsar.reproducir(nota));
        f.b.botonBorrar.setContentDescription(c.getString(R.string.a11y_borrar_nota, numero));
        f.b.botonBorrar.setOnClickListener(v -> alPulsar.borrar(nota));
        f.b.barra.setContentDescription(c.getString(R.string.a11y_progreso_nota, numero));
        f.b.barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar barra, int progreso, boolean delUsuario) {
                if (delUsuario) f.b.textoTiempo.setText(tiempo(progreso, barra.getMax()));
            }

            @Override
            public void onStartTrackingTouch(SeekBar barra) { }

            @Override
            public void onStopTrackingTouch(SeekBar barra) {
                alPulsar.saltar(nota, barra.getProgress());
            }
        });
        Accesibilidad.accionPulsar(f.b.botonReproducir, sonando ? R.string.a11y_accion_pausar : R.string.a11y_accion_reproducir);
        pintarProgreso(f, nota);
    }

    private void pintarProgreso(FilaNota f, Multimedia nota) {
        boolean esta = nota.getId() == idSonando;
        int total = esta && duracionMs > 0 ? duracionMs
                : (int) (nota.getDuracionMs() == null ? 0 : nota.getDuracionMs());
        int actual = esta ? posicionMs : 0;
        f.b.barra.setEnabled(esta);
        f.b.barra.setMax(Math.max(1, total));
        f.b.barra.setProgress(actual);
        f.b.textoTiempo.setText(tiempo(actual, total));
        Context c = f.b.getRoot().getContext();
        ViewCompat.setStateDescription(f.b.barra, c.getString(R.string.a11y_tiempo_de,
                Accesibilidad.duracionClip(c, actual), Accesibilidad.duracionClip(c, total)));
    }

    private static String tiempo(int actual, int total) {
        return Formatos.minutosSegundos(actual) + " / " + Formatos.minutosSegundos(total);
    }

    static class FilaNota extends RecyclerView.ViewHolder {
        final ItemNotaVozBinding b;

        FilaNota(ItemNotaVozBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
