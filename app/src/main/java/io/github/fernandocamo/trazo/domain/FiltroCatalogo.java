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
 * Búsqueda y filtros del catálogo (RF-02, RF-03). Los filtros se traducen a SQL con parámetros
 * {@code ?} en CatalogoDao; el texto se compara aquí, sin tildes ni mayúsculas ({@link #cumpleTexto}).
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
    private boolean soloFavoritas;

    public FiltroCatalogo() { }

    public FiltroCatalogo(FiltroCatalogo otro) {
        texto = otro.texto;
        provincia = otro.provincia;
        dificultades.addAll(otro.dificultades);
        distanciaMinKm = otro.distanciaMinKm;
        distanciaMaxKm = otro.distanciaMaxKm;
        soloCirculares = otro.soloCirculares;
        soloFavoritas = otro.soloFavoritas;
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

    public boolean isSoloFavoritas() { return soloFavoritas; }
    public void setSoloFavoritas(boolean soloFavoritas) { this.soloFavoritas = soloFavoritas; }

    /** Quita los filtros y conserva el texto de búsqueda. */
    public void limpiarFiltros() {
        provincia = null;
        dificultades.clear();
        distanciaMinKm = null;
        distanciaMaxKm = null;
        soloCirculares = false;
        soloFavoritas = false;
    }

    /** Número de filtros activos, sin contar la búsqueda por texto (para el botón «Filtros»). */
    public int numFiltrosActivos() {
        int n = 0;
        if (provincia != null) n++;
        if (!dificultades.isEmpty()) n++;
        if (distanciaMinKm != null || distanciaMaxKm != null) n++;
        if (soloCirculares) n++;
        if (soloFavoritas) n++;
        return n;
    }

    /** Búsqueda por nombre o municipio. SQLite no sabe ignorar tildes, por eso se hace en Java. */
    public boolean cumpleTexto(RutaCatalogo r) {
        if (texto.isEmpty()) return true;
        String buscado = normalizar(texto);
        return normalizar(r.getNombre()).contains(buscado)
                || (r.getMunicipio() != null && normalizar(r.getMunicipio()).contains(buscado));
    }

    /** Todos los criterios en memoria. La app filtra en SQL; esto sirve de referencia en los tests. */
    public boolean cumple(RutaCatalogo r) {
        if (!cumpleTexto(r)) return false;
        if (provincia != null && !provincia.equals(r.getProvincia())) return false;
        if (!dificultades.isEmpty() && !dificultades.contains(r.getDificultad())) return false;
        if (distanciaMinKm != null && r.getDistanciaKm() < distanciaMinKm) return false;
        if (distanciaMaxKm != null && r.getDistanciaKm() > distanciaMaxKm) return false;
        if (soloFavoritas && !r.isFavorita()) return false;
        return !soloCirculares || r.isCircular();
    }

    public List<RutaCatalogo> filtrar(List<RutaCatalogo> rutas) {
        List<RutaCatalogo> resultado = new ArrayList<>();
        for (RutaCatalogo r : rutas) {
            if (cumple(r)) resultado.add(r);
        }
        return resultado;
    }

    /** Solo la parte de texto: se aplica al resultado de la consulta SQL. */
    public List<RutaCatalogo> filtrarTexto(List<RutaCatalogo> rutas) {
        if (texto.isEmpty()) return rutas;
        List<RutaCatalogo> resultado = new ArrayList<>();
        for (RutaCatalogo r : rutas) {
            if (cumpleTexto(r)) resultado.add(r);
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
        return soloCirculares == f.soloCirculares && soloFavoritas == f.soloFavoritas && texto.equals(f.texto)
                && Objects.equals(provincia, f.provincia) && dificultades.equals(f.dificultades)
                && Objects.equals(distanciaMinKm, f.distanciaMinKm)
                && Objects.equals(distanciaMaxKm, f.distanciaMaxKm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(texto, provincia, dificultades, distanciaMinKm, distanciaMaxKm, soloCirculares,
                soloFavoritas);
    }
}
