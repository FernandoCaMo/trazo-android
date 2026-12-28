package io.github.fernandocamo.trazo.ui.explorar;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;
import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemRutaCatalogoBinding;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

/** Lista del catálogo. ListAdapter calcula las diferencias al filtrar y anima los cambios. */
public class AdaptadorRutasCatalogo extends ListAdapter<RutaCatalogo, AdaptadorRutasCatalogo.TarjetaRuta> {

    public interface AlPulsarRuta {
        void alPulsar(RutaCatalogo ruta);
    }

    private static final DiffUtil.ItemCallback<RutaCatalogo> DIFERENCIAS = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull RutaCatalogo a, @NonNull RutaCatalogo b) {
            return a.getIdRemoto().equals(b.getIdRemoto());
        }

        @Override
        public boolean areContentsTheSame(@NonNull RutaCatalogo a, @NonNull RutaCatalogo b) {
            return a.equals(b);
        }
    };

    private final AlPulsarRuta alPulsar;

    public AdaptadorRutasCatalogo(AlPulsarRuta alPulsar) {
        super(DIFERENCIAS);
        this.alPulsar = alPulsar;
    }

    @NonNull
    @Override
    public TarjetaRuta onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new TarjetaRuta(ItemRutaCatalogoBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull TarjetaRuta tarjeta, int posicion) {
        tarjeta.enlazar(getItem(posicion), alPulsar);
    }

    static class TarjetaRuta extends RecyclerView.ViewHolder {

        private final ItemRutaCatalogoBinding b;

        TarjetaRuta(ItemRutaCatalogoBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void enlazar(RutaCatalogo r, AlPulsarRuta alPulsar) {
            Context c = b.getRoot().getContext();
            String ubicacion = Formatos.ubicacion(c, r);
            String distancia = Formatos.distanciaKm(c, r.getDistanciaKm());
            String desnivel = Formatos.metros(c, r.getDesnivelM());
            String duracion = Formatos.duracionMin(c, r.getDuracionMin());
            String tipo = Formatos.tipo(c, r.isCircular());

            b.textoNombre.setText(r.getNombre());
            b.textoUbicacion.setText(ubicacion);
            Formatos.pintarEtiquetaDificultad(b.etiquetaDificultad, r.getDificultad());
            b.textoDistancia.setText(distancia);
            b.textoDesnivel.setText(desnivel);
            b.textoDuracion.setText(duracion);
            b.textoTipo.setText(tipo);
            b.textoTipo.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    r.isCircular() ? R.drawable.ic_circular : R.drawable.ic_lineal, 0, 0, 0);

            b.iconoFavorita.setVisibility(r.isFavorita() ? View.VISIBLE : View.GONE);
            String descripcion = c.getString(R.string.desc_tarjeta_ruta, r.getNombre(), ubicacion,
                    Formatos.dificultad(c, r.getDificultad()), distancia, desnivel, duracion, tipo);
            b.getRoot().setContentDescription(r.isFavorita()
                    ? descripcion + " " + c.getString(R.string.desc_favorita) : descripcion);
            b.getRoot().setOnClickListener(v -> alPulsar.alPulsar(r));
            Accesibilidad.accionPulsar(b.getRoot(), R.string.a11y_accion_abrir_ficha);
        }
    }
}
