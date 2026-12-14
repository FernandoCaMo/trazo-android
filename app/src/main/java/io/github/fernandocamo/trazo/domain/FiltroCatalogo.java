package io.github.fernandocamo.trazo.domain;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Búsqueda y filtros del catálogo (RF-02, RF-03). En la fase 1 se aplican en memoria;
 * en la fase 2 se traducen a una consulta SQL con parámetros {@code ?}.
 */
public final class FiltroCatalogo {

    private String texto = "";
    /** {@code null} = todas las provincias. */
    private String provincia;
    /** Vacío = todas las dificultades. */
    private final EnumSet<Dificultad> dificultades = EnumSet.noneOf(Dificultad.class);
    /** {@code null} = sin límite. */
    private Double distanciaMinKm;
    private Double distanciaMaxKm;
    private boolean soloCirculares;

    public FiltroCatalogo() { }

    public FiltroCatalogo(FiltroCatalogo otro) {
        texto = otro.texto;
        provincia = otro.provincia;
        dificultades.addAll(otro.dificultades);
        distanciaMinKm = otro.distanciaMinKm;
        distanciaMaxKm = otro.distanciaMaxKm;
        soloCirculares = otro.soloCirculares;
    }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto == null ? "" : texto.trim(); }

    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }

    public Set<Dificultad> getDificultades() { return Collections.unmodifiableSet(dificultades); }
    public void setDificultades(Set<Dificultad> nuevas) {
        dificultades.clear();
        dificultades.addAll(nuevas);
    }

    public Double getDistanciaMinKm() { return distanciaMinKm; }
    public Double getDistanciaMaxKm() { return distanciaMaxKm; }
    public void setDistancia(Double minKm, Double maxKm) {
        distanciaMinKm = minKm;
        distanciaMaxKm = maxKm;
    }

    public boolean isSoloCirculares() { return soloCirculares; }
    public void setSoloCirculares(boolean soloCirculares) { this.soloCirculares = soloCirculares; }

    /** Quita los filtros y conserva el texto de búsqueda. */
    public void limpiarFiltros() {
        provincia = null;
        dificultades.clear();
        distanciaMinKm = null;
        distanciaMaxKm = null;
        soloCirculares = false;
    }

    /** Número de filtros activos, sin contar la búsqueda por texto (para el botón «Filtros»). */
    public int numFiltrosActivos() {
        int n = 0;
        if (provincia != null) n++;
        if (!dificultades.isEmpty()) n++;
        if (distanciaMinKm != null || distanciaMaxKm != null) n++;
        if (soloCirculares) n++;
        return n;
    }

    public boolean cumple(RutaCatalogo r) {
        if (!texto.isEmpty()) {
            String buscado = normalizar(texto);
            boolean coincide = normalizar(r.getNombre()).contains(buscado)
                    || (r.getMunicipio() != null && normalizar(r.getMunicipio()).contains(buscado));
            if (!coincide) return false;
        }
        if (provincia != null && !provincia.equals(r.getProvincia())) return false;
        if (!dificultades.isEmpty() && !dificultades.contains(r.getDificultad())) return false;
        if (distanciaMinKm != null && r.getDistanciaKm() < distanciaMinKm) return false;
        if (distanciaMaxKm != null && r.getDistanciaKm() > distanciaMaxKm) return false;
        return !soloCirculares || r.isCircular();
    }

    public List<RutaCatalogo> filtrar(List<RutaCatalogo> rutas) {
        List<RutaCatalogo> resultado = new ArrayList<>();
        for (RutaCatalogo r : rutas) {
            if (cumple(r)) resultado.add(r);
        }
        return resultado;
    }

    /** Minúsculas y sin tildes: «Monachíl» encuentra «Monachil». */
    static String normalizar(String s) {
        String sinTildes = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FiltroCatalogo)) return false;
        FiltroCatalogo f = (FiltroCatalogo) o;
        return soloCirculares == f.soloCirculares && texto.equals(f.texto)
                && Objects.equals(provincia, f.provincia) && dificultades.equals(f.dificultades)
                && Objects.equals(distanciaMinKm, f.distanciaMinKm)
                && Objects.equals(distanciaMaxKm, f.distanciaMaxKm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(texto, provincia, dificultades, distanciaMinKm, distanciaMaxKm, soloCirculares);
    }
}
