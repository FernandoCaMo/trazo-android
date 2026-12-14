package io.github.fernandocamo.trazo.ui.comun;

import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

import io.github.fernandocamo.trazo.R;

/** Mensajes breves al usuario y utilidades de teclado. */
public final class Avisos {

    private Avisos() { }

    /** Snackbar encima de la barra inferior (si no, la taparía). En horizontal la barra es lateral y no estorba. */
    public static void mostrar(Fragment fragment, @StringRes int texto) {
        mostrar(fragment, fragment.getString(texto));
    }

    public static void mostrar(Fragment fragment, CharSequence texto) {
        Snackbar aviso = Snackbar.make(fragment.requireView(), texto, Snackbar.LENGTH_SHORT);
        View navegacion = fragment.requireActivity().findViewById(R.id.navegacion_principal);
        if (navegacion instanceof BottomNavigationView) aviso.setAnchorView(navegacion);
        aviso.show();
    }

    public static void ocultarTeclado(View vista) {
        InputMethodManager imm = (InputMethodManager) vista.getContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(vista.getWindowToken(), 0);
        vista.clearFocus();
    }
}
