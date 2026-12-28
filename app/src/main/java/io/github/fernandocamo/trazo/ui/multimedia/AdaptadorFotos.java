package io.github.fernandocamo.trazo.ui.multimedia;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemFotoBinding;
import io.github.fernandocamo.trazo.domain.Multimedia;
import io.github.fernandocamo.trazo.multimedia.Miniaturas;
import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;

/** Miniaturas de las fotos de una ruta. La portada lleva su etiqueta. */
public class AdaptadorFotos extends ListAdapter<Multimedia, AdaptadorFotos.TarjetaFoto> {

    public interface AlPulsar {
        void opciones(Multimedia foto, View ancla);
    }

    static final DiffUtil.ItemCallback<Multimedia> DIFERENCIAS = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull Multimedia a, @NonNull Multimedia b) {
            return a.getId() == b.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Multimedia a, @NonNull Multimedia b) {
            return a.equals(b);
        }
    };

    private final AlPulsar alPulsar;
    private final Miniaturas miniaturas;
    @Nullable private String portada;

    public AdaptadorFotos(Context c, AlPulsar alPulsar) {
        super(DIFERENCIAS);
        this.alPulsar = alPulsar;
        this.miniaturas = Miniaturas.getInstancia(c);
    }

    public void setPortada(@Nullable String uri) {
        if (Objects.equals(portada, uri)) return;
        portada = uri;
        notifyItemRangeChanged(0, getItemCount());
    }

    /**
     * La etiqueta de TalkBack dice «Foto 1 de N»: si cambia el número de fotos, DiffUtil no vuelve
     * a pintar las que no han cambiado y se quedarían con el total viejo.
     */
    @Override
    public void onCurrentListChanged(@NonNull List<Multimedia> anterior, @NonNull List<Multimedia> actual) {
        if (anterior.size() != actual.size()) notifyItemRangeChanged(0, actual.size());
    }

    @NonNull
    @Override
    public TarjetaFoto onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new TarjetaFoto(ItemFotoBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull TarjetaFoto t, int posicion) {
        Multimedia foto = getItem(posicion);
        Context c = t.b.getRoot().getContext();
        int lado = c.getResources().getDimensionPixelSize(R.dimen.miniatura_foto);
        miniaturas.cargar(t.b.imagen, foto.getUri(), false, lado);
        boolean esPortada = foto.getUri().equals(portada);
        t.b.etiquetaPortada.setVisibility(esPortada ? View.VISIBLE : View.GONE);
        String hora = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(foto.getFecha()));
        String descripcion = c.getString(R.string.a11y_foto, posicion + 1, getItemCount(), hora);
        t.b.getRoot().setContentDescription(esPortada
                ? descripcion + " " + c.getString(R.string.multimedia_es_portada) : descripcion);
        t.b.getRoot().setOnClickListener(v -> alPulsar.opciones(foto, v));
        Accesibilidad.accionPulsar(t.b.getRoot(), R.string.a11y_accion_opciones);
    }

    static class TarjetaFoto extends RecyclerView.ViewHolder {
        final ItemFotoBinding b;

        TarjetaFoto(ItemFotoBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
