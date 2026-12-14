package io.github.fernandocamo.trazo.data.ejemplo;

import static io.github.fernandocamo.trazo.domain.Dificultad.DIFICIL;
import static io.github.fernandocamo.trazo.domain.Dificultad.FACIL;
import static io.github.fernandocamo.trazo.domain.Dificultad.MODERADA;

import java.util.Arrays;
import java.util.List;

import io.github.fernandocamo.trazo.domain.EstadisticasGrabacion;
import io.github.fernandocamo.trazo.domain.Origen;
import io.github.fernandocamo.trazo.domain.Prevision;
import io.github.fernandocamo.trazo.domain.PrevisionHora;
import io.github.fernandocamo.trazo.domain.Ruta;
import io.github.fernandocamo.trazo.domain.RutaCatalogo;

/**
 * Datos de ejemplo de la fase 1. Rutas reales de Andalucía con datos aproximados.
 * Desaparecen en la fase 2 (SQLite) y la fase 3 (catálogo remoto y Open-Meteo).
 * Son contenido, no textos de la interfaz: por eso no están en strings.xml.
 */
public final class DatosEjemplo {

    private DatosEjemplo() { }

    public static List<RutaCatalogo> catalogo() {
        return Arrays.asList(
                new RutaCatalogo("cahorros-monachil", "Los Cahorros de Monachil", "Granada", "Monachil",
                        MODERADA, 7.5, 350, 180, true, 37.1336, -3.5372,
                        "Desfiladero del río Monachil con pasarelas colgantes, túneles en la roca y "
                                + "pasos estrechos en los que hay que agacharse. Muy concurrida los fines de semana."),
                new RutaCatalogo("rio-chillar", "Río Chíllar", "Málaga", "Nerja",
                        MODERADA, 14.0, 300, 300, false, 36.7613, -3.8796,
                        "Ruta de ida y vuelta caminando por el cauce del río hasta los Cahorros del Chíllar. "
                                + "Calzado que se pueda mojar; no la hagas si hay riesgo de tormenta."),
                new RutaCatalogo("torcal-verde", "Torcal de Antequera: ruta verde", "Málaga", "Antequera",
                        FACIL, 3.0, 100, 75, true, 36.9535, -4.5443,
                        "Paseo entre las formas kársticas del Paraje Natural del Torcal, con salida y "
                                + "llegada en el centro de visitantes. Ideal con niños."),
                new RutaCatalogo("rio-borosa", "Sendero del río Borosa", "Jaén", "Santiago-Pontones",
                        DIFICIL, 22.0, 650, 420, false, 37.9640, -2.8820,
                        "Clásico de la Sierra de Cazorla: Cerrada de Elías, cascadas, túneles del canal y "
                                + "la Laguna de Valdeazores. Larga: sal temprano y lleva agua."),
                new RutaCatalogo("mulhacen-capileira", "Mulhacén desde la Hoya del Portillo", "Granada", "Capileira",
                        DIFICIL, 23.0, 1300, 540, false, 37.0035, -3.3398,
                        "Ascenso al techo de la península por la cara sur de Sierra Nevada. Solo en verano y "
                                + "con buena previsión: el tiempo cambia rápido en la cumbre."),
                new RutaCatalogo("cerro-hierro", "Cerro del Hierro", "Sevilla", "San Nicolás del Puerto",
                        FACIL, 4.0, 120, 90, true, 37.9467, -5.6278,
                        "Antigua mina de hierro convertida en un laberinto de pasillos de roca caliza en la "
                                + "Sierra Norte de Sevilla."),
                new RutaCatalogo("garganta-verde", "Garganta Verde", "Cádiz", "Zahara de la Sierra",
                        MODERADA, 5.0, 400, 180, false, 36.7856, -5.3926,
                        "Descenso a un cañón de paredes verticales con colonia de buitres leonados. "
                                + "Necesita permiso previo del parque natural."),
                new RutaCatalogo("pinsapar-grazalema", "El Pinsapar", "Cádiz", "Grazalema",
                        MODERADA, 12.0, 600, 300, false, 36.7720, -5.3990,
                        "Bosque de pinsapos en la Sierra del Pinar, desde el puerto de las Palomas hasta "
                                + "Benamahoma. Acceso regulado con permiso."),
                new RutaCatalogo("genoveses-monsul", "Playa de los Genoveses a Mónsul", "Almería", "Níjar",
                        FACIL, 9.0, 150, 150, false, 36.7440, -2.1170,
                        "Sendero costero del Cabo de Gata entre dunas y calas volcánicas. Poca sombra: "
                                + "evita las horas centrales del día en verano."),
                new RutaCatalogo("rio-bailon", "Cañón del río Bailón", "Córdoba", "Zuheros",
                        MODERADA, 5.5, 280, 150, true, 37.5420, -4.3160,
                        "Circular desde Zuheros por el cañón del Bailón, con vistas al castillo y a la "
                                + "Cueva de los Murciélagos."),
                new RutaCatalogo("alajar-linares", "Alájar – Linares de la Sierra", "Huelva", "Alájar",
                        FACIL, 5.0, 200, 120, false, 37.8740, -6.6650,
                        "Camino empedrado entre castaños y huertas que une dos pueblos de la Sierra de Aracena."),
                new RutaCatalogo("cerrada-utrero", "Cerrada de Utrero", "Jaén", "Cazorla",
                        FACIL, 2.0, 80, 45, true, 37.8890, -2.9710,
                        "Paseo corto junto al nacimiento del Guadalquivir: pasarela a media pared y "
                                + "el salto de Linarejos.")
        );
    }

    public static List<Ruta> misRutas() {
        long dia = 24L * 60 * 60 * 1000;
        long hoy = 1797206400000L; // 14/12/2026, fecha fija para que las capturas no cambien
        return Arrays.asList(
                new Ruta(3, "Vuelta al Torcal con la clase", Origen.GRABADA, hoy - 2 * dia,
                        (long) (1.6 * 3_600_000), 3_240, 112, 4_480),
                new Ruta(2, "Cahorros con Lucía", Origen.RECIBIDA, hoy - 9 * dia,
                        (long) (3.2 * 3_600_000), 7_610, 361, 10_950),
                new Ruta(1, "Integral del Chíllar", Origen.IMPORTADA, hoy - 23 * dia,
                        (long) (5.4 * 3_600_000), 14_200, 318, 0)
        );
    }

    /** Estadísticas de ejemplo que muestra Grabar mientras «graba» en la fase 1. */
    public static EstadisticasGrabacion grabacion() {
        return new EstadisticasGrabacion(3_420, 58 * 60_000L + 12_000, 245, 4_812);
    }

    public static Prevision prevision() {
        return new Prevision(Arrays.asList(
                new PrevisionHora("09:00", 8.5, 0, 6),
                new PrevisionHora("10:00", 10.8, 0, 8),
                new PrevisionHora("11:00", 12.9, 5, 11),
                new PrevisionHora("12:00", 14.6, 10, 14),
                new PrevisionHora("13:00", 15.7, 20, 16),
                new PrevisionHora("14:00", 16.1, 35, 18)
        ), "08:12", "18:01");
    }
}
