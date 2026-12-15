package io.github.fernandocamo.trazo.domain;

import java.util.List;

/** Cálculos sobre rutas: distancia, desnivel, duración y ritmo. Java puro (se prueba con JUnit). */
public final class CalculosRuta {

    /** Por debajo de esta distancia el ritmo no tiene sentido (saldría enorme o infinito). */
    public static final double DISTANCIA_MINIMA_RITMO_M = 10;
    /** Radio medio de la Tierra (m), el que usa la fórmula del semiverseno. */
    private static final double RADIO_TIERRA_M = 6_371_008.8;

    private CalculosRuta() { }

    /**
     * Ritmo en segundos por kilómetro.
     *
     * @return el ritmo, o -1 si la distancia es demasiado corta para calcularlo
     */
    public static long ritmoSegundosPorKm(double distanciaM, long duracionMs) {
        if (distanciaM < DISTANCIA_MINIMA_RITMO_M || duracionMs <= 0) {
            return -1;
        }
        return Math.round((duracionMs / 1000.0) / (distanciaM / 1000.0));
    }

    /** Distancia entre dos coordenadas en metros (fórmula del semiverseno / haversine). */
    public static double distanciaM(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RADIO_TIERRA_M * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /** Distancia total del track en metros. */
    public static double distanciaM(List<Punto> puntos) {
        double total = 0;
        for (int i = 1; i < puntos.size(); i++) {
            Punto a = puntos.get(i - 1);
            Punto b = puntos.get(i);
            total += distanciaM(a.getLat(), a.getLon(), b.getLat(), b.getLon());
        }
        return total;
    }

    /**
     * Desnivel acumulado {positivo, negativo} en metros (ambos ≥ 0). Los puntos sin altitud se
     * saltan: se compara cada altitud con la última conocida.
     */
    public static double[] desnivelM(List<Punto> puntos) {
        double subida = 0;
        double bajada = 0;
        Double anterior = null;
        for (Punto p : puntos) {
            Double alt = p.getAltitud();
            if (alt == null) continue;
            if (anterior != null) {
                double diferencia = alt - anterior;
                if (diferencia > 0) subida += diferencia;
                else bajada -= diferencia;
            }
            anterior = alt;
        }
        return new double[]{subida, bajada};
    }

    /** kcal por kg de peso y km en llano (caminar a unos 5 km/h son 3,5 MET ≈ 0,7 kcal/kg/km). */
    public static final double KCAL_POR_KG_KM = 0.7;
    /** Cada 100 m de subida cuentan como 1 km más en llano (el «kilómetro esfuerzo»). */
    public static final double METROS_SUBIDA_POR_KM = 100;

    /**
     * Calorías aproximadas: peso × distancia × factor de desnivel × 0,7 kcal/(kg·km), con
     * factor = 1 + subida / (100 m × km). Es una estimación: no tiene en cuenta el ritmo, el terreno
     * ni la mochila.
     *
     * @return kcal, o -1 si no hay peso o la distancia es 0
     */
    public static long caloriasKcal(double pesoKg, double distanciaM, double subidaM) {
        if (pesoKg <= 0 || distanciaM <= 0) return -1;
        double km = distanciaM / 1000;
        double factorDesnivel = 1 + Math.max(0, subidaM) / (METROS_SUBIDA_POR_KM * km);
        return Math.round(pesoKg * km * factorDesnivel * KCAL_POR_KG_KM);
    }

    /**
     * Distancia en metros del punto al trazado (al segmento más cercano), para avisar si el usuario
     * se sale de la ruta que sigue (RF-08). Proyección equirectangular local: con segmentos de
     * pocos cientos de metros el error es despreciable.
     *
     * @return la distancia, o {@link Double#MAX_VALUE} si el trazado está vacío
     */
    public static double distanciaATrazadoM(double lat, double lon, List<Punto> trazado) {
        if (trazado.isEmpty()) return Double.MAX_VALUE;
        if (trazado.size() == 1) {
            Punto p = trazado.get(0);
            return distanciaM(lat, lon, p.getLat(), p.getLon());
        }
        double cosLat = Math.cos(Math.toRadians(lat));
        double metrosPorGrado = Math.toRadians(RADIO_TIERRA_M);
        double minima = Double.MAX_VALUE;
        for (int i = 1; i < trazado.size(); i++) {
            Punto a = trazado.get(i - 1);
            Punto b = trazado.get(i);
            // Coordenadas en metros con origen en el punto consultado.
            double ax = (a.getLon() - lon) * cosLat * metrosPorGrado;
            double ay = (a.getLat() - lat) * metrosPorGrado;
            double bx = (b.getLon() - lon) * cosLat * metrosPorGrado;
            double by = (b.getLat() - lat) * metrosPorGrado;
            double dx = bx - ax;
            double dy = by - ay;
            double largo2 = dx * dx + dy * dy;
            double t = largo2 == 0 ? 0 : Math.max(0, Math.min(1, -(ax * dx + ay * dy) / largo2));
            double px = ax + t * dx;
            double py = ay + t * dy;
            minima = Math.min(minima, Math.sqrt(px * px + py * py));
        }
        return minima;
    }

    /** Tiempo entre el primer y el último punto, en ms (0 si hay menos de dos puntos). */
    public static long duracionMs(List<Punto> puntos) {
        if (puntos.size() < 2) return 0;
        return Math.max(0, puntos.get(puntos.size() - 1).getTiempo() - puntos.get(0).getTiempo());
    }
}
