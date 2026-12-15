package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Enlace a una ruta del catálogo, {@code trazo://ruta/{id}} (RF-16, RC-20, RC-21). Es lo que se graba en
 * las etiquetas NFC de los paneles de inicio de sendero y lo que abre la ficha al leerlas.
 * Se trata como texto (sin {@code android.net.Uri}) para poder probarlo con JUnit; el id se valida
 * porque llega de una etiqueta que cualquiera puede escribir.
 */
public final class EnlaceRuta {

    public static final String ESQUEMA = "trazo";
    public static final String HOST = "ruta";
    private static final String PREFIJO = ESQUEMA + "://" + HOST + "/";
    /** Ids de trazo-data: minúsculas, cifras y guiones («rio-chillar»). */
    private static final Pattern ID_VALIDO = Pattern.compile("[a-z0-9][a-z0-9-]{0,63}");

    private EnlaceRuta() { }

    /** {@code trazo://ruta/rio-chillar}. */
    public static String crear(String idRemoto) {
        if (!esIdValido(idRemoto)) throw new IllegalArgumentException("Id de ruta no válido: " + idRemoto);
        return PREFIJO + idRemoto;
    }

    /**
     * Id de la ruta de un enlace, o {@code null} si no es un enlace de Trazo válido. Acepta el
     * esquema y el host en mayúsculas (los URI no distinguen) y una barra final.
     */
    @Nullable
    public static String idDe(@Nullable String enlace) {
        if (enlace == null) return null;
        String e = enlace.trim();
        if (e.length() <= PREFIJO.length()
                || !e.substring(0, PREFIJO.length()).toLowerCase(Locale.ROOT).equals(PREFIJO)) {
            return null;
        }
        String id = e.substring(PREFIJO.length());
        if (id.endsWith("/")) id = id.substring(0, id.length() - 1);
        return esIdValido(id) ? id : null;
    }

    public static boolean esIdValido(@Nullable String id) {
        return id != null && ID_VALIDO.matcher(id).matches();
    }
}
