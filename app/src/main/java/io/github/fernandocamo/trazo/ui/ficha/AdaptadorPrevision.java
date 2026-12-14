package io.github.fernandocamo.trazo.ui.ficha;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemPrevisionHoraBinding;
import io.github.fernandocamo.trazo.domain.PrevisionHora;

/** Fila horizontal de la previsión por horas. */
public class AdaptadorPrevision extends ListAdapter<PrevisionHora, AdaptadorPrevision.HoraPrevision> {

    private static final DiffUtil.ItemCallback<PrevisionHora> DIFERENCIAS = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull PrevisionHora a, @NonNull PrevisionHora b) {
            return a.getHora().equals(b.getHora());
        }

        @Override
        public boolean areContentsTheSame(@NonNull PrevisionHora a, @NonNull PrevisionHora b) {
            return a.getTemperaturaC() == b.getTemperaturaC() && a.getProbPrecipitacion() == b.getProbPrecipitacion()
                    && a.getVientoKmh() == b.getVientoKmh();
        }
    };

    public AdaptadorPrevision() {
        super(DIFERENCIAS);
    }

    @NonNull
    @Override
    public HoraPrevision onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new HoraPrevision(ItemPrevisionHoraBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull HoraPrevision fila, int posicion) {
        fila.enlazar(getItem(posicion));
    }

    static class HoraPrevision extends RecyclerView.ViewHolder {

        private final ItemPrevisionHoraBinding b;

        HoraPrevision(ItemPrevisionHoraBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void enlazar(PrevisionHora p) {
            Context c = b.getRoot().getContext();
            String temperatura = c.getString(R.string.formato_temperatura, p.getTemperaturaC());
            String lluvia = c.getString(R.string.formato_porcentaje, p.getProbPrecipitacion());
            String viento = c.getString(R.string.formato_viento, p.getVientoKmh());
            b.textoHora.setText(p.getHora());
            b.textoTemperatura.setText(temperatura);
            b.textoLluvia.setText(lluvia);
            b.textoViento.setText(viento);
            b.getRoot().setContentDescription(
                    c.getString(R.string.desc_prevision_hora, p.getHora(), temperatura, lluvia, viento));
        }
    }
}
