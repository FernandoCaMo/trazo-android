package io.github.fernandocamo.trazo.ui.comun;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import io.github.fernandocamo.trazo.BuildConfig;
import io.github.fernandocamo.trazo.domain.Punto;

/** Configuración y utilidades de OSMDroid (RS-02). */
public final class Mapas {

    /** Sin nada que enseñar todavía, el mapa muestra Andalucía (y no el punto 0,0 en el Atlántico). */
    private static final GeoPoint CENTRO_INICIAL = new GeoPoint(37.4, -4.6);
    private static final double ZOOM_INICIAL = 7;
    public static final double ZOOM_POSICION = 17;
    private static boolean configurado;

    private Mapas() { }

    /**
     * Una vez, antes de inflar el primer MapView. Política de uso de las teselas de OSM: User-Agent
     * propio de la app. Caché de teselas en la carpeta privada de la app (sin permisos de almacenamiento);
     * las teselas ya vistas se pueden volver a ver sin cobertura.
     */
    public static synchronized void configurar(Context c) {
        if (configurado) return;
        IConfigurationProvider conf = Configuration.getInstance();
        conf.load(c, c.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        conf.setUserAgentValue(BuildConfig.APPLICATION_ID);
        File base = new File(c.getCacheDir(), "osmdroid");
        conf.setOsmdroidBasePath(base);
        conf.setOsmdroidTileCache(new File(base, "teselas"));
        configurado = true;
    }

    /**
     * @param dentroDeScroll si el mapa está en una pantalla con scroll: al tocarlo, el gesto es del
     *                       mapa y no de la página
     */
    @SuppressLint("ClickableViewAccessibility") // el mapa no es accesible; los datos están en texto
    public static void preparar(MapView mapa, boolean dentroDeScroll) {
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.setTilesScaledToDpi(true);
        mapa.setMinZoomLevel(5.0);
        mapa.setMaxZoomLevel(19.0);
        mapa.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT);
        mapa.getController().setZoom(ZOOM_INICIAL);
        mapa.getController().setCenter(CENTRO_INICIAL);
        if (dentroDeScroll) {
            mapa.setOnTouchListener((v, e) -> {
                int accion = e.getActionMasked();
                v.getParent().requestDisallowInterceptTouchEvent(
                        accion != MotionEvent.ACTION_UP && accion != MotionEvent.ACTION_CANCEL);
                return false;
            });
        }
    }

    public static List<GeoPoint> aGeoPoints(List<Punto> puntos) {
        List<GeoPoint> geo = new ArrayList<>(puntos.size());
        for (Punto p : puntos) geo.add(new GeoPoint(p.getLat(), p.getLon()));
        return geo;
    }

    public static Polyline linea(@ColorInt int color, float anchoPx) {
        Polyline linea = new Polyline();
        linea.getOutlinePaint().setColor(color);
        linea.getOutlinePaint().setStrokeWidth(anchoPx);
        linea.getOutlinePaint().setStrokeCap(android.graphics.Paint.Cap.ROUND);
        linea.setInfoWindow(null);
        return linea;
    }

    /** Encuadra los puntos (cuando el mapa ya tiene tamaño). Con un solo punto, centra en él. */
    public static void encuadrar(MapView mapa, List<GeoPoint> puntos, @Nullable GeoPoint extra) {
        List<GeoPoint> todos = new ArrayList<>(puntos);
        if (extra != null) todos.add(extra);
        if (todos.isEmpty()) return;
        mapa.post(() -> {
            if (todos.size() == 1) {
                mapa.getController().setZoom(ZOOM_POSICION);
                mapa.getController().setCenter(todos.get(0));
                return;
            }
            BoundingBox caja = BoundingBox.fromGeoPointsSafe(todos);
            int margen = (int) (32 * mapa.getResources().getDisplayMetrics().density);
            mapa.zoomToBoundingBox(caja.increaseByScale(1.15f), false, margen);
        });
    }

    public static float dp(Context c, float dp) {
        return dp * c.getResources().getDisplayMetrics().density;
    }
}
