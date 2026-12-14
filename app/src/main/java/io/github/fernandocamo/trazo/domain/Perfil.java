package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

/** Perfil local del usuario (SharedPreferences). Inmutable. */
public final class Perfil {

    /** Límites del peso (kg): se usa para estimar las calorías. */
    public static final double PESO_MINIMO_KG = 30;
    public static final double PESO_MAXIMO_KG = 250;

    public static final Perfil VACIO = new Perfil("", null, "", "");

    private final String alias;
    @Nullable private final Double pesoKg;
    private final String contactoNombre;
    private final String contactoTelefono;

    public Perfil(String alias, @Nullable Double pesoKg, String contactoNombre, String contactoTelefono) {
        this.alias = alias;
        this.pesoKg = pesoKg;
        this.contactoNombre = contactoNombre;
        this.contactoTelefono = contactoTelefono;
    }

    public String getAlias() { return alias; }
    @Nullable public Double getPesoKg() { return pesoKg; }
    public String getContactoNombre() { return contactoNombre; }
    public String getContactoTelefono() { return contactoTelefono; }

    public static boolean pesoValido(double kg) {
        return kg >= PESO_MINIMO_KG && kg <= PESO_MAXIMO_KG;
    }

    /**
     * Interpreta el peso escrito por el usuario, con coma o punto decimal («72,5» o «72.5»).
     *
     * @return el peso, o {@code null} si el texto está vacío
     * @throws NumberFormatException si no es un número
     */
    @Nullable
    public static Double interpretarPeso(String texto) {
        String limpio = texto.trim().replace(',', '.');
        if (limpio.isEmpty()) return null;
        double kg = Double.parseDouble(limpio);
        if (Double.isNaN(kg) || Double.isInfinite(kg)) throw new NumberFormatException(texto);
        return kg;
    }
}
