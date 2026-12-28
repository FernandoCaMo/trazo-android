package io.github.fernandocamo.trazo.data.repo;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import io.github.fernandocamo.trazo.data.local.DatosUsuarioDao;
import io.github.fernandocamo.trazo.data.local.EjecutorBD;
import io.github.fernandocamo.trazo.data.local.TrazoDBHelper;
import io.github.fernandocamo.trazo.domain.Perfil;
import io.github.fernandocamo.trazo.multimedia.AlmacenMultimedia;

/**
 * Perfil local en SharedPreferences (RF-19, RP-13). Son pocos datos y sin relaciones: no
 * necesitan SQLite. Nunca salen del móvil (RL-01).
 */
public final class PerfilRepositorio {

    private static final String ARCHIVO = "perfil";
    private static final String ALIAS = "alias";
    private static final String PESO_KG = "peso_kg";
    private static final String CONTACTO_NOMBRE = "contacto_nombre";
    private static final String CONTACTO_TELEFONO = "contacto_telefono";

    private static volatile PerfilRepositorio instancia;

    private final SharedPreferences preferencias;
    private final DatosUsuarioDao datosUsuarioDao;
    private final MultimediaRepositorio multimedia;
    private final AlmacenMultimedia almacen;

    private PerfilRepositorio(Context app) {
        multimedia = MultimediaRepositorio.getInstancia(app);
        almacen = AlmacenMultimedia.getInstancia(app);
        preferencias = app.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
        datosUsuarioDao = new DatosUsuarioDao(TrazoDBHelper.getInstancia(app));
    }

    public static PerfilRepositorio getInstancia(Context context) {
        if (instancia == null) {
            synchronized (PerfilRepositorio.class) {
                if (instancia == null) instancia = new PerfilRepositorio(context.getApplicationContext());
            }
        }
        return instancia;
    }

    /** La primera lectura de SharedPreferences va a disco: se hace fuera del hilo principal. */
    public void cargar(Resultado<Perfil> resultado) {
        EjecutorBD.ejecutar(() -> resultado.exito(obtener()));
    }

    Perfil obtener() {
        Double peso = preferencias.contains(PESO_KG) ? (double) preferencias.getFloat(PESO_KG, 0) : null;
        return new Perfil(
                preferencias.getString(ALIAS, ""),
                peso,
                preferencias.getString(CONTACTO_NOMBRE, ""),
                preferencias.getString(CONTACTO_TELEFONO, ""));
    }

    /** {@code apply()} escribe el archivo en segundo plano: no bloquea la interfaz. */
    public void guardar(Perfil p) {
        SharedPreferences.Editor editor = preferencias.edit()
                .putString(ALIAS, p.getAlias())
                .putString(CONTACTO_NOMBRE, p.getContactoNombre())
                .putString(CONTACTO_TELEFONO, p.getContactoTelefono());
        if (p.getPesoKg() == null) editor.remove(PESO_KG);
        else editor.putFloat(PESO_KG, p.getPesoKg().floatValue());
        editor.apply();
    }

    /**
     * «Borrar mis datos» (RF-19, RP-13, RL-02): perfil, rutas propias (con sus puntos, en
     * cascada), favoritos y caché del tiempo (guarda las coordenadas de las rutas consultadas).
     * Las tablas se vacían en una transacción: o todo o nada. El catálogo es público y se conserva.
     * Fase 8 (RM-19): también las fotos, notas de voz y vídeos (sus filas caen en cascada con las
     * rutas; los archivos se borran después).
     */
    @SuppressLint("ApplySharedPref") // commit() a propósito: ya estamos fuera del hilo principal
    public void borrarTodo(Resultado<Void> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                datosUsuarioDao.borrarTodo();
                multimedia.alBorrarTodo();
                almacen.borrarTodo();
                preferencias.edit().clear().commit(); // ya estamos en segundo plano: commit confirma la escritura
                resultado.exito(null);
            } catch (RuntimeException e) {
                Registro.error("Error al borrar los datos del usuario", e);
                resultado.error();
            }
        });
    }
}
