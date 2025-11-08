package com.example.appdrawer;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.SensorManager;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.IOException; // Importar
import java.util.concurrent.ExecutionException;


public class RecordingService extends Service implements LifecycleOwner {

    private final IBinder binder = new LocalBinder();
    public static final String CHANNEL_ID = "RecordingServiceChannel";

    // Handlers
    private FileHandler fileHandler;
    private SensorHandler sensorHandler;
    private GPSHandler gpsHandler;
    private VideoHandler videoHandler;

    // Estado e Listeners
    private MainViewModel dataListener;
    private LifecycleRegistry lifecycleRegistry;
    private PowerManager.WakeLock wakeLock; // Para manter o CPU acordado

    // Lógica da Câmara
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;

    public class LocalBinder extends Binder {
        RecordingService getService() {
            return RecordingService.this;
        }
    }

    @SuppressLint("InvalidWakeLockTag")
    @Override
    public void onCreate() {
        super.onCreate();
        lifecycleRegistry = new LifecycleRegistry(this);
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE);

        fileHandler = FileHandler.getInstance(this);
        sensorHandler = new SensorHandler(this, fileHandler, null);
        gpsHandler = new GPSHandler(this, fileHandler, null);

        // Inicializar o CameraProvider (sem listeners aqui, é mais simples)
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        // Inicializar o WakeLock
        PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        if (powerManager != null) {
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RiderData::RecordingWakeLock");
            wakeLock.setReferenceCounted(false);
        }
    }

    @SuppressLint("ForegroundServiceType")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createNotificationChannel();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("RiderData a Recolher Dados")
                .setContentText("A gravação está ativa em segundo plano.")
                .setSmallIcon(R.drawable.baseline_sensors_24)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Para Android 10+ (especialmente 12+), temos de especificar os tipos
            startForeground(1, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA |
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            // Para versões mais antigas
            startForeground(1, notification);
        }        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    // --- MÉTODOS PÚBLICOS ---

    public void setDataListener(MainViewModel listener) {
        this.dataListener = listener;
        if (sensorHandler != null) sensorHandler.setListener(dataListener);
        if (gpsHandler != null) gpsHandler.setListener(dataListener);
    }

    public void startSensorAndGpsCollection() {
        sensorHandler.registerAccelerometer(SensorManager.SENSOR_DELAY_FASTEST);
        sensorHandler.registerGyroscope(SensorManager.SENSOR_DELAY_FASTEST);
        sensorHandler.registerAhrs(SensorManager.SENSOR_DELAY_FASTEST);
        gpsHandler.startLocationUpdates();
    }

    public void stopSensorAndGpsCollection() {
        sensorHandler.unregisterAll();
        gpsHandler.stopLocationUpdates();
    }

    public boolean startFileRecording(File sessionDir, String formattedMetadata) {
        try {
            fileHandler.startFileRecording(sessionDir, formattedMetadata);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public void stopFileRecording() {
        fileHandler.stopFileRecording();
    }

    public String getMetadataTemplate() {
        return fileHandler != null ? fileHandler.getMetadataTemplate() : "";
    }

    public boolean isRecording() {
        return fileHandler != null && fileHandler.isRecording();
    }

    public void toggleAccelerometer(boolean enable) {
        if (sensorHandler != null) {
            if (enable) {
                sensorHandler.registerAccelerometer(SensorManager.SENSOR_DELAY_FASTEST);
            } else {
                sensorHandler.unregisterAccelerometer();
            }
        }
    }

    public void toggleGyroscope(boolean enable) {
        if (sensorHandler != null) {
            if (enable) {
                sensorHandler.registerGyroscope(SensorManager.SENSOR_DELAY_FASTEST);
            } else {
                sensorHandler.unregisterGyroscope();
            }
        }
    }

    public void toggleAhrs(boolean enable) {
        if (sensorHandler != null) {
            if (enable) {
                sensorHandler.registerAhrs(SensorManager.SENSOR_DELAY_FASTEST);
            } else {
                sensorHandler.unregisterAhrs();
            }
        }
    }

    public void startGpsUpdates() {
        if (gpsHandler != null) {
            gpsHandler.startLocationUpdates();
        }
    }

    public void stopGpsUpdates() {
        if (gpsHandler != null) {
            gpsHandler.stopLocationUpdates();
        }
    }

    private void createNotificationChannel() {
        // CORRIGIDO: Adicionada a verificação da versão do Android
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Recording Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopSensorAndGpsCollection();
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release(); // Garantia de libertação
        }
        if (cameraProviderFuture.isDone()) {
            try {
                cameraProviderFuture.get().unbindAll(); // Desliga a câmara quando o serviço é destruído
            } catch (Exception e) { /* ignora */ }
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY);
    }

    // --- MÉTODOS PÚBLICOS PARA O VIEWMODEL CHAMAR ---

    // O MapFragment vai passar a sua PreviewView para o serviço
    public void attachPreview(PreviewView previewView) {
        // Adiciona um listener que só corre quando a câmara está pronta
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                // Se o videoHandler não existe, cria-o
                if (videoHandler == null) {
                    videoHandler = new VideoHandler(this, this, cameraProvider);
                }

                // Liga a UI (o fragmento) à preview
                videoHandler.linkPreviewToFragment(previewView);

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    public void detachPreview() {
        if (videoHandler != null) {
            // Apenas desliga a UI, não "mata" a câmara
            videoHandler.unlinkPreviewFromFragment();
        }
    }

    public void startRecording(File sessionDir, String formattedMetadata) {
        try {
            fileHandler.startFileRecording(sessionDir, formattedMetadata);
            if (videoHandler != null) {
                videoHandler.startVideoRecording(sessionDir);
            }

            // Adquire o WakeLock
            if (wakeLock != null && !wakeLock.isHeld()) {
                wakeLock.acquire();
                Log.d("RecordingService", "WakeLock adquirido.");
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void stopRecording() {
        if (fileHandler.isRecording()) { // Verifica se está a gravar antes de parar
            fileHandler.stopFileRecording();
        }
        if (videoHandler != null) {
            videoHandler.stopVideoRecording();
        }

        // Liberta o WakeLock
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            Log.d("RecordingService", "WakeLock libertado.");
        }
    }

    @NonNull
    @Override
    public Lifecycle getLifecycle() {
        return lifecycleRegistry;
    }
}