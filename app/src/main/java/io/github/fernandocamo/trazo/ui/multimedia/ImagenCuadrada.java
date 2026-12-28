package io.github.fernandocamo.trazo.ui.multimedia;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

/** ImageView tan alta como ancha: la vista previa del recuerdo (1.080 × 1.080) ocupa el ancho de la pantalla. */
public class ImagenCuadrada extends AppCompatImageView {

    public ImagenCuadrada(Context context) {
        super(context);
    }

    public ImagenCuadrada(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public ImagenCuadrada(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int anchoSpec, int altoSpec) {
        super.onMeasure(anchoSpec, anchoSpec);
    }
}
