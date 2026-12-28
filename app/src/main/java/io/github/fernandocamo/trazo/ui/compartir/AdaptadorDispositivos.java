package io.github.fernandocamo.trazo.ui.compartir;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;
import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemDispositivoBinding;
import io.github.fernandocamo.trazo.inalambrico.BluetoothCompartir.Dispositivo;

/** Dispositivos Bluetooth del emisor: primero los vinculados, después los encontrados. */
public class AdaptadorDispositivos extends ListAdapter<Dispositivo, AdaptadorDispositivos.FilaDispositivo> {

    public interface AlElegir {
        void elegir(Dispositivo d);
    }

    private static final DiffUtil.ItemCallback<Dispositivo> DIFERENCIAS = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull Dispositivo a, @NonNull Dispositivo b) {
            return a.direccion.equals(b.direccion);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Dispositivo a, @NonNull Dispositivo b) {
            return a.equals(b);
        }
    };

    private final AlElegir alElegir;
    private boolean activo = true;

    public AdaptadorDispositivos(AlElegir alElegir) {
        super(DIFERENCIAS);
        this.alElegir = alElegir;
    }

    /** Mientras se envía no se puede elegir otro. */
    public void setActivo(boolean activo) {
        if (this.activo == activo) return;
        this.activo = activo;
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public FilaDispositivo onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new FilaDispositivo(ItemDispositivoBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull FilaDispositivo fila, int posicion) {
        Dispositivo d = getItem(posicion);
        Context c = fila.b.getRoot().getContext();
        String nombre = d.nombre != null ? d.nombre : c.getString(R.string.compartir_sin_nombre);
        String tipo = c.getString(d.vinculado ? R.string.compartir_vinculado : R.string.compartir_encontrado);
        fila.b.textoNombre.setText(nombre);
        fila.b.textoDetalle.setText(c.getString(R.string.compartir_detalle_dispositivo, tipo, d.direccion));
        fila.b.getRoot().setContentDescription(c.getString(R.string.desc_dispositivo, nombre, tipo));
        fila.b.getRoot().setEnabled(activo);
        fila.b.getRoot().setAlpha(activo ? 1f : 0.5f);
        fila.b.getRoot().setOnClickListener(v -> {
            if (activo) alElegir.elegir(d);
        });
        Accesibilidad.accionPulsar(fila.b.getRoot(), R.string.a11y_accion_enviar);
    }

    static class FilaDispositivo extends RecyclerView.ViewHolder {
        final ItemDispositivoBinding b;

        FilaDispositivo(ItemDispositivoBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
