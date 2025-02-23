package com.example.appdrawer;

import android.content.Intent;
import android.os.Bundle;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import com.github.anastr.speedviewlib.ImageSpeedometer;

public class MainActivity extends AppCompatActivity {
    private PermissionHandler permissionHandler;
    private SensorHandler sensorHandler;
    private GPSHandler gpsHandler;
    private FileHandler fileHandler;
    private VideoHandler videoHandler;
    private UIHandler uiHandler;
    private SurfaceView surfaceView;
    private SurfaceHolder surfaceHolder;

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
        setContentView(R.layout.activity_main);

        //Iniciar o PermissionHandler e verificar permissões
        permissionHandler = new PermissionHandler(this, REQUIRED_PERMISSIONS);
        if (!permissionHandler.arePermissionsGranted()) {
            permissionHandler.requestPermissions();
        }

        //Conexão entre os elementos do UI
        DrawerLayout drawerLayout = findViewById(R.id.drawerLayout);
        ImageButton buttonDrawerToggle = findViewById(R.id.buttonDrawerToggle);
        ImageButton buttonDrawerClose = findViewById(R.id.buttonDrawerClose);
        TextView tvAccelX = findViewById(R.id.tvAccelX);
        TextView tvAccelY = findViewById(R.id.tvAccelY);
        TextView tvAccelZ = findViewById(R.id.tvAccelZ);
        TextView tvGyroX = findViewById(R.id.tvGyroX);
        TextView tvGyroY = findViewById(R.id.tvGyroY);
        TextView tvGyroZ = findViewById(R.id.tvGyroZ);
        TextView tvAHRSpitch = findViewById(R.id.tvAHRSpitch);
        TextView tvAHRSroll = findViewById(R.id.tvAHRSroll);
        TextView tvAHRSyaw = findViewById(R.id.tvAHRSyaw);
        TextView tvGPSlat = findViewById(R.id.tvGPSlat);
        TextView tvGPSlong = findViewById(R.id.tvGPSlong);
        TextView tvSpeed = findViewById(R.id.tvSpeed);
        ImageSpeedometer imageSpeedometer = findViewById(R.id.speedometer);

        //Iniciar o UIHandler
        uiHandler = new UIHandler(findViewById(android.R.id.content),
                tvAccelX, tvAccelY, tvAccelZ,
                tvGyroX, tvGyroY, tvGyroZ,
                tvAHRSpitch, tvAHRSroll, tvAHRSyaw,
                tvGPSlat, tvGPSlong, tvSpeed,
                imageSpeedometer,
                drawerLayout, buttonDrawerToggle, buttonDrawerClose);

        //Iniciar o FileHandler
        fileHandler = new FileHandler(this);

        //Iniciar o SensorHandler
        sensorHandler = new SensorHandler(this, uiHandler, fileHandler);
        sensorHandler.registerSensors();

        // Iniciar o GPSHandler
        gpsHandler = new GPSHandler(this, uiHandler, fileHandler);
        gpsHandler.startLocationUpdates();

        //Configurar o SurfaceView e o VideoHandler
        surfaceView = findViewById(R.id.surfaceView);
        surfaceHolder = surfaceView.getHolder();
        surfaceHolder.addCallback(new SurfaceHolder.Callback() {
            //Metodos obrigatorios para suportar o surfaceView
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                videoHandler = new VideoHandler(MainActivity.this, holder);
                videoHandler.startPreview(); //Inicia a preview imediatamente
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                if (videoHandler != null) {
                    videoHandler.stopVideoRecording();
                }
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            }
        });
    }

    //Metodos a ser chamados pelos botões de start/stop gravar
    public void startRecording(android.view.View view) {
        if (permissionHandler.arePermissionsGranted()) {
            try {
                fileHandler.startFileRecording();
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (videoHandler != null) {
                videoHandler.startVideoRecording();
            }
        }
    }
    public void stopRecording(android.view.View view) {
        fileHandler.stopFileRecording();
        if (videoHandler != null) {
            videoHandler.stopVideoRecording();
        }
    }

    //Metodo para fechar a aplicação
    @Override
    protected void onPause() {
        super.onPause();
        sensorHandler.unregisterSensors();
        gpsHandler.stopLocationUpdates();
    }

    //Metodo a ser invocado quando temos o resultado do pedido das permissões
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (permissionHandler.arePermissionsGranted()) {
            // Todas as permissões foram concedidas – reinicia a aplicação automaticamente
            restartApp();
        } else {
            // Nem todas as permissões foram aceites – mostra uma mensagem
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