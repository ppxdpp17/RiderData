package com.example.appdrawer;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.TaskStackBuilder;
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

    private boolean isForeground = false;
    private static final int FOREGROUND_ID = 1;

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
    private File currentSessionDir = null;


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

        // Inicializar o CameraProvider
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
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);

        // Se ainda não somos foreground, damos uma notificação mínima imediatamente
        if (!isForeground) {
            Notification notification = buildServiceStartedNotification();
            // Chamada essencial para evitar ANR quando startForegroundService foi usado
            startForeground(FOREGROUND_ID, notification);
            isForeground = true;
        }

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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Recording Service Channel",
                    NotificationManager.IMPORTANCE_LOW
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
            wakeLock.release();
        }
        if (cameraProviderFuture.isDone()) {
            try {
                cameraProviderFuture.get().unbindAll();
            } catch (Exception e) { /* ignora */ }
        }
        // garante remover notificação
        stopForeground(true);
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

                // --- SINAL VERDE ---
                // Avisa o ViewModel que a câmara está 100% pronta e o videoHandler existe.
                if (dataListener != null) {
                    dataListener.onCameraReady();
                }

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }
    public void detachPreview() {
        if (videoHandler != null) {
            // 1. Desliga sempre a superfície visual (o ecrã fica preto/pausa)
            videoHandler.unlinkPreviewFromFragment();

            // 2. LÓGICA INTELIGENTE:
            // Se NÃO estivermos a gravar vídeo, podemos desligar a câmara completamente
            // para poupar bateria e arrefecer o telemóvel.
            if (!videoHandler.isRecording()) {
                videoHandler.unbindCamera();
            }
            // Se estivermos a gravar, NÃO desligamos (unbind),
            // senão a gravação para.
        }
    }

    public void startRecording(File sessionDir, String formattedMetadata) {
        try {
            // --- CORREÇÃO DO CRASH ---
            // 1. Criar o canal ANTES de construir a notificação.
            createNotificationChannel();
            // -------------------------

            this.currentSessionDir = sessionDir;
            fileHandler.startFileRecording(sessionDir, formattedMetadata);

            // Assegura que o VideoHandler está criado e ligado ao lifecycle do serviço
            if (videoHandler == null && cameraProviderFuture.isDone()) {
                try {
                    ProcessCameraProvider cp = cameraProviderFuture.get();
                    videoHandler = new VideoHandler(this, this, cp);
                    videoHandler.bindCameraToServiceLifecycle();
                } catch (Exception e) {
                    Log.e("RecordingService", "Erro ao inicializar VideoHandler no startRecording", e);
                }
            }

            if (videoHandler != null) {
                videoHandler.startVideoRecording(sessionDir);
            }

            // NOTIFICAÇÃO: só enquanto grava
            Notification notification = buildRecordingNotification();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(1, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA | ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            } else {
                startForeground(1, notification);
            }

            if (wakeLock != null && !wakeLock.isHeld()) {
                wakeLock.acquire();
                Log.d("RecordingService", "WakeLock adquirido.");
            }

        } catch (IOException e) {
            e.printStackTrace();
            // Se falhar, parar o foreground para não ficar preso
            stopForeground(true);
        }
    }


    public void stopRecording() {
        if (fileHandler.isRecording()) {
            fileHandler.stopFileRecording();
        }
        if (videoHandler != null) {
            videoHandler.stopVideoRecording();
        }

        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            Log.d("RecordingService", "WakeLock libertado.");
        }

        // Remove a notificação ao parar a gravação
        stopForeground(true);
    }


    private Notification buildRecordingNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("navigate_to", "map"); // Sinaliza para abrir o mapa

        // Estas flags garantem que, ao clicar na notificação, a sua Activity
        // existente é trazida para a frente, em vez de criar uma nova.
        // Isto evita problemas de estado (como o "recording already in progress").
        intent.setAction(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(this,
                0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("RiderData — gravação ativa")
                .setContentText("Toque para abrir o mapa")
                .setSmallIcon(R.drawable.baseline_sensors_24)
                .setContentIntent(pendingIntent)
                .setOnlyAlertOnce(true)
                .setOngoing(true);

        return builder.build();
    }

    public File getCurrentSessionDir() {
        return currentSessionDir;
    }


    private Notification buildServiceStartedNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setAction(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(this,
                0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("RiderData — serviço activo")
                .setContentText("Serviço em segundo plano")
                .setSmallIcon(R.drawable.baseline_sensors_24)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true);

        // Low importance on O+ can be achieved via channel configuration (createNotificationChannel)
        return builder.build();
    }


    @NonNull
    @Override
    public Lifecycle getLifecycle() {
        return lifecycleRegistry;
    }
}