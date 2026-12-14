package io.github.fernandocamo.trazo;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import io.github.fernandocamo.trazo.databinding.ActivityMainBinding;

/**
 * Única Activity de la app. Aloja el NavHostFragment y la barra inferior
 * (Explorar · Grabar · Mis rutas · Perfil).
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // targetSdk 35 obliga a dibujar de borde a borde: lo activamos también en versiones anteriores.
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.barraSuperior);

        // La barra superior se separa de la barra de estado; la inferior gestiona sola el margen de navegación.
        ViewCompat.setOnApplyWindowInsetsListener(binding.contenedorBarraSuperior, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(barras.left, barras.top, barras.right, 0);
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
        NavigationUI.setupWithNavController(binding.navegacionInferior, navController);
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        return navHost.getNavController().navigateUp() || super.onSupportNavigateUp();
    }
}
