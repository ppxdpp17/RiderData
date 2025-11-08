package com.example.appdrawer;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.hardware.SensorManager;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;

import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;
import com.google.common.util.concurrent.ListenableFuture;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import android.content.pm.ServiceInfo;

import java.io.File;

public class RecordingService extends Service implements LifecycleOwner {

    private final IBinder binder = new LocalBinder();
    public static final String CHANNEL_ID = "RecordingServiceChannel";

    private FileHandler fileHandler;
    private SensorHandler sensorHandler;
    private GPSHandler gpsHandler;
    private MainViewModel dataListener;

    // --- Variáveis para o Ciclo de Vida e Vídeo ---
    private VideoHandler videoHandler;
    private LifecycleRegistry lifecycleRegistry;
    private ProcessCameraProvider cameraProvider;

    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private PreviewView pendingPreviewView;

    public class LocalBinder extends Binder {
        RecordingService getService() {
            return RecordingService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        lifecycleRegistry = new LifecycleRegistry(this);
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE);

        fileHandler = FileHandler.getInstance(this);
        sensorHandler = new SensorHandler(this, fileHandler, null);
        gpsHandler = new GPSHandler(this, fileHandler, null);

        // Inicializa o CameraProvider e guarda o future para poder reagir mais tarde
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                // Se já tivermos uma preview pendente e ainda não tivermos VideoHandler -> inicializa e anexa
                if (pendingPreviewView != null) {
                    ensureVideoHandlerInitialized();
                    if (videoHandler != null) {
                        videoHandler.linkPreview(pendingPreviewView);
                    }
                }
            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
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

    private void ensureVideoHandlerInitialized() {
        if (videoHandler == null && cameraProvider != null) {
            videoHandler = new VideoHandler(this, this, cameraProvider);
        }
    }

    @Override
    public void onDestroy() {
        stopSensorAndGpsCollection();
        Toast.makeText(this, "Serviço de gravação parado.", Toast.LENGTH_SHORT).show();
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY);
        super.onDestroy();
    }

    // --- MÉTODOS PÚBLICOS PARA O VIEWMODEL CHAMAR ---

    // O MapFragment vai passar a sua PreviewView para o serviço
    public void attachPreview(PreviewView previewView) {
        // guarda a preview para re-tentar mais tarde se necessário
        pendingPreviewView = previewView;

        // Se já temos cameraProvider -> garante videoHandler e anexa
        if (cameraProvider != null) {
            ensureVideoHandlerInitialized();
            if (videoHandler != null) {
                videoHandler.linkPreview(previewView); // <-- NOME CORRIGIDO
            }
        } else if (cameraProviderFuture != null) {
            // regista um listener para quando o provider estiver pronto (caso não esteja)
            cameraProviderFuture.addListener(() -> {
                try {
                    cameraProvider = cameraProviderFuture.get();
                    ensureVideoHandlerInitialized();
                    if (videoHandler != null && pendingPreviewView != null) {
                        videoHandler.linkPreview(pendingPreviewView); // <-- NOME CORRIGIDO
                    }
                } catch (ExecutionException | InterruptedException e) {
                    e.printStackTrace();
                }
            }, ContextCompat.getMainExecutor(this));
        } else {
            // fallback: tenta obter o provider outra vez
            cameraProviderFuture = ProcessCameraProvider.getInstance(this);
            // repete o mesmo listener
            cameraProviderFuture.addListener(() -> {
                try {
                    cameraProvider = cameraProviderFuture.get();
                    ensureVideoHandlerInitialized();
                    if (videoHandler != null && pendingPreviewView != null) {
                        videoHandler.linkPreview(pendingPreviewView); // <-- NOME CORRIGIDO
                    }
                } catch (ExecutionException | InterruptedException e) {
                    e.printStackTrace();
                }
            }, ContextCompat.getMainExecutor(this));
        }
    }

    public void detachPreview() {
        // limpa a preview pendente
        pendingPreviewView = null;
        if (videoHandler != null) {
            videoHandler.unlinkPreview(); // <-- NOME CORRIGIDO
        }
    }

    public void startRecording(File sessionDir, String formattedMetadata) {
        try {
            // Agora o serviço passa os DOIS argumentos para o FileHandler
            fileHandler.startFileRecording(sessionDir, formattedMetadata);

            if (videoHandler != null) {
                videoHandler.startVideoRecording(sessionDir);
            }
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    public void stopRecording() {
        fileHandler.stopFileRecording();
        if (videoHandler != null) {
            videoHandler.stopVideoRecording();
        }
    }

    @NonNull
    @Override
    public Lifecycle getLifecycle() {
        return lifecycleRegistry;
    }
}