package com.example.appdrawer;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.view.SurfaceHolder;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.FragmentManager;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import com.google.android.material.bottomnavigation.BottomNavigationView;


import androidx.camera.view.PreviewView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import com.github.anastr.speedviewlib.ImageSpeedometer;

import org.osmdroid.config.Configuration;
import android.preference.PreferenceManager;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import androidx.lifecycle.ViewModelProvider;

public class MainActivity extends AppCompatActivity {
    private PermissionHandler permissionHandler;
    private SensorHandler sensorHandler;
    private GPSHandler gpsHandler;
    private FileHandler fileHandler;
    private VideoHandler videoHandler;
    private PreviewView previewView;
    private MainViewModel mainViewModel;


    //Permissões necessárias
    private static final String[] REQUIRED_PERMISSIONS = new String[]{
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
    };


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        //Inicializa o viewmodel partilhado
        mainViewModel = new ViewModelProvider(this).get(MainViewModel.class);

        //Configuração do OSMDroid
        Configuration.getInstance().load(getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        //Código do modo fullscreen
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false); //Permite que a app desenhe por trás das barras de sistema

        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());

        //Esconde as barras de sistema (status e navigation)
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars());

        //Define o comportamento para quando o utilizador desliza o dedo das bordas (as barras aparecem temporariamente)
        windowInsetsController.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );

        setContentView(R.layout.activity_main);

        //Configuração da Nova Navegação
        BottomNavigationView navView = findViewById(R.id.bottom_nav_view);
        FragmentManager fragmentManager = getSupportFragmentManager();
        NavHostFragment navHostFragment = (NavHostFragment) fragmentManager.findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHostFragment.getNavController();
        NavigationUI.setupWithNavController(navView, navController);

        //Iniciar o PermissionHandler e verificar permissões
        permissionHandler = new PermissionHandler(this, REQUIRED_PERMISSIONS);
        if (!permissionHandler.arePermissionsGranted()) {
            permissionHandler.requestPermissions();
        }

        /*
        SharedPreferences prefs = getSharedPreferences("appPrefs", MODE_PRIVATE);
        String sessionPath = prefs.getString("sessionDirPath", null);
        File sessionDir;
        if (sessionPath == null) {
            //Raiz RiderData em DOCUMENTS
            File root = new File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    "RiderData"
            );
            if (!root.exists()) root.mkdirs();

            //Nome com timestamp
            String ts = new SimpleDateFormat("dd_MM_yyyy_HH_mm_ss", Locale.getDefault())
                    .format(new Date());
            sessionDir = new File(root, "Collection_" + ts);
            sessionDir.mkdirs();

            //Grava para as próximas execuções
            prefs.edit()
                    .putString("sessionDirPath", sessionDir.getAbsolutePath())
                    .apply();
        } else {
            sessionDir = new File(sessionPath);
        }

        //Iniciar FileHandler com o diretório desta sessão
        fileHandler = new FileHandler(this);


        //Iniciar o FileHandler
        fileHandler = new FileHandler(this);

        //Iniciar o SensorHandler
        sensorHandler.registerSensors();

        // Iniciar o GPSHandler
        gpsHandler.startLocationUpdates();

        //Configurar o SurfaceView e o VideoHandler
        videoHandler = new VideoHandler(this, this, previewView);
         */
    }

    private File createSessionDirectory() {
        File root = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                "RiderData"
        );
        if (!root.exists()) root.mkdirs();

        String ts = new SimpleDateFormat("dd_MM_yyyy_HH_mm_ss", Locale.getDefault())
                .format(new Date());
        File sessionDir = new File(root, "Collection_" + ts);
        sessionDir.mkdirs();
        return sessionDir;
    }

    //Métodos a ser chamados pelos botões de start/stop gravar
    public void startRecording(android.view.View view) {
        File sessionDir = createSessionDirectory();
        if (permissionHandler.arePermissionsGranted()) {
            try {
                fileHandler.startFileRecording(sessionDir);
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (videoHandler != null) {
                videoHandler.startVideoRecording(sessionDir);
            }
        }
    }
    public void stopRecording(android.view.View view) {
        fileHandler.stopFileRecording();
        if (videoHandler != null) {
            videoHandler.stopVideoRecording();
        }
    }

    //Método para fechar a aplicação
    @Override
    protected void onPause() {
        super.onPause();
        /*sensorHandler.unregisterSensors();
        gpsHandler.stopLocationUpdates();
        */
    }

    //Método a ser invocado quando temos o resultado do pedido das permissões
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (permissionHandler.arePermissionsGranted()) {
            //Todas as permissões foram concedidas – reinicia a aplicação automaticamente
            restartApp();
        } else {
            //Nem todas as permissões foram aceites – mostra uma mensagem
            Toast.makeText(this, "Para usar a aplicação, é necessário aceitar todas as permissões", Toast.LENGTH_LONG).show();
        }
    }

    //Metodo para reiniciar a app
    public void restartApp() {
        Intent intent = getBaseContext().getPackageManager()
                .getLaunchIntentForPackage(getBaseContext().getPackageName());
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}