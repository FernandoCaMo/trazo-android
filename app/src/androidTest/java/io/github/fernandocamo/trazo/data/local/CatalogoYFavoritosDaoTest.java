package io.github.fernandocamo.trazo.data.local;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.database.sqlite.SQLiteConstraintException;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import io.github.fernandocamo.trazo.domain.Dificultad;
import io.github.fernandocamo.trazo.domain.FiltroCatalogo;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

@RunWith(AndroidJUnit4.class)
public class CatalogoYFavoritosDaoTest {

    private TrazoDBHelper helper;
    private CatalogoDao catalogoDao;
    private FavoritoDao favoritoDao;
    private List<RutaCatalogo> catalogo;

    @Before
    public void crearBd() {
        helper = BdEnMemoria.crear();
        catalogoDao = new CatalogoDao(helper);
        favoritoDao = new FavoritoDao(helper);
        catalogo = CatalogoDePrueba.catalogo();
        catalogoDao.guardarTodas(catalogo, 1);
    }

    @After
    public void cerrarBd() {
        helper.close();
    }

    private static List<String> ids(List<RutaCatalogo> rutas) {
        List<String> ids = new ArrayList<>();
        for (RutaCatalogo r : rutas) ids.add(r.getIdRemoto());
        return ids;
    }

    @Test
    public void guardaYLeeElCatalogoCompleto() {
        assertEquals(catalogo.size(), catalogoDao.contar());
        RutaCatalogo original = catalogo.get(0);
        assertEquals(original, catalogoDao.obtener(original.getIdRemoto()));
        assertNull(catalogoDao.obtener("no-existe"));
    }

    /** Los filtros en SQL dan lo mismo que el filtro en memoria de la fase 1 (que ya tiene tests). */
    @Test
    public void elFiltroSqlCoincideConElFiltroEnMemoria() {
        List<FiltroCatalogo> filtros = new ArrayList<>();
        FiltroCatalogo malaga = new FiltroCatalogo();
        malaga.setProvincia("Málaga");
        filtros.add(malaga);
        FiltroCatalogo combinado = new FiltroCatalogo();
        combinado.setDificultades(EnumSet.of(Dificultad.FACIL, Dificultad.MODERADA));
        combinado.setDistancia(3.0, 12.0);
        combinado.setSoloCirculares(true);
        filtros.add(combinado);
        FiltroCatalogo texto = new FiltroCatalogo();
        texto.setTexto("CHILLAR"); // sin tilde y en mayúsculas
        filtros.add(texto);
        filtros.add(new FiltroCatalogo());

        for (FiltroCatalogo f : filtros) {
            List<String> esperados = ids(f.filtrar(catalogo));
            List<String> obtenidos = ids(catalogoDao.buscar(f));
            esperados.sort(null);
            obtenidos.sort(null);
            assertEquals(esperados, obtenidos);
        }
    }

