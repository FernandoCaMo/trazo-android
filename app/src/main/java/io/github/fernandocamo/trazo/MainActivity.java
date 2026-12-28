package io.github.fernandocamo.trazo;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.os.StrictMode;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;
import com.google.android.material.snackbar.Snackbar;

import io.github.fernandocamo.trazo.data.repo.Registro;
import io.github.fernandocamo.trazo.databinding.ActivityMainBinding;
import io.github.fernandocamo.trazo.inalambrico.Conectividad;
import io.github.fernandocamo.trazo.inalambrico.NfcEtiquetas;
import io.github.fernandocamo.trazo.ui.comun.Mapas;
import io.github.fernandocamo.trazo.ui.ficha.FichaRutaFragment;

/**
 * Única Activity de la app. Aloja el NavHostFragment y la navegación principal
 * (Explorar · Grabar · Mis rutas · Perfil): barra inferior en vertical y lateral en horizontal.
 */
public class MainActivity extends AppCompatActivity {

    /** La notificación de la grabación abre la app en la pestaña Grabar. */
    public static final String EXTRA_ABRIR_GRABAR = "abrir_grabar";

    private ActivityMainBinding binding;
    private static boolean strictModeActivado;

    /**
     * Fase 8 (criterio h): en debug, StrictMode avisa en Logcat (tag StrictMode) si se lee o escribe
     * en disco o se usa la red en el hilo principal, y de objetos que no se cierran (Cursor, archivos,
     * reproductores). Solo avisa: no cierra la app. En la versión publicada no se activa.
     */
    private static void activarStrictModeEnDebug() {
        if (!BuildConfig.DEBUG || strictModeActivado) return;
        strictModeActivado = true;
        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                .detectDiskReads().detectDiskWrites().detectNetwork().penaltyLog().build());
        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects().detectLeakedSqlLiteObjects().detectActivityLeaks()
                .penaltyLog().build());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // targetSdk 35 obliga a dibujar de borde a borde: lo activamos también en versiones anteriores.
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        activarStrictModeEnDebug();
        Mapas.configurar(getApplicationContext()); // antes de inflar ningún MapView (OSMDroid)
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.barraSuperior);

        // En vertical la navegación es una barra inferior; en horizontal, una barra lateral (layout-land).
        NavigationBarView navegacion = (NavigationBarView) binding.navegacionPrincipal;
        boolean conBarraLateral = navegacion instanceof NavigationRailView;

        // Márgenes de borde a borde. Las barras de navegación de Material gestionan solas los suyos;
        // la barra superior se separa de la barra de estado y el contenido, de los laterales
        // (en horizontal, la barra de navegación del sistema o el recorte de la cámara quedan a un lado).
        ViewCompat.setOnApplyWindowInsetsListener(binding.contenedorBarraSuperior, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(conBarraLateral ? 0 : barras.left, barras.top, barras.right, 0);
            return insets;
        });
        ViewCompat.setOnApplyWindowInsetsListener(binding.navHostFragment, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(conBarraLateral ? 0 : barras.left, 0, barras.right, conBarraLateral ? barras.bottom : 0);
            return insets;
        });

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHost.getNavController();

        // Las cuatro pestañas son destinos de primer nivel: no muestran flecha de «atrás».
        AppBarConfiguration configuracionBarra = new AppBarConfiguration.Builder(
                R.id.explorarFragment, R.id.grabarFragment,
                R.id.misRutasFragment, R.id.perfilFragment).build();
        NavigationUI.setupActionBarWithNavController(this, navController, configuracionBarra);
        NavigationUI.setupWithNavController(navegacion, navController);

        // Aviso sin red en todas las pantallas. Conectividad solo escucha a la red mientras la
        // Activity está visible (LiveData activo) y libera el NetworkCallback al salir.
        Conectividad.getInstancia(this).observe(this, hayRed ->
                binding.avisoSinRed.setVisibility(Boolean.FALSE.equals(hayRed) ? View.VISIBLE : View.GONE));

        if (savedInstanceState == null) {
            abrirGrabarSiHaceFalta(getIntent());
            abrirEnlaceSiHaceFalta(getIntent());
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        abrirGrabarSiHaceFalta(intent);
        abrirEnlaceSiHaceFalta(intent);
    }

    /**
     * Etiqueta NFC de un panel (NDEF_DISCOVERED) o enlace {@code trazo://ruta/{id}} (RC-20): abre la
     * ficha de la ruta. El nombre se pone al cargarla. Si no es de Trazo, se avisa y no se hace nada.
     */
    private void abrirEnlaceSiHaceFalta(@Nullable Intent intent) {
        if (intent == null || intent.getData() == null && !NfcAdapter.ACTION_NDEF_DISCOVERED.equals(intent.getAction())) {
            return;
        }
        String id = NfcEtiquetas.idDesdeIntent(intent);
        intent.setData(null); // no volver a abrirla al recrear la Activity
        if (id == null) {
            Snackbar.make(binding.getRoot(), R.string.enlace_no_valido, Snackbar.LENGTH_LONG).show();
            return;
        }
        Registro.info("Enlace a la ruta " + id);
        Bundle args = new Bundle();
        args.putString(FichaRutaFragment.ARG_ID_REMOTO, id);
        args.putString(FichaRutaFragment.ARG_NOMBRE_RUTA, "");
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        navHost.getNavController().navigate(R.id.fichaRutaFragment, args);
    }

    private void abrirGrabarSiHaceFalta(@Nullable Intent intent) {
        if (intent != null && intent.getBooleanExtra(EXTRA_ABRIR_GRABAR, false)) {
            ((NavigationBarView) binding.navegacionPrincipal).setSelectedItemId(R.id.grabarFragment);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        return navHost.getNavController().navigateUp() || super.onSupportNavigateUp();
    }
}
