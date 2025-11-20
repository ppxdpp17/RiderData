package com.example.appdrawer;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences; // Importar
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private MainViewModel mainViewModel;
    private RecordingService recordingService;
    private boolean isServiceBound = false;
    private NavController navController;


    private ActivityResultLauncher<String[]> permissionLauncher;

    private final String[] REQUIRED_PERMISSIONS = new String[]{
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_FINE_LOCATION
    };

    // Nomes para as SharedPreferences (para a lógica de reiniciar)
    public static final String PREFS_NAME = "AppDrawerPrefs";
    public static final String KEY_PERMISSIONS_GRANTED_ONCE = "permissions_granted_once";

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName className, IBinder service) {
            RecordingService.LocalBinder binder = (RecordingService.LocalBinder) service;
            recordingService = binder.getService();
            isServiceBound = true;
            if (mainViewModel != null) {
                mainViewModel.setRecordingService(recordingService);
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName arg0) {
            isServiceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- 1. Inicializar o Launcher de Permissões ---
        // Fazemos isto primeiro, antes de qualquer lógica
        initializePermissionLauncher();

        // --- 2. Mostrar a UI (o ecrã) ---
        // É crucial chamar setContentView() ANTES de pedir permissões
        // para que o utilizador veja a app.
        setupFullscreen();
        setContentView(R.layout.activity_main);
        setupNavigation();
        handleIntentNavigation(getIntent());

        // --- 3. Preparar o ViewModel ---
        mainViewModel = new ViewModelProvider(this).get(MainViewModel.class);

        // --- 4. Pedir Permissões ---
        // A chamada ao serviço foi REMOVIDA daqui
        askForPermissions();
    }

    private void initializePermissionLauncher() {
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                permissions -> {
                    boolean allGranted = true;
                    for (Boolean isGranted : permissions.values()) {
                        if (!isGranted) {
                            allGranted = false;
                            break;
                        }
                    }

                    if (allGranted) {
                        // Permissões foram dadas
                        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                        boolean alreadyGrantedOnce = prefs.getBoolean(KEY_PERMISSIONS_GRANTED_ONCE, false);

                        if (!alreadyGrantedOnce) {
                            // Se é a PRIMEIRA VEZ, reinicia a app
                            prefs.edit().putBoolean(KEY_PERMISSIONS_GRANTED_ONCE, true).apply();
                            restartApp();
                        } else {
                            // Se não é a primeira vez, apenas inicia o serviço
                            startAndBindService();
                        }
                    } else {
                        Toast.makeText(this, "Permissions are required for the application to function.", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void askForPermissions() {
        List<String> permissionsToRequest = new ArrayList<>();
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(permission);
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (!permissionsToRequest.isEmpty()) {
            // Se faltam permissões, lançamos o pedido
            permissionLauncher.launch(permissionsToRequest.toArray(new String[0]));
        } else {
            // --- MUDANÇA PRINCIPAL ---
            // Se já temos todas as permissões, iniciamos o serviço imediatamente
            startAndBindService();
        }
    }

    // Este método agora só é chamado DEPOIS de as permissões estarem confirmadas
    private void startAndBindService() {
        Intent intent = new Intent(this, RecordingService.class);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(this, intent);
        } else {
            startService(intent);
        }

        bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }



    private void restartApp() {
        Toast.makeText(this, "Permissions granted. Restarting the application...", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(getApplicationContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        System.exit(0);
    }

    // --- Métodos de UI (sem alterações) ---
    private void setupFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars());
        windowInsetsController.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );
    }

    private void setupNavigation() {
        BottomNavigationView navView = findViewById(R.id.bottom_nav_view);
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        navController = navHostFragment.getNavController();
        NavigationUI.setupWithNavController(navView, navController);
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isServiceBound) {
            unbindService(connection);
            isServiceBound = false;
        }
    }

    private void handleIntentNavigation(Intent intent) {
        if (intent == null) return;
        String navTarget = intent.getStringExtra("navigate_to");
        if ("map".equals(navTarget) && navController != null) {
            try {
                // Substitui R.id.mapFragment pelo id real do teu destino no nav_graph
                navController.navigate(R.id.mapFragment);
            } catch (IllegalArgumentException e) {
                Log.w("MainActivity", "Destino de navegação 'mapFragment' não encontrado.");
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntentNavigation(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    @Override
    protected void onPause() {
        super.onPause();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

}