package io.github.fernandocamo.trazo.ui.multimedia;

import android.content.Context;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemVideoBinding;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.multimedia.Miniaturas;
import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/** Vídeos de una ruta: primer fotograma, duración, resolución y tamaño (lo que se ha ahorrado al convertir). */
public class AdaptadorVideos extends ListAdapter<Multimedia, AdaptadorVideos.FilaVideo> {

    public interface AlPulsar {
        void ver(Multimedia video);

        void borrar(Multimedia video);
    }

    private final AlPulsar alPulsar;
    private final Miniaturas miniaturas;

    public AdaptadorVideos(Context c, AlPulsar alPulsar) {
        super(AdaptadorFotos.DIFERENCIAS);
        this.alPulsar = alPulsar;
        this.miniaturas = Miniaturas.getInstancia(c);
    }

    @NonNull
    @Override
    public FilaVideo onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new FilaVideo(ItemVideoBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull FilaVideo f, int posicion) {
        Multimedia v = getItem(posicion);
        Context c = f.b.getRoot().getContext();
        int numero = posicion + 1;
        miniaturas.cargar(f.b.imagen, v.getUri(), true, c.getResources().getDimensionPixelSize(R.dimen.miniatura_video));
        long ms = v.getDuracionMs() == null ? 0 : v.getDuracionMs();
        String tamano = Formatter.formatShortFileSize(c, v.getBytes() == null ? 0 : v.getBytes());
        String resolucion = v.getAncho() == null || v.getAlto() == null ? ""
                : c.getString(R.string.multimedia_resolucion, v.getAncho(), v.getAlto());
        f.b.textoVideo.setText(c.getString(R.string.multimedia_video, numero, Formatos.minutosSegundos(ms), resolucion, tamano));
        f.b.getRoot().setContentDescription(c.getString(R.string.a11y_video, numero,
                Accesibilidad.duracionClip(c, ms), tamano));
        f.b.getRoot().setOnClickListener(x -> alPulsar.ver(v));
        Accesibilidad.accionPulsar(f.b.getRoot(), R.string.a11y_accion_ver_video);
        f.b.botonBorrar.setContentDescription(c.getString(R.string.a11y_borrar_video, numero));
        f.b.botonBorrar.setOnClickListener(x -> alPulsar.borrar(v));
    }

    static class FilaVideo extends RecyclerView.ViewHolder {
        final ItemVideoBinding b;

        FilaVideo(ItemVideoBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
