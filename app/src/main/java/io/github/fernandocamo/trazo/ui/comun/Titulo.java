package io.github.fernandocamo.trazo.ui.comun;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

/**
 * Cambia el título de la barra superior desde un Fragment. No vale {@code Activity.setTitle()}:
 * con una Toolbar como barra, NavigationUI pone el título con {@code ActionBar.setTitle()} y a
 * partir de ahí la Toolbar ignora el de la ventana.
 */
public final class Titulo {

    private Titulo() { }

    public static void poner(Fragment fragment, CharSequence titulo) {
        if (!(fragment.getActivity() instanceof AppCompatActivity)) return;
        ActionBar barra = ((AppCompatActivity) fragment.getActivity()).getSupportActionBar();
        if (barra != null) barra.setTitle(titulo);
    }
}
