package io.github.fernandocamo.trazo.ui.misrutas;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemMiRutaBinding;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

public class AdaptadorMisRutas extends ListAdapter<Ruta, AdaptadorMisRutas.TarjetaMiRuta> {

    private static final DiffUtil.ItemCallback<Ruta> DIFERENCIAS = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull Ruta a, @NonNull Ruta b) {
            return a.getId() == b.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Ruta a, @NonNull Ruta b) {
            return a.equals(b);
        }
    };

    public AdaptadorMisRutas() {
        super(DIFERENCIAS);
    }

    @NonNull
    @Override
    public TarjetaMiRuta onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new TarjetaMiRuta(ItemMiRutaBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull TarjetaMiRuta tarjeta, int posicion) {
        tarjeta.enlazar(getItem(posicion));
    }

    static class TarjetaMiRuta extends RecyclerView.ViewHolder {

        private final ItemMiRutaBinding b;

        TarjetaMiRuta(ItemMiRutaBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void enlazar(Ruta r) {
            Context c = b.getRoot().getContext();
            String origen = Formatos.origen(c, r.getOrigen());
            String fecha = Formatos.fecha(r.getFechaInicio());
            String distancia = Formatos.distanciaKm(c, r.getDistanciaM() / 1000.0);
            String duracion = Formatos.duracionMs(c, r.getDuracionMs());
            String desnivel = Formatos.desnivelPositivo(c, r.getDesnivelPosM());

            b.textoNombre.setText(r.getNombre());
            b.etiquetaOrigen.setText(origen);
            b.textoFecha.setText(fecha);
            b.textoDistancia.setText(distancia);
            b.textoDuracion.setText(duracion);
            b.textoDesnivel.setText(desnivel);
            // Una ruta importada de un GPX no tiene pasos: se oculta el dato en vez de mostrar 0.
            b.textoPasos.setVisibility(r.getPasos() > 0 ? View.VISIBLE : View.GONE);
            b.textoPasos.setText(Formatos.pasos(c, r.getPasos()));

            b.getRoot().setContentDescription(c.getString(R.string.desc_tarjeta_mi_ruta,
                    r.getNombre(), origen, fecha, distancia, duracion, desnivel));
        }
    }
}
