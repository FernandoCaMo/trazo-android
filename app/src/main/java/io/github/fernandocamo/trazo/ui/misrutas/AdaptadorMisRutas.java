package io.github.fernandocamo.trazo.ui.misrutas;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import io.github.fernandocamo.trazo.multimedia.Miniaturas;
import io.github.fernandocamo.trazo.ui.comun.Accesibilidad;
import io.github.fernandocamo.trazo.R;
import io.github.fernandocamo.trazo.databinding.ItemMiRutaBinding;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.ui.comun.Formatos;

public class AdaptadorMisRutas extends ListAdapter<Ruta, AdaptadorMisRutas.TarjetaMiRuta> {

    /** Se pulsa una tarjeta o su botón de opciones: el menú se ancla al botón. */
    public interface AlPulsar {
        void opciones(Ruta ruta, View ancla);
    }

    private final AlPulsar alPulsar;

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

    public AdaptadorMisRutas(AlPulsar alPulsar) {
        super(DIFERENCIAS);
        this.alPulsar = alPulsar;
    }

    @NonNull
    @Override
    public TarjetaMiRuta onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        return new TarjetaMiRuta(ItemMiRutaBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
    }

    @Override
    public void onBindViewHolder(@NonNull TarjetaMiRuta tarjeta, int posicion) {
        Ruta ruta = getItem(posicion);
        tarjeta.enlazar(ruta);
        tarjeta.b.getRoot().setOnClickListener(v -> alPulsar.opciones(ruta, tarjeta.b.botonOpciones));
        tarjeta.b.botonOpciones.setOnClickListener(v -> alPulsar.opciones(ruta, tarjeta.b.botonOpciones));
        Accesibilidad.accionPulsar(tarjeta.b.getRoot(), R.string.a11y_accion_opciones);
    }

    static class TarjetaMiRuta extends RecyclerView.ViewHolder {

        final ItemMiRutaBinding b;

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
            boolean conNotas = r.getNotas() != null && !r.getNotas().isEmpty();
            b.textoNotas.setVisibility(conNotas ? View.VISIBLE : View.GONE);
            b.textoNotas.setText(r.getNotas());
            b.botonOpciones.setContentDescription(c.getString(R.string.mis_rutas_opciones, r.getNombre()));
            // RM-04: la portada se decodifica reducida y fuera del hilo principal.
            b.imagenPortada.setVisibility(r.getFotoUri() == null ? View.GONE : View.VISIBLE);
            if (r.getFotoUri() != null) {
                Miniaturas.getInstancia(c).cargar(b.imagenPortada, r.getFotoUri(), false,
                        c.getResources().getDisplayMetrics().widthPixels / 2);
            }

            String descripcion = c.getString(R.string.desc_tarjeta_mi_ruta,
                    r.getNombre(), origen, fecha, distancia, duracion, desnivel);
            b.getRoot().setContentDescription(conNotas ? descripcion + " " + r.getNotas() : descripcion);
        }
    }
}
