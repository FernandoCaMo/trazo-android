package io.github.fernandocamo.trazo.data.repo;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.time.LocalDateTime;
import java.time.ZoneId;

import io.github.fernandocamo.trazo.data.local.EjecutorBD;
import io.github.fernandocamo.trazo.data.local.MeteoCacheDao;
import io.github.fernandocamo.trazo.data.local.TrazoDBHelper;
import io.github.fernandocamo.trazo.data.remote.ClienteHttp;
import io.github.fernandocamo.trazo.data.remote.ErrorRed;
import io.github.fernandocamo.trazo.data.remote.Mapeador;
import io.github.fernandocamo.trazo.data.remote.MeteoApi;
import io.github.fernandocamo.trazo.data.remote.dto.PrevisionDto;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.inalambrico.Conectividad;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Previsión de Open-Meteo con caché de 60 minutos en SQLite (RP-12). Orden: caché vigente →
 * red → última previsión guardada (aunque esté caducada, con su hora de descarga) → nada.
 */
public final class MeteoRepositorio {

    /** La zona que se pide a Open-Meteo: las horas de la respuesta son de Madrid. */
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");

    private static volatile MeteoRepositorio instancia;

    private final MeteoCacheDao cacheDao;
    private final MeteoApi api;
    private final Conectividad conectividad;
    private final Gson gson = new Gson();

    private MeteoRepositorio(Context app) {
        cacheDao = new MeteoCacheDao(TrazoDBHelper.getInstancia(app));
        api = ClienteHttp.meteo();
        conectividad = Conectividad.getInstancia(app);
    }

    public static MeteoRepositorio getInstancia(Context context) {
        if (instancia == null) {
            synchronized (MeteoRepositorio.class) {
                if (instancia == null) instancia = new MeteoRepositorio(context.getApplicationContext());
            }
        }
        return instancia;
    }

    /** Responde con la previsión, o con {@code null} si no hay ninguna (sin red y sin caché). */
    public void obtenerPrevision(double lat, double lon, Resultado<Prevision> resultado) {
        String clave = MeteoCacheDao.clave(lat, lon);
        EjecutorBD.ejecutar(() -> {
            try {
                MeteoCacheDao.Entrada guardada = cacheDao.obtenerUltima(clave);
                long ahora = System.currentTimeMillis();
                if (guardada != null && ahora - guardada.descargado < MeteoCacheDao.VALIDEZ_MS) {
                    Prevision p = desdeJson(guardada);
                    if (p != null) {
                        resultado.exito(p);
                        return;
                    }
                }
                if (conectividad.hayRed()) {
                    descargar(clave, lat, lon, guardada, resultado);
                } else {
                    resultado.exito(guardada == null ? null : desdeJson(guardada));
                }
            } catch (RuntimeException e) {
                Registro.error("Error al leer la caché del tiempo", e);
                resultado.error();
            }
        });
    }

    private void descargar(String clave, double lat, double lon, @Nullable MeteoCacheDao.Entrada guardada,
                           Resultado<Prevision> resultado) {
        api.prevision(lat, lon).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<PrevisionDto> llamada, @NonNull Response<PrevisionDto> respuesta) {
                long descargado = System.currentTimeMillis();
                PrevisionDto dto = respuesta.isSuccessful() ? respuesta.body() : null;
                Prevision p = dto == null ? null : Mapeador.aPrevision(dto, ahoraEnMadrid(), descargado);
                if (p == null) {
                    Registro.aviso("Previsión no válida: HTTP " + respuesta.code());
                    usarGuardada(guardada, resultado);
                    return;
                }
                String json = gson.toJson(dto);
                EjecutorBD.ejecutar(() -> {
                    try {
                        cacheDao.guardar(clave, json, descargado);
                    } catch (RuntimeException e) {
                        Registro.error("Error al guardar la previsión", e); // se muestra igualmente
                    }
                    resultado.exito(p);
                });
            }

            @Override
            public void onFailure(@NonNull Call<PrevisionDto> llamada, @NonNull Throwable t) {
                Registro.error("Error al descargar la previsión (" + ErrorRed.de(t) + ")", t);
                usarGuardada(guardada, resultado);
            }
        });
    }

    private void usarGuardada(@Nullable MeteoCacheDao.Entrada guardada, Resultado<Prevision> resultado) {
        EjecutorBD.ejecutar(() -> resultado.exito(guardada == null ? null : desdeJson(guardada)));
    }

    /** La previsión se recalcula con la hora actual: una guardada hace 40 min empieza en la hora de ahora. */
    @Nullable
    private Prevision desdeJson(MeteoCacheDao.Entrada e) {
        try {
            return Mapeador.aPrevision(gson.fromJson(e.json, PrevisionDto.class), ahoraEnMadrid(), e.descargado);
        } catch (JsonParseException ex) {
            Registro.error("Previsión guardada ilegible", ex);
            return null;
        }
    }

    private static LocalDateTime ahoraEnMadrid() {
        return LocalDateTime.now(ZONA);
    }
}