    /** RP-08: los valores del filtro van en los argumentos, nunca dentro del SQL. */
    @Test
    public void laConsultaUsaParametros() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setProvincia("Málaga' OR '1'='1");
        f.setDificultades(EnumSet.of(Dificultad.DIFICIL));
        CatalogoDao.Consulta c = CatalogoDao.consulta(f);
        assertFalse(c.sql.contains("Málaga"));
        assertFalse(c.sql.contains("DIFICIL"));
        assertArrayEquals(new String[]{"Málaga' OR '1'='1", "DIFICIL"}, c.argumentos);
        assertTrue(catalogoDao.buscar(f).isEmpty());
    }

    @Test
    public void marcaYDesmarcaFavoritasYFiltraPorEllas() {
        String a = catalogo.get(0).getIdRemoto();
        String b = catalogo.get(3).getIdRemoto();
        favoritoDao.agregar(a, 10);
        favoritoDao.agregar(b, 20);
        favoritoDao.agregar(a, 30); // repetir no falla ni duplica

        assertEquals(2, favoritoDao.contar());
        assertTrue(catalogoDao.obtener(a).isFavorita());
        assertFalse(catalogoDao.obtener(catalogo.get(1).getIdRemoto()).isFavorita());

        FiltroCatalogo soloFavoritas = new FiltroCatalogo();
        soloFavoritas.setSoloFavoritas(true);
        List<String> favoritas = ids(catalogoDao.buscar(soloFavoritas));
        favoritas.sort(null);
        List<String> esperadas = new ArrayList<>(Arrays.asList(a, b));
        esperadas.sort(null);
        assertEquals(esperadas, favoritas);

        favoritoDao.quitar(a);
        assertFalse(favoritoDao.esFavorita(a));
        assertEquals(1, catalogoDao.buscar(soloFavoritas).size());
    }

    /** La clave foránea impide marcar como favorita una ruta que no está en el catálogo. */
    @Test
    public void noSePuedeMarcarUnaRutaQueNoEstaEnElCatalogo() {
        assertThrows(SQLiteConstraintException.class, () -> favoritoDao.agregar("no-existe", 1));
    }

    /** Actualizar el catálogo (fase 3) no puede romper los favoritos: se actualiza, no se reemplaza. */
    @Test
    public void actualizarElCatalogoConservaLosFavoritos() {
        String id = catalogo.get(2).getIdRemoto();
        favoritoDao.agregar(id, 1);
        catalogoDao.guardarTodas(catalogo, 2);
        assertEquals(catalogo.size(), catalogoDao.contar());
        assertTrue(favoritoDao.esFavorita(id));
        assertTrue(catalogoDao.obtener(id).isFavorita());
    }

    @Test
    public void borrarTodosLosFavoritosNoTocaElCatalogo() {
        favoritoDao.agregar(catalogo.get(0).getIdRemoto(), 1);
        favoritoDao.agregar(catalogo.get(1).getIdRemoto(), 1);
        assertEquals(2, favoritoDao.borrarTodos());
        assertEquals(0, favoritoDao.contar());
        assertEquals(catalogo.size(), catalogoDao.contar());
    }

    /** Fase 3: la descarga deja el catálogo igual que el servidor, sin perder las favoritas. */
    @Test
    public void sincronizarBorraLasRutasRetiradasSalvoLasFavoritas() {
        String favorita = catalogo.get(0).getIdRemoto();
        String retirada = catalogo.get(1).getIdRemoto();
        favoritoDao.agregar(favorita, 1);
        List<RutaCatalogo> nuevo = new ArrayList<>(catalogo.subList(2, catalogo.size()));

        catalogoDao.sincronizar(nuevo, 1_000);

        assertNull(catalogoDao.obtener(retirada));
        assertTrue(catalogoDao.obtener(favorita).isFavorita()); // se queda aunque ya no se publique
        assertEquals(nuevo.size() + 1, catalogoDao.contar());
        assertEquals(1_000, catalogoDao.ultimaActualizacion());
    }

    @Test
    public void sinCatalogoLaUltimaActualizacionEsCero() {
        TrazoDBHelper vacia = BdEnMemoria.crear();
        try {
            assertEquals(0, new CatalogoDao(vacia).ultimaActualizacion());
        } finally {
            vacia.close();
        }
    }

    @Test
    public void guardaYLeeLaUrlDelTrazado() {
        RutaCatalogo base = catalogo.get(0);
        RutaCatalogo conGpx = new RutaCatalogo(base.getIdRemoto(), base.getNombre(), base.getProvincia(),
                base.getMunicipio(), base.getDificultad(), base.getDistanciaKm(), base.getDesnivelM(),
                base.getDuracionMin(), base.isCircular(), base.getLatInicio(), base.getLonInicio(),
                base.getDescripcion(), false, "https://fernandocamo.github.io/trazo-data/gpx/x.gpx");
        catalogoDao.guardarTodas(java.util.Collections.singletonList(conGpx), 3);
        assertEquals("https://fernandocamo.github.io/trazo-data/gpx/x.gpx",
                catalogoDao.obtener(base.getIdRemoto()).getGpxUrl());
    }
}
