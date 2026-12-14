package io.github.fernandocamo.trazo.data.repo;

import android.content.Context;

import java.util.List;

import io.github.fernandocamo.trazo.data.ejemplo.DatosEjemplo;
import io.github.fernandocamo.trazo.data.local.CatalogoDao;
import io.github.fernandocamo.trazo.data.local.EjecutorBD;
import io.github.fernandocamo.trazo.data.local.FavoritoDao;
import io.github.fernandocamo.trazo.data.local.TrazoDBHelper;
import io.github.fernandocamo.trazo.domain.FiltroCatalogo;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/**
 * Catálogo y favoritos. Fase 2: se lee de SQLite; si la tabla está vacía se rellena con los datos
 * de ejemplo. Fase 3: esa carga inicial será la descarga de trazo-data («primero local»).
 */
public final class CatalogoRepositorio {

    private static volatile CatalogoRepositorio instancia;

    private final CatalogoDao catalogoDao;
    private final FavoritoDao favoritoDao;

    private CatalogoRepositorio(TrazoDBHelper helper) {
        catalogoDao = new CatalogoDao(helper);
        favoritoDao = new FavoritoDao(helper);
    }

    public static CatalogoRepositorio getInstancia(Context context) {
        if (instancia == null) {
            synchronized (CatalogoRepositorio.class) {
                if (instancia == null) instancia = new CatalogoRepositorio(TrazoDBHelper.getInstancia(context));
            }
        }
        return instancia;
    }

    public void buscar(FiltroCatalogo filtro, Resultado<List<RutaCatalogo>> resultado) {
        FiltroCatalogo copia = new FiltroCatalogo(filtro); // el hilo de la BD no comparte el objeto de la interfaz
        EjecutorBD.ejecutar(() -> {
            try {
                asegurarCatalogo();
                resultado.exito(catalogoDao.buscar(copia));
            } catch (RuntimeException e) {
                Registro.error("Error al buscar en el catálogo", e);
                resultado.error();
            }
        });
    }

    public void obtenerRuta(String idRemoto, Resultado<RutaCatalogo> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                asegurarCatalogo();
                resultado.exito(catalogoDao.obtener(idRemoto));
            } catch (RuntimeException e) {
                Registro.error("Error al leer la ruta " + idRemoto, e);
                resultado.error();
            }
        });
    }

    /** Marca o desmarca la ruta como favorita y devuelve el estado final. */
    public void marcarFavorita(String idRemoto, boolean favorita, Resultado<Boolean> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                if (favorita) favoritoDao.agregar(idRemoto, System.currentTimeMillis());
                else favoritoDao.quitar(idRemoto);
                resultado.exito(favoritoDao.esFavorita(idRemoto));
            } catch (RuntimeException e) {
                Registro.error("Error al cambiar el favorito " + idRemoto, e);
                resultado.error();
            }
        });
    }

    public void borrarFavoritos(Resultado<Void> resultado) {
        EjecutorBD.ejecutar(() -> {
            try {
                favoritoDao.borrarTodos();
                resultado.exito(null);
            } catch (RuntimeException e) {
                Registro.error("Error al borrar los favoritos", e);
                resultado.error();
            }
        });
    }

    /** Se llama siempre desde el hilo de la BD. */
    private void asegurarCatalogo() {
        if (catalogoDao.contar() == 0) {
            catalogoDao.guardarTodas(DatosEjemplo.catalogo(), System.currentTimeMillis());
        }
    }
}
