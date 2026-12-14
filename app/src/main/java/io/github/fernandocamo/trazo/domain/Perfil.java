package io.github.fernandocamo.trazo.domain;

/** Perfil local del usuario (en la fase 2 se guarda en SharedPreferences). */
public final class Perfil {

    public static final Perfil VACIO = new Perfil("", "", "");

    private final String nombre;
    private final String contactoNombre;
    private final String contactoTelefono;

    public Perfil(String nombre, String contactoNombre, String contactoTelefono) {
        this.nombre = nombre;
        this.contactoNombre = contactoNombre;
        this.contactoTelefono = contactoTelefono;
    }

    public String getNombre() { return nombre; }
    public String getContactoNombre() { return contactoNombre; }
    public String getContactoTelefono() { return contactoTelefono; }
}
